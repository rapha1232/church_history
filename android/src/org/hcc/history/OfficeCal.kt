package org.hcc.history

import org.json.JSONArray
import org.json.JSONObject

/**
 * The calendar of the Daily Office, ported line for line from js/office.js (where, lookup, collectFor and the seasons of
 * the Breviary hours). Dates are days since 1970-01-01, so there are no time zones or daylight saving to get wrong.
 * OfficeTest.kt checks every day of 2025 to 2028 against what office.js itself says (scripts/office_golden.js).
 */
object OfficeCal {
    val DOW = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    private val MONS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val MONTHS = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    private val ORD = listOf("First", "Second", "Third", "Fourth", "Fifth", "Sixth", "Seventh", "Eighth")

    /** Days since 1970-01-01 for a civil date (m 1..12), and back (H. Hinnant's algorithms). */
    fun day(y: Int, m: Int, d: Int): Int {
        val yy = if (m <= 2) y - 1 else y; val era = Math.floorDiv(yy, 400); val yoe = yy - era * 400
        val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1
        return era * 146097 + yoe * 365 + yoe / 4 - yoe / 100 + doy - 719468
    }
    fun ymd(n: Int): IntArray {
        val z = n + 719468; val era = Math.floorDiv(z, 146097); val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365; val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153; val d = doy - (153 * mp + 2) / 5 + 1; val m = if (mp < 10) mp + 3 else mp - 9
        return intArrayOf(yoe + era * 400 + (if (m <= 2) 1 else 0), m, d)
    }
    fun dow(n: Int) = Math.floorMod(n + 4, 7)
    fun today(): Int = java.util.Calendar.getInstance().let { day(it.get(java.util.Calendar.YEAR), it.get(java.util.Calendar.MONTH) + 1, it.get(java.util.Calendar.DAY_OF_MONTH)) }
    fun easter(y: Int): Int {
        val a = y % 19; val b = y / 100; val c = y % 100; val d = b / 4; val e = b % 4; val f = (b + 8) / 25; val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30; val i = c / 4; val k = c % 4; val l = (32 + 2 * e + 2 * i - h - k) % 7; val m = (a + 11 * h + 22 * l) / 451
        return day(y, (h + l - 7 * m + 114) / 31, (h + l - 7 * m + 114) % 31 + 1)
    }
    fun advent1(y: Int): Int { val x = day(y, 12, 25); val back = if (dow(x) == 0) 7 else dow(x); return x - back - 21 }

    class Where(val d: Int, val yr: String, val E: Int, val a1: Int, val ep1: Int, val pent: Int, val trin: Int, val ash: Int,
                val key: String, val dow: String, val dayKey: String, val week: String, val proper: Int)

    /** Where a date falls in the Prayer Book year. */
    fun where(d: Int): Where {
        val (y, m, dd) = ymd(d).let { Triple(it[0], it[1], it[2]) }
        val a1 = advent1(y); val start = if (d >= a1) y else y - 1; val yr = if ((start + 1) % 2 == 1) "y1" else "y2"
        val E = if (d < a1) easter(y) else easter(y + 1); val by = if (d < a1) y else y + 1
        val key = MONS[m - 1] + " " + dd; val dw = DOW[dow(d)]; var dayKey = dw; var proper = 0
        val jan6 = day(by, 1, 6); val ep1 = jan6 + 7 - dow(jan6); val ash = E - 46; val lastEp = E - 49; val pent = E + 49; val trin = E + 56
        val week: String = when {
            d >= a1 && !(m == 12 && dd >= 24) -> "Week of " + ((d - a1) / 7 + 1) + " Advent"
            (m == 12 && dd >= 24) || (m == 1 && d < ep1) -> {
                dayKey = key
                val w = if (m == 12 && dd == 24) "Week of 4 Advent" else if (m == 1 && dd >= 6) "The Epiphany and Following" else "Christmas Day and Following"
                if (dow(d) == 0 && w == "Christmas Day and Following") dayKey = "Sunday"; w
            }
            d < lastEp -> "Week of " + ((d - ep1) / 7 + 1) + " Epiphany"
            d < ash -> "Week of Last Epiphany"
            d < E - 42 -> "Ash Wednesday and Following"
            d < E - 7 -> "Week of " + ((d - (E - 42)) / 7 + 1) + " Lent"
            d < E -> "Holy Week"
            d < E + 7 -> "Easter Week"
            d < pent -> "Week of " + ((d - E) / 7 + 1) + " Easter"
            d == pent -> "Pentecost"
            else -> {
                // Proper N: the week of the Sunday closest to 11 May + 7(N−1)
                val may11 = day(y, 5, 11); var s0 = may11 - dow(may11); if (dow(may11) > 3) s0 += 7
                proper = maxOf(1, minOf(29, Math.round((d - dow(d) - s0) / 7.0).toInt() + 1))
                if (d == trin) "__trinity" else if (d == trin - 1) "__trinityeve" else "Proper $proper"
            }
        }
        return Where(d, yr, E, a1, ep1, pent, trin, ash, key, dw, dayKey, week, proper)
    }

    class Lookup(val yr: String, val week: String, val hit: JSONObject?, val holy: JSONObject?)
    /** The lectionary entry for a date (site/bible/lect.js). */
    fun lookup(d: Int, lect: JSONObject): Lookup {
        val w = where(d); val list = lect.optJSONArray(w.yr)?.let { a -> (0 until a.length()).map(a::getJSONObject) } ?: emptyList()
        var hit: JSONObject? = null
        if (w.week == "__trinity" || w.week == "__trinityeve") hit = list.firstOrNull { "Trinity" in it.optString("title") && it.optString("day") == (if (w.week == "__trinity") "Sunday" else "Saturday") }
        if (hit == null) hit = list.firstOrNull { it.optString("week") == w.week && it.optString("day") == w.dayKey }
        if (hit == null && w.dayKey != w.dow) hit = list.firstOrNull { it.optString("week") == w.week && it.optString("day") == w.dow }
        val holy = lect.optJSONArray("hd")?.let { a -> (0 until a.length()).map(a::getJSONObject) }?.firstOrNull { it.optString("day") == w.key }
        return Lookup(if (w.yr == "y1") "Year One" else "Year Two", when (w.week) { "__trinity" -> "Trinity Sunday"; "__trinityeve" -> "Eve of Trinity Sunday"; else -> w.week }, hit, holy)
    }

    private val LORD = setOf("Jan 1", "Feb 2", "Aug 6")
    private fun keys(C: JSONObject) = C.keys().asSequence().toList()
    private fun holyKey(C: JSONObject, d: Int): String? { val x = ymd(d); val tail = " " + MONTHS[x[1] - 1] + " " + x[2]; return keys(C).firstOrNull { it.endsWith(tail) && !Regex("Independence|Thanksgiving|^Proper").containsMatchIn(it) } }
    private fun find(C: JSONObject, t: String) = keys(C).firstOrNull { it.startsWith(t) }

    class Collect(val title: String, val holy: Boolean, val moved: String? = null, val also: String? = null)
    /** The title of the collect of the day, as it begins in the Prayer Book. */
    fun collectFor(d: Int, C: JSONObject): Collect {
        val w = where(d); val x = d; val wk = w.week; val num = Regex("\\d+").find(wk)?.value?.toInt() ?: 0
        val hk = holyKey(C, x); val inHoly = wk == "Holy Week" || wk == "Easter Week" || x == w.E - 46
        if (hk != null && !inHoly && (dow(x) != 0 || w.key in LORD)) return Collect(hk, true)
        val moved = if (hk != null && inHoly) hk else null; val also = if (hk != null && !inHoly && dow(x) == 0) hk else null
        val t: String? = when {
            wk.endsWith("Advent") -> ORD[num - 1] + " Sunday of Advent"
            wk == "Christmas Day and Following" -> {
                val m = ymd(x)[1]; val xmas = day(if (m == 1) ymd(x)[0] - 1 else ymd(x)[0], 12, 25); val s1 = xmas + 7 - dow(xmas); val s2 = (s1 + 7).takeIf { ymd(it)[2] <= 5 }
                if (x == xmas) "The Nativity of Our Lord" else if (s2 != null && x >= s2) "Second Sunday after Christmas Day" else if (x >= s1) "First Sunday after Christmas Day" else "The Nativity of Our Lord"
            }
            wk == "The Epiphany and Following" -> "The Epiphany"
            wk.endsWith("Epiphany") && num > 0 -> ORD[num - 1] + " Sunday after the Epiphany"
            wk == "Week of Last Epiphany" -> "Last Sunday after the Epiphany"
            wk == "Ash Wednesday and Following" -> "Ash Wednesday"
            wk.endsWith("Lent") -> ORD[num - 1] + " Sunday in Lent"
            wk == "Holy Week" -> listOf("Sunday of the Passion", "Monday in Holy Week", "Tuesday in Holy Week", "Wednesday in Holy Week", "Maundy Thursday", "Good Friday", "Holy Saturday")[dow(x)]
            wk == "Easter Week" -> if (dow(x) == 0) "Easter Day" else w.dow + " in Easter Week"
            wk.endsWith("Easter") -> if (x >= w.E + 39 && x < w.E + 42) "Ascension Day" else ORD[num - 1] + " Sunday of Easter"
            wk == "Pentecost" -> "The Day of Pentecost"
            wk == "__trinity" -> "First Sunday after Pentecost"
            w.proper > 0 -> "Proper " + w.proper + " "
            else -> null
        }
        return Collect(t?.let { find(C, it) ?: it } ?: "", false, moved, also)
    }
    fun inLent(d: Int) = where(d).let { d >= it.ash && d < it.E }
    fun eastertide(d: Int) = where(d).let { d >= it.E && d <= it.pent }

    /** The suggested canticles at Morning Prayer (BCP p. 144): after the first and the second reading. */
    fun mpCanticles(d: Int, feast: Boolean): List<Int> {
        if (feast) return listOf(16, 21)
        val w = where(d); val dw = dow(d); val adv = w.week.endsWith("Advent"); val lent = inLent(d)
        val T = listOf(listOf(16, 21), listOf(9, 19), listOf(13, 18), listOf(11, 16), listOf(8, 20), listOf(10, 18), listOf(12, 19))[dw].toMutableList()
        if (dw == 0) { if (adv) { T[0] = 11; T[1] = 16 } else if (lent) { T[0] = 14; T[1] = 16 } else if (eastertide(d)) T[0] = 8 }
        if ((dw == 3 || dw == 5) && lent) T[0] = 14
        if (dw == 4 && (adv || lent)) T[1] = 19
        return T
    }
    private val INCARN = setOf("Jan 1", "Feb 2", "Mar 25"); private val SHOWN = setOf("Aug 6", "Sep 14")
    fun holyKind(d: Int, C: JSONObject): String { val w = where(d); if (!collectFor(d, C).holy) return ""; return if (w.key in INCARN) "incarnation" else if (w.key in SHOWN) "shown" else "saint" }
    fun mpSeason(d: Int, kind: String): String {
        val wk = where(d).week
        return when {
            kind == "saint" -> "All Saints and other Major Saints’ Days"
            wk == "__trinity" -> "Trinity Sunday"
            wk.endsWith("Advent") -> "Advent"
            wk == "Christmas Day and Following" -> "Christmas"
            wk == "The Epiphany and Following" || wk.endsWith("Epiphany") -> "Epiphany"
            wk == "Holy Week" -> "Holy Week"
            inLent(d) -> "Lent"
            eastertide(d) -> "Easter Season"
            else -> "At any Time"
        }
    }
    fun mpAntiphon(d: Int, kind: String): Int {
        val w = where(d); val (_, m, n) = ymd(d).let { Triple(it[0], it[1], it[2]) }
        return when {
            kind == "shown" -> 2; kind == "incarnation" -> 11; kind == "saint" -> 12
            (m == 12 && n >= 25) || (m == 1 && n <= 5) -> 1
            w.week.endsWith("Advent") -> 0
            m == 1 && n >= 6 && d <= w.ep1 -> 2
            inLent(d) -> 3
            d == w.pent -> 6
            w.week == "__trinity" -> 7
            d >= w.E && d < w.E + 39 -> 4
            d >= w.E + 39 && d < w.pent -> 5
            else -> 8 + Math.floorMod(d, 3)
        }
    }
    val MPWEEK = listOf("Sundays", "the Renewal of Life", "Peace", "Grace", "Guidance", "Fridays", "Saturdays")

    // the seasons of the Breviary hours, as maps so that a "when" item names its condition (office.js rcSeason ... lhPrime)
    private fun ctx(d: Int) = ymd(d)[0].let { y -> Triple(y, easter(y), advent1(y)) }
    private fun firstSun(n: Int): Int { var x = n; while (dow(x) != 0) x++; return x }

    fun rcSeason(d: Int): Map<String, Any> {
        val (y, E, a1) = ctx(d); val at = { n: Int -> E + n }; val t = d
        val feb2 = day(y, 2, 2); val dec24 = day(y, 12, 24); val satAdv = a1 - 1
        val bvm = if (t >= satAdv || t < feb2) (if (t >= dec24 || t < feb2) "almax" else "alma") else if (t < at(-3)) "ave" else if (t < at(-1)) "" else if (t < at(55)) "regina" else "salve"
        return mapOf("paschal" to (t >= at(-1) && t < at(55)), "septua" to (t >= at(-64) && t < at(-1)), "eastertide" to (t >= at(6) && t < at(55)), "holy" to (t >= at(-3) && t < at(6)), "bvm" to bvm)
    }
    fun lhSeason(d: Int): Map<String, Any> {
        val (y, E, a1) = ctx(d); val at = { n: Int -> E + n }; val t = d
        val ep1 = firstSun(day(y, 1, 7)); val sun = dow(d) == 0; val holy = t >= at(-3) && t < at(7); val pasch = t >= at(7) && t < at(56)
        val r = mutableMapOf<String, Any>("ant" to "", "cap" to "", "resp" to false, "holy" to holy, "paschal" to (t >= at(0) && t < at(56)), "septua" to (t >= at(-63) && t < at(-2)))
        if (holy) return r
        if (sun) {
            if ((t >= ep1 + 7 && t < at(-63)) || (t >= at(70) && t < a1)) { r["ant"] = "sun"; r["cap"] = "sun" }
            else if (t >= at(-63) && t < at(-42)) r["resp"] = true
            else if (pasch) r["ant"] = "pasch"
            return r
        }
        val k = if (pasch) "pasch" else if (t >= at(-14) && t < at(-3)) "passion" else if (t >= at(-46) && t < at(-14)) "lent" else if (t >= a1 && t < day(y, 12, 25)) "advent" else "week"
        r["ant"] = k; r["cap"] = k
        return r
    }
    fun rvSeason(d: Int): Map<String, Any> {
        val (y, E, a1) = ctx(d); val at = { n: Int -> E + n }; val t = d; val dw = dow(d); val sat = dw == 6
        val ep = day(y, 1, 14); val cc = t >= at(59) && t < at(68); val year = t >= ep && t < at(-63) || t >= at(57) && t < a1 && !cc
        val satYear = t >= ep && t < at(-64) || t >= at(57) && t < a1 - 1 && !cc
        val septua = t >= at(-63) && t < at(-46); val advent = t >= a1 && t < day(y, 12, 25); val lent = t >= at(-46) && t < at(-3)
        val paschal = t >= at(7) && t < at(56); val sep = t >= at(-63) && t < at(-2)
        val cap = if (sat) satYear else year; val crossp = t >= at(8) && t <= at(37); val candle = t >= ep && t < day(y, 2, 2)
        return mapOf("holy" to (t >= at(-3) && t < at(7)), "paschal" to paschal, "septua" to sep, "notpaschal" to !paschal, "notsepta" to !sep,
            "cap" to cap, "hymn" to (cap || (if (sat) t >= at(-64) && t < at(-50) else septua)), "mag" to (if (sat) t >= ep && t < at(-64) else dw > 0 && year),
            "preces" to (dw in 1..5 && (advent || lent)), "crossp" to crossp, "cross" to (dw in 1..5 && !paschal && !advent), "notcross" to !crossp,
            "candle" to candle, "notcandle" to !candle)
    }
    fun rlSeason(d: Int): Map<String, Any> {
        val (y, E, a1) = ctx(d); val at = { n: Int -> E + n }; val t = d; val dw = dow(d); val sun = dw == 0
        val ep = day(y, 1, 14); val cc = t >= at(59) && t < at(68); val advent = t >= a1 && t < day(y, 12, 25); val lent = t >= at(-46) && t < at(-3)
        val oct = firstSun(day(y, 10, 1)); val paschal = t >= at(7) && t < at(56); val sep = t >= at(-63) && t < at(-2)
        val r = mutableMapOf<String, Any>("holy" to (t >= at(-3) && t < at(7)), "paschal" to paschal, "septua" to sep, "notsepta" to !sep, "sunPs" to (sun || paschal))
        val hymn = !cc && (t >= ep && t < at(-42) || t >= at(57) && t < a1)
        if (sun) {
            val av = !cc && (t >= ep && t < at(-63) || t >= at(57) && t < a1); r["ant"] = av; r["v"] = av
            r["cap"] = !cc && (t >= ep && t < at(-63) || t >= at(70) && t < a1)
            r["hymn"] = hymn; r["summer"] = hymn && t >= at(57) && t < oct; r["ben"] = false
            r["lent"] = t >= at(-63) && t <= at(-7)
        } else {
            r["ant"] = !paschal; r["cap"] = hymn; r["hymn"] = hymn; r["v"] = hymn
            r["ben"] = !cc && (t >= ep && t < at(-46) || t >= at(57) && t < a1)
        }
        r["preces"] = !sun && (advent || lent); r["cross"] = !sun && !paschal && !advent; r["crossp"] = t >= at(8) && t <= at(38)
        val candle = t >= ep && t < day(y, 2, 2); r["candle"] = candle; r["notcandle"] = !candle
        val feb2 = day(y, 2, 2)
        val bvm = if (t >= a1 || t <= feb2) "alma" else if (t < at(-3)) "ave" else if (t < at(0)) "" else if (t <= at(55)) "regina" else "salve"
        r["bvm"] = bvm; r["almax"] = bvm == "alma" && (t >= day(y, 12, 25) || t <= feb2)
        return r
    }
    fun mmSeason(d: Int): Map<String, Any> {
        val (y, E, a1) = ctx(d); val at = { n: Int -> E + n }; val t = d; val sun = dow(d) == 0
        val ep = day(y, 1, 14); val cc = t >= at(59) && t < at(68); val advent = t >= a1 && t < day(y, 12, 25)
        val oct = firstSun(day(y, 10, 1)); val paschal = t >= at(7) && t < at(56); val sep = t >= at(-63) && t < at(-2)
        val r = mutableMapOf<String, Any>("holy" to (t >= at(-3) && t < at(7)), "paschal" to paschal, "septua" to sep, "notsepta" to !sep)
        val lent = t >= at(-46) && t < at(-14); val passion = t >= at(-14) && t < at(-3)
        r["vk"] = if (advent) "advent" else if (paschal) "pasch" else if (passion) "passion" else if (lent) "lent" else "year"
        if (sun) {
            r["inv"] = !cc && (t >= ep && t < at(-63) || t >= at(57) && t < a1)
            val hymn = !cc && (t >= ep && t < at(-42) || t >= at(57) && t < a1); r["hymn"] = hymn; r["summer"] = hymn && t >= at(57) && t < oct
            r["ant"] = if (advent) "advent" else if (paschal) "pasch" else "year"
            r["te"] = !advent && !(t >= at(-63) && t < at(0))
        } else {
            val ih = !cc && (t >= ep && t < at(-14) || t >= at(57) && t < a1); r["inv"] = ih; r["hymn"] = ih
            r["ant"] = if (paschal) "pasch" else "year"
            r["te"] = paschal && t != at(36)
        }
        return r
    }
    fun lhPrime(d: Int): Map<String, Any> {
        val (y, E, a1) = ctx(d); val at = { n: Int -> E + n }; val t = d; val z = lhSeason(d); val dw = dow(d)
        val pasch = t >= at(0) && t < at(56); val sun = dw == 0 || pasch; val sep = z["septua"] == true
        val o = mutableMapOf<String, Any>("sun" to sun, "week" to !sun, "paschal" to pasch, "notpaschal" to !pasch, "septua" to sep, "notsepta" to !sep, "holy" to z.getValue("holy"))
        if (dw == 0 && !pasch) { if (t >= at(-63) && t < at(0)) o["ps92"] = true else o["ps117"] = true }
        if (!sun && dw < 6) o[listOf("", "mon", "tue", "wed", "thu", "fri")[dw]] = true
        o["creed"] = dw == 0 && t != at(0) && t != at(49)
        val ak = if (pasch) "pasch" else if (dw == 0) (if (z["ant"] == "sun") "sun" else "") else z["ant"] as String
        o["ant_" + ak.ifEmpty { "proper" }] = true
        o["rp_" + (if (t >= at(7) && t < at(39)) "pasch" else if (t >= at(39) && t < at(49)) "asc" else if (t >= at(49) && t < at(56)) "pent" else "base")] = true
        val oct = day(y, 1, 13)
        val l = if (t > oct && t < at(-42) || t > at(56) && t < a1) "l1" else if (t >= a1 && t < day(y, 12, 24)) "l2" else if (t >= at(-42) && t < at(-14)) "l3" else if (t >= at(-14) && t < at(-3)) "l4" else if (t >= at(0) && t < at(39)) "l5" else "lnone"
        o[l] = true
        return o
    }
}
