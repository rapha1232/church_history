package org.hcc.history;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The saints and feasts of a day, for the Saint of the day widget: the same reckoning as the app's calendar
 * (js/calendar.js, data/SAINTS.json, copied to assets/saints.json with links resolved by scripts/prepare_assets.py).
 * Fixed feasts: [month, day, name, traditions, note, link]. Movable: [base, offset, name, traditions, note, link],
 * base W (Western Easter), E (Orthodox Pascha), SUN ("month-nth-weekday"), ADV (first Sunday of Advent) or NEAR
 * ("month-day": the Sunday nearest that date). Coptic and Ethiopian feasts (alex): [month 1-13, day, name, traditions, note,
 * link, "J"] in the Alexandrian calendar, whose year begins on 29 August Julian (30 August before a Julian leap year).
 */
final class Feasts {
    private Feasts() {}

    /** Gregorian Easter (anonymous algorithm): {month 1-12, day}. */
    static int[] westernEaster(int y) {
        int a = y % 19, b = y / 100, c = y % 100, d = b / 4, e = b % 4, f = (b + 8) / 25, g = (b - f + 1) / 3,
            h = (19 * a + b - d - g + 15) % 30, i = c / 4, k = c % 4, l = (32 + 2 * e + 2 * i - h - k) % 7, m = (a + 11 * h + 22 * l) / 451,
            mo = (h + l - 7 * m + 114) / 31, da = ((h + l - 7 * m + 114) % 31) + 1;
        return new int[]{mo, da};
    }

    /** Orthodox Pascha (Meeus' Julian algorithm) as a Gregorian date. */
    static int[] orthodoxEaster(int y) {
        int a = y % 4, b = y % 7, c = y % 19, d = (19 * c + 15) % 30, e = (2 * a + 4 * b - d + 34) % 7,
            mo = (d + e + 114) / 31, da = ((d + e + 114) % 31) + 1;
        Calendar k = date(y, mo, da); k.add(Calendar.DAY_OF_MONTH, y / 100 - y / 400 - 2);
        return new int[]{k.get(Calendar.MONTH) + 1, k.get(Calendar.DAY_OF_MONTH)};
    }

    static Calendar date(int y, int m, int d) { Calendar k = Calendar.getInstance(); k.clear(); k.set(y, m - 1, d); return k; }

    static Calendar movable(int y, String base, Object off) {
        if ("W".equals(base) || "E".equals(base)) {
            int[] e = "W".equals(base) ? westernEaster(y) : orthodoxEaster(y);
            Calendar k = date(y, e[0], e[1]); k.add(Calendar.DAY_OF_MONTH, ((Number) off).intValue()); return k;
        }
        if ("ADV".equals(base)) {
            Calendar k = date(y, 12, 25); int back = k.get(Calendar.DAY_OF_WEEK) - 1; if (back == 0) back = 7;
            k.add(Calendar.DAY_OF_MONTH, -back - 21 + ((Number) off).intValue()); return k;
        }
        String[] p = String.valueOf(off).split("-");
        if ("NEAR".equals(base)) {   // "8-15": the Sunday nearest 15 August
            Calendar k = date(y, Integer.parseInt(p[0]), Integer.parseInt(p[1])); int w = k.get(Calendar.DAY_OF_WEEK) - 1;
            k.add(Calendar.DAY_OF_MONTH, w <= 3 ? -w : 7 - w); return k;
        }
        // "5-1-1": first Sunday of May
        Calendar k = date(y, Integer.parseInt(p[0]), 1);
        k.add(Calendar.DAY_OF_MONTH, (8 - k.get(Calendar.DAY_OF_WEEK)) % 7 + 7 * (Integer.parseInt(p[1]) - 1));
        return k;
    }

    /** The civil date of an Alexandrian (Coptic, Ethiopian) date in the year that begins in August/September of g. */
    static Calendar alex(int g, int month, int day, boolean julian) {
        boolean late = (g + 1) % 4 == 0;
        Calendar k = date(g, 8, (late ? 30 : 29) + g / 100 - g / 400 - 2);
        k.add(Calendar.DAY_OF_MONTH, (month - 1) * 30 + day - 1 - (julian && late ? 1 : 0));
        return k;
    }

    /** Entries for a day: [name, traditions, note, link] */
    static List<String[]> on(JSONObject s, Calendar day) {
        List<String[]> out = new ArrayList<>();
        if (s == null) return out;
        int y = day.get(Calendar.YEAR), m = day.get(Calendar.MONTH) + 1, d = day.get(Calendar.DAY_OF_MONTH);
        JSONArray f = s.optJSONArray("fixed"), mv = s.optJSONArray("movable"), al = s.optJSONArray("alex");
        for (int i = 0; f != null && i < f.length(); i++) {
            JSONArray r = f.optJSONArray(i);
            if (r != null && r.optInt(0) == m && r.optInt(1) == d) out.add(new String[]{r.optString(2), r.optString(3), r.optString(4), r.optString(5)});
        }
        for (int i = 0; mv != null && i < mv.length(); i++) {
            JSONArray r = mv.optJSONArray(i);
            if (r == null) continue;
            try {
                Calendar k = movable(y, r.optString(0), r.get(1));
                if (k.get(Calendar.MONTH) + 1 == m && k.get(Calendar.DAY_OF_MONTH) == d) out.add(new String[]{r.optString(2), r.optString(3), r.optString(4), r.optString(5)});
            } catch (Exception e) { }
        }
        for (int i = 0; al != null && i < al.length(); i++) {
            JSONArray r = al.optJSONArray(i);
            if (r == null) continue;
            for (int g = y - 1; g <= y; g++) {
                Calendar k = alex(g, r.optInt(0), r.optInt(1), "J".equals(r.optString(6)));
                if (k.get(Calendar.YEAR) == y && k.get(Calendar.MONTH) + 1 == m && k.get(Calendar.DAY_OF_MONTH) == d)
                    out.add(new String[]{r.optString(2), r.optString(3), r.optString(4), r.optString(5)});
            }
        }
        return out;
    }

    /** The Byzantine fixed feasts as the Old-calendar churches keep them: the Julian date, 13 days behind from 1901 to 2099. */
    static List<String[]> oldStyle(JSONObject s, Calendar day) {
        List<String[]> out = new ArrayList<>();
        JSONArray f = s == null ? null : s.optJSONArray("fixed");
        if (f == null) return out;
        int y = day.get(Calendar.YEAR);
        Calendar j = (Calendar) day.clone(); j.add(Calendar.DAY_OF_MONTH, -(y / 100 - y / 400 - 2));
        int m = j.get(Calendar.MONTH) + 1, d = j.get(Calendar.DAY_OF_MONTH);
        for (int i = 0; i < f.length(); i++) {
            JSONArray r = f.optJSONArray(i);
            if (r != null && r.optInt(0) == m && r.optInt(1) == d && r.optString(3).contains("B")) out.add(new String[]{r.optString(2), "J", r.optString(4), r.optString(5)});
        }
        return out;
    }
}
