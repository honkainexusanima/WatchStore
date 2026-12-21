package com.watchstore;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService pool = Executors.newSingleThreadExecutor();

    private LinearLayout listBox;
    private TextView sub;
    private TextView refreshBtn;
    private TextView selfUp;
    private TextView footer;
    private TextView[] tabs;
    private ScrollView scroll;

    private StoreIndex index;
    private int filter = 0;
    private boolean loading = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(buildUi());
        load(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (index != null) render();
    }

    private View buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);

        LinearLayout col = Ui.column(this);
        root.addView(col, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // 标题栏
        LinearLayout head = Ui.row(this);
        head.setPadding(Ui.dp(this, 13), Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 1));
        TextView title = Ui.text(this, "腕表商店", 16f, Ui.TEXT, true);
        head.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        refreshBtn = Ui.text(this, "↻", 17f, Ui.ACCENT2, true);
        refreshBtn.setGravity(Gravity.CENTER);
        refreshBtn.setPadding(Ui.dp(this, 10), Ui.dp(this, 1), Ui.dp(this, 3), Ui.dp(this, 1));
        refreshBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                load(true);
            }
        });
        head.addView(refreshBtn);
        col.addView(head);

        // 副标题
        sub = Ui.text(this, "正在连接索引源…", 9f, Ui.DIM, false);
        sub.setPadding(Ui.dp(this, 13), 0, Ui.dp(this, 12), Ui.dp(this, 4));
        sub.setSingleLine(true);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        col.addView(sub);

        // 商店自身更新提示
        selfUp = Ui.text(this, "", 9f, Ui.ACCENT2, true);
        selfUp.setPadding(Ui.dp(this, 9), Ui.dp(this, 3), Ui.dp(this, 9), Ui.dp(this, 3));
        selfUp.setBackground(Ui.round(this, Ui.withAlpha(Ui.ACCENT2, 0.12f), 9f));
        selfUp.setVisibility(View.GONE);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.leftMargin = Ui.dp(this, 13);
        slp.bottomMargin = Ui.dp(this, 4);
        col.addView(selfUp, slp);
        selfUp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                promptSelfUpdate();
            }
        });

        // 过滤标签
        LinearLayout tabRow = Ui.row(this);
        tabRow.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 4));
        tabs = new TextView[3];
        String[] names = {"全部", "可更新", "已安装"};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            TextView t = Ui.text(this, names[i], 9.5f, Ui.DIM, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = Ui.dp(this, 6);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    filter = idx;
                    render();
                }
            });
            tabs[i] = t;
            tabRow.addView(t, lp);
        }
        col.addView(tabRow);

        // 列表
        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        listBox = Ui.column(this);
        listBox.setPadding(Ui.dp(this, 10), Ui.dp(this, 2), Ui.dp(this, 10), Ui.dp(this, 8));
        scroll.addView(listBox, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        col.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // 底栏
        LinearLayout bottom = Ui.row(this);
        bottom.setPadding(Ui.dp(this, 13), Ui.dp(this, 2), Ui.dp(this, 13), Ui.dp(this, 6));
        footer = Ui.text(this, "", 8f, Ui.FAINT, false);
        footer.setSingleLine(true);
        footer.setEllipsize(android.text.TextUtils.TruncateAt.END);
        bottom.addView(footer, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView settings = Ui.text(this, "设置", 9.5f, Ui.DIM, false);
        settings.setPadding(Ui.dp(this, 8), Ui.dp(this, 1), Ui.dp(this, 1), Ui.dp(this, 1));
        settings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSettings();
            }
        });
        bottom.addView(settings);
        col.addView(bottom);

        return root;
    }

    private void load(final boolean force) {
        if (loading) return;
        if (index == null && !force) {
            long t = StoreIndex.cacheTime(this);
            if (t > 0 && System.currentTimeMillis() - t < 12L * 3600 * 1000) {
                StoreIndex c = StoreIndex.cached(this);
                if (c != null && !c.apps.isEmpty()) {
                    index = c;
                    render();
                }
            }
        }
        loading = true;
        refreshBtn.setText("…");
        refreshBtn.setTextColor(Ui.DIM);
        if (index == null) sub.setText("正在连接索引源…");
        pool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final StoreIndex s = StoreIndex.fetch(MainActivity.this);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            index = s;
                            loading = false;
                            refreshBtn.setText("↻");
                            refreshBtn.setTextColor(Ui.ACCENT2);
                            render();
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            loading = false;
                            refreshBtn.setText("↻");
                            refreshBtn.setTextColor(Ui.ACCENT2);
                            sub.setTextColor(Ui.DANGER);
                            sub.setText("加载失败：" + shortMsg(e));
                            footer.setText("检查网络或稍后重试 · 点 ↻ 重新加载");
                            if (index == null) {
                                listBox.removeAllViews();
                                addHint("暂无可用索引\n请点右上角 ↻ 重试");
                            }
                        }
                    });
                }
            }
        });
    }

    private static String shortMsg(Exception e) {
        String m = e.getMessage();
        if (m == null) m = e.getClass().getSimpleName();
        if (m.length() > 26) m = m.substring(0, 26);
        return m;
    }

    private void render() {
        if (index == null) return;
        sub.setTextColor(index.fromCache ? Ui.WARN : Ui.DIM);
        String head = (index.fromCache ? "缓存 · " : "") + index.apps.size() + " 款应用";
        if (index.updated.length() > 0) head += " · 索引 " + Ui.shortDate(index.updated);
        sub.setText(head);

        for (int i = 0; i < tabs.length; i++) {
            boolean sel = i == filter;
            tabs[i].setTextColor(sel ? Ui.ACCENT2 : Ui.DIM);
            tabs[i].setBackground(sel
                    ? Ui.round(this, Ui.withAlpha(Ui.ACCENT2, 0.13f), 9f, Ui.withAlpha(Ui.ACCENT2, 0.35f), 0.6f)
                    : Ui.round(this, Ui.withAlpha(0xFFFFFFFF, 0.04f), 9f, 0x00000000, 0f));
        }

        long updatable = 0;
        for (StoreIndex.AppItem a : index.apps) {
            if (Pkg.state(this, a.pkg, a.main.versionCode) == Pkg.UPDATE) updatable++;
        }

        listBox.removeAllViews();
        List<StoreIndex.AppItem> list = new ArrayList<>();
        for (StoreIndex.AppItem a : index.apps) {
            int st = Pkg.state(this, a.pkg, a.main.versionCode);
            if (filter == 1 && st != Pkg.UPDATE) continue;
            if (filter == 2 && st == Pkg.NONE) continue;
            list.add(a);
        }
        Collections.sort(list, new Comparator<StoreIndex.AppItem>() {
            @Override
            public int compare(StoreIndex.AppItem a, StoreIndex.AppItem b) {
                int sa = rank(a), sb = rank(b);
                if (sa != sb) return sa - sb;
                return a.name.compareTo(b.name);
            }

            private int rank(StoreIndex.AppItem a) {
                int st = Pkg.state(MainActivity.this, a.pkg, a.main.versionCode);
                return st == Pkg.UPDATE ? 0 : (st == Pkg.NONE ? 1 : 2);
            }
        });

        if (list.isEmpty()) {
            addHint(filter == 1 ? "没有可更新的应用" : (filter == 2 ? "还没有安装商店里的应用" : "索引里还没有应用"));
        }
        for (StoreIndex.AppItem a : list) {
            listBox.addView(makeRow(a));
        }

        String source = sourceLabel(index.loadedFrom);
        footer.setText("源 " + source + (updatable > 0 ? " · " + updatable + " 个可更新" : " · 全部最新"));
        updateSelf();
    }

    private String sourceLabel(String url) {
        if (url == null) return "缓存";
        if (url.contains("doubaocdn")) return StoreIndex.NAME_CDN;
        if (url.contains("github")) return StoreIndex.NAME_GITHUB;
        if (url.startsWith("cache")) return "本地缓存";
        return url;
    }

    private void addHint(String text) {
        TextView t = Ui.text(this, text, 9.5f, Ui.FAINT, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(this, 8), Ui.dp(this, 26), Ui.dp(this, 8), Ui.dp(this, 26));
        listBox.addView(t);
    }

    private View makeRow(final StoreIndex.AppItem a) {
        int state = Pkg.state(this, a.pkg, a.main.versionCode);

        LinearLayout row = Ui.row(this);
        row.setBackground(Ui.round(this, Ui.CARD, 14f, Ui.LINE, 0.6f));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = Ui.dp(this, 6);
        row.setLayoutParams(rlp);
        row.setPadding(Ui.dp(this, 8), Ui.dp(this, 7), Ui.dp(this, 8), Ui.dp(this, 7));
        row.setClickable(true);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(MainActivity.this, DetailActivity.class);
                i.putExtra("id", a.id);
                startActivity(i);
            }
        });

        ImageView icon = new ImageView(this);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38));
        row.addView(icon, ilp);
        IconLoader.load(icon, a.icon, a.name, Ui.dp(this, 38));

        LinearLayout tw = Ui.column(this);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(this, 8);
        TextView name = Ui.text(this, a.name, 12f, Ui.TEXT, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tw.addView(name);
        String meta = "v" + a.main.versionName + " · " + Ui.sizeText(a.main.size);
        if (a.tagline != null && a.tagline.length() > 0) meta += " · " + a.tagline;
        TextView mt = Ui.text(this, meta, 8f, Ui.DIM, false);
        mt.setSingleLine(true);
        mt.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = Ui.dp(this, 2);
        tw.addView(mt, mlp);
        row.addView(tw, tlp);

        TextView badge = makeBadge(state, a);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = Ui.dp(this, 6);
        row.addView(badge, blp);
        return row;
    }

    private TextView makeBadge(int state, StoreIndex.AppItem a) {
        if (state == Pkg.UPDATE) return Ui.pill(this, "更新", Ui.WARN);
        if (state == Pkg.INSTALLED) return Ui.pill(this, "已装", Ui.OK);
        return Ui.pill(this, "安装", Ui.ACCENT2);
    }

    private void showSettings() {
        final LinearLayout box = Ui.column(this);
        box.setPadding(Ui.dp(this, 6), Ui.dp(this, 2), Ui.dp(this, 6), 0);

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("设置")
                .setView(box)
                .setPositiveButton("关闭", null)
                .create();

        TextView cap = Ui.text(this, "索引源", 9f, Ui.FAINT, true);
        cap.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), 0, Ui.dp(this, 4));
        box.addView(cap);

        final int mode = StoreIndex.prefs(this).getInt(StoreIndex.K_SOURCE, 0);
        String[] names = {"自动（" + StoreIndex.NAME_CDN + " → " + StoreIndex.NAME_GITHUB + "）",
                StoreIndex.NAME_CDN + " 优先", StoreIndex.NAME_GITHUB + " 优先"};
        for (int i = 0; i < names.length; i++) {
            final int m = i;
            boolean sel = m == mode;
            TextView t = Ui.text(this, (sel ? "●  " : "○  ") + names[i], 10.5f, sel ? Ui.ACCENT2 : Ui.TEXT, sel);
            t.setPadding(Ui.dp(this, 4), Ui.dp(this, 7), Ui.dp(this, 4), Ui.dp(this, 7));
            t.setBackground(Ui.round(this, sel ? Ui.withAlpha(Ui.ACCENT2, 0.10f) : 0x00000000, 9f));
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    StoreIndex.prefs(MainActivity.this).edit().putInt(StoreIndex.K_SOURCE, m).apply();
                    dlg.dismiss();
                    load(true);
                }
            });
            box.addView(t);
        }

        View div = Ui.divider(this);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 0.6f)));
        dlp.topMargin = Ui.dp(this, 6);
        dlp.bottomMargin = Ui.dp(this, 6);
        box.addView(div, dlp);

        TextView clear = Ui.text(this, "清理缓存（" + Ui.sizeText(cacheSize()) + "）", 10.5f, Ui.TEXT, false);
        clear.setPadding(Ui.dp(this, 4), Ui.dp(this, 7), Ui.dp(this, 4), Ui.dp(this, 7));
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                clearCache();
                dlg.dismiss();
                Tip.show(MainActivity.this, "缓存已清理");
            }
        });
        box.addView(clear);

        String about = "腕表商店 v1.2.0\n索引仓库 honkainexusanima/WatchStore\n下载源：" + StoreIndex.NAME_CDN + " / " + StoreIndex.NAME_GITHUB;
        TextView ab = Ui.text(this, about, 8.5f, Ui.FAINT, false);
        ab.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 2));
        ab.setLineSpacing(Ui.dp(this, 1), 1.2f);
        box.addView(ab);

        dlg.show();
    }

    private int myVersionCode() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    private String myVersionName() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionName == null ? "" : pi.versionName;
        } catch (Exception e) {
            return "";
        }
    }

    /** 索引里带了商店新版本就显示升级条。 */
    private void updateSelf() {
        if (selfUp == null) return;
        if (index == null || index.store == null || index.store.versionCode <= myVersionCode()) {
            selfUp.setVisibility(View.GONE);
            return;
        }
        selfUp.setText("商店可更新 v" + index.store.versionName + " · 点此升级");
        selfUp.setVisibility(View.VISIBLE);
    }

    private void promptSelfUpdate() {
        final StoreIndex.StoreInfo st = index == null ? null : index.store;
        if (st == null) return;
        String msg = "当前 v" + myVersionName() + "（" + myVersionCode() + "） → v"
                + st.versionName + "（" + st.versionCode + "）";
        if (st.size > 0) msg += " · " + Ui.sizeText(st.size);
        if (st.notes != null && st.notes.length() > 0) msg += "\n\n" + st.notes;
        new AlertDialog.Builder(this)
                .setTitle("更新腕表商店")
                .setMessage(msg)
                .setPositiveButton("下载并安装", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        doSelfUpdate(st);
                    }
                })
                .setNegativeButton("稍后", null)
                .show();
    }

    private void doSelfUpdate(final StoreIndex.StoreInfo st) {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            new AlertDialog.Builder(this)
                    .setTitle("需要安装权限")
                    .setMessage("请在系统设置中允许「腕表商店」安装未知应用，返回后再点升级。")
                    .setPositiveButton("去设置", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            Pkg.requestInstallPermission(MainActivity.this);
                        }
                    })
                    .setNegativeButton("取消", null)
                    .show();
            return;
        }
        selfUp.setText("正在下载商店 v" + st.versionName + "…");
        pool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    StoreIndex.ApkFile f = new StoreIndex.ApkFile();
                    f.kind = "main";
                    f.label = "腕表商店";
                    f.pkg = getPackageName();
                    f.versionCode = st.versionCode;
                    f.versionName = st.versionName;
                    f.size = st.size;
                    f.sha256 = st.sha256;
                    f.urls = st.urls;
                    final File file = Net.download(MainActivity.this, f, null, null);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            selfUp.setText("正在打开安装器…");
                            installApk(file);
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            String m = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                            selfUp.setText("更新失败，点此重试");
                            Tip.show(MainActivity.this, "下载失败：" + m);
                        }
                    });
                }
            }
        });
    }

    private void installApk(File file) {
        Uri uri = ApkProvider.uriFor(file);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "application/vnd.android.package-archive");
            i.setClipData(android.content.ClipData.newRawUri("apk", uri));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            try {
                Intent i = new Intent(Intent.ACTION_INSTALL_PACKAGE);
                i.setData(uri);
                i.setClipData(android.content.ClipData.newRawUri("apk", uri));
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception e2) {
                Tip.show(this, "无法打开系统安装器：" + e.getMessage());
            }
        }
    }

    private long cacheSize() {
        return dirSize(new File(getCacheDir(), "apk")) + dirSize(new File(getCacheDir(), "icons"));
    }

    private long dirSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long sum = 0;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) sum += dirSize(k);
        return sum;
    }

    private void clearCache() {
        deleteDir(new File(getCacheDir(), "apk"));
        IconLoader.clearDisk(this);
        render();
    }

    private void deleteDir(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteDir(k);
        f.delete();
    }
}
