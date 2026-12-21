package com.watchstore;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** 细长进度条（渐变填充）。 */
public class BarView extends View {

    private float frac = 0f;
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public BarView(Context c) {
        super(c);
        track.setColor(0x33FFFFFF);
    }

    public void setFraction(float f) {
        frac = Math.max(0f, Math.min(1f, f));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        float r = h / 2f;
        rect.set(0, 0, w, h);
        canvas.drawRoundRect(rect, r, r, track);
        if (frac <= 0f) return;
        float right = Math.max(h, w * frac);
        rect.set(0, 0, right, h);
        fill.setShader(new LinearGradient(0, 0, w, 0, Ui.ACCENT, Ui.ACCENT2, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, r, r, fill);
    }
}
