package com.watchstore;

import android.content.Context;
import android.widget.Toast;

/** 短提示封装。 */
public final class Tip {
    private Tip() {
    }

    public static void show(Context c, String msg) {
        if (c == null || msg == null) return;
        try {
            Toast.makeText(c.getApplicationContext(), msg, Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) {
        }
    }
}
