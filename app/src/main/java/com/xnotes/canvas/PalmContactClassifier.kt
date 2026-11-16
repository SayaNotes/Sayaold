package com.xnotes.canvas

/**
 * Geometry-only palm heuristic for finger-like contacts (for example, passive capacitive tips).
 *
 * Android reports a passive stylus and a fingertip as TOOL_TYPE_FINGER on some tablets. In that
 * case tool type cannot establish ownership. This classifier therefore only identifies a contact
 * as a *likely* palm when its reported major axis is both large in density-independent pixels and
 * clearly larger than any simultaneous finger-like contact.
 *
 * The absolute floor also allows a palm-first contact to be recognised before a writing contact
 * arrives. It is intentionally conservative: ambiguous contacts are not classified as palms.
 * Hardware stylus/eraser contacts are never classified here.
 *
 * Callers must pass dimensions converted from MotionEvent pixels to dp. The classifier has no
 * Android dependency so its thresholds and edge cases can be unit-tested deterministically.
 */
internal class PalmContactClassifier(
    private val palmMajorFloorDp: Float = DEFAULT_PALM_MAJOR_FLOOR_DP,
    private val outlierRatio: Float = DEFAULT_OUTLIER_RATIO,
) {
    data class Contact(
        val pointerId: Int,
        val isFingerLike: Boolean,
        val majorDp: Float,
        val minorDp: Float,
    )

    init {
        require(palmMajorFloorDp > 0f)
        require(outlierRatio > 1f)
    }

    /**
     * Returns true only when [contact] is a finger-like contact whose major axis is palm-sized
     * and, when peers exist, is a strong size outlier compared with the other contacts.
     */
    fun isLikelyPalm(contact: Contact, peers: Iterable<Contact>): Boolean {
        if (!contact.isFingerLike) return false
        val major = contact.majorDp.takeIf { it.isFinite() && it > 0f } ?: return false
        if (major < palmMajorFloorDp) return false

        val peerMajors = peers.asSequence()
            .filter { it.pointerId != contact.pointerId && it.isFingerLike }
            .mapNotNull { it.majorDp.takeIf { value -> value.isFinite() && value > 0f } }
            .toList()

        // With no comparison contact, only a distinctly large contact crosses the palm floor.
        // With peers, require a clear outlier so similarly-sized fingers can still pinch.
        return peerMajors.isEmpty() || major >= (peerMajors.maxOrNull() ?: return true) * outlierRatio
    }

    companion object {
        // Conservative starting values, expressed in dp rather than device-specific raw pixels.
        const val DEFAULT_PALM_MAJOR_FLOOR_DP = 9f
        const val DEFAULT_OUTLIER_RATIO = 2f
    }
}
