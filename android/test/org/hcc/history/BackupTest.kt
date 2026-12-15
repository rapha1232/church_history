package org.hcc.history

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A saved backup restores the reader's keys, leaves out sync state, and refuses other files. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])   // the release build runs Java 17; SDK 36 needs 21
class BackupTest {
    @Test fun roundTrip() {
        val c = ApplicationProvider.getApplicationContext<android.content.Context>()
        Reader.put(c, "marks", "[\"iv-6\"]"); Reader.put(c, "hcc.sync.token", "\"x\"")
        val d = Backup.read(Backup.snapshot(c))!!
        assertEquals("[\"iv-6\"]", d.getString("marks")); assertNull(d.opt("hcc.sync.token"))
        Reader.put(c, "marks", "[]"); Backup.restore(c, d)
        assertEquals(listOf("iv-6"), Reader.marks(c))
        assertNull(Backup.read("{\"app\":\"other\",\"data\":{}}"))
    }
}
