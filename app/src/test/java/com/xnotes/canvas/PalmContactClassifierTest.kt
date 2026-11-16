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
