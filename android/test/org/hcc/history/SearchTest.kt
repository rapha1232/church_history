package org.hcc.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchTest {
    private val books = listOf(Bible.Book("PSA", "web", "Psalms", 150), Bible.Book("JOH", "web", "John", 21),
        Bible.Book("1CO", "web", "1 Corinthians", 16), Bible.Book("1JO", "web", "1 John", 5))

    @Test fun readsReferences() {
        assertEquals(Triple("JOH", 3, 16), Search.reference(books, "John 3:16")!!.let { Triple(it.first.code, it.second, it.third) })
        assertEquals("PSA" to 23, Search.reference(books, "ps 23")!!.let { it.first.code to it.second })
        assertEquals("1CO" to 13, Search.reference(books, "1 Cor. 13")!!.let { it.first.code to it.second })
        assertEquals("1JO", Search.reference(books, "1 john 4:8")!!.first.code)
        assertNull(Search.reference(books, "John 22"))      // no such chapter
        assertNull(Search.reference(books, "holy spirit"))  // words, not a reference
    }

    @Test fun ignoresAccentsAndCase() = assertEquals("ephrem theotokos", Search.norm("Ephrém Theotókos"))
}
