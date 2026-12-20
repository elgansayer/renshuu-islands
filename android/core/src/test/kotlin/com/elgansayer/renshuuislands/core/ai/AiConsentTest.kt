package com.elgansayer.renshuuislands.core.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Consent versioning: any change to the wording shown asks for consent again. */
class AiConsentTest {
    private fun terms(privacy: String = "p") = ConsentTerms("t", "Title", "s", "w", "c", privacy, "I agree.")

    @Test fun versionIsStableForTheSameWording() {
        assertEquals(terms().version, terms().version)
        assertTrue(terms().version.startsWith("t-"))
    }

    @Test fun anyWordingChangeChangesTheVersion() {
        assertNotEquals(terms().version, terms(privacy = "p2").version)
        assertNotEquals(AiTerms.gemini.version, AiTerms.onlineSpeech.version)
    }

    @Test fun onlyAGrantedRecordForTheCurrentWordingCounts() {
        val t = terms()
        assertTrue(t.accepts(ConsentRecord(true, t.version, 1)))
        assertFalse(t.accepts(null))
        assertFalse(t.accepts(ConsentRecord(false, t.version, 1)))
        assertFalse(t.accepts(ConsentRecord(true, terms(privacy = "older").version, 1)))
    }

    @Test fun statusExplainsChangedAndWithdrawnConsent() {
        val t = terms()
        assertNull(t.status(null, "1 Jan"))
        assertEquals("You agreed on 1 Jan.", t.status(ConsentRecord(true, t.version, 1), "1 Jan"))
        assertEquals("You withdrew your agreement on 1 Jan.", t.status(ConsentRecord(false, t.version, 1), "1 Jan"))
        assertEquals("These terms changed after you agreed on 1 Jan. Please read them and agree again.", t.status(ConsentRecord(true, "t-old", 1), "1 Jan"))
    }

    @Test fun geminiTermsSayWhatWhereCostAndPrivacy() {
        val g = AiTerms.gemini
        assertTrue(g.where.contains("generativelanguage.googleapis.com"))
        assertTrue(g.where.contains("HTTPS"))
        assertTrue(g.cost.contains("charged"))
        assertTrue(g.privacy.contains("never included in backups"))
        assertTrue(g.sends.contains("never audio"))
    }
}
