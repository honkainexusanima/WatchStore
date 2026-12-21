package com.watchstore;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.Iterator;

/** stats.json：每个应用的下载次数（总下载 / 本周）与最近下载时间。 */
public final class Stats {

    public static final String K_CACHE = "stats_json";
    public static final String K_TIME = "stats_time_ms";
    public static final String K_TOKEN = "gh_token";

    /** 豆包 CDN 上的 stats.json 静态副本（构建时写入），raw 为主源。 */
    public static final String STATS_CDN = "https://aka.doubaocdn.com/s/FKMjVe2uzk";
    public static final String STATS_RAW =
            "https://raw.githubusercontent.com/honkainexusanima/WatchStore/main/stats.json";

    public static class Item {
        public int total;
        public int week;
        public int gh;
        public int ev;
        public String last = "";
    }

    public final java.util.HashMap<String, Item> map = new java.util.HashMap<>();
    public String updated = "";
    public boolean loaded = false;

    private static Stats memory;

    public static Stats get(Context c) {
        if (memory != null) return memory;
        String json = prefs(c).getString(K_CACHE, null);
        if (json != null) {
            try {
                memory = parse(json);
                return memory;
            } catch (Exception e) {
                // ignore
            }
        }
        memory = new Stats();
        return memory;
    }

    public static SharedPreferences prefs(Context c) {
        return StoreIndex.prefs(c);
    }

    public static String token(Context c) {
        return prefs(c).getString(K_TOKEN, "");
    }

    /** 远端统计 + 本机尚未上报的点击，合并后给界面用。 */
    public int total(Context c, String id) {
        Item it = map.get(id);
        int base = it == null ? 0 : it.total;
        return base + EventLog.localPending(c, id, false);
    }

    public int week(Context c, String id) {
        Item it = map.get(id);
        int base = it == null ? 0 : it.week;
        return base + EventLog.localPending(c, id, true);
    }

    public String last(Context c, String id) {
        Item it = map.get(id);
        String remote = it == null ? "" : it.last;
        String local = EventLog.localLast(c, id);
        if (remote.length() == 0) return local;
        if (local.length() == 0) return remote;
        return local.compareTo(remote) > 0 ? local : remote;
    }

    public static Stats fetch(Context c) throws Exception {
        String json = null;
        Exception last = null;
        String[] urls = new String[]{STATS_RAW, STATS_CDN};
        for (String u : urls) {
            if (u == null || !u.startsWith("http") || u.contains("PLACEHOLDER")) continue;
            try {
                json = Net.get(u, 8000);
                if (json != null && json.length() > 20) break;
            } catch (Exception e) {
                last = e;
            }
        }
        if (json == null || json.length() < 20) throw (last != null ? last : new Exception("统计不可用"));
        Stats s = parse(json);
        prefs(c).edit().putString(K_CACHE, json).putLong(K_TIME, System.currentTimeMillis()).apply();
        memory = s;
        return s;
    }

    public static long cacheTime(Context c) {
        return prefs(c).getLong(K_TIME, 0L);
    }

    public static Stats parse(String json) throws Exception {
        Stats s = new Stats();
        JSONObject o = new JSONObject(json);
        s.updated = o.optString("updated", "");
        JSONObject apps = o.optJSONObject("apps");
        if (apps != null) {
            Iterator<String> it = apps.keys();
            while (it.hasNext()) {
                String id = it.next();
                JSONObject a = apps.optJSONObject(id);
                if (a == null) continue;
                Item i = new Item();
                i.total = a.optInt("total", 0);
                i.week = a.optInt("week", 0);
                i.gh = a.optInt("gh", 0);
                i.ev = a.optInt("ev", 0);
                i.last = a.optString("last", "");
                s.map.put(id, i);
            }
        }
        s.loaded = true;
        return s;
    }
}
