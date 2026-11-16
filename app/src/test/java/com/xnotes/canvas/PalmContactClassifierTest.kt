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
    fun stationaryFingerLikeContactIsPalmWhenAnotherContactMovesLikeTheStylus() {
        val resting = PalmContactClassifier.Contact(1, true, 3.5f, 3.5f, travelDp = 0f, displacementDp = 0f)
        val movingTip = PalmContactClassifier.Contact(2, true, 3.5f, 3.5f, travelDp = 12f, displacementDp = 8f)
        assertTrue(classifier.isLikelyPalm(resting, listOf(movingTip)))
        assertFalse(classifier.isLikelyPalm(movingTip, listOf(resting)))
        assertFalse(classifier.areSimilarPalmSizedContacts(resting, movingTip))
    }

    @Test
    fun coordinatedFingerMovementRemainsEligibleForPinch() {
        val first = PalmContactClassifier.Contact(1, true, 10f, 9f, travelDp = 12f, displacementDp = 8f)
        val second = PalmContactClassifier.Contact(2, true, 9f, 8f, travelDp = 11f, displacementDp = 7.5f)
        assertFalse(classifier.isLikelyPalm(first, listOf(second)))
        assertFalse(classifier.isLikelyPalm(second, listOf(first)))
        assertTrue(classifier.areSimilarPalmSizedContacts(first, second))
        assertTrue(classifier.areCoordinatedContactsForPinch(first, second))
    }

    @Test
    fun similarSizedWristAndMovingPassiveTipAreNotMistakenForPinch() {
        val restingWrist = PalmContactClassifier.Contact(
            1, true, 10f, 9f, travelDp = 0.5f, displacementDp = 0.2f,
        )
        val movingTip = PalmContactClassifier.Contact(
            2, true, 9.5f, 8f, travelDp = 14f, displacementDp = 9f,
        )
        assertFalse(classifier.areCoordinatedContactsForPinch(restingWrist, movingTip))
        assertTrue(classifier.isClearlyMoreActive(movingTip, restingWrist))
    }

    @Test
    fun similarSizedContactsAreNotAssumedToBePinchBeforeTheyMove() {
        val first = PalmContactClassifier.Contact(1, true, 10f, 9f)
        val second = PalmContactClassifier.Contact(2, true, 9.5f, 8f)
        assertFalse(classifier.areCoordinatedContactsForPinch(first, second))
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
