package com.watchstore;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.List;

/** 系统通知：有应用可更新时提醒用户。 */
public final class Notifier {

    public static final String CHANNEL = "updates";
    public static final String K_NOTIFY_ON = "notify_on";
    public static final String K_NOTIFY_SIG = "notify_sig";

    private Notifier() {
    }

    public static boolean enabled(Context c) {
        return StoreIndex.prefs(c).getBoolean(K_NOTIFY_ON, true);
    }

    public static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (nm.getNotificationChannel(CHANNEL) != null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "应用更新", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("商店里的应用有新版本时提醒");
        ch.enableLights(true);
        nm.createNotificationChannel(ch);
    }

    public static boolean canPost(Context c) {
        if (Build.VERSION.SDK_INT < 33) return true;
        return c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Android 13+ 需要运行时权限，第一次检查更新时申请一次。 */
    public static void askPermission(Activity a) {
        if (Build.VERSION.SDK_INT < 33) return;
        if (canPost(a)) return;
        try {
            a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1001);
        } catch (Exception e) {
            // ignore
        }
    }

    /** 统计可更新数量并通知，同一批更新只提醒一次。 */
    public static int notifyUpdates(Context c, StoreIndex idx, boolean force) {
        if (idx == null || idx.apps == null || idx.apps.isEmpty()) return 0;
        List<String> names = new ArrayList<>();
        List<String> parts = new ArrayList<>();
        for (StoreIndex.AppItem a : idx.apps) {
            if (Pkg.state(c, a.pkg, a.main.versionCode) != Pkg.UPDATE) continue;
            names.add(a.name);
            parts.add(a.pkg + ":" + a.main.versionCode);
        }
        if (names.isEmpty()) return 0;
        if (!enabled(c)) return names.size();
        String sig = join(parts);
        if (!force && sig.equals(StoreIndex.prefs(c).getString(K_NOTIFY_SIG, ""))) return names.size();
        StoreIndex.prefs(c).edit().putString(K_NOTIFY_SIG, sig).apply();
        post(c, names);
        return names.size();
    }

    private static String join(List<String> parts) {
        StringBuilder sb = new StringBuilder();
        for (String s : parts) sb.append(s).append('|');
        int h = sb.toString().hashCode();
        return Integer.toHexString(h);
    }

    public static void post(Context c, List<String> names) {
        if (!canPost(c)) return;
        ensureChannel(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        String title = names.size() == 1
                ? names.get(0) + " 有新版本"
                : names.size() + " 个应用可更新";
        String body;
        if (names.size() == 1) {
            body = "点开腕表商店查看并更新";
        } else {
            StringBuilder sb = new StringBuilder();
            int n = Math.min(names.size(), 3);
            for (int i = 0; i < n; i++) {
                if (i > 0) sb.append("、");
                sb.append(names.get(i));
            }
            if (names.size() > n) sb.append(" 等");
            body = sb.toString();
        }

        Intent i = new Intent(c, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        Bundle b = new Bundle();
        b.putInt("filter", 1);
        i.putExtra("filter", 1);
        int flags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                : PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent pi = PendingIntent.getActivity(c, 2001, i, flags);

        Notification.Builder nb;
        if (Build.VERSION.SDK_INT >= 26) {
            nb = new Notification.Builder(c, CHANNEL);
        } else {
            nb = new Notification.Builder(c);
        }
        nb.setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setContentIntent(pi);
        if (Build.VERSION.SDK_INT >= 21) {
            nb.setStyle(new Notification.BigTextStyle().bigText(body));
        }
        try {
            nm.notify(2001, nb.build());
        } catch (Exception e) {
            // 通知失败不影响主流程
        }
    }
}
