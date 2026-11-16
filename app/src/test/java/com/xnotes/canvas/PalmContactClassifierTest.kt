package com.xnotes.canvas

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PalmContactClassifierTest {
    private val classifier = PalmContactClassifier()

    private fun contact(id: Int, major: Float, finger: Boolean = true) =
        PalmContactClassifier.Contact(id, finger, major, major)

    @Test
    fun smallPassiveStylusTipIsNotPalm() {
        assertFalse(classifier.isLikelyPalm(contact(1, 3.5f), emptyList()))
    }

    @Test
    fun clearlyLargePalmCanBeRecognisedWhenItTouchesFirst() {
        assertTrue(classifier.isLikelyPalm(contact(1, 12f), emptyList()))
    }

    @Test
    fun largerPalmIsDistinguishedFromSmallPassiveTip() {
        val tip = contact(1, 3.5f)
        val palm = contact(2, 12f)
        assertTrue(classifier.isLikelyPalm(palm, listOf(tip)))
        assertFalse(classifier.isLikelyPalm(tip, listOf(palm)))
    }

    @Test
    fun observedElevenPixelPalmAndFivePixelTipStillClassifyAfterDpConversion() {
        // Approximate 2 px/dp conversion from the tablet's reported contact dimensions.
        val tip = contact(1, 2.5f)
        val palm = contact(2, 5.5f)
        assertTrue(classifier.isLikelyPalm(palm, listOf(tip)))
        assertFalse(classifier.isLikelyPalm(tip, listOf(palm)))
    }

    @Test
    fun mixedPalmAndSmallPassiveTipUsesRelativeSizeEvenBelowSingleContactFloor() {
        val tip = contact(1, 3.3f)
        val palm = contact(2, 7.3f)
        assertTrue(classifier.isLikelyPalm(palm, listOf(tip)))
        assertFalse(classifier.isLikelyPalm(tip, listOf(palm)))
    }

    @Test
    fun multiplePalmContactsRemainClassifiableAgainstTheSmallPassiveTip() {
        val tip = contact(1, 3.3f)
        val palmA = contact(2, 7.3f)
        val palmB = contact(3, 7.1f)
        val peers = listOf(tip, palmA)
        assertTrue(classifier.isLikelyPalm(palmB, peers))
        assertTrue(classifier.isLikelyPalm(palmA, listOf(tip, palmB)))
    }

    @Test
    fun twoSimilarlySizedLargeContactsRemainEligibleForPinch() {
        assertTrue(classifier.areSimilarPalmSizedContacts(10f, 8f))
        assertFalse(classifier.areSimilarPalmSizedContacts(12f, 3.5f))
        assertFalse(classifier.areSimilarPalmSizedContacts(Float.NaN, 10f))
    }

    @Test
    fun similarlySizedFingersRemainEligibleForPinch() {
        val first = contact(1, 10f)
        val second = contact(2, 8f)
        assertFalse(classifier.isLikelyPalm(first, listOf(second)))
        assertFalse(classifier.isLikelyPalm(second, listOf(first)))
    }

    @Test
    fun hardwareStylusIsNeverClassifiedAsPalm() {
        assertFalse(classifier.isLikelyPalm(contact(1, 20f, finger = false), emptyList()))
    }

    @Test
    fun invalidOrMissingGeometryIsNotClassifiedAsPalm() {
        assertFalse(classifier.isLikelyPalm(contact(1, 0f), emptyList()))
        assertFalse(classifier.isLikelyPalm(contact(1, Float.NaN), emptyList()))
    }
}
