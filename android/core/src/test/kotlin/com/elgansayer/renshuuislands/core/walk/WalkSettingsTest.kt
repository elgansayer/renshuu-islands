package com.elgansayer.renshuuislands.core.walk

import com.elgansayer.renshuuislands.core.content.parseObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WalkSettingsTest {
    @Test fun freshStateDefaults() {
        val w = WalkSettings.clean(null) { true }
        assertEquals(2, w.listenCount)
        assertTrue(w.bilingual)
        assertEquals(2000, w.gap)
        assertEquals(5000, w.answer)
        assertEquals(WalkMode.LISTEN, w.mode)
        assertEquals(WalkScope.ALL, w.scope)
        assertNull(w.order)
    }

    @Test fun savedEmptyWalkKeepsWebQuirks() {
        // raw?.listenCount===2||!raw ? 2 : 1 and bilingual ?? meaning===true
        val w = WalkSettings.clean(parseObject("{}")) { true }
        assertEquals(1, w.listenCount)
        assertFalse(w.bilingual)
    }

    @Test fun invalidValuesAreReplacedAndBookmarkValidated() {
        val w = WalkSettings.clean(parseObject("""{"id":"gone","done":true,"gap":2500,"answer":1000,"order":"x","mode":"walk","scope":"world","mix":"yes","bilingual":0}""")) { it != "gone" }
        assertNull(w.id)
        assertFalse(w.done)
        assertEquals(2000, w.gap)
        assertEquals(5000, w.answer)
        assertNull(w.order)
        assertEquals(WalkMode.LISTEN, w.mode)
        assertEquals(WalkScope.ALL, w.scope)
        assertFalse(w.mix)
        assertFalse(w.bilingual)
    }

    @Test fun validValuesKept() {
        val w = WalkSettings.clean(parseObject("""{"id":"n5-hello-3","done":true,"gap":0,"answer":15000,"order":"guided","listenCount":2,"mode":"recall","scope":"island","announce":true,"englishOnly":true}""")) { true }
        assertEquals("n5-hello-3", w.id)
        assertTrue(w.done)
        assertEquals(0, w.gap)
        assertEquals(15000, w.answer)
        assertEquals(ListenOrder.GUIDED, w.order)
        assertEquals(WalkMode.RECALL, w.mode)
        assertEquals(WalkScope.ISLAND, w.scope)
        assertTrue(w.announce)
        assertTrue(w.englishOnly)
    }
}
