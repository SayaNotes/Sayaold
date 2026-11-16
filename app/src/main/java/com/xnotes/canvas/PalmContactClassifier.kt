package com.xnotes.canvas

/**
 * Conservative contact-size and motion heuristic for finger-like contacts (for example, passive
 * capacitive stylus tips).
 *
 * Android reports a passive stylus and a fingertip as TOOL_TYPE_FINGER on some tablets. Tool type
 * therefore cannot establish ownership. This classifier combines contact dimensions with the
 * relative movement of simultaneous contacts: broad contacts and resting contacts beside a clearly
 * moving tip can be treated as likely palms.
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
        /** Accumulated pointer travel since contact-down, in dp. */
        val travelDp: Float = 0f,
        /** Straight-line displacement from contact-down, in dp. */
        val displacementDp: Float = 0f,
    )

    init {
        require(palmMajorFloorDp > 0f)
        require(outlierRatio > 1f)
    }

    /**
     * Returns true when [contact] is finger-like and either palm-sized relative to its peers or
     * much more stationary than a simultaneous contact that is moving like a writing tip.
     */
    fun isLikelyPalm(contact: Contact, peers: Iterable<Contact>): Boolean {
        if (!contact.isFingerLike) return false
        val major = contact.majorDp.takeIf { it.isFinite() && it > 0f } ?: return false
        val fingerPeers = peers.filter { it.pointerId != contact.pointerId && it.isFingerLike }
        // A passive stylus tip and a little finger can report nearly identical contact sizes.
        // During writing, the tip travels while the resting hand contacts remain nearly still;
        // use that temporal difference as a second, independent palm signal.
        if (fingerPeers.any { isClearlyMoreActive(it, contact) }) return true

        val allPeerMajors = fingerPeers
            .mapNotNull { it.majorDp.takeIf { value -> value.isFinite() && value > 0f } }
        // A lone contact needs the full conservative floor. With peers, only materially smaller
        // contacts are useful comparators; similarly-sized palms must not mask one another.
        if (allPeerMajors.isEmpty()) return major >= palmMajorFloorDp
        val smallerPeers = allPeerMajors.filter { it <= major / outlierRatio }
        if (smallerPeers.isEmpty() || major < palmMajorFloorDp * 0.5f) return false
        // The relative test covers the observed 11 px palm / 5 px tip pair even on higher-density screens while leaving
        // similarly-sized fingers eligible for intentional pinch gestures.
        return major >= (smallerPeers.maxOrNull() ?: return false) * outlierRatio
    }

    /**
     * A moving finger-like contact is likely the passive stylus tip when a peer remains nearly
     * stationary. Require meaningful travel and a clear lead so coordinated pinch movement is
     * not mistaken for palm contact.
     */
    fun isClearlyMoreActive(candidate: Contact, resting: Contact): Boolean {
        if (!candidate.travelDp.isFinite() || !resting.travelDp.isFinite() ||
            !candidate.displacementDp.isFinite() || !resting.displacementDp.isFinite()
        ) return false
        return candidate.travelDp >= MIN_ACTIVE_TRAVEL_DP &&
            candidate.travelDp >= resting.travelDp * MOTION_OUTLIER_RATIO + MOTION_MARGIN_DP &&
            candidate.displacementDp >= resting.displacementDp + MIN_DISPLACEMENT_LEAD_DP
    }

    /** Contact-aware version: similarly-sized contacts with strongly different motion are not a pinch pair. */
    fun areSimilarPalmSizedContacts(first: Contact, second: Contact): Boolean {
        if (isClearlyMoreActive(first, second) || isClearlyMoreActive(second, first)) return false
        return areSimilarPalmSizedContacts(first.majorDp, second.majorDp)
    }

    /**
     * Do not decide that two similarly-sized contacts are a pinch at POINTER_DOWN. A passive
     * writing tip and a resting wrist can report nearly identical sizes. Wait until both contacts
     * have moved together; a tip moving while the wrist stays still is deliberately not a pinch.
     */
    fun areCoordinatedContactsForPinch(first: Contact, second: Contact): Boolean {
        if (first.travelDp < MIN_ACTIVE_TRAVEL_DP || second.travelDp < MIN_ACTIVE_TRAVEL_DP) return false
        if (first.displacementDp < MIN_PINCH_DISPLACEMENT_DP ||
            second.displacementDp < MIN_PINCH_DISPLACEMENT_DP
        ) return false
        return areSimilarPalmSizedContacts(first, second)
    }

    /** True for two large, similarly-sized contacts: preserve them as a genuine multi-touch gesture. */
    fun areSimilarPalmSizedContacts(firstMajorDp: Float, secondMajorDp: Float): Boolean {
        if (!firstMajorDp.isFinite() || !secondMajorDp.isFinite() ||
            firstMajorDp < palmMajorFloorDp * 0.5f || secondMajorDp < palmMajorFloorDp * 0.5f
        ) return false
        val ratio = maxOf(firstMajorDp, secondMajorDp) /
            minOf(firstMajorDp, secondMajorDp).coerceAtLeast(0.1f)
        return ratio < outlierRatio
    }

    companion object {
        // Conservative starting values, expressed in dp rather than device-specific raw pixels.
        const val DEFAULT_PALM_MAJOR_FLOOR_DP = 9f
        const val DEFAULT_OUTLIER_RATIO = 2f
        const val MIN_ACTIVE_TRAVEL_DP = 5f
        private const val MIN_PINCH_DISPLACEMENT_DP = 2f
        private const val MOTION_OUTLIER_RATIO = 1.8f
        private const val MOTION_MARGIN_DP = 2f
        private const val MIN_DISPLACEMENT_LEAD_DP = 2f
    }
}
