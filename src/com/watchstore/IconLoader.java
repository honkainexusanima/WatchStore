package com.watchstore;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 应用图标：内存缓存 → 磁盘缓存 → 网络下载，失败时用首字生成占位图。 */
public final class IconLoader {

    private static final LruCache<String, Bitmap> MEM =
            new LruCache<String, Bitmap>(5 * 1024 * 1024) {
                @Override
                protected int sizeOf(String key, Bitmap value) {
                    return value.getByteCount();
                }
            };

    private static final ExecutorService POOL = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private IconLoader() {
    }

    public static void load(final ImageView iv, final String url, final String name, final int sizePx) {
        final String key = (url == null ? "" : url) + "#" + sizePx;
        iv.setTag(key);
        Bitmap hot = MEM.get(key);
        if (hot != null) {
            iv.setImageBitmap(hot);
            return;
        }
        final Bitmap ph = placeholder(iv.getContext(), name, sizePx);
        iv.setImageBitmap(ph);
        if (url == null || url.length() == 0) return;
        POOL.execute(new Runnable() {
            @Override
            public void run() {
                Bitmap bmp = null;
                try {
                    File cachedFile = new File(cacheDir(iv.getContext()), md5(url) + ".png");
                    if (cachedFile.isFile() && cachedFile.length() > 0) {
                        bmp = decodeScaled(cachedFile.getAbsolutePath(), sizePx);
                    }
                    if (bmp == null) {
                        byte[] data = Net.bytes(url, 15000);
                        bmp = decodeScaled(data, sizePx);
                        if (bmp != null) {
                            FileOutputStream fos = new FileOutputStream(cachedFile);
                            fos.write(data);
                            fos.close();
                        }
                    }
                } catch (Exception ignored) {
                }
                final Bitmap result = bmp;
                if (result == null) return;
                Bitmap rounded = round(result, sizePx, sizePx * 0.24f);
                MEM.put(key, rounded);
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        if (key.equals(iv.getTag())) iv.setImageBitmap(rounded);
                    }
                });
            }
        });
    }

    private static File cacheDir(Context c) {
        File d = new File(c.getCacheDir(), "icons");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private static Bitmap decodeScaled(String path, int sizePx) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, o);
        o.inSampleSize = sample(o.outWidth, o.outHeight, sizePx);
        o.inJustDecodeBounds = false;
        return BitmapFactory.decodeFile(path, o);
    }

    private static Bitmap decodeScaled(byte[] data, int sizePx) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, o);
        o.inSampleSize = sample(o.outWidth, o.outHeight, sizePx);
        o.inJustDecodeBounds = false;
        return BitmapFactory.decodeByteArray(data, 0, data.length, o);
    }

    private static int sample(int w, int h, int target) {
        int s = 1;
        if (w <= 0 || h <= 0) return s;
        while (w / (s * 2) >= target && h / (s * 2) >= target) s *= 2;
        return s;
    }

    /** 等比铺满 + 圆角裁剪。 */
    public static Bitmap round(Bitmap src, int size, float radius) {
        if (src == null) return null;
        try {
            Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(out);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            RectF r = new RectF(0, 0, size, size);
            Path path = new Path();
            path.addRoundRect(r, radius, radius, Path.Direction.CW);
            cv.clipPath(path);
            float scale = Math.max((float) size / src.getWidth(), (float) size / src.getHeight());
            float dw = src.getWidth() * scale;
            float dh = src.getHeight() * scale;
            RectF dst = new RectF((size - dw) / 2f, (size - dh) / 2f, (size + dw) / 2f, (size + dh) / 2f);
            cv.drawBitmap(src, null, dst, p);
            return out;
        } catch (Exception e) {
            return src;
        }
    }

    public static Bitmap placeholder(Context c, String name, int size) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        int seed = name == null ? 0 : name.hashCode();
        int c1 = Ui.mix(0xFF2A2160, 0xFF0E1420, Math.abs(seed % 100) / 160f);
        int c2 = Ui.mix(0xFF7C6BFF, 0xFF37D6FF, Math.abs((seed / 7) % 100) / 100f);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0, 0, size, size, c1, c2, Shader.TileMode.CLAMP));
        RectF r = new RectF(0, 0, size, size);
        cv.drawRoundRect(r, size * 0.24f, size * 0.24f, bg);
        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setColor(0xFFF6F8FF);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setTextSize(size * 0.42f);
        tp.setFakeBoldText(true);
        String ch = name == null || name.length() == 0 ? "A" : name.substring(0, 1);
        Paint.FontMetrics fm = tp.getFontMetrics();
        cv.drawText(ch, size / 2f, size / 2f - (fm.ascent + fm.descent) / 2f, tp);
        return b;
    }

    private static String md5(String s) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            byte[] d = md.digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte x : d) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(s.hashCode());
        }
    }

    public static void clearDisk(Context c) {
        File d = cacheDir(c);
        File[] files = d.listFiles();
        if (files == null) return;
        for (File f : files) f.delete();
        MEM.evictAll();
    }
}
