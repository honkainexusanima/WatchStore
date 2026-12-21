package com.watchstore;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * 下载点击的记录：每点一次下载，本地先落一条带时间戳的事件；
 * 如果设置里填了 GitHub token，就把事件追加到仓库的 stats/events.jsonl，
 * GitHub Actions 每 2 小时汇总成 stats.json。
 */
public final class EventLog {

    public static final String K_SENT = "events_sent";
    private static final String FILE = "events.jsonl";
    private static final String API = "https://api.github.com/repos/honkainexusanima/WatchStore/contents/stats/events.jsonl";
    private static final Object LOCK = new Object();

    private EventLog() {
    }

    private static File file(Context c) {
        return new File(c.getFilesDir(), FILE);
    }

    private static String stamp(long ms) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        int off = TimeZone.getDefault().getOffset(ms) / 60000;
        String tz = String.format(Locale.US, "%s%02d:%02d", off >= 0 ? "+" : "-",
                Math.abs(off) / 60, Math.abs(off) % 60);
        return f.format(new Date(ms)) + tz;
    }

    /** 记录一次下载点击；src = cdn / github，用来避免与 GitHub 自带的下载计数重复。 */
    public static void tap(Context c, StoreIndex.AppItem app, StoreIndex.ApkFile f, String src) {
        String id = app == null ? "" : app.id;
        String pkg = app == null ? "" : app.pkg;
        String ver = f == null ? "" : f.versionName;
        append(c, id, pkg, ver, src);
        flushAsync(c);
    }

    public static void append(Context c, String id, String pkg, String ver, String src) {
        if (id == null || id.length() == 0) return;
        synchronized (LOCK) {
            try {
                JSONObject o = new JSONObject();
                o.put("t", stamp(System.currentTimeMillis()));
                o.put("id", id);
                o.put("pkg", pkg == null ? "" : pkg);
                o.put("ver", ver == null ? "" : ver);
                o.put("src", src == null ? "cdn" : src);
                OutputStream os = new FileOutputStream(file(c), true);
                os.write((o.toString() + "\n").getBytes("UTF-8"));
                os.close();
            } catch (Exception e) {
                // 本地记录失败不影响下载
            }
        }
    }

    private static List<String> lines(Context c) {
        List<String> out = new ArrayList<>();
        File f = file(c);
        if (!f.isFile()) return out;
        try {
            InputStream in = new FileInputStream(f);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            for (String s : new String(bo.toByteArray(), "UTF-8").split("\n")) {
                if (s.trim().length() > 0) out.add(s.trim());
            }
        } catch (Exception e) {
            // ignore
        }
        return out;
    }

    /** 尚未同步到 GitHub 的点击数（合并显示到界面上）。 */
    public static int localPending(Context c, String id, boolean weekOnly) {
        int sent = StoreIndex.prefs(c).getInt(K_SENT, 0);
        List<String> all = lines(c);
        long weekAgo = System.currentTimeMillis() - 7L * 24 * 3600 * 1000;
        int n = 0;
        for (int i = Math.max(0, sent); i < all.size(); i++) {
            try {
                JSONObject o = new JSONObject(all.get(i));
                if (!id.equals(o.optString("id", ""))) continue;
                if (weekOnly) {
                    long t = parse(o.optString("t", ""));
                    if (t > 0 && t < weekAgo) continue;
                }
                n++;
            } catch (Exception e) {
                // ignore
            }
        }
        return n;
    }

    public static String localLast(Context c, String id) {
        List<String> all = lines(c);
        String best = "";
        for (String s : all) {
            try {
                JSONObject o = new JSONObject(s);
                if (!id.equals(o.optString("id", ""))) continue;
                String t = o.optString("t", "");
                if (t.compareTo(best) > 0) best = t;
            } catch (Exception e) {
                // ignore
            }
        }
        return best;
    }

    private static long parse(String iso) {
        try {
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            return f.parse(iso.length() > 19 ? iso.substring(0, 19) : iso).getTime();
        } catch (Exception e) {
            return 0;
        }
    }

    public static void flushAsync(final Context c) {
        final Context app = c.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    flush(app);
                } catch (Exception e) {
                    // 网络失败下次再传
                }
            }
        }).start();
    }

    /** 把本地未同步的事件追加到仓库 stats/events.jsonl（需要 token）。 */
    public static boolean flush(Context c) throws Exception {
        String token = Stats.token(c);
        if (token == null || token.length() < 10) return false;
        synchronized (LOCK) {
            SharedPreferences sp = StoreIndex.prefs(c);
            int sent = sp.getInt(K_SENT, 0);
            List<String> all = lines(c);
            if (sent >= all.size()) return true;
            StringBuilder add = new StringBuilder();
            for (int i = sent; i < all.size(); i++) add.append(all.get(i)).append('\n');
            if (add.length() == 0) return true;

            String sha = null;
            String remote = "";
            HttpURLConnection conn = (HttpURLConnection) new URL(API).openConnection();
            conn.setRequestProperty("Authorization", "token " + token);
            conn.setRequestProperty("User-Agent", Net.UA);
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(15000);
            conn.setRequestMethod("GET");
            int code = conn.getResponseCode();
            if (code == 200) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                InputStream in = conn.getInputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                in.close();
                JSONObject o = new JSONObject(new String(bo.toByteArray(), "UTF-8"));
                sha = o.optString("sha", null);
                String b64 = o.optString("content", "");
                remote = new String(Base64.decode(b64.replace("\n", ""), Base64.DEFAULT), "UTF-8");
            }
            conn.disconnect();

            String merged = remote + (remote.endsWith("\n") || remote.length() == 0 ? "" : "\n") + add.toString();
            byte[] bytes = merged.getBytes("UTF-8");
            if (bytes.length > 400000) return false;

            JSONObject body = new JSONObject();
            body.put("message", "store: 记录 " + (all.size() - sent) + " 次下载点击");
            body.put("content", Base64.encodeToString(bytes, Base64.NO_WRAP));
            body.put("branch", "main");
            if (sha != null && sha.length() > 0) body.put("sha", sha);

            HttpURLConnection up = (HttpURLConnection) new URL(API).openConnection();
            up.setRequestMethod("PUT");
            up.setDoOutput(true);
            up.setRequestProperty("Authorization", "token " + token);
            up.setRequestProperty("User-Agent", Net.UA);
            up.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            up.setConnectTimeout(8000);
            up.setReadTimeout(20000);
            OutputStream os = up.getOutputStream();
            os.write(body.toString().getBytes("UTF-8"));
            os.close();
            int uc = up.getResponseCode();
            up.disconnect();
            if (uc == 200 || uc == 201) {
                sp.edit().putInt(K_SENT, all.size()).apply();
                return true;
            }
            return false;
        }
    }
}
