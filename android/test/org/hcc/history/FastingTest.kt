package org.hcc.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FastingTest {
    private fun f(t: Char, y: Int, m: Int, d: Int) = Fasting.on(t, OfficeCal.day(y, m, d))?.first
    // Western Easter 5 April 2026, Orthodox Pascha 12 April 2026
    @Test fun ashWednesday() = assertEquals("Fast and abstinence", f('R', 2026, 2, 18))
    @Test fun lentFriday() = assertEquals("Abstinence from meat", f('R', 2026, 3, 6))
    @Test fun fridayPenance() = assertEquals("Friday penance", f('R', 2026, 5, 1))
    @Test fun easterOctaveFriday() = assertNull(f('R', 2026, 4, 10))
    @Test fun emberAfterHolyCross() = assertEquals("Ember day", f('R', 2026, 9, 16))
    @Test fun ashMonday() = assertEquals("Fast and abstinence", f('M', 2026, 2, 16))
    @Test fun anglicanFriday() = assertEquals("Day of discipline and self-denial", f('A', 2026, 7, 3))
    @Test fun anglicanChristmasFriday() = assertNull(f('A', 2027, 1, 1))
    @Test fun cleanMonday() = assertEquals("Great Lent", f('B', 2026, 2, 23))
    @Test fun brightWeek() = assertEquals("Fast-free week", f('B', 2026, 4, 15))
    @Test fun dormition() = assertEquals("Dormition fast", f('B', 2026, 8, 10))
    @Test fun newCalendarChristmas() = assertEquals("Fast-free", f('B', 2026, 12, 25))
    // the Old calendar: 25 December civil is 12 December Julian, in the Nativity Fast; 7 January is its Christmas
    @Test fun oldCalendarAdvent() = assertEquals("Nativity fast", f('J', 2026, 12, 25))
    @Test fun oldCalendarChristmas() = assertEquals("Fast-free", f('J', 2027, 1, 7))
    @Test fun oldCalendarDormition() = assertEquals("Dormition fast", f('J', 2026, 8, 20))
    @Test fun copticVirgin() = assertEquals("Fast of the Virgin", f('C', 2026, 8, 10))
    @Test fun copticParamoun() = assertEquals("Paramoun", f('C', 2027, 1, 6))
    @Test fun copticFiftyDays() = assertNull(f('C', 2026, 5, 1))
    @Test fun protestantNone() = assertNull(f('P', 2026, 2, 18))
}
