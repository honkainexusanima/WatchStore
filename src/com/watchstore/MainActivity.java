package com.watchstore;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    public static final String K_HIDE_INCOMPAT = "hide_incompat";

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService pool = Executors.newSingleThreadExecutor();

    private LinearLayout listBox;
    private TextView sub;
    private TextView refreshBtn;
    private TextView selfUp;
    private TextView footer;
    private EditText search;
    private LinearLayout chipRow;
    private ScrollView scroll;

    private StoreIndex index;
    /** 0 全部 / 1 可更新 / 2 已安装 */
    private int tab = 0;
    /** 分类筛选，空表示不过滤 */
    private String cat = "";
    private String query = "";
    private String chipSig = "";
    private final List<TextView> chips = new ArrayList<>();
    private boolean loading = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(buildUi());
        handleIntent(getIntent());
        Notifier.ensureChannel(this);
        Notifier.askPermission(this);
        UpdateJobService.schedule(this);
        load(false);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent i) {
        if (i != null && i.getIntExtra("filter", -1) >= 0) {
            tab = Math.min(2, i.getIntExtra("filter", 0));
            cat = "";
            if (index != null) render();
        }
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
        head.setPadding(Ui.dp(this, 13), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 1));
        TextView title = Ui.text(this, "腕表商店", 15f, Ui.TEXT, true);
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

        // 副标题：设备信息 + 数量
        sub = Ui.text(this, "正在读取设备信息…", 8.5f, Ui.DIM, false);
        sub.setPadding(Ui.dp(this, 13), 0, Ui.dp(this, 12), Ui.dp(this, 3));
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
        slp.bottomMargin = Ui.dp(this, 3);
        col.addView(selfUp, slp);
        selfUp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                promptSelfUpdate();
            }
        });

        // 搜索框
        LinearLayout searchRow = Ui.row(this);
        searchRow.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 3));

        FrameLayout box = new FrameLayout(this);
        box.setBackground(Ui.round(this, Ui.withAlpha(0xFFFFFFFF, 0.05f), 10f, Ui.LINE, 0.6f));

        search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("搜索应用 / 包名 / 分类");
        search.setHintTextColor(Ui.FAINT);
        search.setTextColor(Ui.TEXT);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
        search.setBackgroundColor(0x00000000);
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 22), Ui.dp(this, 4));
        search.setIncludeFontPadding(false);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                String q = e == null ? "" : e.toString().trim();
                if (!q.equals(query)) {
                    query = q;
                    render();
                }
            }
        });
        box.addView(search, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 24), Gravity.CENTER_VERTICAL));

        TextView clearBtn = Ui.text(this, "✕", 10f, Ui.FAINT, true);
        clearBtn.setGravity(Gravity.CENTER);
        clearBtn.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 6), 0);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                Ui.dp(this, 20), Ui.dp(this, 24), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        box.addView(clearBtn, clp);
        clearBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                search.setText("");
                query = "";
                render();
            }
        });

        searchRow.addView(box, new LinearLayout.LayoutParams(0, Ui.dp(this, 24), 1f));
        col.addView(searchRow);

        // 筛选标签（横向滚动）：全部 / 可更新 / 已安装 / 各分类
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setFillViewport(false);
        chipRow = Ui.row(this);
        chipRow.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), Ui.dp(this, 3));
        hs.addView(chipRow, new HorizontalScrollView.LayoutParams(
                HorizontalScrollView.LayoutParams.WRAP_CONTENT, HorizontalScrollView.LayoutParams.WRAP_CONTENT));
        col.addView(hs, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // 列表
        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        listBox = Ui.column(this);
        listBox.setPadding(Ui.dp(this, 10), Ui.dp(this, 0), Ui.dp(this, 10), Ui.dp(this, 8));
        scroll.addView(listBox, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        col.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // 底栏
        LinearLayout bottom = Ui.row(this);
        bottom.setPadding(Ui.dp(this, 13), Ui.dp(this, 2), Ui.dp(this, 13), Ui.dp(this, 5));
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

    /** 分类集合变了才重建标签，避免每次输入都重建视图。 */
    private void rebuildChips() {
        Map<String, Integer> cats = new LinkedHashMap<>();
        for (StoreIndex.AppItem a : index.apps) {
            String c = a.category == null ? "" : a.category.trim();
            if (c.length() == 0) c = "其他";
            Integer n = cats.get(c);
            cats.put(c, n == null ? 1 : n + 1);
        }
        StringBuilder sig = new StringBuilder();
        for (String k : cats.keySet()) sig.append(k).append(',');
        if (sig.toString().equals(chipSig) && !chips.isEmpty()) return;
        chipSig = sig.toString();

        chipRow.removeAllViews();
        chips.clear();
        addChip("全部", -1, null);
        addChip("可更新", 1, null);
        addChip("已安装", 2, null);
        addChip("热门", 3, null);
        addChip("周榜", 4, null);
        for (String c : cats.keySet()) addChip(c, -2, c);
    }

    private void addChip(String label, final int kind, final String category) {
        TextView t = Ui.text(this, label, 9f, Ui.DIM, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(this, 8), Ui.dp(this, 3), Ui.dp(this, 8), Ui.dp(this, 3));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = Ui.dp(this, 5);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (kind == -2) {
                    tab = 0;
                    cat = category.equals(cat) ? "" : category;
                } else {
                    tab = Math.max(0, kind);
                    cat = "";
                }
                render();
            }
        });
        chipRow.addView(t, lp);
        chips.add(t);
    }

    private void styleChips() {
        if (chips.isEmpty()) return;
        int i = 0;
        for (TextView t : chips) {
            boolean sel;
            if (i == 0) sel = tab == 0 && cat.length() == 0;
            else if (i == 1) sel = tab == 1;
            else if (i == 2) sel = tab == 2;
            else if (i == 3) sel = tab == 3;
            else if (i == 4) sel = tab == 4;
            else sel = tab == 0 && cat.length() > 0 && t.getText().toString().equals(cat);
            t.setTextColor(sel ? Ui.ACCENT2 : Ui.DIM);
            t.setBackground(sel
                    ? Ui.round(this, Ui.withAlpha(Ui.ACCENT2, 0.13f), 9f, Ui.withAlpha(Ui.ACCENT2, 0.35f), 0.6f)
                    : Ui.round(this, Ui.withAlpha(0xFFFFFFFF, 0.04f), 9f, 0x00000000, 0f));
            i++;
        }
    }

    private void load(final boolean force) {
        EventLog.flushAsync(this);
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
                    try {
                        Stats.fetch(MainActivity.this);
                    } catch (Exception ignore) {
                        // 统计不可用不影响商店主流程
                    }
                    final int ups = Notifier.notifyUpdates(MainActivity.this, s, false);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            index = s;
                            loading = false;
                            refreshBtn.setText("↻");
                            refreshBtn.setTextColor(Ui.ACCENT2);
                            render();
                            if (ups > 0 && tab != 1) {
                                footer.setText(footer.getText() + " · 已提醒 " + ups + " 个更新");
                            }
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

    private boolean hideIncompat() {
        return StoreIndex.prefs(this).getBoolean(K_HIDE_INCOMPAT, true);
    }

    private void render() {
        if (index == null) return;
        rebuildChips();
        styleChips();

        int compat = 0;
        long updatable = 0;
        for (StoreIndex.AppItem a : index.apps) {
            boolean ok = Compat.ok(a);
            if (ok) compat++;
            if (Pkg.state(this, a.pkg, a.main.versionCode) == Pkg.UPDATE) updatable++;
        }

        sub.setTextColor(index.fromCache ? Ui.WARN : Ui.DIM);
        String head = Compat.deviceLine(this) + " · " + (index.fromCache ? "缓存 " : "") + index.apps.size() + " 款";
        if (compat < index.apps.size()) head += " · " + compat + " 款适配";
        sub.setText(head);

        listBox.removeAllViews();
        String q = query.toLowerCase(Locale.US);
        boolean hide = hideIncompat();
        List<StoreIndex.AppItem> list = new ArrayList<>();
        for (StoreIndex.AppItem a : index.apps) {
            int st = Pkg.state(this, a.pkg, a.main.versionCode);
            if (tab == 1 && st != Pkg.UPDATE) continue;
            if (tab == 2 && st == Pkg.NONE) continue;
            if (cat.length() > 0) {
                String c = a.category == null ? "" : a.category;
                if (!cat.equals(c)) continue;
            }
            if (q.length() > 0 && !matches(a, q)) continue;
            if (hide && !Compat.ok(a)) continue;
            list.add(a);
        }
        Collections.sort(list, new Comparator<StoreIndex.AppItem>() {
            @Override
            public int compare(StoreIndex.AppItem a, StoreIndex.AppItem b) {
                if (query.length() > 0) return a.name.compareToIgnoreCase(b.name);
                if (tab >= 3) {
                    Stats st = Stats.get(MainActivity.this);
                    int ca = tab == 4 ? st.week(MainActivity.this, a.id) : st.total(MainActivity.this, a.id);
                    int cb = tab == 4 ? st.week(MainActivity.this, b.id) : st.total(MainActivity.this, b.id);
                    if (ca != cb) return cb - ca;
                    return a.name.compareToIgnoreCase(b.name);
                }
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
            if (q.length() > 0) addHint("没有找到「" + query + "」");
            else if (tab == 1) addHint("没有可更新的应用\n下拉或点 ↻ 重新检查");
            else if (tab == 2) addHint("还没有安装商店里的应用");
            else if (tab == 3) addHint("还没有下载记录\n点开应用下载一次就会上榜");
            else if (tab == 4) addHint("本周还没有下载记录");
            else if (cat.length() > 0) addHint("「" + cat + "」分类下暂无应用");
            else addHint("索引里还没有应用");
        }
        for (StoreIndex.AppItem a : list) {
            listBox.addView(makeRow(a));
        }

        String source = sourceLabel(index.loadedFrom);
        String line = "源 " + source + (updatable > 0 ? " · " + updatable + " 个可更新" : " · 全部最新");
        if (!hide) line += " · 含不适配";
        if (tab >= 3) {
            Stats st = Stats.get(this);
            line = (tab == 4 ? "本周下载榜" : "总下载榜") + " · 按下载次数排序"
                    + (st.loaded && st.updated.length() >= 16
                    ? " · 统计于 " + st.updated.substring(5, 16).replace('T', ' ') : "");
        }
        footer.setText(line);
        updateSelf();
    }

    private boolean matches(StoreIndex.AppItem a, String q) {
        if (a.name != null && a.name.toLowerCase(Locale.US).contains(q)) return true;
        if (a.pkg != null && a.pkg.toLowerCase(Locale.US).contains(q)) return true;
        if (a.tagline != null && a.tagline.toLowerCase(Locale.US).contains(q)) return true;
        if (a.category != null && a.category.toLowerCase(Locale.US).contains(q)) return true;
        if (a.developer != null && a.developer.toLowerCase(Locale.US).contains(q)) return true;
        return false;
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
        boolean ok = Compat.ok(a);

        LinearLayout row = Ui.row(this);
        row.setBackground(Ui.round(this, Ui.CARD, 14f, Ui.LINE, 0.6f));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = Ui.dp(this, 6);
        row.setLayoutParams(rlp);
        row.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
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
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36));
        row.addView(icon, ilp);
        IconLoader.load(icon, a.icon, a.name, Ui.dp(this, 36));

        LinearLayout tw = Ui.column(this);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(this, 8);
        TextView name = Ui.text(this, a.name, 11.5f, Ui.TEXT, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tw.addView(name);
        String meta;
        if (tab >= 3) {
            Stats st = Stats.get(MainActivity.this);
            int tot = st.total(MainActivity.this, a.id);
            int wk = st.week(MainActivity.this, a.id);
            meta = "下载 " + tot + " 次 · 本周 " + wk + " 次 · v" + a.main.versionName;
            if (!ok) meta += " · " + Compat.reason(a);
        } else {
            meta = "v" + a.main.versionName + " · " + Ui.sizeText(a.main.size);
            if (!ok) meta += " · " + Compat.reason(a);
            else if (a.tagline != null && a.tagline.length() > 0) meta += " · " + a.tagline;
        }
        TextView mt = Ui.text(this, meta, 8f, ok ? Ui.DIM : Ui.FAINT, false);
        mt.setSingleLine(true);
        mt.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = Ui.dp(this, 2);
        tw.addView(mt, mlp);
        row.addView(tw, tlp);

        TextView badge = makeBadge(state, ok);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = Ui.dp(this, 6);
        row.addView(badge, blp);
        return row;
    }

    private TextView makeBadge(int state, boolean compat) {
        if (!compat) return Ui.pill(this, "不适配", Ui.FAINT);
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

        TextView dev = Ui.text(this, "本机 " + Compat.deviceLine(this) + "\n按机型自动过滤装不上的版本",
                8.5f, Ui.FAINT, false);
        dev.setPadding(Ui.dp(this, 4), Ui.dp(this, 2), Ui.dp(this, 4), Ui.dp(this, 6));
        dev.setLineSpacing(Ui.dp(this, 1), 1.15f);
        box.addView(dev);

        box.addView(toggleRow("隐藏不适配的应用", hideIncompat(), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean now = hideIncompat();
                StoreIndex.prefs(MainActivity.this).edit().putBoolean(K_HIDE_INCOMPAT, !now).apply();
                dlg.dismiss();
                render();
            }
        }));

        box.addView(toggleRow("有更新时发系统通知", Notifier.enabled(this), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean on = !Notifier.enabled(MainActivity.this);
                StoreIndex.prefs(MainActivity.this).edit().putBoolean(Notifier.K_NOTIFY_ON, on).apply();
                if (on) {
                    Notifier.askPermission(MainActivity.this);
                    UpdateJobService.schedule(MainActivity.this);
                }
                dlg.dismiss();
                Tip.show(MainActivity.this, on ? "已开启更新提醒" : "已关闭更新提醒");
            }
        }));

        TextView cap = Ui.text(this, "索引源", 9f, Ui.FAINT, true);
        cap.setPadding(Ui.dp(this, 4), Ui.dp(this, 8), 0, Ui.dp(this, 4));
        box.addView(cap);

        final int mode = StoreIndex.prefs(this).getInt(StoreIndex.K_SOURCE, 0);
        String[] names = {"自动（" + StoreIndex.NAME_CDN + " → " + StoreIndex.NAME_GITHUB + "）",
                StoreIndex.NAME_CDN + " 优先", StoreIndex.NAME_GITHUB + " 优先"};
        for (int i = 0; i < names.length; i++) {
            final int m = i;
            boolean sel = m == mode;
            TextView t = Ui.text(this, (sel ? "●  " : "○  ") + names[i], 10f, sel ? Ui.ACCENT2 : Ui.TEXT, sel);
            t.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6));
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

        TextView cap2 = Ui.text(this, "下载统计", 9f, Ui.FAINT, true);
        cap2.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), 0, Ui.dp(this, 4));
        box.addView(cap2);

        final Stats stNow = Stats.get(this);
        TextView stInfo = Ui.text(this, "总下载 " + totalAll(stNow) + " 次 · 收录 " + stNow.map.size()
                        + " 款\n点一次下载就会记一次，GitHub Actions 每 2 小时汇总一次",
                8f, Ui.FAINT, false);
        stInfo.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 4), Ui.dp(this, 5));
        box.addView(stInfo);

        final EditText tok = new EditText(this);
        tok.setHint("GitHub token（可选，用于实时上报）");
        tok.setText(Stats.token(this));
        tok.setTextSize(9.5f);
        tok.setSingleLine(true);
        tok.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        tok.setPadding(Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4));
        tok.setBackground(Ui.round(this, Ui.withAlpha(0xFFFFFFFF, 0.06f), 8f,
                Ui.withAlpha(0xFFFFFFFF, 0.16f), 0.6f));
        box.addView(tok, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView save = Ui.text(this, "保存并立即同步", 10f, Ui.ACCENT2, true);
        save.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), 0, Ui.dp(this, 4));
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                StoreIndex.prefs(MainActivity.this).edit()
                        .putString(Stats.K_TOKEN, tok.getText().toString().trim()).apply();
                EventLog.flushAsync(MainActivity.this);
                Tip.show(MainActivity.this, "已保存，正在上报下载记录");
            }
        });
        box.addView(save);

        View div = Ui.divider(this);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 0.6f)));
        dlp.topMargin = Ui.dp(this, 6);
        dlp.bottomMargin = Ui.dp(this, 6);
        box.addView(div, dlp);

        TextView clear = Ui.text(this, "清理缓存（" + Ui.sizeText(cacheSize()) + "）", 10f, Ui.TEXT, false);
        clear.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6));
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                clearCache();
                dlg.dismiss();
                Tip.show(MainActivity.this, "缓存已清理");
            }
        });
        box.addView(clear);

        String about = "腕表商店 v" + myVersionName() + "\n索引仓库 honkainexusanima/WatchStore\n下载源："
                + StoreIndex.NAME_CDN + " / " + StoreIndex.NAME_GITHUB
                + "\n通知：" + (Notifier.canPost(this) ? "已授权" : "未授权");
        TextView ab = Ui.text(this, about, 8f, Ui.FAINT, false);
        ab.setPadding(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 2));
        ab.setLineSpacing(Ui.dp(this, 1), 1.2f);
        box.addView(ab);

        dlg.show();
    }

    private static int totalAll(Stats st) {
        int n = 0;
        for (Stats.Item it : st.map.values()) n += it.total;
        return n;
    }

    private View toggleRow(String label, boolean on, View.OnClickListener l) {
        LinearLayout row = Ui.row(this);
        row.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6));
        row.setClickable(true);
        row.setOnClickListener(l);
        TextView t = Ui.text(this, label, 10f, Ui.TEXT, false);
        row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView sw = Ui.text(this, on ? "开" : "关", 9f, on ? Ui.ACCENT2 : Ui.FAINT, true);
        sw.setPadding(Ui.dp(this, 7), Ui.dp(this, 1), Ui.dp(this, 7), Ui.dp(this, 1));
        sw.setGravity(Gravity.CENTER);
        sw.setBackground(Ui.round(this, Ui.withAlpha(on ? Ui.ACCENT2 : 0xFFFFFFFF, 0.14f), 20f,
                Ui.withAlpha(on ? Ui.ACCENT2 : 0xFFFFFFFF, 0.3f), 0.6f));
        row.addView(sw);
        return row;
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
