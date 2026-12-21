package com.watchstore;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 下载/校验进度浮层。 */
public class Overlay {

    public final FrameLayout scrim;
    public final TextView title;
    public final TextView status;
    public final TextView button;
    public final BarView bar;

    private Runnable buttonAction;

    public Overlay(Activity a, FrameLayout root) {
        scrim = new FrameLayout(a);
        scrim.setBackgroundColor(0xEE05070C);
        scrim.setClickable(true);

        LinearLayout card = Ui.column(a);
        card.setBackground(Ui.round(a, 0xFF12161F, 16f, 0x33FFFFFF, 0.8f));
        card.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 12));

        title = Ui.text(a, "", 11.5f, Ui.TEXT, true);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        card.addView(title, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        bar = new BarView(a);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(a, 5));
        blp.topMargin = Ui.dp(a, 10);
        card.addView(bar, blp);

        status = Ui.text(a, "", 8.5f, Ui.DIM, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(a, 6);
        card.addView(status, slp);

        button = Ui.text(a, "取消", 10f, Ui.ACCENT2, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(Ui.dp(a, 8), Ui.dp(a, 6), Ui.dp(a, 8), Ui.dp(a, 6));
        button.setBackground(Ui.round(a, Ui.withAlpha(Ui.ACCENT, 0.14f), 10f, Ui.withAlpha(Ui.ACCENT, 0.4f), 0.6f));
        LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(a, 30));
        blp2.topMargin = Ui.dp(a, 10);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Runnable r = buttonAction;
                if (r != null) r.run();
            }
        });
        card.addView(button, blp2);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.CENTER;
        lp.leftMargin = Ui.dp(a, 18);
        lp.rightMargin = Ui.dp(a, 18);
        scrim.addView(card, lp);
        root.addView(scrim, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        scrim.setVisibility(View.GONE);
    }

    public void show(String titleText, String buttonText, Runnable onButton) {
        title.setText(titleText);
        status.setText("准备下载…");
        status.setTextColor(Ui.DIM);
        bar.setFraction(0f);
        button.setText(buttonText);
        buttonAction = onButton;
        scrim.setVisibility(View.VISIBLE);
        scrim.bringToFront();
    }

    public void progress(long got, long total) {
        float f = total > 0 ? (float) got / total : 0f;
        bar.setFraction(f);
        if (total > 0) {
            status.setText(Ui.sizeText(got) + " / " + Ui.sizeText(total) + " · " + Math.round(f * 100) + "%");
        } else {
            status.setText("已下载 " + Ui.sizeText(got));
        }
    }

    public void note(String text, int color) {
        status.setText(text);
        status.setTextColor(color);
    }

    public void tuneButton(String text, Runnable onButton) {
        button.setText(text);
        buttonAction = onButton;
    }

    public boolean isShowing() {
        return scrim.getVisibility() == View.VISIBLE;
    }

    public void hide() {
        scrim.setVisibility(View.GONE);
    }
}
