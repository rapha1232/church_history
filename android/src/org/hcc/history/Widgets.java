package org.hcc.history;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Everything the home-screen and lock-screen widgets show: content, per-widget style, sizes and actions. */
class Widgets {
    static final int QUOTE = 0, VERSE = 1, OTD = 2, CONT = 3, PLAN = 4, VBIG = 5, TODAY = 6, SAINT = 7, WORD = 8;
    static final String[] KEYS = {"quote", "verse", "otd", "continue", "plan", "verse_large", "today", "saint", "word"};
    static final int[] NAMES = {R.string.widget_name, R.string.w_verse, R.string.w_otd, R.string.w_continue,
            R.string.w_plan, R.string.w_vbig, R.string.w_today, R.string.w_saint, R.string.w_word};
    static final Class<?>[] PROVIDERS = {QuoteWidget.class, VerseWidget.class, OtdWidget.class, ContinueWidget.class,
            PlanWidget.class, VerseLargeWidget.class, TodayWidget.class, SaintWidget.class, WordWidget.class};

    /* themes: 0 Night (the app), 1 Auto (Material You / follows dark mode), 2 Light, 3 Parchment, 4 Glass */
    static final int[] THEMES = {R.string.th_night, R.string.th_auto, R.string.th_light, R.string.th_parch, R.string.th_glass};
    static final int[] BG = {R.drawable.wbg_n, R.drawable.wbg_a, R.drawable.wbg_l, R.drawable.wbg_p, R.drawable.wbg_g};
    static final int[] BTN = {R.drawable.wbtn_n, R.drawable.wbtn_a, R.drawable.wbtn_l, R.drawable.wbtn_p, R.drawable.wbtn_g};
    static final int[] LINE = {R.drawable.wline_n, R.drawable.wline_a, R.drawable.wline_l, R.drawable.wline_p, R.drawable.wline_g};
    static final int[] IC_NEXT = {R.drawable.wic_next_n, R.drawable.wic_next_a, R.drawable.wic_next_l, R.drawable.wic_next_p, R.drawable.wic_next_g};
    static final int[] IC_SHARE = {R.drawable.wic_share_n, R.drawable.wic_share_a, R.drawable.wic_share_l, R.drawable.wic_share_p, R.drawable.wic_share_g};
    static final int[] IC_MARK = {R.drawable.wic_mark_n, R.drawable.wic_mark_a, R.drawable.wic_mark_l, R.drawable.wic_mark_p, R.drawable.wic_mark_g};
    static final int[] C_TEXT = {R.color.wn_text, R.color.wa_text, R.color.wl_text, R.color.wp_text, R.color.wg_text};
    static final int[] C_SUB = {R.color.wn_sub, R.color.wa_sub, R.color.wl_sub, R.color.wp_sub, R.color.wg_sub};
    static final int[] C_ACC = {R.color.wn_acc, R.color.wa_acc, R.color.wl_acc, R.color.wp_acc, R.color.wg_acc};
    static final int[] C_ACC2 = {R.color.wn_acc2, R.color.wa_acc2, R.color.wl_acc2, R.color.wp_acc2, R.color.wg_acc2};
    static final int[] SIZES = {R.string.sz_small, R.string.sz_medium, R.string.sz_large};
    static final int[] IC_FATHERS = {R.drawable.wic_fathers_n, R.drawable.wic_fathers_a, R.drawable.wic_fathers_l, R.drawable.wic_fathers_p, R.drawable.wic_fathers_g};

    /* strings in the app's language (Lang.wrap applies the in-app choice on Android 12 and older) */
    static Context L(Context c) { return Lang.wrap(c); }
    static String s(Context c, int id) { return L(c).getString(id); }
    static Locale loc(Context c) { return L(c).getResources().getConfiguration().getLocales().get(0); }
    static String up(Context c, int id) { return s(c, id).toUpperCase(loc(c)); }
    static final String WP = "widgets";

    static JSONArray verses, otd, glossary;
    static JSONObject saints;

    /* ---------------- data ---------------- */

    static String asset(Context c, String name) {
        try {
            InputStream in = c.getAssets().open(name);
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[16384]; int n;
            while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
            in.close();
            return b.toString("UTF-8");
        } catch (Exception e) { return ""; }
    }

    static synchronized JSONArray verses(Context c) {
        long t = userEdsTime(c);
        if (verses != null && t == versesUser) return verses;
        try { verses = new JSONArray(asset(c, "verses.json")); } catch (Exception e) { verses = new JSONArray(); }
        versesUser = t;
        addUserEds(c, verses);
        return verses;
    }

    static JSONObject verse(Context c) { return verseAt(c, 0); }

    static JSONObject verseAt(Context c, int off) {
        JSONArray a = verses(c); int n = a.length(); if (n == 0) return null;
        return a.optJSONObject(((Daily.dayIndex(n) + off) % n + n) % n);
    }

    static JSONObject quoteAt(Context c, int off) {
        JSONArray a = Daily.quotes(c); int n = a.length(); if (n == 0) return null;
        return a.optJSONObject(((Daily.dayIndex(n) + off) % n + n) % n);
    }

    /** The calendar entry on or after today, moved on by off entries: [month, day, year|null, text, episode, kind]. */
    static JSONArray otdAt(Context c, int off) {
        try {
            if (otd == null) otd = new JSONArray(asset(c, "onthisday.json"));
            int n = otd.length(); if (n == 0) return null;
            Calendar now = Calendar.getInstance();
            int start = otdStart(otd, now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH));
            JSONArray r = new JSONArray(otd.getJSONArray(((start + off) % n + n) % n).toString());
            return r.put(3, L10n.INSTANCE.str(c, "otd", r.getString(3)));   // in the reader's language, as the page's
        } catch (Exception e) { return null; }
    }

    /** Index of the first calendar entry on or after month/day (wrapping to January after the last one). */
    static int otdStart(JSONArray a, int month, int day) {
        int key = month * 100 + day, n = a.length(), i = 0;
        try { while (i < n && a.getJSONArray(i).getInt(0) * 100 + a.getJSONArray(i).getInt(1) < key) i++; } catch (Exception e) { return 0; }
        return i == n ? 0 : i;
    }

    static boolean isToday(JSONArray r) {
        Calendar now = Calendar.getInstance();
        return r != null && r.optInt(0) == now.get(Calendar.MONTH) + 1 && r.optInt(1) == now.get(Calendar.DAY_OF_MONTH);
    }

    static String dayMonth(Context c, JSONArray r) {
        Calendar k = Calendar.getInstance(); k.set(Calendar.DAY_OF_MONTH, 1); k.set(Calendar.MONTH, r.optInt(0) - 1); k.set(Calendar.DAY_OF_MONTH, r.optInt(1));
        return new SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(loc(c), "dMMMM"), loc(c)).format(k.getTime());
    }

    static String otdBy(Context c, JSONArray r) {
        if (r == null || r.isNull(2)) return s(c, R.string.c_calendar);
        int y = r.optInt(2), ago = Calendar.getInstance().get(Calendar.YEAR) - y;
        String ad = String.format(L(c).getString(R.string.c_ad), y);
        return ago > 0 ? ad + " · " + L(c).getResources().getQuantityString(R.plurals.c_years_ago, ago, String.format(loc(c), "%,d", ago)) : ad;
    }

    static String otdHash(JSONArray r) {
        String ep = r == null ? "" : r.optString(4);
        return ep.matches("[a-z]{1,5}-[0-9]{1,3}") ? ep : "ref-otd";
    }

    /** The saints and feasts of today, or of the first day after it that has any (moved on by off days with the arrow). */
    static JSONObject saints(Context c) {
        try { if (saints == null) saints = new JSONObject(asset(c, "saints.json")); } catch (Exception e) { saints = new JSONObject(); }
        return saints;
    }

    /** The glossary: [[term, definition, episode], …], in the app's language when a translation is bundled. */
    private static String glossaryLang = "";
    static JSONArray glossary(Context c) {
        try {
            String l = L10n.INSTANCE.lang(c);
            if (glossary == null || !l.equals(glossaryLang)) {
                glossaryLang = l; String t = asset(c, "glossary_" + l + ".json");
                glossary = new JSONArray(t.length() > 0 ? t : asset(c, "glossary.json"));
            }
        } catch (Exception e) { glossary = new JSONArray(); }
        return glossary;
    }

    static final String[] TRAD = {"R", "B", "M", "A"};
    static final int[] TRAD_NAMES = {R.string.c_t_roman, R.string.c_t_byz, R.string.c_t_maronite, R.string.c_t_anglican};

    static String trads(Context c, String t) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < TRAD.length; i++) if (t.contains(TRAD[i])) b.append(b.length() > 0 ? " · " : "").append(s(c, TRAD_NAMES[i]));
        return b.toString();
    }

    static String safeHash(String h, String fallback) { return h != null && h.matches("[A-Za-z0-9~_-]{1,80}") ? h : fallback; }

    /* ---------------- Bible editions ---------------- */

    /* the editions a verse widget can show, by the app's own edition ids (tools/widget_verses.py bundles the text) */
    static final String[] EDS = {"web", "kjv", "dra", "lxx", "vul", "arb", "lxxg"};
    static final String[] ED_SHORT = {"WEB", "KJV", "DRA", "LXX", "VUL", "Van Dyck", "LXX-GR"};
    static final String[] ED_NAME = {"World English Bible", "King James Version", "Douay–Rheims", "Septuagint (Brenton)",
            "Latin Vulgate", "Arabic (Smith–Van Dyck)", "Greek Bible"};

    static int edIndex(String ed) {
        for (int i = 0; i < EDS.length; i++) if (EDS[i].equals(ed)) return i;
        return 0;
    }

    /* Editions the reader added from a file (Settings, "Bible editions from a file"). Their text is kept by the page, so the
       page sends the verses of the day in each of them (js/settings.js, HCCApp.setWidgetEditions), and they are merged into
       the "x" of each verse here: [{"id","short","name","x":{index: text},"xb":{index: book}}]. */
    static final String UED = "widget_editions.json";
    static long versesUser = -1;
    static List<String[]> userEds = new ArrayList<>();   // [id, short, name]

    static long userEdsTime(Context c) {
        java.io.File f = new java.io.File(c.getFilesDir(), UED);
        return f.exists() ? f.lastModified() + f.length() : 0;
    }

    static void addUserEds(Context c, JSONArray vs) {
        List<String[]> list = new ArrayList<>();
        try {
            java.io.File f = new java.io.File(c.getFilesDir(), UED);
            JSONArray a = f.exists() ? new JSONArray(readText(f)) : new JSONArray();
            for (int i = 0; i < a.length(); i++) {
                JSONObject e = a.getJSONObject(i);
                String id = e.optString("id");
                if (!id.matches("u[a-z0-9]{1,20}")) continue;
                list.add(new String[]{id, e.optString("short", id), e.optString("name", id)});
                JSONObject x = e.optJSONObject("x"), xb = e.optJSONObject("xb");
                for (int k = 0; x != null && k < vs.length(); k++) {
                    String t = x.optString(String.valueOf(k), "");
                    if (t.length() == 0) continue;
                    JSONObject v = vs.getJSONObject(k);
                    if (v.optJSONObject("x") == null) v.put("x", new JSONObject());
                    v.getJSONObject("x").put(id, t);
                    String b = xb == null ? "" : xb.optString(String.valueOf(k), "");
                    if (b.length() > 0) { if (v.optJSONObject("xb") == null) v.put("xb", new JSONObject()); v.getJSONObject("xb").put(id, b); }
                }
            }
        } catch (Exception e) { }
        userEds = list;
    }

    static String readText(java.io.File f) throws java.io.IOException {
        InputStream in = new java.io.FileInputStream(f);
        java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[16384]; int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        in.close();
        return b.toString("UTF-8");
    }

    /** Every edition a verse widget can show, built in and added from a file, as [id, short name, full name]. */
    static List<String[]> editions(Context c) {
        verses(c);
        List<String[]> out = new ArrayList<>();
        for (int i = 0; i < EDS.length; i++) out.add(new String[]{EDS[i], ED_SHORT[i], ED_NAME[i]});
        out.addAll(userEds);
        return out;
    }

    static String[] edInfo(String ed) {
        for (String[] u : userEds) if (u[0].equals(ed)) return u;
        int i = edIndex(ed);
        return new String[]{EDS[i], ED_SHORT[i], ED_NAME[i]};
    }

    static String edShort(String ed) { return edInfo(ed)[1]; }
    static String edName(String ed) { return edInfo(ed)[2]; }

    /** The edition, if the widgets can show it; otherwise the WEB. */
    static String edOk(Context c, String ed) {
        for (String[] e : editions(c)) if (e[0].equals(ed)) return ed;
        return "web";
    }

    /** The edition every widget shows unless it was given its own. */
    static String defEd(Context c) { return edOk(c, c.getSharedPreferences(WP, Context.MODE_PRIVATE).getString("ed_def", "web")); }

    /** Makes ed the widgets' edition: the default, and the edition of every placed widget. */
    static void setDefEd(Context c, String ed) {
        SharedPreferences.Editor e = c.getSharedPreferences(WP, Context.MODE_PRIVATE).edit().putString("ed_def", edOk(c, ed));
        for (int[] p : placed(c)) e.remove("e" + p[1]);
        e.apply();
        all(c);
    }

    /** Called by the page with the verses of the day in the editions added from a file. */
    static synchronized void setUserEds(Context c, String json) {
        try {
            new JSONArray(json);
            java.io.File f = new java.io.File(c.getFilesDir(), UED);
            if (json.equals("[]")) f.delete();
            else { java.io.FileOutputStream out = new java.io.FileOutputStream(f); out.write(json.getBytes("UTF-8")); out.close(); }
        } catch (Exception e) { return; }
        verses = null;
        all(c);
    }

    /** The edition the verse is shown in: the chosen one, or the WEB when that edition lacks the verse. */
    static String vEd(JSONObject v, String ed) {
        JSONObject x = v == null ? null : v.optJSONObject("x");
        return x != null && x.optString(ed, "").length() > 0 ? ed : "web";
    }

    static String vText(JSONObject v, String ed) {
        String e = vEd(v, ed);
        return "web".equals(e) ? v.optString("t") : v.optJSONObject("x").optString(e);
    }

    /** [chapter, first verse] in the edition's own numbering (the Greek and Latin number most psalms differently). */
    static int[] vNum(JSONObject v, String ed) {
        JSONObject xc = v.optJSONObject("xc");
        JSONArray n = xc == null ? null : xc.optJSONArray(vEd(v, ed));
        return n != null ? new int[]{n.optInt(0), n.optInt(1)} : new int[]{v.optInt("c"), v.optInt("v")};
    }

    /** "Psalms 23:1-3" in the edition's numbering. */
    static String vRef(JSONObject v, String ed) {
        String r = v.optString("r");
        int[] n = vNum(v, ed);
        if (n[0] == v.optInt("c") && n[1] == v.optInt("v")) return r;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(.*) \\d+:(\\d+)(?:-(\\d+))?$").matcher(r);
        if (!m.matches()) return r;
        int shift = n[1] - Integer.parseInt(m.group(2));
        return m.group(1) + " " + n[0] + ":" + n[1] + (m.group(3) == null ? "" : "-" + (Integer.parseInt(m.group(3)) + shift));
    }

    static String vBy(JSONObject v, String ed) { return vRef(v, ed) + " · " + edShort(vEd(v, ed)); }

    static String verseHash(JSONObject o) { return verseHash(o, "web"); }

    static String verseHash(JSONObject o, String ed) {
        if (o == null) return "bible";
        String e = vEd(o, ed); int[] n = vNum(o, ed);
        JSONObject xb = o.optJSONObject("xb");   // a book an added edition keeps under another code (Daniel with its additions)
        return "bible~" + e + "~" + (xb == null ? o.optString("b") : xb.optString(e, o.optString("b"))) + "~" + n[0] + "~" + n[1];
    }

    /* ---------------- per-widget options ---------------- */

    /* parts of a widget that can be hidden */
    static final int H_HEAD = 1, H_BY = 2, H_DATE = 4;
    /* the sections of the Today widget, in the order shown */
    static final int S_VERSE = 1, S_QUOTE = 2, S_OTD = 4, S_SAINT = 8, S_WORD = 16, S_DEFAULT = S_VERSE | S_QUOTE | S_OTD;
    static final int[] SECS = {S_VERSE, S_QUOTE, S_OTD, S_SAINT, S_WORD};

    static final class Opt {
        int theme, size, hide, secs = S_DEFAULT; boolean orig, buttons, priv, scroll = true; String ed = "web";
        Opt copy() {
            Opt o = new Opt(); o.theme = theme; o.size = size; o.orig = orig; o.buttons = buttons; o.priv = priv;
            o.hide = hide; o.secs = secs; o.scroll = scroll; o.ed = ed; return o;
        }
        boolean shows(int part) { return (hide & part) == 0; }
    }

    static boolean hasOrig(int kind) { return kind == VERSE || kind == VBIG || kind == TODAY; }
    static boolean hasEdition(int kind) { return kind == VERSE || kind == VBIG || kind == TODAY; }
    static boolean hasButtons(int kind) { return kind == QUOTE || kind == VERSE || kind == VBIG || kind == OTD || kind == SAINT || kind == WORD; }
    static boolean isPersonal(int kind) { return kind == CONT || kind == PLAN; }

    static Opt opt(Context c, int id, int kind) {
        SharedPreferences p = c.getSharedPreferences(WP, Context.MODE_PRIVATE);
        Opt o = new Opt();
        o.theme = Math.max(0, Math.min(THEMES.length - 1, p.getInt("t" + id, 0)));
        o.size = Math.max(0, Math.min(2, p.getInt("s" + id, kind == VBIG ? 2 : 1)));
        o.orig = p.getBoolean("o" + id, kind == VBIG || kind == TODAY);
        o.buttons = p.getBoolean("b" + id, true);
        o.priv = p.getBoolean("p" + id, false);
        o.hide = p.getInt("h" + id, 0);
        o.secs = p.getInt("ts" + id, S_DEFAULT);
        o.scroll = p.getBoolean("sc" + id, true);
        o.ed = edOk(c, p.getString("e" + id, defEd(c)));
        return o;
    }

    static void save(Context c, int id, Opt o) {
        c.getSharedPreferences(WP, Context.MODE_PRIVATE).edit().putInt("t" + id, o.theme).putInt("s" + id, o.size)
            .putBoolean("o" + id, o.orig).putBoolean("b" + id, o.buttons).putBoolean("p" + id, o.priv)
            .putInt("h" + id, o.hide).putInt("ts" + id, o.secs).putBoolean("sc" + id, o.scroll).putString("e" + id, o.ed).apply();
        /* a widget on the default edition follows it when the default changes */
        if (o.ed.equals(defEd(c))) c.getSharedPreferences(WP, Context.MODE_PRIVATE).edit().remove("e" + id).apply();
    }

    static void forget(Context c, int[] ids) {
        SharedPreferences.Editor e = c.getSharedPreferences(WP, Context.MODE_PRIVATE).edit();
        for (int id : ids) for (String k : new String[]{"t", "s", "o", "b", "p", "k", "kd", "h", "ts", "sc", "e"}) e.remove(k + id);
        e.apply();
    }

    /** How far the reader has stepped on with the arrow today (it goes back to today's item at midnight). */
    static int offset(Context c, int id) {
        SharedPreferences p = c.getSharedPreferences(WP, Context.MODE_PRIVATE);
        return p.getInt("kd" + id, -1) == Daily.dayIndex(100000) ? p.getInt("k" + id, 0) : 0;
    }

    static void setOffset(Context c, int id, int k) {
        c.getSharedPreferences(WP, Context.MODE_PRIVATE).edit().putInt("k" + id, k).putInt("kd" + id, Daily.dayIndex(100000)).apply();
    }

    static int kindOf(Context c, int id) {
        android.appwidget.AppWidgetProviderInfo i = AppWidgetManager.getInstance(c).getAppWidgetInfo(id);
        if (i == null || !c.getPackageName().equals(i.provider.getPackageName())) return -1;
        for (int k = 0; k < PROVIDERS.length; k++) if (PROVIDERS[k].getName().equals(i.provider.getClassName())) return k;
        return -1;
    }

    static boolean locked(AppWidgetManager m, int id) {
        Bundle b = m.getAppWidgetOptions(id);
        return b != null && b.getInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY, 0) == android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD;
    }

    /* ---------------- content ---------------- */

    static final class Content {
        String label = "", meta = "", text = "", orig = "", by = "", hash = "home", share = "", fathers = "";
        boolean nextable;
    }

    static Content content(Context c, int kind, int off, Opt o, boolean locked) {
        Content k = new Content();
        SharedPreferences p = c.getSharedPreferences(Daily.PREFS, Context.MODE_PRIVATE);
        if (kind == QUOTE) {
            JSONObject q = quoteAt(c, off);
            k.label = up(c, off == 0 ? R.string.c_quote : R.string.c_fathers); k.nextable = true;
            if (q == null) { k.text = s(c, R.string.c_load_quote); return k; }
            k.meta = q.optString("d"); k.text = "“" + q.optString("q") + "”"; k.by = "— " + Daily.cite(q);
            k.share = k.text + "\n— " + Daily.cite(q);
        } else if (kind == VERSE || kind == VBIG) {
            JSONObject v = verseAt(c, off);
            k.label = up(c, off == 0 ? R.string.c_verse : R.string.c_scripture); k.nextable = true;
            if (v == null) { k.text = s(c, R.string.c_load_verse); k.hash = "bible"; return k; }
            k.text = vText(v, o.ed); k.by = vBy(v, o.ed); k.hash = verseHash(v, o.ed); k.fathers = verseHash(v) + "~comm";
            if (o.orig) { k.orig = v.optString("o"); k.meta = s(c, "hbo".equals(v.optString("ol")) ? R.string.c_hebrew : R.string.c_greek); }
            k.share = k.text + "\n— " + vRef(v, o.ed) + " (" + edName(vEd(v, o.ed)) + ")";
        } else if (kind == OTD) {
            JSONArray r = otdAt(c, off); k.nextable = true; k.hash = "ref-otd";
            if (r == null) { k.label = up(c, R.string.c_otd); k.text = s(c, R.string.c_browse_year); return k; }
            boolean now = isToday(r);
            k.label = up(c, now ? R.string.c_otd : R.string.c_coming); k.meta = dayMonth(c, r).toUpperCase(loc(c));
            k.text = r.optString(3); k.by = otdBy(c, r); k.hash = otdHash(r);
            k.share = dayMonth(c, r) + (r.isNull(2) ? "" : ", " + r.optInt(2)) + ": " + r.optString(3);
        } else if (kind == SAINT) {
            k.nextable = true; k.hash = "ref-calendar";
            Calendar day = Calendar.getInstance(); day.add(Calendar.DAY_OF_MONTH, off);
            java.util.List<String[]> list = Feasts.on(saints(c), day);
            int tries = 0;
            while (list.isEmpty() && tries++ < 40) { day.add(Calendar.DAY_OF_MONTH, 1); list = Feasts.on(saints(c), day); }
            boolean now = tries == 0 && off == 0;
            k.label = up(c, now ? R.string.c_saint : R.string.c_coming);
            k.meta = new SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(loc(c), "dMMMM"), loc(c)).format(day.getTime()).toUpperCase(loc(c));
            if (list.isEmpty()) { k.text = s(c, R.string.c_browse_year); return k; }
            String[] first = list.get(0);
            for (String[] r : list) if (r[3].length() > 0) { first = r; break; }
            StringBuilder names = new StringBuilder(first[0]);
            /* a scrolling widget can list every saint of the day */
            for (String[] r : list) if (r != first && (o.scroll || names.length() < 90)) names.append("\n").append(r[0]);
            k.text = names.toString();
            k.by = first[2].length() > 0 ? first[2] : trads(c, first[1]);
            k.hash = safeHash(first[3], "ref-calendar");
            k.share = first[0] + (first[2].length() > 0 ? " — " + first[2] : "");
        } else if (kind == WORD) {
            JSONArray g = glossary(c); int n = g.length(); k.nextable = true; k.hash = "ref-glossary";
            k.label = up(c, off == 0 ? R.string.c_word : R.string.c_glossary);
            if (n == 0) { k.text = s(c, R.string.c_browse_year); return k; }
            JSONArray e = g.optJSONArray(((Daily.dayIndex(n) + off) % n + n) % n);
            if (e == null) return k;
            k.text = e.optString(0) + ": " + e.optString(1); k.by = s(c, R.string.c_glossary);
            k.share = e.optString(0) + ": " + e.optString(1);
            k.hash = safeHash(e.optString(2), "ref-glossary");
        } else if (kind == CONT) {
            String t = p.getString("pt", ""), sub = p.getString("ps", "");
            k.label = up(c, R.string.w_continue); k.hash = p.getString("ph", "home");
            if (locked && o.priv && t.length() > 0) { k.text = s(c, R.string.c_place_saved); k.by = s(c, R.string.c_unlock_continue); }
            else if (t.length() > 0) { k.text = t; k.by = sub; }
            else { k.text = s(c, R.string.c_start); k.by = s(c, R.string.c_start_sub); k.hash = "home"; }
        } else if (kind == PLAN) {
            String plan = p.getString("plan", ""), bplan = p.getString("bplan", "");
            String text = bplan.length() > 0 ? bplan + (plan.length() > 0 ? "\n" + plan : "") : plan;
            k.label = up(c, R.string.w_plan); k.hash = bplan.length() > 0 ? "bible" : "ref-plans";
            if (text.length() == 0) { k.text = s(c, R.string.c_no_plan); k.by = s(c, R.string.c_choose_plan); }
            else if (locked && o.priv) { k.text = s(c, R.string.c_plan_ready); k.by = s(c, R.string.c_unlock_read); }
            else { k.text = text; k.by = s(c, bplan.length() > 0 ? R.string.c_bible_plan : R.string.c_plan); }
        }
        return k;
    }

    /** One section of the Today widget (the date line is one too, with no label). */
    static final class Sec {
        String lbl = "", text = "", orig = "", by = "", hash = "home"; int lines = 3; boolean date;
    }

    static List<Sec> todaySecs(Context c, Opt o, boolean withAll) {
        List<Sec> out = new ArrayList<>();
        if (o.shows(H_DATE)) { Sec d = new Sec(); d.date = true; d.text = longDate(c, new Date()); d.lines = 1; out.add(d); }
        int n = 0;
        for (int sec : SECS) {
            if ((o.secs & sec) == 0) continue;
            if (!withAll && n >= 2) break;   // the medium size shows the first two sections
            Sec x = new Sec();
            if (sec == S_VERSE) {
                JSONObject vs = verse(c);
                x.lbl = up(c, R.string.c_verse_short); x.lines = 4; x.hash = verseHash(vs, o.ed);
                x.text = vs == null ? s(c, R.string.c_load_verse) : vText(vs, o.ed);
                x.by = vs == null ? "" : vBy(vs, o.ed);
                if (o.orig && vs != null) x.orig = vs.optString("o");
            } else if (sec == S_QUOTE) {
                JSONObject q = quoteAt(c, 0); if (q == null) continue;
                x.lbl = up(c, R.string.c_fathers); x.text = "“" + q.optString("q") + "”"; x.by = Daily.cite(q); x.hash = "home";
            } else if (sec == S_OTD) {
                JSONArray r = otdAt(c, 0); if (r == null) continue;
                x.lbl = isToday(r) ? up(c, R.string.c_otd) : up(c, R.string.c_coming) + " · " + dayMonth(c, r).toUpperCase(loc(c));
                x.text = r.optString(3); x.by = otdBy(c, r); x.hash = otdHash(r); x.lines = 2;
            } else {
                Content k = content(c, sec == S_SAINT ? SAINT : WORD, 0, o, false);
                x.lbl = k.label + (sec == S_SAINT && k.meta.length() > 0 && !k.label.equals(up(c, R.string.c_saint)) ? " · " + k.meta : "");
                x.text = k.text; x.by = sec == S_WORD ? "" : k.by; x.hash = k.hash;
            }
            out.add(x); n++;
        }
        if (out.isEmpty()) { Sec e = new Sec(); e.text = s(c, R.string.c_all_hidden); e.lines = 3; out.add(e); }
        return out;
    }

    /* ---------------- rendering ---------------- */

    /* request codes: sixteen per widget */
    static final int RQ_OPEN = 0, RQ_NEXT = 1, RQ_RESET = 2, RQ_SHARE = 3, RQ_SEC = 4, RQ_LIST = 12, RQ_FATHERS = 15;

    /** Where taps on widgets and notifications land: the native app in the Play build (native first), the page otherwise. */
    static final Class<?> HOME = BuildConfig.PLAY ? NativeActivity.class : MainActivity.class;

    static PendingIntent open(Context c, String hash, int req) {
        Intent i = new Intent(c, HOME).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        i.putExtra("hash", hash);
        i.setData(Uri.parse("hcc://open/" + req));
        return PendingIntent.getActivity(c, req, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Taps on the items of a scrolling widget: each item fills in its own "hash", so this one has to be mutable. */
    static PendingIntent template(Context c, int id) {
        Intent i = new Intent(c, HOME).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        i.setData(Uri.parse("hcc://list/" + id));
        return PendingIntent.getActivity(c, id * 16 + RQ_LIST, i,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0));
    }

    static PendingIntent action(Context c, String act, int id, int kind) {
        Intent i = new Intent(c, WidgetAction.class).setAction(act).putExtra("id", id).putExtra("kind", kind);
        i.setData(Uri.parse("hcc://widget/" + id + "/" + act));
        return PendingIntent.getBroadcast(c, id * 16 + (WidgetAction.NEXT.equals(act) ? RQ_NEXT : RQ_RESET), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static PendingIntent share(Context c, String text, int id) {
        Intent s = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
        Intent ch = Intent.createChooser(s, s(c, R.string.share)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, id * 16 + RQ_SHARE, ch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Text colour from a colour resource: from Android 12 the launcher resolves it, so Auto follows dark mode and wallpaper live. */
    static void color(Context c, RemoteViews v, int id, int res) {
        if (Build.VERSION.SDK_INT >= 31) v.setColor(id, "setTextColor", res);
        else v.setTextColor(id, c.getColor(res));
    }

    static float base(Opt o) { return o.size == 0 ? 14f : o.size == 2 ? 19f : 16f; }

    static void chrome(Context c, RemoteViews v, Opt o, String label, String meta) {
        int t = o.theme;
        v.setInt(android.R.id.background, "setBackgroundResource", BG[t]);
        v.setViewVisibility(R.id.w_head, o.shows(H_HEAD) ? View.VISIBLE : View.GONE);
        v.setImageViewResource(R.id.w_mark, IC_MARK[t]);
        v.setTextViewText(R.id.w_label, label); color(c, v, R.id.w_label, C_ACC[t]);
        v.setTextViewText(R.id.w_meta, meta); color(c, v, R.id.w_meta, C_SUB[t]);
        v.setViewVisibility(R.id.w_meta, meta.length() > 0 ? View.VISIBLE : View.GONE);
    }

    /** Puts the items in a widget's scrolling list: given directly from Android 12, through WidgetList before that. */
    static void list(Context c, RemoteViews v, int kind, int id, List<RemoteViews> items) {
        v.setPendingIntentTemplate(R.id.w_list, template(c, id));
        if (Build.VERSION.SDK_INT >= 31) {
            RemoteViews.RemoteCollectionItems.Builder b = new RemoteViews.RemoteCollectionItems.Builder().setViewTypeCount(2);
            for (int i = 0; i < items.size(); i++) b.addItem(i, items.get(i));
            v.setRemoteAdapter(R.id.w_list, b.build());
        } else {
            Intent i = new Intent(c, WidgetList.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).putExtra("kind", kind);
            i.setData(Uri.parse("hcc://list/" + id + "/" + kind));
            v.setRemoteAdapter(R.id.w_list, i);
        }
    }

    /** The items of a scrolling widget's list (WidgetList asks for them on Android 11 and older). */
    static List<RemoteViews> items(Context c, int kind, int id) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        Opt o = opt(c, id, kind);
        boolean locked = locked(m, id);
        if (kind == TODAY) return secViews(c, o, id, todaySecs(c, o, true), true);
        List<RemoteViews> out = new ArrayList<>();
        out.add(textItem(c, o, kind, content(c, kind, offset(c, id), o, locked)));
        return out;
    }

    /** The text of a scrolling single widget: the whole of it, with the original language under it. */
    static RemoteViews textItem(Context c, Opt o, int kind, Content k) {
        int t = o.theme;
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.w_item);
        float sz = base(o) + (kind == VBIG ? 2f : 0f) + (isPersonal(kind) ? 1f : 0f);
        v.setTextViewText(R.id.i_text, k.text); color(c, v, R.id.i_text, C_TEXT[t]);
        v.setTextViewTextSize(R.id.i_text, TypedValue.COMPLEX_UNIT_SP, sz);
        v.setTextViewText(R.id.i_orig, k.orig); color(c, v, R.id.i_orig, C_ACC2[t]);
        v.setTextViewTextSize(R.id.i_orig, TypedValue.COMPLEX_UNIT_SP, sz - 1f);
        v.setViewVisibility(R.id.i_orig, k.orig.length() > 0 ? View.VISIBLE : View.GONE);
        v.setOnClickFillInIntent(R.id.i_root, new Intent().putExtra("hash", k.hash));
        return v;
    }

    /** Today's sections as views: list items (inList) or views added to a fixed card. */
    static List<RemoteViews> secViews(Context c, Opt o, int id, List<Sec> secs, boolean inList) {
        int t = o.theme; float b = base(o) - 1f;
        List<RemoteViews> out = new ArrayList<>();
        for (int i = 0; i < secs.size(); i++) {
            Sec x = secs.get(i);
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.w_titem);
            v.setViewVisibility(R.id.ti_line, i > 0 ? View.VISIBLE : View.GONE);
            v.setInt(R.id.ti_line, "setBackgroundResource", LINE[t]);
            v.setTextViewText(R.id.ti_lbl, x.lbl); color(c, v, R.id.ti_lbl, C_ACC[t]);
            v.setViewVisibility(R.id.ti_lbl, x.lbl.length() > 0 ? View.VISIBLE : View.GONE);
            v.setTextViewText(R.id.ti_text, x.text); color(c, v, R.id.ti_text, C_TEXT[t]);
            v.setTextViewTextSize(R.id.ti_text, TypedValue.COMPLEX_UNIT_SP, x.date ? b + 7f : b);
            v.setInt(R.id.ti_text, "setMaxLines", x.date ? 1 : inList ? Integer.MAX_VALUE : x.lines);
            boolean orig = x.orig.length() > 0;
            v.setViewVisibility(R.id.ti_orig, orig ? View.VISIBLE : View.GONE);
            if (orig) {
                v.setTextViewText(R.id.ti_orig, x.orig); color(c, v, R.id.ti_orig, C_ACC2[t]);
                v.setTextViewTextSize(R.id.ti_orig, TypedValue.COMPLEX_UNIT_SP, b - 1f);
                v.setInt(R.id.ti_orig, "setMaxLines", inList ? Integer.MAX_VALUE : 2);
            }
            boolean by = x.by.length() > 0 && o.shows(H_BY);
            v.setViewVisibility(R.id.ti_by, by ? View.VISIBLE : View.GONE);
            if (by) { v.setTextViewText(R.id.ti_by, x.by); color(c, v, R.id.ti_by, C_SUB[t]); }
            if (inList) v.setOnClickFillInIntent(R.id.ti_root, new Intent().putExtra("hash", x.hash));
            else v.setOnClickPendingIntent(R.id.ti_root, open(c, x.hash, id * 16 + RQ_SEC + Math.min(i, 7)));
            out.add(v);
        }
        return out;
    }

    /** The widget for the launcher. */
    static RemoteViews build(Context c, int kind, int id, Opt o, boolean locked, boolean small) {
        return build(c, kind, id, o, locked, small, o.scroll);
    }

    /** The style screen's preview: never a scrolling list, which needs a widget host to fill it. */
    static RemoteViews preview(Context c, int kind, int id, Opt o, boolean locked) {
        return build(c, kind, id, o, locked, false, false);
    }

    static RemoteViews build(Context c, int kind, int id, Opt o, boolean locked, boolean small, boolean scroll) {
        if (kind == TODAY) return small ? buildSmallToday(c, id, o) : buildToday(c, id, o, true, scroll);
        int off = offset(c, id), t = o.theme;
        Content k = content(c, kind, off, o, locked);
        int req = id * 16;
        if (small) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.w_compact);
            chrome(c, v, o, k.label, "");
            v.setTextViewText(R.id.w_text, k.text); color(c, v, R.id.w_text, C_TEXT[t]);
            v.setTextViewTextSize(R.id.w_text, TypedValue.COMPLEX_UNIT_SP, base(o) - 2f);
            v.setOnClickPendingIntent(android.R.id.background, open(c, k.hash, req + RQ_OPEN));
            return v;
        }
        RemoteViews v = new RemoteViews(c.getPackageName(), scroll ? R.layout.w_list : R.layout.w_main);
        boolean back = k.nextable && off != 0;
        chrome(c, v, o, k.label, back ? "↺ " + s(c, R.string.c_back_today) : k.meta);
        if (back) v.setOnClickPendingIntent(R.id.w_meta, action(c, WidgetAction.RESET, id, kind));
        if (scroll) {
            List<RemoteViews> one = new ArrayList<>();
            one.add(textItem(c, o, kind, k));
            list(c, v, kind, id, one);
        } else {
            v.setTextViewText(R.id.w_text, k.text); color(c, v, R.id.w_text, C_TEXT[t]);
            float sz = base(o) + (kind == VBIG ? 2f : 0f) + (isPersonal(kind) ? 1f : 0f);
            v.setTextViewTextSize(R.id.w_text, TypedValue.COMPLEX_UNIT_SP, sz);
            v.setInt(R.id.w_text, "setMaxLines", kind == VBIG ? 7 : isPersonal(kind) ? 4 : 8);
            v.setTextViewText(R.id.w_orig, k.orig); color(c, v, R.id.w_orig, C_ACC2[t]);
            v.setTextViewTextSize(R.id.w_orig, TypedValue.COMPLEX_UNIT_SP, sz - 1f);
            v.setViewVisibility(R.id.w_orig, k.orig.length() > 0 ? View.VISIBLE : View.GONE);
        }
        boolean by = k.by.length() > 0 && o.shows(H_BY);
        v.setTextViewText(R.id.w_by, by ? k.by : ""); color(c, v, R.id.w_by, C_SUB[t]);
        v.setViewVisibility(R.id.w_by, by ? View.VISIBLE : View.INVISIBLE);
        boolean btn = o.buttons && hasButtons(kind);
        boolean nx = btn && k.nextable;
        v.setViewVisibility(R.id.w_next, nx ? View.VISIBLE : View.GONE);
        v.setInt(R.id.w_next, "setBackgroundResource", BTN[t]); v.setImageViewResource(R.id.w_next, IC_NEXT[t]);
        v.setOnClickPendingIntent(R.id.w_next, action(c, WidgetAction.NEXT, id, kind));
        /* sharing opens a chooser, which needs the phone unlocked: leave it off the lock screen */
        boolean sh = btn && !locked && k.share.length() > 0;
        v.setViewVisibility(R.id.w_share, sh ? View.VISIBLE : View.GONE);
        if (sh) { v.setInt(R.id.w_share, "setBackgroundResource", BTN[t]); v.setImageViewResource(R.id.w_share, IC_SHARE[t]); v.setOnClickPendingIntent(R.id.w_share, share(c, k.share, id)); }
        /* what the Fathers said about this verse: opens the verse with its commentary */
        boolean fa = btn && k.fathers.length() > 0;
        v.setViewVisibility(R.id.w_fathers, fa ? View.VISIBLE : View.GONE);
        if (fa) { v.setInt(R.id.w_fathers, "setBackgroundResource", BTN[t]); v.setImageViewResource(R.id.w_fathers, IC_FATHERS[t]); v.setOnClickPendingIntent(R.id.w_fathers, open(c, k.fathers, req + RQ_FATHERS)); }
        /* with the reference hidden and no buttons, the text gets the whole card */
        v.setViewVisibility(R.id.w_foot, by || nx || sh || fa ? View.VISIBLE : View.GONE);
        v.setOnClickPendingIntent(android.R.id.background, open(c, k.hash, req + RQ_OPEN));
        if (Build.VERSION.SDK_INT >= 31) v.setContentDescription(android.R.id.background, k.label + ". " + k.text + ". " + k.by);
        return v;
    }

    static RemoteViews buildSmallToday(Context c, int id, Opt o) {
        Opt q = o.copy(); q.orig = false;
        RemoteViews v = build(c, VERSE, id, q, true, true);
        v.setTextViewText(R.id.w_label, longDate(c, new Date()).toUpperCase(loc(c)));
        return v;
    }

    static RemoteViews buildToday(Context c, int id, Opt o, boolean full, boolean scroll) {
        Calendar now = Calendar.getInstance(); int hr = now.get(Calendar.HOUR_OF_DAY);
        String greet = up(c, hr < 5 ? R.string.c_night : hr < 12 ? R.string.c_morning : hr < 18 ? R.string.c_afternoon : R.string.c_evening);
        RemoteViews v;
        if (scroll) {
            v = new RemoteViews(c.getPackageName(), R.layout.w_list);
            chrome(c, v, o, greet, "");
            v.setViewVisibility(R.id.w_foot, View.GONE);
            list(c, v, TODAY, id, secViews(c, o, id, todaySecs(c, o, true), true));
        } else {
            v = new RemoteViews(c.getPackageName(), R.layout.w_today);
            chrome(c, v, o, greet, "");
            v.removeAllViews(R.id.t_body);
            for (RemoteViews s : secViews(c, o, id, todaySecs(c, o, full), false)) v.addView(R.id.t_body, s);
        }
        v.setOnClickPendingIntent(android.R.id.background, open(c, "home", id * 16 + RQ_OPEN));
        return v;
    }

    static String longDate(Context c, Date d) {
        return new SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(loc(c), "EEEEdMMMM"), loc(c)).format(d);
    }

    /** The views for one placed widget: a small and a full layout that the launcher picks between as it is resized. */
    static RemoteViews views(Context c, AppWidgetManager m, int kind, int id) {
        Opt o = opt(c, id, kind);
        Bundle b = m.getAppWidgetOptions(id);
        boolean locked = locked(m, id);
        if (Build.VERSION.SDK_INT >= 31) {
            Map<SizeF, RemoteViews> map = new HashMap<>();
            map.put(new SizeF(100f, 40f), build(c, kind, id, o, locked, true));
            if (kind == TODAY && !o.scroll) {
                map.put(new SizeF(200f, 170f), buildToday(c, id, o, false, false));
                map.put(new SizeF(200f, 300f), buildToday(c, id, o, true, false));
            } else {
                map.put(new SizeF(kind == TODAY ? 200f : 170f, kind == TODAY ? 170f : 100f), build(c, kind, id, o, locked, false));
            }
            return new RemoteViews(map);
        }
        int w = b == null ? 250 : b.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250);
        int h = b == null ? 110 : b.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110);
        if (kind == TODAY) return h < 170 || w < 200 ? build(c, kind, id, o, locked, true) : buildToday(c, id, o, o.scroll || h >= 300, o.scroll);
        return build(c, kind, id, o, locked, h < 100 || w < 170);
    }

    static void update(Context c, AppWidgetManager m, int kind, int id) {
        try {
            m.updateAppWidget(id, views(c, m, kind, id));
            /* Android 11 and older: the list asks WidgetList for its items again */
            if (Build.VERSION.SDK_INT < 31) m.notifyAppWidgetViewDataChanged(id, R.id.w_list);
        } catch (Exception e) { }
    }

    static void update(Context c, int id) {
        int kind = kindOf(c, id);
        if (kind >= 0) update(c, AppWidgetManager.getInstance(c), kind, id);
    }

    static void all(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (m == null) return;
        for (int k = 0; k < PROVIDERS.length; k++)
            for (int id : m.getAppWidgetIds(new ComponentName(c, PROVIDERS[k]))) update(c, m, k, id);
    }

    /** All placed widgets of this app, as [kind, id] pairs. */
    static List<int[]> placed(Context c) {
        List<int[]> out = new ArrayList<>();
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (m == null) return out;
        for (int k = 0; k < PROVIDERS.length; k++)
            for (int id : m.getAppWidgetIds(new ComponentName(c, PROVIDERS[k]))) out.add(new int[]{k, id});
        return out;
    }

    static boolean canPin(Context c) {
        if (Build.VERSION.SDK_INT < 26) return false;
        AppWidgetManager m = c.getSystemService(AppWidgetManager.class);
        return m != null && m.isRequestPinAppWidgetSupported();
    }

    static boolean pin(Context c, int kind) {
        if (!canPin(c) || kind < 0 || kind >= PROVIDERS.length) return false;
        return c.getSystemService(AppWidgetManager.class).requestPinAppWidget(new ComponentName(c, PROVIDERS[kind]), null, null);
    }

    static int kindByKey(String key) {
        for (int k = 0; k < KEYS.length; k++) if (KEYS[k].equals(key)) return k;
        return -1;
    }
}
