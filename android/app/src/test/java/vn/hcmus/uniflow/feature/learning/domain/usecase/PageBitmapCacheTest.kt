package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageBitmapCacheTest {

    @Test
    fun `evicts least recently used page and invokes eviction callback`() {
        val evicted = mutableListOf<Pair<Int, String>>()
        val cache = PageBitmapCache<Int, String>(
            maxEntries = 3,
            onEvict = { k, v -> evicted.add(k to v) },
        )

        cache.put(0, "p0")
        cache.put(1, "p1")
        cache.put(2, "p2")
        // Access page 0 so page 1 becomes least recently used
        assertEquals("p0", cache.get(0))

        cache.put(3, "p3")
        assertEquals(3, cache.size())
        assertNull(cache.get(1))
        assertEquals(listOf(1 to "p1"), evicted)

        cache.evictAll()
        assertEquals(0, cache.size())
        assertEquals(4, evicted.size)
    }
}
