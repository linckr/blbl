package blbl.cat3399.core.prefs

import org.junit.Assert.assertEquals
import org.junit.Test

class VisiblePageOrderTest {
    @Test fun savedOrderAndHiddenPagesApplyToEachPageGroup() {
        for (keys in listOf(
            listOf("recommend", "popular", "bangumi", "cinema"),
            listOf("all", "zone_1", "zone_2", "zone_3"),
            listOf("recommend", "following", "area_1", "area_2"),
            listOf("history", "fav", "bangumi", "toview"),
        )) {
            val saved = listOf(keys[3], keys[0], keys[2])
            assertEquals(saved, orderedVisiblePages(keys, saved) { it })
        }
    }

    @Test fun legacyDefaultsAndObsoleteKeysStayUsable() {
        val pages = listOf("a", "b", "c")
        assertEquals(pages, orderedVisiblePages(pages, emptyList()) { it })
        assertEquals(pages, orderedVisiblePages(pages, listOf("removed")) { it })
        assertEquals(listOf("c", "a"), orderedVisiblePages(pages, listOf("c", "removed", "a", "c")) { it })
    }

    @Test fun unavailableLoginTabKeepsRelativeOrderAndUsesLiveFallback() {
        val pages = listOf("recommend", "area")
        assertEquals(listOf("area", "recommend"),
            orderedVisiblePages(pages, listOf("area", "following", "recommend"), listOf("recommend")) { it })
        assertEquals(listOf("recommend"),
            orderedVisiblePages(pages, listOf("following"), listOf("recommend")) { it })
    }
}
