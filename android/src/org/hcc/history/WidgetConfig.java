package org.hcc.history;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.RemoteViews;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.util.List;

/**
 * Widget style screen. Opened by the launcher ("Customize" on Android 12 and later) for one widget,
 * or from the app with no widget id, when it lists the placed widgets and offers to add new ones.
 */
public class WidgetConfig extends Activity {
    static final int BG = 0xFF0B0C10, CARD = 0xFF14161D, TEXT = 0xFFF3EEE4, SUB = 0xFFB9B4AA, GOLD = 0xFFE2B85B, LINE = 0x22FFFFFF;

    int id = AppWidgetManager.INVALID_APPWIDGET_ID, kind = -1;
    Widgets.Opt opt;
    boolean lockPreview;
    ScrollView scroll;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (UserEds.INSTANCE.widgetsStale(this)) UserEds.INSTANCE.widgets(this);   // Bible editions added in the app, offered here too
        id = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            kind = Widgets.kindOf(this, id);
            if (kind < 0) { finish(); return; }
            opt = Widgets.opt(this, id, kind);
            lockPreview = isLocked();
            /* a launcher that insists on showing this screen when the widget is added keeps the widget with its defaults on Back */
            setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id));
        }
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);
        setContentView(scroll);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (kind < 0) render();   // the list may have changed after adding a widget
    }

    boolean isLocked() {
        Bundle b = AppWidgetManager.getInstance(this).getAppWidgetOptions(id);
        return b != null && b.getInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY, 0) == android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD;
    }

    int dp(float v) { return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics())); }

    TextView text(String s, float sp, int color, boolean serif) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        if (serif) t.setTypeface(Typeface.SERIF);
        return t;
    }

    TextView heading(String s) {
        TextView t = text(s.toUpperCase(java.util.Locale.ENGLISH), 11, GOLD, false);
        t.setTypeface(Typeface.DEFAULT_BOLD); t.setLetterSpacing(0.16f);
        t.setPadding(0, dp(22), 0, dp(10));
        return t;
    }

    GradientDrawable round(int fill, int stroke, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill); g.setCornerRadius(dp(r));
        if (stroke != 0) g.setStroke(dp(stroke == GOLD ? 2 : 1), stroke);
        return g;
    }

    TextView chip(String label, boolean on, View.OnClickListener l) {
        TextView t = text(label, 14, on ? 0xFF1A1408 : TEXT, false);
        t.setBackground(round(on ? GOLD : CARD, on ? 0 : LINE, 20));
        t.setPadding(dp(16), dp(10), dp(16), dp(10));
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(44));
        t.setOnClickListener(l);
        t.setSelected(on);
        t.setContentDescription(label + (on ? ", selected" : ""));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(dp(8)); t.setLayoutParams(lp);
        return t;
    }

    View row(View... kids) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        for (View k : kids) r.addView(k);
        HorizontalScrollView h = new HorizontalScrollView(this);
        h.setHorizontalScrollBarEnabled(false);
        h.addView(r);
        return h;
    }

    /** A chip for every edition the widgets can show, the built-in ones and those added from a file. */
    View edRow(String cur, java.util.function.Consumer<String> pick) {
        List<String[]> all = Widgets.editions(this);
        View[] eds = new View[all.size()];
        for (int i = 0; i < eds.length; i++) {
            final String e = all.get(i)[0];
            eds[i] = chip(all.get(i)[1], e.equals(cur), v -> pick.accept(e));
        }
        return row(eds);
    }

    Switch toggle(String label, String hint, boolean on, android.widget.CompoundButton.OnCheckedChangeListener l) {
        Switch s = new Switch(this);
        s.setText(hint == null ? label : label + "\n" + hint);
        s.setTextColor(TEXT); s.setTextSize(15);
        s.setChecked(on);
        s.setPadding(0, dp(10), 0, dp(10));
        s.setMinHeight(dp(52));
        s.setOnCheckedChangeListener(l);
        return s;
    }

    void render() {
        int y = scroll.getScrollY();
        scroll.removeAllViews();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(24), dp(20), dp(32));
        scroll.addView(col);
        if (kind < 0) renderList(col); else renderEditor(col);
        scroll.post(() -> scroll.scrollTo(0, y));
    }

    /* ---------------- one widget ---------------- */

    void renderEditor(LinearLayout col) {
        col.addView(text(getString(R.string.cfg_1), 26, TEXT, true));
        TextView sub = text(getString(Widgets.NAMES[kind]), 14, SUB, false);
        sub.setPadding(0, dp(4), 0, dp(16));
        col.addView(sub);

        /* live preview, on a wallpaper-like backdrop */
        LinearLayout stage = new LinearLayout(this);
        stage.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable wall = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                lockPreview ? new int[]{0xFF0E1726, 0xFF2A1E3A, 0xFF3B2618} : new int[]{0xFF31465E, 0xFF5B4A6E, 0xFF8A6A48});
        wall.setCornerRadius(dp(24));
        stage.setBackground(wall);
        stage.setPadding(dp(14), dp(14), dp(14), dp(14));
        if (lockPreview) {
            TextView clock = text(new java.text.SimpleDateFormat("H:mm", java.util.Locale.getDefault()).format(new java.util.Date()), 54, 0xFFFFFFFF, false);
            clock.setGravity(Gravity.CENTER); clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
            clock.setPadding(0, dp(6), 0, dp(14));
            stage.addView(clock);
        }
        FrameLayout host = new FrameLayout(this);
        int h = kind == Widgets.TODAY ? 420 : kind == Widgets.VBIG ? 280 : Widgets.isPersonal(kind) ? 120 : 190;
        stage.addView(host, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(h)));
        try {
            RemoteViews rv = Widgets.preview(this, kind, id, opt, lockPreview);
            View v = rv.apply(getApplicationContext(), host);
            v.setClickable(false);
            host.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } catch (Exception e) {
            host.addView(text(getString(R.string.cfg_2), 14, SUB, false));
        }
        col.addView(stage);

        col.addView(heading(getString(R.string.cfg_3)));
        col.addView(row(chip(getString(R.string.cfg_4), !lockPreview, v -> { lockPreview = false; render(); }),
                        chip(getString(R.string.cfg_5), lockPreview, v -> { lockPreview = true; render(); })));

        col.addView(heading(getString(R.string.cfg_6)));
        View[] themes = new View[Widgets.THEMES.length];
        for (int i = 0; i < themes.length; i++) {
            final int t = i;
            themes[i] = chip(getString(Widgets.THEMES[i]), opt.theme == i, v -> { opt.theme = t; render(); });
        }
        col.addView(row(themes));
        TextView th = text(themeHint(opt.theme), 13, SUB, false);
        th.setPadding(0, dp(8), 0, 0);
        col.addView(th);

        col.addView(heading(getString(R.string.cfg_7)));
        View[] sizes = new View[3];
        for (int i = 0; i < 3; i++) {
            final int s = i;
            sizes[i] = chip(getString(Widgets.SIZES[i]), opt.size == i, v -> { opt.size = s; render(); });
        }
        col.addView(row(sizes));

        if (Widgets.hasEdition(kind)) {
            col.addView(heading(getString(R.string.cfg_tr)));
            col.addView(edRow(opt.ed, e -> { opt.ed = e; render(); }));
            TextView eh = text(Widgets.edName(opt.ed) + ". " + getString(R.string.cfg_tr_hint), 13, SUB, false);
            eh.setPadding(0, dp(8), 0, 0);
            eh.setLineSpacing(0, 1.3f);
            col.addView(eh);
        }

        if (kind == Widgets.TODAY) {
            col.addView(heading(getString(R.string.cfg_secs)));
            int[] secs = Widgets.SECS;
            int[] names = {R.string.w_verse, R.string.c_fathers, R.string.w_otd, R.string.c_saint, R.string.c_word};
            col.addView(toggle(getString(R.string.cfg_date), getString(R.string.cfg_date_hint), opt.shows(Widgets.H_DATE),
                    (b, on) -> { opt.hide = on ? opt.hide & ~Widgets.H_DATE : opt.hide | Widgets.H_DATE; render(); }));
            for (int i = 0; i < secs.length; i++) {
                final int sec = secs[i];
                col.addView(toggle(getString(names[i]), null, (opt.secs & sec) != 0,
                        (b, on) -> { opt.secs = on ? opt.secs | sec : opt.secs & ~sec; render(); }));
            }
            TextView sh = text(getString(R.string.cfg_secs_hint), 13, SUB, false);
            sh.setPadding(0, dp(4), 0, 0);
            col.addView(sh);
        }

        col.addView(heading(getString(R.string.cfg_8)));
        col.addView(toggle(getString(R.string.cfg_scroll), getString(R.string.cfg_scroll_hint), opt.scroll, (b, on) -> { opt.scroll = on; render(); }));
        col.addView(toggle(getString(R.string.cfg_head), getString(R.string.cfg_head_hint), opt.shows(Widgets.H_HEAD),
                (b, on) -> { opt.hide = on ? opt.hide & ~Widgets.H_HEAD : opt.hide | Widgets.H_HEAD; render(); }));
        col.addView(toggle(getString(R.string.cfg_by), getString(R.string.cfg_by_hint), opt.shows(Widgets.H_BY),
                (b, on) -> { opt.hide = on ? opt.hide & ~Widgets.H_BY : opt.hide | Widgets.H_BY; render(); }));
        if (Widgets.hasOrig(kind))
            col.addView(toggle(getString(R.string.cfg_9), getString(R.string.cfg_10), opt.orig, (b, on) -> { opt.orig = on; render(); }));
        if (Widgets.hasButtons(kind))
            col.addView(toggle(getString(R.string.cfg_11), getString(R.string.cfg_12), opt.buttons, (b, on) -> { opt.buttons = on; render(); }));
        if (Widgets.isPersonal(kind))
            col.addView(toggle(getString(R.string.cfg_13), getString(R.string.cfg_14), opt.priv, (b, on) -> { opt.priv = on; render(); }));

        TextView tip = text(tip(), 13, SUB, false);
        tip.setPadding(0, dp(18), 0, dp(8));
        tip.setLineSpacing(0, 1.3f);
        col.addView(tip);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.END);
        bar.setPadding(0, dp(16), 0, 0);
        TextView cancel = chip(getString(R.string.cfg_15), false, v -> finish());
        TextView save = chip(getString(R.string.cfg_16), true, v -> {
            Widgets.save(this, id, opt);
            Widgets.update(this, id);
            setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id));
            finish();
        });
        bar.addView(cancel); bar.addView(save);
        col.addView(bar);
    }

    String themeHint(int t) {
        switch (t) {
            case 1: return getString(android.os.Build.VERSION.SDK_INT >= 31 ? R.string.cfg_th_auto31 : R.string.cfg_th_auto);
            case 2: return getString(R.string.cfg_17);
            case 3: return getString(R.string.cfg_18);
            case 4: return getString(R.string.cfg_19);
            default: return getString(R.string.cfg_20);
        }
    }

    String tip() {
        StringBuilder s = new StringBuilder();
        if (Widgets.hasButtons(kind)) s.append(getString(R.string.cfg_tip_arrow)).append("\n");
        s.append(getString(R.string.cfg_tip_lock)).append(" ");
        s.append(getString(android.os.Build.VERSION.SDK_INT >= 31 ? R.string.cfg_tip_back31 : R.string.cfg_tip_back));
        return s.toString();
    }

    /* ---------------- list of placed widgets, and adding new ones ---------------- */

    void renderList(LinearLayout col) {
        col.addView(text(getString(R.string.cfg_21), 26, TEXT, true));
        TextView sub = text(getString(R.string.cfg_22), 14, SUB, false);
        sub.setPadding(0, dp(4), 0, dp(4));
        col.addView(sub);

        List<int[]> placed = Widgets.placed(this);
        col.addView(heading(getString(R.string.cfg_23)));
        if (placed.isEmpty()) col.addView(text(getString(R.string.cfg_24), 15, SUB, false));
        for (int[] p : placed) {
            Widgets.Opt o = Widgets.opt(this, p[1], p[0]);
            Bundle b = AppWidgetManager.getInstance(this).getAppWidgetOptions(p[1]);
            boolean lock = b != null && b.getInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY, 0) == android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD;
            col.addView(card(getString(Widgets.NAMES[p[0]]), getString(lock ? R.string.cfg_lock : R.string.cfg_home) + " · " + getString(Widgets.THEMES[o.theme]) + " · " + getString(R.string.cfg_size_text, getString(Widgets.SIZES[o.size])), getString(R.string.cfg_edit),
                    v -> startActivity(new Intent(this, WidgetConfig.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, p[1]))));
        }

        col.addView(heading(getString(R.string.cfg_tr_def)));
        String def = Widgets.defEd(this);
        col.addView(edRow(def, e -> { Widgets.setDefEd(this, e); render(); }));
        TextView dh = text(Widgets.edName(def) + ". " + getString(R.string.cfg_tr_def_hint), 13, SUB, false);
        dh.setPadding(0, dp(8), 0, 0);
        dh.setLineSpacing(0, 1.3f);
        col.addView(dh);

        col.addView(heading(getString(R.string.cfg_25)));
        boolean pin = Widgets.canPin(this);
        if (!pin) {
            TextView how = text(getString(R.string.cfg_26), 15, SUB, false);
            how.setPadding(0, 0, 0, dp(14));
            col.addView(how);
        }
        int[] what = {R.string.cfg_what_quote, R.string.cfg_what_verse, R.string.cfg_what_otd, R.string.cfg_what_continue,
                R.string.cfg_what_plan, R.string.cfg_what_vbig, R.string.cfg_what_today, R.string.cfg_what_saint, R.string.cfg_what_word};
        int[] order = {Widgets.TODAY, Widgets.VERSE, Widgets.VBIG, Widgets.QUOTE, Widgets.SAINT, Widgets.WORD, Widgets.OTD, Widgets.CONT, Widgets.PLAN};
        for (int k : order) {
            final int kk = k;
            col.addView(card(getString(Widgets.NAMES[k]), getString(what[k]), pin ? getString(R.string.cfg_add) : null, v -> Widgets.pin(this, kk)));
        }
        TextView lock = text(getString(R.string.cfg_27), 13, SUB, false);
        lock.setPadding(0, dp(18), 0, 0);
        lock.setLineSpacing(0, 1.3f);
        col.addView(lock);
    }

    View card(String title, String detail, String action, View.OnClickListener l) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.HORIZONTAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setBackground(round(CARD, LINE, 16));
        c.setPadding(dp(16), dp(12), dp(12), dp(12));
        c.setMinimumHeight(dp(64));
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.addView(text(title, 16, TEXT, true));
        TextView d = text(detail, 13, SUB, false);
        d.setPadding(0, dp(2), 0, 0);
        t.addView(d);
        c.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (action != null) {
            c.addView(chip(action, false, l));
            c.setOnClickListener(l);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        c.setLayoutParams(lp);
        return c;
    }
}
