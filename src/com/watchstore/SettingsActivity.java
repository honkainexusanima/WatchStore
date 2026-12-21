package com.watchstore;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 设置页：外观、列表、更新、下载、统计、存储、关于。 */
public class SettingsActivity extends Activity {

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private LinearLayout content;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyUi(this);
        setContentView(build());
        refreshStorage();
    }

    private View build() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);

        LinearLayout col = Ui.column(this);
        root.addView(col, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout head = Ui.row(this);
        head.setPadding(Ui.dp(this, 13), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 2));
        TextView back = Ui.text(this, "‹", 18f, Ui.ACCENT2, true);
        back.setPadding(0, 0, Ui.dp(this, 8), 0);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        head.addView(back);
        head.addView(Ui.text(this, "设置", 15f, Ui.TEXT, true),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView ver = Ui.text(this, "v" + versionName(), 8f, Ui.FAINT, false);
        head.addView(ver);
        col.addView(head);

        ScrollView sc = new ScrollView(this);
        sc.setVerticalScrollBarEnabled(false);
        sc.setFillViewport(true);
        content = Ui.column(this);
        content.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 10));
        sc.addView(content, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        col.addView(sc, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        buildAppearance();
        buildList();
        buildUpdate();
        buildDownload();
        buildStats();
        buildStorage();
        buildAbout();
        return root;
    }

    // ---------- 外观 ----------
    private void buildAppearance() {
        LinearLayout card = card("外观");
        card.addView(title("强调色"));
        LinearLayout row = Ui.row(this);
        row.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 4));
        final int now = Prefs.theme(this);
        for (int i = 0; i < Ui.THEME_NAMES.length; i++) {
            final int t = i;
            LinearLayout wrap = Ui.column(this);
            wrap.setGravity(Gravity.CENTER);
            wrap.setPadding(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);

            View dot = new View(this);
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{Ui.THEME_ACCENT[i], Ui.THEME_ACCENT2[i]});
            g.setShape(GradientDrawable.OVAL);
            if (t == now) g.setStroke(Math.max(2, Ui.dp(this, 1.6f)), 0xFFFFFFFF);
            dot.setBackground(g);
            wrap.addView(dot, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));

            TextView nm = Ui.text(this, Ui.THEME_NAMES[i], 7.5f, t == now ? Ui.TEXT : Ui.FAINT, false);
            nm.setPadding(0, Ui.dp(this, 2), 0, 0);
            wrap.addView(nm);
            wrap.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.setTheme(SettingsActivity.this, t);
                    Ui.applyUi(SettingsActivity.this);
                    setContentView(build());
                    refreshStorage();
                }
            });
            row.addView(wrap);
        }
        card.addView(row);

        card.addView(title("界面大小"));
        card.addView(choiceRow(Ui.SCALE_NAMES, Ui.scaleIndex(this), new Pick() {
            @Override
            public void onPick(int i) {
                Prefs.setScale(SettingsActivity.this, i);
                Ui.applyUi(SettingsActivity.this);
                setContentView(build());
                refreshStorage();
            }
        }));
        TextView scaleHint = Ui.text(this, "手表小屏建议「大」或「特大」，一屏看得清、点得中", 7.5f, Ui.FAINT, false);
        scaleHint.setPadding(0, 0, 0, Ui.dp(this, 2));
        card.addView(scaleHint);
    }

    // ---------- 列表 ----------
    private void buildList() {
        LinearLayout card = card("列表");

        card.addView(title("默认排序"));
        card.addView(choiceRow(new String[]{"智能", "名称", "最近更新", "体积", "下载量"},
                Prefs.sort(this), new Pick() {
                    @Override
                    public void onPick(int i) {
                        Prefs.setSort(SettingsActivity.this, i);
                        setContentView(build());
                        refreshStorage();
                    }
                }));

        card.addView(title("打开时显示"));
        card.addView(choiceRow(new String[]{"全部", "可更新", "已安装", "热门", "周榜"},
                Prefs.startTab(this), new Pick() {
                    @Override
                    public void onPick(int i) {
                        Prefs.setStartTab(SettingsActivity.this, i);
                        setContentView(build());
                        refreshStorage();
                    }
                }));

        card.addView(toggle("隐藏不适配的应用", "按本机 Android 版本与 CPU 架构过滤", Prefs.hideIncompat(this),
                new Pick() {
                    @Override
                    public void onPick(int i) {
                        Prefs.setHideIncompat(SettingsActivity.this, i == 1);
                        setContentView(build());
                        refreshStorage();
                    }
                }));
        card.addView(toggle("隐藏已安装的应用", "", Prefs.hideInstalled(this), new Pick() {
            @Override
            public void onPick(int i) {
                Prefs.setHideInstalled(SettingsActivity.this, i == 1);
                setContentView(build());
                refreshStorage();
            }
        }));
        card.addView(toggle("紧凑列表", "只显示名称与状态，一屏多看几行", Prefs.compact(this), new Pick() {
            @Override
            public void onPick(int i) {
                Prefs.setCompact(SettingsActivity.this, i == 1);
                setContentView(build());
                refreshStorage();
            }
        }));
        card.addView(toggle("显示下载次数", "列表与详情里显示总下载 / 本周下载", Prefs.showDownloads(this), new Pick() {
            @Override
            public void onPick(int i) {
                Prefs.setShowDownloads(SettingsActivity.this, i == 1);
                setContentView(build());
                refreshStorage();
            }
        }));
    }

    // ---------- 更新 ----------
    private void buildUpdate() {
        LinearLayout card = card("更新");
        card.addView(toggle("有更新时发系统通知", Notifier.canPost(this) ? "" : "通知未授权，点击开关会申请",
                Notifier.enabled(this), new Pick() {
                    @Override
                    public void onPick(int i) {
                        boolean on = i == 1;
                        StoreIndex.prefs(SettingsActivity.this).edit()
                                .putBoolean(Notifier.K_NOTIFY_ON, on).apply();
                        if (on) {
                            Notifier.askPermission(SettingsActivity.this);
                            UpdateJobService.schedule(SettingsActivity.this);
                        }
                        setContentView(build());
                        refreshStorage();
                    }
                }));

        card.addView(title("自动检查间隔"));
        card.addView(choiceRow(new String[]{"关闭", "6 小时", "12 小时", "24 小时"},
                hoursIndex(Prefs.intervalHours(this)), new Pick() {
                    @Override
                    public void onPick(int i) {
                        int h = i == 0 ? 0 : (i == 1 ? 6 : (i == 2 ? 12 : 24));
                        Prefs.setIntervalHours(SettingsActivity.this, h);
                        UpdateJobService.schedule(SettingsActivity.this);
                        Tip.show(SettingsActivity.this, h == 0 ? "已关闭自动检查" : "每 " + h + " 小时检查一次");
                        setContentView(build());
                        refreshStorage();
                    }
                }));

        card.addView(navRow("立即检查更新", null, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkNow();
            }
        }));
    }

    private void checkNow() {
        Tip.show(this, "正在检查…");
        pool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final StoreIndex idx = StoreIndex.fetch(SettingsActivity.this);
                    final int n = Notifier.notifyUpdates(SettingsActivity.this, idx, true);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            Tip.show(SettingsActivity.this, n > 0 ? n + " 个应用可更新" : "全部都是最新版本");
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            Tip.show(SettingsActivity.this, "检查失败：网络或索引源异常");
                        }
                    });
                }
            }
        });
    }

    // ---------- 下载 ----------
    private void buildDownload() {
        LinearLayout card = card("下载");
        card.addView(title("下载源"));
        final int mode = StoreIndex.prefs(this).getInt(StoreIndex.K_SOURCE, 0);
        card.addView(choiceRow(new String[]{"自动", StoreIndex.NAME_CDN, StoreIndex.NAME_GITHUB},
                mode, new Pick() {
                    @Override
                    public void onPick(int i) {
                        StoreIndex.prefs(SettingsActivity.this).edit().putInt(StoreIndex.K_SOURCE, i).apply();
                        Tip.show(SettingsActivity.this, "下载源已切换，返回后重新加载索引");
                        setContentView(build());
                        refreshStorage();
                    }
                }));
        card.addView(toggle("仅 Wi-Fi 下载", "移动网络下不下安装包", Prefs.wifiOnly(this), new Pick() {
            @Override
            public void onPick(int i) {
                Prefs.setWifiOnly(SettingsActivity.this, i == 1);
                setContentView(build());
                refreshStorage();
            }
        }));
    }

    // ---------- 统计 ----------
    private void buildStats() {
        LinearLayout card = card("下载统计");
        Stats st = Stats.get(this);
        int total = 0;
        for (Stats.Item it : st.map.values()) total += it.total;
        TextView info = Ui.text(this, "全店累计 " + total + " 次下载 · 收录 " + st.map.size() + " 款\n"
                + "点一次下载记一次，GitHub Actions 每 2 小时汇总", 7.5f, Ui.FAINT, false);
        info.setLineSpacing(Ui.dp(this, 1), 1.15f);
        info.setPadding(0, 0, 0, Ui.dp(this, 4));
        card.addView(info);

        final EditText tok = new EditText(this);
        tok.setHint("GitHub token（可选）");
        tok.setText(Stats.token(this));
        tok.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 9f * Ui.SCALE);
        tok.setSingleLine(true);
        tok.setHintTextColor(Ui.FAINT);
        tok.setTextColor(Ui.TEXT);
        tok.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        tok.setPadding(Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4));
        tok.setBackground(Ui.round(this, Ui.withAlpha(0xFFFFFFFF, 0.06f), 8f, Ui.LINE, 0.6f));
        card.addView(tok, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout acts = Ui.row(this);
        acts.setPadding(0, Ui.dp(this, 5), 0, 0);
        acts.addView(pillButton("保存并同步", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                StoreIndex.prefs(SettingsActivity.this).edit()
                        .putString(Stats.K_TOKEN, tok.getText().toString().trim()).apply();
                EventLog.flushAsync(SettingsActivity.this);
                Tip.show(SettingsActivity.this, "已保存，正在上报下载记录");
            }
        }));
        acts.addView(pillButton("刷新榜单", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pool.execute(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Stats.fetch(SettingsActivity.this);
                            ui.post(new Runnable() {
                                @Override
                                public void run() {
                                    Tip.show(SettingsActivity.this, "榜单已更新");
                                    setContentView(build());
                                    refreshStorage();
                                }
                            });
                        } catch (final Exception e) {
                            ui.post(new Runnable() {
                                @Override
                                public void run() {
                                    Tip.show(SettingsActivity.this, "统计暂时拉不到");
                                }
                            });
                        }
                    }
                });
            }
        }));
        card.addView(acts);
    }

    // ---------- 存储 ----------
    private TextView apkSize;
    private TextView iconSize;
    private TextView idxSize;

    private void buildStorage() {
        LinearLayout card = card("存储");
        apkSize = value("…");
        card.addView(navRow("安装包缓存", apkSize, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                deleteDir(new File(getCacheDir(), "apk"));
                Tip.show(SettingsActivity.this, "安装包缓存已清理");
                refreshStorage();
            }
        }));
        iconSize = value("…");
        card.addView(navRow("图标缓存", iconSize, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                IconLoader.clearDisk(SettingsActivity.this);
                Tip.show(SettingsActivity.this, "图标缓存已清理");
                refreshStorage();
            }
        }));
        idxSize = value("…");
        card.addView(navRow("索引缓存", idxSize, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                StoreIndex.prefs(SettingsActivity.this).edit()
                        .remove(StoreIndex.K_CACHE).remove(StoreIndex.K_TIME).apply();
                Tip.show(SettingsActivity.this, "索引缓存已清理，返回后重新加载");
                refreshStorage();
            }
        }));
    }

    private void refreshStorage() {
        if (apkSize == null) return;
        apkSize.setText(Ui.sizeText(dirSize(new File(getCacheDir(), "apk"))));
        iconSize.setText(Ui.sizeText(dirSize(new File(getCacheDir(), "icons"))));
        String raw = StoreIndex.prefs(this).getString(StoreIndex.K_CACHE, "");
        idxSize.setText(raw == null || raw.length() == 0 ? "为空" : Ui.sizeText(raw.length()));
    }

    private long dirSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long sum = 0;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) sum += dirSize(k);
        return sum;
    }

    private void deleteDir(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteDir(k);
        f.delete();
    }

    // ---------- 关于 ----------
    private void buildAbout() {
        LinearLayout card = card("关于");
        card.addView(navRow("检查商店更新", value("v" + versionName()), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkSelf();
            }
        }));
        card.addView(navRow("恢复默认设置", null, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(SettingsActivity.this)
                        .setTitle("恢复默认设置")
                        .setMessage("外观、列表、更新、下载相关设置都会回到出厂值，下载统计用的 token 会保留。")
                        .setPositiveButton("恢复", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                Prefs.reset(SettingsActivity.this);
                                UpdateJobService.schedule(SettingsActivity.this);
                                Ui.applyUi(SettingsActivity.this);
                                setContentView(build());
                                refreshStorage();
                                Tip.show(SettingsActivity.this, "已恢复默认设置");
                            }
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        }));

        TextView ab = Ui.text(this, "腕表商店 · 240×320 小屏应用商店\n索引仓库 honkainexusanima/WatchStore\n"
                        + "下载源 " + StoreIndex.NAME_CDN + " / " + StoreIndex.NAME_GITHUB
                        + "\n通知 " + (Notifier.canPost(this) ? "已授权" : "未授权"),
                7.5f, Ui.FAINT, false);
        ab.setLineSpacing(Ui.dp(this, 1), 1.25f);
        ab.setPadding(0, Ui.dp(this, 6), 0, 0);
        card.addView(ab);
    }

    private void checkSelf() {
        if (!Net.isOnline(this)) {
            Tip.show(this, "当前没有网络");
            return;
        }
        Tip.show(this, "正在检查…");
        pool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final StoreIndex idx = StoreIndex.fetch(SettingsActivity.this);
                    final StoreIndex.StoreInfo st = idx.store;
                    final int my = versionCode();
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            if (st != null && st.versionCode > my) {
                                new AlertDialog.Builder(SettingsActivity.this)
                                        .setTitle("发现新版本")
                                        .setMessage("当前 v" + versionName() + "（" + my + "） → v"
                                                + st.versionName + "（" + st.versionCode + "）\n回主界面点顶部提示即可升级。")
                                        .setPositiveButton("知道了", null)
                                        .show();
                            } else {
                                Tip.show(SettingsActivity.this, "已是最新版本 v" + versionName());
                            }
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            Tip.show(SettingsActivity.this, "检查失败，稍后再试");
                        }
                    });
                }
            }
        });
    }

    // ---------- 组件 ----------
    private interface Pick {
        void onPick(int index);
    }

    private LinearLayout card(String name) {
        LinearLayout wrap = Ui.column(this);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wlp.bottomMargin = Ui.dp(this, 7);
        wrap.setLayoutParams(wlp);
        wrap.setBackground(Ui.round(this, Ui.CARD, 13f, Ui.LINE, 0.6f));
        wrap.setPadding(Ui.dp(this, 9), Ui.dp(this, 6), Ui.dp(this, 9), Ui.dp(this, 6));

        TextView h = Ui.text(this, name, 8f, Ui.ACCENT2, true);
        h.setPadding(0, 0, 0, Ui.dp(this, 2));
        wrap.addView(h);
        content.addView(wrap);
        return wrap;
    }

    private TextView title(String t) {
        TextView v = Ui.text(this, t, 7.5f, Ui.FAINT, false);
        v.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 1));
        return v;
    }

    private View choiceRow(String[] names, int selected, final Pick pick) {
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.row(this);
        row.setPadding(0, 0, 0, Ui.dp(this, 2));
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            boolean sel = i == selected;
            TextView t = Ui.text(this, names[i], 8.5f, sel ? Ui.ACCENT2 : Ui.DIM, sel);
            t.setGravity(Gravity.CENTER);
            t.setPadding(Ui.dp(this, 6), Ui.dp(this, 3), Ui.dp(this, 6), Ui.dp(this, 3));
            t.setBackground(sel
                    ? Ui.round(this, Ui.withAlpha(Ui.ACCENT2, 0.14f), 8f, Ui.withAlpha(Ui.ACCENT2, 0.4f), 0.6f)
                    : Ui.round(this, Ui.withAlpha(0xFFFFFFFF, 0.04f), 8f, Ui.LINE, 0.5f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 4);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pick.onPick(idx);
                }
            });
            row.addView(t, lp);
        }
        hs.addView(row, new android.widget.HorizontalScrollView.LayoutParams(
                android.widget.HorizontalScrollView.LayoutParams.WRAP_CONTENT,
                android.widget.HorizontalScrollView.LayoutParams.WRAP_CONTENT));
        return hs;
    }

    private View toggle(String label, String hint, boolean on, final Pick pick) {
        LinearLayout row = Ui.row(this);
        row.setPadding(0, Ui.dp(this, 5), 0, Ui.dp(this, 5));
        row.setClickable(true);
        LinearLayout tw = Ui.column(this);
        tw.addView(Ui.text(this, label, 9.5f, Ui.TEXT, false));
        if (hint != null && hint.length() > 0) {
            TextView h = Ui.text(this, hint, 7f, Ui.FAINT, false);
            h.setPadding(0, Ui.dp(this, 1), 0, 0);
            tw.addView(h);
        }
        row.addView(tw, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView sw = Ui.text(this, on ? "开" : "关", 8.5f, on ? Ui.ACCENT2 : Ui.FAINT, true);
        sw.setGravity(Gravity.CENTER);
        sw.setPadding(Ui.dp(this, 7), Ui.dp(this, 1), Ui.dp(this, 7), Ui.dp(this, 1));
        sw.setBackground(Ui.round(this, Ui.withAlpha(on ? Ui.ACCENT2 : 0xFFFFFFFF, 0.14f), 20f,
                Ui.withAlpha(on ? Ui.ACCENT2 : 0xFFFFFFFF, 0.3f), 0.6f));
        row.addView(sw);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick.onPick(on ? 0 : 1);
            }
        });
        return row;
    }

    private LinearLayout navRow(String label, TextView value, View.OnClickListener l) {
        LinearLayout row = Ui.row(this);
        row.setPadding(0, Ui.dp(this, 5), 0, Ui.dp(this, 5));
        row.setClickable(true);
        row.setOnClickListener(l);
        row.addView(Ui.text(this, label, 9.5f, Ui.TEXT, false),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        if (value != null) row.addView(value);
        TextView arrow = Ui.text(this, "›", 13f, Ui.FAINT, false);
        arrow.setPadding(Ui.dp(this, 4), 0, 0, 0);
        row.addView(arrow);
        return row;
    }

    private TextView value(String t) {
        return Ui.text(this, t, 8f, Ui.DIM, false);
    }

    private TextView pillButton(String label, boolean primary, View.OnClickListener l) {
        TextView b = Ui.text(this, label, 8.5f, primary ? 0xFF07101C : Ui.TEXT, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(Ui.dp(this, 9), Ui.dp(this, 3), Ui.dp(this, 9), Ui.dp(this, 3));
        b.setBackground(primary
                ? Ui.gradient(this, 9f, Ui.ACCENT, Ui.ACCENT2)
                : Ui.round(this, Ui.withAlpha(0xFFFFFFFF, 0.07f), 9f, Ui.LINE, 0.6f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = Ui.dp(this, 5);
        b.setOnClickListener(l);
        b.setLayoutParams(lp);
        return b;
    }

    private static int hoursIndex(int h) {
        if (h <= 0) return 0;
        if (h <= 6) return 1;
        if (h <= 12) return 2;
        return 3;
    }

    private int versionCode() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    private String versionName() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionName == null ? "" : pi.versionName;
        } catch (Exception e) {
            return "";
        }
    }
}
