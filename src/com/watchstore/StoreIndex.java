package com.watchstore;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** GitHub 索引源的数据模型与加载逻辑。 */
public final class StoreIndex {

    public static final String PREFS = "watchstore";
    public static final String K_CACHE = "index_json";
    public static final String K_TIME = "index_time_ms";
    public static final String K_SOURCE = "source_mode";
    public static final String K_JSON_TIME = "index_updated";

    /** 索引镜像（豆包 CDN 上的静态副本），构建时写入。 */
    public static final String CDN_MIRROR = "https://aka.doubaocdn.com/s/nEG6nIlaxa";
    public static final String GITHUB_RAW =
            "https://raw.githubusercontent.com/honkainexusanima/WatchStore/main/index.json";
    /** 源名称，供设置页与提示文案使用。 */
    public static final String NAME_CDN = "豆包资料夹加速";
    public static final String NAME_GITHUB = "GitHub 下载";

    public String name = "腕表商店";
    public String updated = "";
    /** 索引修订号（单调递增），用于在多源之间挑最新的一份。 */
    public int rev = 0;
    public String sourceRepo = "";
    public List<AppItem> apps = new ArrayList<>();

    /** 商店自身的更新信息（index.json 的 store 字段）。 */
    public static class StoreInfo {
        public int versionCode = 0;
        public String versionName = "";
        public long size = 0;
        public String sha256 = "";
        public String notes = "";
        public List<String> urls = new ArrayList<>();
    }

    public StoreInfo store = null;

    public String loadedFrom = "";
    public boolean fromCache = false;

    private static StoreIndex memory;

    public static class ApkFile {
        public String label = "";
        public String pkg = "";
        public String versionName = "";
        public int versionCode = 0;
        public long size = 0;
        public String sha256 = "";
        public String date = "";
        public String notes = "";
        public String desc = "";
        public int minSdk = 0;
        public String kind = "history";
        public List<String> urls = new ArrayList<>();

        public boolean isExtra() {
            return "extra".equals(kind);
        }
    }

    public static class AppItem {
        public String id = "";
        public String name = "";
        public String pkg = "";
        public String category = "";
        public String tagline = "";
        public String desc = "";
        public String icon = "";
        public String developer = "";
        public String updated = "";
        public String notes = "";
        public int minSdk = 0;
        /** 安装包内包含的 CPU 架构；空表示通用包。 */
        public List<String> abis = new ArrayList<>();
        public ApkFile main = new ApkFile();
        public List<ApkFile> variants = new ArrayList<>();
        public List<ApkFile> history = new ArrayList<>();
        public List<ApkFile> extras = new ArrayList<>();
    }

    public AppItem find(String id) {
        if (id == null) return null;
        for (AppItem a : apps) {
            if (id.equals(a.id)) return a;
        }
        return null;
    }

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static List<String> sources(Context c) {
        int mode = prefs(c).getInt(K_SOURCE, 0);
        List<String> l = new ArrayList<>();
        if (mode == 2) {
            l.add(GITHUB_RAW);
            l.add(CDN_MIRROR);
        } else {
            l.add(CDN_MIRROR);
            l.add(GITHUB_RAW);
        }
        List<String> clean = new ArrayList<>();
        for (String s : l) {
            if (s != null && s.startsWith("http") && !s.contains("PLACEHOLDER")) clean.add(s);
        }
        if (clean.isEmpty()) clean.add(GITHUB_RAW);
        return clean;
    }

    /** 并发拉取所有源，取修订号最新的一份；都拿不到时退回本地缓存。 */
    public static StoreIndex fetch(Context c) throws Exception {
        final List<String> urls = sources(c);
        final StoreIndex[] got = new StoreIndex[urls.size()];
        final String[] jsons = new String[urls.size()];
        Thread[] ts = new Thread[urls.size()];
        for (int i = 0; i < urls.size(); i++) {
            final int idx = i;
            ts[i] = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        String json = Net.get(urls.get(idx), 8000);
                        StoreIndex s = parse(json);
                        if (s.apps.isEmpty()) return;
                        s.loadedFrom = urls.get(idx);
                        got[idx] = s;
                        jsons[idx] = json;
                    } catch (Exception e) {
                        // 单源失败不影响其它源
                    }
                }
            });
            ts[i].start();
        }
        for (Thread t : ts) {
            try {
                t.join(11000);
            } catch (InterruptedException e) {
                // ignore
            }
        }

        StoreIndex best = null;
        String bestJson = null;
        for (int i = 0; i < got.length; i++) {
            if (got[i] != null && (best == null || newer(got[i], best))) {
                best = got[i];
                bestJson = jsons[i];
            }
        }

        SharedPreferences sp = prefs(c);
        String cachedJson = sp.getString(K_CACHE, null);
        StoreIndex cacheIdx = null;
        if (cachedJson != null) {
            try {
                cacheIdx = parse(cachedJson);
            } catch (Exception e) {
                cacheIdx = null;
            }
        }

        if (best == null) {
            if (cacheIdx != null) {
                cacheIdx.fromCache = true;
                cacheIdx.loadedFrom = "cache";
                memory = cacheIdx;
                return cacheIdx;
            }
            throw new IOException("无法连接索引源");
        }
        if (cacheIdx != null && cacheIdx.rev > best.rev) {
            cacheIdx.fromCache = true;
            cacheIdx.loadedFrom = "cache";
            memory = cacheIdx;
            return cacheIdx;
        }

        best.fromCache = false;
        sp.edit().putString(K_CACHE, bestJson).putLong(K_TIME, System.currentTimeMillis())
                .putString(K_JSON_TIME, best.updated).apply();
        memory = best;
        return best;
    }

    /** 修订号大者优先；都没有修订号时按应用数量判断，避免旧镜像覆盖新索引。 */
    private static boolean newer(StoreIndex a, StoreIndex b) {
        if (a.rev != b.rev) return a.rev > b.rev;
        return a.apps.size() > b.apps.size();
    }

    public static StoreIndex cached(Context c) {
        if (memory != null) return memory;
        String cached = prefs(c).getString(K_CACHE, null);
        if (cached == null) return null;
        try {
            memory = parse(cached);
            memory.fromCache = true;
            return memory;
        } catch (Exception e) {
            return null;
        }
    }

    public static long cacheTime(Context c) {
        return prefs(c).getLong(K_TIME, 0L);
    }

    public static StoreIndex parse(String json) throws Exception {
        JSONObject o = new JSONObject(json);
        StoreIndex s = new StoreIndex();
        s.name = o.optString("name", "腕表商店");
        s.updated = o.optString("updated", "");
        s.rev = o.optInt("rev", 0);
        JSONObject st = o.optJSONObject("store");
        if (st != null) {
            StoreInfo si = new StoreInfo();
            si.versionCode = st.optInt("versionCode", 0);
            si.versionName = st.optString("versionName", "");
            si.size = st.optLong("size", 0);
            si.sha256 = st.optString("sha256", "");
            si.notes = st.optString("notes", "");
            si.urls = readUrls(st, "urls");
            if (si.versionCode > 0 && !si.urls.isEmpty()) s.store = si;
        }
        s.sourceRepo = o.optString("repo", "");
        JSONArray arr = o.optJSONArray("apps");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject a = arr.optJSONObject(i);
                if (a == null) continue;
                AppItem it = new AppItem();
                it.id = a.optString("id", "app" + i);
                it.name = a.optString("name", it.id);
                it.pkg = a.optString("pkg", "");
                it.category = a.optString("category", "");
                it.tagline = a.optString("tagline", "");
                it.desc = a.optString("desc", "");
                it.icon = a.optString("icon", "");
                it.developer = a.optString("developer", "");
                it.updated = a.optString("updated", "");
                it.notes = a.optString("notes", "");
                it.minSdk = a.optInt("minSdk", 0);
                JSONArray ab = a.optJSONArray("abis");
                if (ab != null) {
                    for (int j = 0; j < ab.length(); j++) {
                        String v = ab.optString(j, "");
                        if (v.length() > 0) it.abis.add(v);
                    }
                }

                it.main.kind = "main";
                it.main.pkg = it.pkg;
                it.main.versionName = a.optString("versionName", "");
                it.main.versionCode = a.optInt("versionCode", 0);
                it.main.size = a.optLong("size", 0);
                it.main.sha256 = a.optString("sha256", "");
                it.main.date = it.updated;
                it.main.label = "最新版";
                it.main.minSdk = it.minSdk;
                it.main.urls = readUrls(a, "urls");
                it.main.notes = it.notes;

                JSONArray vs = a.optJSONArray("variants");
                if (vs != null) {
                    for (int j = 0; j < vs.length(); j++) {
                        ApkFile f = parseFile(vs.optJSONObject(j), it, "variant");
                        if (f != null) it.variants.add(f);
                    }
                }
                JSONArray hs = a.optJSONArray("history");
                if (hs != null) {
                    for (int j = 0; j < hs.length(); j++) {
                        ApkFile f = parseFile(hs.optJSONObject(j), it, "history");
                        if (f != null) it.history.add(f);
                    }
                }
                JSONArray es = a.optJSONArray("extras");
                if (es != null) {
                    for (int j = 0; j < es.length(); j++) {
                        ApkFile f = parseFile(es.optJSONObject(j), it, "extra");
                        if (f != null) it.extras.add(f);
                    }
                }
                s.apps.add(it);
            }
        }
        return s;
    }

    private static ApkFile parseFile(JSONObject o, AppItem app, String kind) {
        if (o == null) return null;
        ApkFile f = new ApkFile();
        f.kind = kind;
        f.label = o.optString("label", "");
        f.pkg = o.optString("pkg", app.pkg);
        if (f.pkg.length() == 0) f.pkg = app.pkg;
        f.versionName = o.optString("versionName", "");
        f.versionCode = o.optInt("versionCode", 0);
        f.size = o.optLong("size", 0);
        f.sha256 = o.optString("sha256", "");
        f.date = o.optString("date", "");
        f.notes = o.optString("notes", "");
        f.desc = o.optString("desc", "");
        f.minSdk = o.optInt("minSdk", 0);
        f.urls = readUrls(o, "urls");
        if (f.urls.isEmpty()) {
            String u = o.optString("url", "");
            if (u.length() > 0) f.urls.add(u);
        }
        if (f.versionName.length() == 0 && f.label.length() == 0) f.label = "版本 " + f.versionCode;
        return f;
    }

    private static List<String> readUrls(JSONObject o, String key) {
        List<String> l = new ArrayList<>();
        JSONArray a = o.optJSONArray(key);
        if (a != null) {
            for (int i = 0; i < a.length(); i++) {
                String u = a.optString(i, "");
                if (u.startsWith("http")) l.add(u);
            }
        }
        String single = o.optString("url", "");
        if (l.isEmpty() && single.startsWith("http")) l.add(single);
        return l;
    }
}
