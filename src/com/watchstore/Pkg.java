package com.watchstore;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;

/** 已安装状态与系统安装/卸载入口。 */
public final class Pkg {

    public static final int NONE = 0;
    public static final int INSTALLED = 1;
    public static final int UPDATE = 2;

    private Pkg() {
    }

    public static PackageInfo info(Context c, String pkg) {
        if (pkg == null || pkg.length() == 0) return null;
        try {
            return c.getPackageManager().getPackageInfo(pkg, 0);
        } catch (Exception e) {
            return null;
        }
    }

    public static long code(Context c, String pkg) {
        PackageInfo pi = info(c, pkg);
        if (pi == null) return -1;
        if (Build.VERSION.SDK_INT >= 28) return pi.getLongVersionCode();
        return pi.versionCode;
    }

    public static String versionName(Context c, String pkg) {
        PackageInfo pi = info(c, pkg);
        return pi == null || pi.versionName == null ? "" : pi.versionName;
    }

    public static int state(Context c, String pkg, int targetCode) {
        long cur = code(c, pkg);
        if (cur < 0) return NONE;
        if (targetCode > 0 && cur < targetCode) return UPDATE;
        return INSTALLED;
    }

    public static void open(Context c, String pkg) {
        try {
            Intent i = c.getPackageManager().getLaunchIntentForPackage(pkg);
            if (i == null) {
                Tip.show(c, "无法启动该应用");
                return;
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception e) {
            Tip.show(c, "无法启动：" + e.getMessage());
        }
    }

    public static void uninstall(Activity a, String pkg) {
        try {
            Intent i = new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + pkg));
            a.startActivity(i);
        } catch (Exception e) {
            Tip.show(a, "无法卸载：" + e.getMessage());
        }
    }

    public static void requestInstallPermission(Activity a) {
        try {
            Intent i = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + a.getPackageName()));
            a.startActivity(i);
        } catch (Exception e) {
            Tip.show(a, "请在系统设置中允许安装未知应用");
        }
    }
}
