package org.hcc.history

import org.junit.Assert.assertEquals
import org.junit.Test

class UpdaterTest {
    @Test fun tagsBecomeVersionCodes() {
        assertEquals(1800000, Updater.codeOf("v18"))
        assertEquals(1800100, Updater.codeOf("v18.1"))
        assertEquals(1900000, Updater.codeOf("19"))
        assertEquals(1901203, Updater.codeOf("V19.12.3"))
        assertEquals(16800102, Updater.codeOf("v168.1.2-test.7"))
        assertEquals(-1, Updater.codeOf("latest"))
    }

    @Test fun newerTagsSortHigher() {
        assert(Updater.codeOf("v19.1") > Updater.codeOf("v19"))
        assert(Updater.codeOf("v20") > Updater.codeOf("v19.9"))
        assert(Updater.codeOf("v168.1.0") > Updater.codeOf("v168.0.99"))
        assert(Updater.codeOf("v169.0.0") > Updater.codeOf("v168.999.99"))
    }
}
