package org.hcc.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadAloudTest {
    @Test fun queueParsesVersesAndStart() {
        val q = ReadAloud.Queue.parse("""{"items":[["John 3:16","For God so loved the world"],["John 3:17","For God sent not"]],"from":1}""")
        assertEquals(2, q.size)
        assertEquals(1, q.i)
        assertEquals("John 3:17", q.label(1))
        assertEquals("For God so loved the world", q.text(0))
        assertNull(q.text(2))
    }

    @Test fun startIsKeptInsideTheQueue() {
        assertEquals(0, ReadAloud.Queue.parse("""{"items":[["a","b"]],"from":9}""").i)
        assertEquals(0, ReadAloud.Queue.parse("""{"items":[],"from":3}""").i)
    }
}
