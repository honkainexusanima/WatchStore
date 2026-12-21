package com.watchstore;

import android.content.Context;
import android.os.Build;
import android.util.DisplayMetrics;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 读取设备配置（Android 版本 / CPU 架构 / 屏幕），判断索引里的应用能不能装。 */
public final class Compat {

    public static final String[] ABIS;
    public static final boolean ARM64;
    public static final boolean ARMV7;
    public static final boolean X86;
    public static final int SDK = Build.VERSION.SDK_INT;

    static {
        String[] a;
        if (Build.VERSION.SDK_INT >= 21) {
            a = Build.SUPPORTED_ABIS == null ? new String[0] : Build.SUPPORTED_ABIS;
        } else {
            String one = Build.CPU_ABI == null ? "" : Build.CPU_ABI;
            a = one.length() == 0 ? new String[0] : new String[]{one};
        }
        ABIS = a;
        boolean a64 = false, v7 = false, x86 = false;
        for (String s : a) {
            if (s == null) continue;
            String t = s.toLowerCase(Locale.US);
            if (t.contains("arm64")) a64 = true;
            else if (t.startsWith("armeabi")) v7 = true;
            else if (t.contains("x86")) x86 = true;
        }
        ARM64 = a64;
        ARMV7 = v7;
        X86 = x86;
    }

    private Compat() {
    }

    /** 设备支持的架构简称，用于列表与设置页。 */
    public static String abiName() {
        if (ARM64 && ARMV7) return "arm64/armv7";
        if (ARM64) return "arm64";
        if (ARMV7) return "armv7";
        if (X86) return "x86";
        return "未知";
    }

    public static String androidName() {
        int s = SDK;
        if (s == 21) return "5.0";
        if (s == 22) return "5.1";
        if (s == 23) return "6.0";
        if (s == 24) return "7.0";
        if (s == 25) return "7.1";
        if (s == 26) return "8.0";
        if (s == 27) return "8.1";
        if (s == 28) return "9";
        if (s == 29) return "10";
        if (s == 30) return "11";
        if (s == 31) return "12";
        if (s == 32) return "12L";
        if (s == 33) return "13";
        if (s == 34) return "14";
        if (s >= 35) return "15+";
        return s < 21 ? "4.x" : String.valueOf(s);
    }

    /** “Android 7.1 · armv7 · 320×240”。 */
    public static String deviceLine(Context c) {
        String s = "Android " + androidName() + " · " + abiName();
        try {
            DisplayMetrics dm = c.getResources().getDisplayMetrics();
            int w = Math.round(dm.widthPixels / dm.density);
            int h = Math.round(dm.heightPixels / dm.density);
            s += " · " + Math.max(w, h) + "×" + Math.min(w, h);
        } catch (Exception e) {
            // ignore
        }
        return s;
    }

    public static boolean sdkOk(int minSdk) {
        return minSdk <= 0 || minSdk <= SDK;
    }

    /** abis 为空表示通用包（无 native 库），任何设备都能装。 */
    public static boolean abiOk(List<String> abis) {
        if (abis == null || abis.isEmpty()) return true;
        for (String raw : abis) {
            if (raw == null) continue;
            String t = raw.toLowerCase(Locale.US);
            if (t.contains("arm64") && ARM64) return true;
            if (t.startsWith("armeabi")) {
                if (ARMV7) return true;
                if (t.equals("armeabi") && ARM64) return true;
            }
            if (t.contains("x86")) {
                if (X86) return true;
                if (t.equals("x86_64") && X86) return true;
            }
        }
        return false;
    }

    public static boolean ok(StoreIndex.AppItem a) {
        return a != null && sdkOk(a.minSdk) && abiOk(a.abis);
    }

    /** 不适配的原因，适配时返回空串。 */
    public static String reason(StoreIndex.AppItem a) {
        if (a == null) return "";
        if (!sdkOk(a.minSdk)) return "需要 Android " + DetailActivity.sdkName(a.minSdk) + "+";
        if (!abiOk(a.abis)) return "需要 " + abiList(a.abis) + " 架构";
        return "";
    }

    public static String abiList(List<String> abis) {
        if (abis == null || abis.isEmpty()) return "通用";
        StringBuilder sb = new StringBuilder();
        for (String s : abis) {
            if (sb.length() > 0) sb.append('/');
            sb.append(shortAbi(s));
        }
        return sb.toString();
    }

    public static String shortAbi(String s) {
        if (s == null) return "";
        String t = s.toLowerCase(Locale.US);
        if (t.contains("arm64")) return "arm64";
        if (t.startsWith("armeabi-v7a")) return "armv7";
        if (t.startsWith("armeabi")) return "armv5";
        if (t.contains("x86_64")) return "x86_64";
        if (t.contains("x86")) return "x86";
        return t;
    }

    public static List<String> list(String... items) {
        List<String> l = new ArrayList<>();
        if (items != null) for (String s : items) l.add(s);
        return l;
    }
}
