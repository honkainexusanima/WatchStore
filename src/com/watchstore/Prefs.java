package com.watchstore;

import android.content.Context;
import android.content.SharedPreferences;

/** 商店设置项：统一读写，带默认值。 */
public final class Prefs {

    /** 主题配色：0 紫青 / 1 海蓝 / 2 薄荷 / 3 日落 / 4 玫瑰 */
    public static final String K_THEME = "ui_theme";
    /** 紧凑列表（只显示名称与状态，不显示第二行信息） */
    public static final String K_COMPACT = "compact_rows";
    /** 排序：0 智能 / 1 名称 / 2 最近更新 / 3 体积 / 4 下载量 */
    public static final String K_SORT = "sort_mode";
    /** 进入时的默认标签：0 全部 / 1 可更新 / 2 已安装 / 3 热门 / 4 周榜 */
    public static final String K_START_TAB = "start_tab";
    public static final String K_HIDE_INSTALLED = "hide_installed";
    public static final String K_HIDE_INCOMPAT = "hide_incompat";
    public static final String K_SHOW_DL = "show_downloads";
    /** 自动检查更新的间隔（小时），0 表示关闭 */
    public static final String K_INTERVAL = "check_hours";
    public static final String K_WIFI_ONLY = "wifi_only";
    /** 界面缩放：-1 自动 / 0 紧凑 / 1 标准 / 2 大 / 3 特大 */
    public static final String K_SCALE = "ui_scale";

    private Prefs() {
    }

    private static SharedPreferences sp(Context c) {
        return StoreIndex.prefs(c);
    }

    public static int theme(Context c) {
        return Math.max(0, Math.min(4, sp(c).getInt(K_THEME, 0)));
    }

    public static void setTheme(Context c, int v) {
        sp(c).edit().putInt(K_THEME, v).apply();
    }

    public static int scale(Context c) {
        return sp(c).getInt(K_SCALE, -1);
    }

    public static void setScale(Context c, int v) {
        sp(c).edit().putInt(K_SCALE, v).apply();
    }

    public static boolean compact(Context c) {
        return sp(c).getBoolean(K_COMPACT, false);
    }

    public static void setCompact(Context c, boolean v) {
        sp(c).edit().putBoolean(K_COMPACT, v).apply();
    }

    public static int sort(Context c) {
        return sp(c).getInt(K_SORT, 0);
    }

    public static void setSort(Context c, int v) {
        sp(c).edit().putInt(K_SORT, v).apply();
    }

    public static int startTab(Context c) {
        return Math.max(0, Math.min(4, sp(c).getInt(K_START_TAB, 0)));
    }

    public static void setStartTab(Context c, int v) {
        sp(c).edit().putInt(K_START_TAB, v).apply();
    }

    public static boolean hideInstalled(Context c) {
        return sp(c).getBoolean(K_HIDE_INSTALLED, false);
    }

    public static void setHideInstalled(Context c, boolean v) {
        sp(c).edit().putBoolean(K_HIDE_INSTALLED, v).apply();
    }

    public static boolean hideIncompat(Context c) {
        return sp(c).getBoolean(K_HIDE_INCOMPAT, true);
    }

    public static void setHideIncompat(Context c, boolean v) {
        sp(c).edit().putBoolean(K_HIDE_INCOMPAT, v).apply();
    }

    public static boolean showDownloads(Context c) {
        return sp(c).getBoolean(K_SHOW_DL, true);
    }

    public static void setShowDownloads(Context c, boolean v) {
        sp(c).edit().putBoolean(K_SHOW_DL, v).apply();
    }

    public static int intervalHours(Context c) {
        return sp(c).getInt(K_INTERVAL, 6);
    }

    public static void setIntervalHours(Context c, int v) {
        sp(c).edit().putInt(K_INTERVAL, v).apply();
    }

    public static boolean wifiOnly(Context c) {
        return sp(c).getBoolean(K_WIFI_ONLY, false);
    }

    public static void setWifiOnly(Context c, boolean v) {
        sp(c).edit().putBoolean(K_WIFI_ONLY, v).apply();
    }

    /** 恢复默认：保留 GitHub token，其余全部回到出厂值。 */
    public static void reset(Context c) {
        String token = Stats.token(c);
        sp(c).edit().clear().apply();
        sp(c).edit().putString(Stats.K_TOKEN, token).apply();
        Ui.applyUi(c);
    }

    /** 与界面结构相关的设置指纹，变了就重建界面。 */
    public static String signature(Context c) {
        return theme(c) + "/" + scale(c) + "/" + compact(c) + "/" + sort(c) + "/" + hideInstalled(c) + "/"
                + hideIncompat(c) + "/" + showDownloads(c);
    }
}
