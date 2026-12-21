package com.watchstore;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 应用详情：介绍、安装/更新/卸载、其他版本、历史版本、扩展包。 */
public class DetailActivity extends Activity {

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService pool = Executors.newSingleThreadExecutor();

    private String appId;
    private StoreIndex.AppItem app;
    private FrameLayout root;
    private LinearLayout content;
    private TextView titleView;
    private ScrollView scrollView;
    private Overlay overlay;

    private volatile boolean cancelled = false;
    private boolean busy = false;
    private boolean loading = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        appId = getIntent() == null ? null : getIntent().getStringExtra("id");

        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);

        LinearLayout col = Ui.column(this);
        root.addView(col, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout head = Ui.row(this);
        head.setPadding(Ui.dp(this, 8), Ui.dp(this, 9), Ui.dp(this, 10), Ui.dp(this, 3));
        TextView back = Ui.text(this, "‹", 22f, Ui.TEXT, false);
        back.setGravity(Gravity.CENTER);
        back.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 8), 0);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        head.addView(back);
        titleView = Ui.text(this, "应用详情", 13.5f, Ui.TEXT, true);
        titleView.setSingleLine(true);
        titleView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        head.addView(titleView, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(head);

        scrollView = new ScrollView(this);
        scrollView.setVerticalScrollBarEnabled(false);
        content = Ui.column(this);
        content.setPadding(Ui.dp(this, 10), Ui.dp(this, 2), Ui.dp(this, 10), Ui.dp(this, 12));
        scrollView.addView(content, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        col.addView(scrollView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        overlay = new Overlay(this, root);
        resolve();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (app != null && !busy) render();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelled = true;
        pool.shutdownNow();
    }

    private void resolve() {
        StoreIndex idx = StoreIndex.cached(this);
        if (idx != null) {
            app = idx.find(appId);
        }
        if (app != null) {
            render();
            return;
        }
        renderLoading();
        if (loading) return;
        loading = true;
        pool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final StoreIndex s = StoreIndex.fetch(DetailActivity.this);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            loading = false;
                            app = s.find(appId);
                            if (app == null) renderMissing();
                            else render();
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            loading = false;
                            renderMissing();
                        }
                    });
                }
            }
        });
    }

    private void renderLoading() {
        content.removeAllViews();
        content.addView(hint("正在加载应用信息…"));
    }

    private void renderMissing() {
        content.removeAllViews();
        content.addView(hint("找不到这个应用\n索引可能已更新，返回刷新商店"));
    }

    private TextView hint(String s) {
        TextView t = Ui.text(this, s, 10f, Ui.FAINT, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 40), 0, Ui.dp(this, 20));
        return t;
    }

    private void render() {
        if (app == null) return;
        titleView.setText(app.name);
        final int keepScroll = scrollView == null ? 0 : scrollView.getScrollY();
        content.removeAllViews();

        final int state = Pkg.state(this, app.pkg, app.main.versionCode);
        final String installedName = Pkg.versionName(this, app.pkg);

        // 顶部信息卡
        LinearLayout hero = Ui.row(this);
        hero.setBackground(Ui.round(this, Ui.CARD, 16f, Ui.LINE, 0.6f));
        hero.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));

        ImageView icon = new ImageView(this);
        hero.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 46), Ui.dp(this, 46)));
        IconLoader.load(icon, app.icon, app.name, Ui.dp(this, 46));

        LinearLayout info = Ui.column(this);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        ilp.leftMargin = Ui.dp(this, 9);
        TextView nm = Ui.text(this, app.name, 14f, Ui.TEXT, true);
        nm.setSingleLine(true);
        nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
        info.addView(nm);
        if (app.tagline.length() > 0) {
            TextView tg = Ui.text(this, app.tagline, 8.5f, Ui.DIM, false);
            tg.setLineSpacing(Ui.dp(this, 0.5f), 1.1f);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            tlp.topMargin = Ui.dp(this, 2);
            info.addView(tg, tlp);
        }
        String meta = "v" + app.main.versionName + " · " + Ui.sizeText(app.main.size);
        if (app.updated.length() > 0) meta += " · " + Ui.shortDate(app.updated);
        TextView mt = Ui.text(this, meta, 8f, Ui.FAINT, false);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = Ui.dp(this, 3);
        info.addView(mt, mlp);

        Stats statsNow = Stats.get(this);
        int tot = statsNow.total(this, app.id);
        int wk = statsNow.week(this, app.id);
        String last = statsNow.last(this, app.id);
        if (tot > 0 || wk > 0 || last.length() > 0) {
            String dl = "下载 " + tot + " 次";
            if (wk > 0) dl += " · 本周 " + wk + " 次";
            if (last.length() >= 16) dl += " · 最近 " + last.substring(5, 16).replace('T', ' ');
            TextView dt = Ui.text(this, dl, 8f, Ui.OK, false);
            LinearLayout.LayoutParams dlp2 = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dlp2.topMargin = Ui.dp(this, 2);
            info.addView(dt, dlp2);
        }
        hero.addView(info, ilp);
        content.addView(hero);

        // 操作按钮
        LinearLayout actions = Ui.row(this);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 36));
        alp.topMargin = Ui.dp(this, 8);
        actions.setLayoutParams(alp);

        if (state == Pkg.UPDATE) {
            actions.addView(actionButton("更新到 v" + app.main.versionName, true, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmInstall(app, app.main);
                }
            }), btnLp(0));
            actions.addView(actionButton("打开", false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Pkg.open(DetailActivity.this, app.pkg);
                }
            }), btnLp(6));
        } else if (state == Pkg.INSTALLED) {
            actions.addView(actionButton("打开", true, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Pkg.open(DetailActivity.this, app.pkg);
                }
            }), btnLp(0));
            actions.addView(actionButton("卸载", false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    new AlertDialog.Builder(DetailActivity.this)
                            .setMessage("卸载 " + app.name + "？")
                            .setPositiveButton("卸载", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface d, int w) {
                                    Pkg.uninstall(DetailActivity.this, app.pkg);
                                }
                            })
                            .setNegativeButton("取消", null)
                            .show();
                }
            }), btnLp(6));
        } else {
            actions.addView(actionButton("安装 " + Ui.sizeText(app.main.size), true, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmInstall(app, app.main);
                }
            }), btnLp(0));
        }
        content.addView(actions);

        // 已装提示
        if (state != Pkg.NONE && installedName.length() > 0) {
            String line = "已安装 v" + installedName + (state == Pkg.UPDATE ? "，可更新到 v" + app.main.versionName : "（最新）");
            TextView st = Ui.text(this, line, 8.5f, state == Pkg.UPDATE ? Ui.WARN : Ui.OK, false);
            st.setPadding(Ui.dp(this, 2), Ui.dp(this, 5), Ui.dp(this, 2), 0);
            content.addView(st);
        }

        // 与当前设备是否兼容
        if (!Compat.ok(app)) {
            TextView cw = Ui.text(this, "⚠ 本机可能无法安装：" + Compat.reason(app)
                    + "（当前 " + Compat.deviceLine(this) + "）", 8.5f, Ui.WARN, false);
            cw.setPadding(Ui.dp(this, 2), Ui.dp(this, 5), Ui.dp(this, 2), 0);
            cw.setLineSpacing(Ui.dp(this, 1), 1.15f);
            content.addView(cw);
        }

        // 应用介绍
        if (app.desc.length() > 0) {
            LinearLayout card = Ui.column(this);
            card.setBackground(Ui.round(this, Ui.CARD, 14f, Ui.LINE, 0.6f));
            card.setPadding(Ui.dp(this, 10), Ui.dp(this, 9), Ui.dp(this, 10), Ui.dp(this, 9));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.topMargin = Ui.dp(this, 9);
            card.setLayoutParams(clp);
            card.addView(sectionLabel("应用介绍"));
            TextView d = Ui.text(this, clean(app.desc), 10f, Ui.TEXT, false);
            d.setLineSpacing(Ui.dp(this, 1.6f), 1.0f);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dlp.topMargin = Ui.dp(this, 4);
            card.addView(d, dlp);
            content.addView(card);
        }

        // 其他版本（兼容包 / 历史版本）
        if (!app.variants.isEmpty() || !app.history.isEmpty()) {
            content.addView(sectionTitle("其他版本", "可下载的历史版本与兼容包"));
            for (StoreIndex.ApkFile f : app.variants) {
                content.addView(fileRow(f, false));
            }
            for (StoreIndex.ApkFile f : app.history) {
                content.addView(fileRow(f, false));
            }
        }

        // 扩展包
        if (!app.extras.isEmpty()) {
            content.addView(sectionTitle("扩展包", "按需安装的功能扩展"));
            for (StoreIndex.ApkFile f : app.extras) {
                content.addView(fileRow(f, true));
            }
        }

        // 更新说明
        if (app.notes != null && app.notes.length() > 0) {
            LinearLayout card = Ui.column(this);
            card.setBackground(Ui.round(this, Ui.CARD, 14f, Ui.LINE, 0.6f));
            card.setPadding(Ui.dp(this, 10), Ui.dp(this, 9), Ui.dp(this, 10), Ui.dp(this, 9));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.topMargin = Ui.dp(this, 10);
            card.setLayoutParams(clp);
            card.addView(sectionLabel("更新说明"));
            TextView d = Ui.text(this, clean(app.notes), 9.5f, Ui.DIM, false);
            d.setLineSpacing(Ui.dp(this, 1.5f), 1.0f);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dlp.topMargin = Ui.dp(this, 4);
            card.addView(d, dlp);
            content.addView(card);
        }

        // 页脚
        String foot = "包名 " + app.pkg;
        if (app.minSdk > 0) foot += " · 最低 Android " + sdkName(app.minSdk);
        if (app.developer.length() > 0) foot += "\n" + app.developer;
        TextView ft = Ui.text(this, foot, 8f, Ui.FAINT, false);
        ft.setPadding(Ui.dp(this, 2), Ui.dp(this, 10), Ui.dp(this, 2), 0);
        ft.setLineSpacing(Ui.dp(this, 1), 1.15f);
        content.addView(ft);

        if (keepScroll > 0) {
            scrollView.post(new Runnable() {
                @Override
                public void run() {
                    scrollView.scrollTo(0, keepScroll);
                }
            });
        }
    }

    private LinearLayout.LayoutParams btnLp(int marginStart) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        lp.leftMargin = Ui.dp(this, marginStart);
        return lp;
    }

    private TextView actionButton(String label, boolean primary, View.OnClickListener click) {
        TextView b = Ui.text(this, label, 11.5f, primary ? 0xFF0A0C12 : Ui.TEXT, true);
        b.setGravity(Gravity.CENTER);
        b.setSingleLine(true);
        b.setEllipsize(android.text.TextUtils.TruncateAt.END);
        b.setBackground(primary
                ? Ui.gradient(this, 12f, Ui.ACCENT, Ui.ACCENT2)
                : Ui.round(this, Ui.CARD2, 12f, Ui.LINE, 0.6f));
        b.setOnClickListener(click);
        return b;
    }

    private TextView sectionLabel(String text) {
        TextView t = Ui.text(this, text, 8.5f, Ui.ACCENT2, true);
        t.setLetterSpacing(0.08f);
        return t;
    }

    private View sectionTitle(String title, String sub) {
        LinearLayout l = Ui.column(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 14);
        lp.bottomMargin = Ui.dp(this, 6);
        l.setLayoutParams(lp);
        l.setPadding(Ui.dp(this, 2), 0, Ui.dp(this, 2), 0);
        l.addView(Ui.text(this, title, 11f, Ui.TEXT, true));
        TextView s = Ui.text(this, sub, 8f, Ui.FAINT, false);
        s.setPadding(0, Ui.dp(this, 2), 0, 0);
        l.addView(s);
        return l;
    }

    private View fileRow(final StoreIndex.ApkFile f, boolean extra) {
        int state = Pkg.state(this, f.pkg, f.versionCode);

        LinearLayout row = Ui.row(this);
        row.setBackground(Ui.round(this, Ui.CARD, 12f, Ui.LINE, 0.6f));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = Ui.dp(this, 5);
        row.setLayoutParams(rlp);
        row.setPadding(Ui.dp(this, 8), Ui.dp(this, 7), Ui.dp(this, 8), Ui.dp(this, 7));
        row.setClickable(true);

        LinearLayout texts = Ui.column(this);
        String head;
        if (extra) head = f.label.length() > 0 ? f.label : "扩展包";
        else if ("variant".equals(f.kind)) head = (f.label.length() > 0 ? f.label : "兼容包") + " · v" + f.versionName;
        else head = "v" + f.versionName;
        TextView t1 = Ui.text(this, head, 10.5f, Ui.TEXT, true);
        t1.setSingleLine(true);
        t1.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(t1);

        String sub = Ui.sizeText(f.size);
        if (f.date.length() > 0) sub += " · " + Ui.shortDate(f.date);
        if (f.minSdk > 0) sub += " · Android " + sdkName(f.minSdk) + "+";
        if (extra && f.desc.length() > 0) sub += " · " + f.desc;
        if (state != Pkg.NONE) sub += " · 已安装";
        TextView t2 = Ui.text(this, sub, 8f, Ui.DIM, false);
        t2.setSingleLine(true);
        t2.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams t2lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        t2lp.topMargin = Ui.dp(this, 1);
        texts.addView(t2, t2lp);
        row.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        String act = state == Pkg.UPDATE ? "更新" : (state == Pkg.INSTALLED ? "已装" : "安装");
        int color = state == Pkg.UPDATE ? Ui.WARN : (state == Pkg.INSTALLED ? Ui.OK : Ui.ACCENT2);
        TextView btn = Ui.pill(this, act, color);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = Ui.dp(this, 6);
        row.addView(btn, blp);

        if (f.notes != null && f.notes.length() > 0) {
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    new AlertDialog.Builder(DetailActivity.this)
                            .setTitle("v" + f.versionName + " 更新说明")
                            .setMessage(clean(f.notes))
                            .setPositiveButton("知道了", null)
                            .show();
                    return true;
                }
            });
        }
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (f.isExtra() && Pkg.state(DetailActivity.this, f.pkg, f.versionCode) == Pkg.INSTALLED) {
                    Tip.show(DetailActivity.this, "该扩展已安装");
                    return;
                }
                confirmInstall(app, f);
            }
        });
        return row;
    }

    private void confirmInstall(final StoreIndex.AppItem a, final StoreIndex.ApkFile f) {
        String name = f.isExtra() ? (f.label.length() > 0 ? f.label : "扩展包") : (a.name + " v" + f.versionName);
        String size = Ui.sizeText(f.size);
        long installedCode = Pkg.code(this, f.pkg);
        if (installedCode > 0 && f.versionCode > 0 && installedCode > f.versionCode) {
            String cur = Pkg.versionName(this, f.pkg);
            new AlertDialog.Builder(this)
                    .setTitle("版本降级")
                    .setMessage("当前已装 v" + cur + "（" + installedCode + "），选中的是 v" + f.versionName
                            + "（" + f.versionCode + "）。\n系统不允许直接降级，需要先卸载当前版本（应用数据会清除），再安装旧版。")
                    .setPositiveButton("卸载当前版本", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            Pkg.uninstall(DetailActivity.this, f.pkg);
                        }
                    })
                    .setNegativeButton("取消", null)
                    .show();
            return;
        }
        String msg = "安装 " + name + "？\n" + size + (f.sha256.length() > 0 ? " · 已校验信息" : "");
        if (!f.isExtra() && Pkg.state(this, f.pkg, f.versionCode) != Pkg.NONE) {
            msg += "\n将覆盖当前已安装版本，应用数据通常保留。";
        }
        new AlertDialog.Builder(this)
                .setTitle("确认安装")
                .setMessage(msg)
                .setPositiveButton("安装", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        startDownload(f);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void startDownload(final StoreIndex.ApkFile f) {
        if (busy) {
            Tip.show(this, "正在下载，请稍候");
            return;
        }
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            new AlertDialog.Builder(this)
                    .setTitle("需要安装权限")
                    .setMessage("请在系统设置中允许「腕表商店」安装未知应用，返回后再点安装。")
                    .setPositiveButton("去设置", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            Pkg.requestInstallPermission(DetailActivity.this);
                        }
                    })
                    .setNegativeButton("取消", null)
                    .show();
            return;
        }

        // 每点击一次下载，先记一条带时间戳的下载记录（本地立即生效，配了 token 会同步到仓库）
        String src = (f.urls.size() > 0 && f.urls.get(0).contains("github")) ? "github" : "cdn";
        EventLog.tap(this, app, f, src);

        busy = true;
        cancelled = false;
        final String label = f.isExtra()
                ? (f.label.length() > 0 ? f.label : "扩展包")
                : (app.name + " v" + f.versionName);
        overlay.show(label, "取消", new Runnable() {
            @Override
            public void run() {
                cancelled = true;
                overlay.note("正在取消…", Ui.DIM);
            }
        });

        final long started = System.currentTimeMillis();
        pool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    File file = Net.download(DetailActivity.this, f, new Net.Progress() {
                        long last = 0;

                        @Override
                        public void onProgress(final long got, final long total) {
                            long now = System.currentTimeMillis();
                            if (now - last < 140 && got != total) return;
                            last = now;
                            ui.post(new Runnable() {
                                @Override
                                public void run() {
                                    if (overlay.isShowing()) overlay.progress(got, total);
                                }
                            });
                        }
                    }, new Net.Cancel() {
                        @Override
                        public boolean isCancelled() {
                            return cancelled;
                        }
                    });

                    final long cost = System.currentTimeMillis() - started;
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            busy = false;
                            if (overlay.isShowing()) {
                                overlay.progress(1, 1);
                                overlay.note("下载完成（" + (cost / 1000.0) + "s），正在打开安装器…", Ui.OK);
                            }
                            installApk(file);
                            ui.postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    overlay.hide();
                                }
                            }, 1200);
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            busy = false;
                            String m = e.getMessage();
                            if (m == null) m = e.getClass().getSimpleName();
                            overlay.note((cancelled ? "" : "下载失败：") + m + "\n可换用其他下载源重试", Ui.DANGER);
                            overlay.tuneButton("关闭", new Runnable() {
                                @Override
                                public void run() {
                                    overlay.hide();
                                }
                            });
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

    public static String sdkName(int sdk) {
        switch (sdk) {
            case 7:
                return "2.1";
            case 8:
                return "2.2";
            case 9:
            case 10:
                return "2.3";
            case 11:
                return "3.0";
            case 12:
                return "3.1";
            case 13:
                return "3.2";
            case 14:
            case 15:
                return "4.0";
            case 16:
                return "4.1";
            case 17:
                return "4.2";
            case 18:
                return "4.3";
            case 19:
                return "4.4";
            case 21:
                return "5.0";
            case 22:
                return "5.1";
            case 23:
                return "6.0";
            case 24:
                return "7.0";
            case 25:
                return "7.1";
            case 26:
                return "8.0";
            case 27:
                return "8.1";
            case 28:
                return "9";
            case 29:
                return "10";
            case 30:
                return "11";
            case 31:
                return "12";
            case 32:
                return "12L";
            case 33:
                return "13";
            case 34:
                return "14";
            case 35:
                return "15";
            default:
                return String.valueOf(sdk);
        }
    }

    /** 去掉更新说明里的 Markdown 记号，小屏更好读。 */
    private static String clean(String s) {
        if (s == null) return "";
        String out = s.replace("**", "").replace("__", "");
        out = out.replace("###", "").replace("##", "").replace("#", "");
        out = out.replace("`", "");
        out = out.replace("\n- ", "\n· ").replace("\n* ", "\n· ");
        if (out.startsWith("- ")) out = "· " + out.substring(2);
        while (out.contains("\n\n\n")) out = out.replace("\n\n\n", "\n\n");
        return out.trim();
    }
}
