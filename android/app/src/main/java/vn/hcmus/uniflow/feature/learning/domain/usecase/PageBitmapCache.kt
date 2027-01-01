package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.model.ViewerLimits

class PageBitmapCache<K : Any, V : Any>(
    private val maxEntries: Int = ViewerLimits.PDF_PAGE_CACHE_MAX_PAGES,
    private val onEvict: (K, V) -> Unit = { _, _ -> },
) {
    private val safeMax = maxEntries.coerceAtLeast(1)

    private val map = object : LinkedHashMap<K, V>(safeMax + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>): Boolean {
            val shouldEvict = size > safeMax
            if (shouldEvict) {
                onEvict(eldest.key, eldest.value)
            }
            return shouldEvict
        }
    }

    @Synchronized
    fun get(key: K): V? = map[key]

    @Synchronized
    fun put(key: K, value: V) {
        val previous = map.put(key, value)
        if (previous != null && previous !== value) {
            onEvict(key, previous)
        }
    }

    @Synchronized
    fun evictAll() {
        val entries = map.entries.toList()
        map.clear()
        entries.forEach { (k, v) -> onEvict(k, v) }
    }

    @Synchronized
    fun size(): Int = map.size
}
