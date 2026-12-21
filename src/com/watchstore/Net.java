package com.watchstore;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.List;

/** 轻量 HTTP：取索引、下载 APK（多源回退 + 大小/SHA-256 校验）。 */
public final class Net {

    public static final String UA = "Mozilla/5.0 (Linux; Android) WatchStore/1.0";

    public interface Progress {
        void onProgress(long got, long total);
    }

    /** 最近一次成功下载实际使用的源，供统计判断走的是 CDN 还是 GitHub。 */
    public static volatile String lastUrl = "";

    public interface Cancel {
        boolean isCancelled();
    }

    private Net() {
    }

    public static boolean isOnline(Context c) {
        NetworkInfo ni = info(c);
        return ni != null && ni.isConnected();
    }

    public static boolean isWifi(Context c) {
        NetworkInfo ni = info(c);
        return ni != null && ni.isConnected() && ni.getType() == ConnectivityManager.TYPE_WIFI;
    }

    private static NetworkInfo info(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            return cm == null ? null : cm.getActiveNetworkInfo();
        } catch (Exception e) {
            return null;
        }
    }

    public static byte[] bytes(String url, int readTimeoutMs) throws IOException {
        HttpURLConnection conn = null;
        try {
            conn = open(url, readTimeoutMs);
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) throw new IOException("HTTP " + code);
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return out.toByteArray();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static String get(String url, int readTimeoutMs) throws IOException {
        HttpURLConnection conn = null;
        try {
            conn = open(url, readTimeoutMs);
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) throw new IOException("HTTP " + code);
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return new String(out.toByteArray(), "UTF-8");
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static HttpURLConnection open(String url, int readTimeoutMs) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(6000);
        conn.setReadTimeout(readTimeoutMs);
        conn.setInstanceFollowRedirects(true);
        conn.setRequestProperty("User-Agent", UA);
        conn.setRequestProperty("Accept", "*/*");
        conn.setRequestProperty("Cache-Control", "no-cache");
        return conn;
    }

    /** 依次尝试候选源，任一成功即返回已下载并校验过的文件。 */
    public static File download(Context ctx, StoreIndex.ApkFile f, Progress p, Cancel cancel) throws Exception {
        if (Prefs.wifiOnly(ctx) && !isWifi(ctx)) {
            throw new IOException("已开启仅 Wi-Fi 下载，当前不是 Wi-Fi 网络");
        }
        File dir = new File(ctx.getCacheDir(), "apk");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("无法创建缓存目录");
        String base = f.pkg != null && f.pkg.length() > 0 ? f.pkg : "app";
        String tag = f.sha256 != null && f.sha256.length() >= 8 ? f.sha256.substring(0, 8) : "v" + f.versionCode;
        File out = new File(dir, base + "-" + f.versionCode + "-" + tag + ".apk");

        if (out.isFile() && out.length() > 0) {
            boolean sizeOk = f.size <= 0 || out.length() == f.size;
            boolean shaOk = f.sha256 == null || f.sha256.length() == 0 || f.sha256.equalsIgnoreCase(sha256(out));
            if (sizeOk && shaOk) return out;
            out.delete();
        }

        Exception last = null;
        List<String> urls = f.urls;
        if (urls == null || urls.isEmpty()) throw new IOException("该版本没有可用下载地址");
        for (String url : urls) {
            try {
                downloadOne(url, out, p, cancel);
                if (f.size > 0 && out.length() != f.size) {
                    throw new IOException("大小不符（" + out.length() + "/" + f.size + "）");
                }
                if (f.sha256 != null && f.sha256.length() > 0) {
                    String got = sha256(out);
                    if (!got.equalsIgnoreCase(f.sha256)) throw new IOException("SHA-256 校验失败");
                }
                lastUrl = url;
                return out;
            } catch (Exception e) {
                last = e;
                out.delete();
                if (cancel != null && cancel.isCancelled()) throw new IOException("已取消");
            }
        }
        throw (last != null ? last : new IOException("下载失败"));
    }

    private static void downloadOne(String url, File out, Progress p, Cancel cancel) throws IOException {
        HttpURLConnection conn = null;
        FileOutputStream fos = null;
        try {
            conn = open(url, 30000);
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) throw new IOException("HTTP " + code);
            long total = conn.getContentLength();
            InputStream in = conn.getInputStream();
            fos = new FileOutputStream(out);
            byte[] buf = new byte[16384];
            long got = 0;
            long lastReport = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                if (cancel != null && cancel.isCancelled()) throw new IOException("已取消");
                fos.write(buf, 0, n);
                got += n;
                long now = System.currentTimeMillis();
                if (p != null && (now - lastReport > 120 || got == total)) {
                    p.onProgress(got, total);
                    lastReport = now;
                }
            }
            fos.flush();
            in.close();
            if (p != null) p.onProgress(got, total > 0 ? total : got);
        } finally {
            if (fos != null) try { fos.close(); } catch (IOException ignored) { }
            if (conn != null) conn.disconnect();
        }
    }

    public static String sha256(File f) {
        InputStream in = null;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            in = new java.io.FileInputStream(f);
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        } finally {
            if (in != null) try { in.close(); } catch (IOException ignored) { }
        }
    }
}
