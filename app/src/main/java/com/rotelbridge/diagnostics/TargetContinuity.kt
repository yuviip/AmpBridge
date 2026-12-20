package com.rotelbridge.diagnostics

/** Self-reported MAC is continuity evidence, never authentication. */
internal object TargetContinuity {
    enum class Decision { SAME_ENDPOINT_REVERIFY, MOVED_RESELECT, AMBIGUOUS, NOT_FOUND, MISSING_IDENTITY }
    fun classify(previous: DiscoveryCandidates.Candidate, found: List<DiscoveryCandidates.Candidate>): Decision {
        val mac = previous.evidence.mac ?: return Decision.MISSING_IDENTITY
        if (!DiscoveryCandidates.supported(previous)) return Decision.MISSING_IDENTITY
        val matches = DiscoveryCandidates.results(found).filter { it.evidence.mac == mac }
        if (matches.isEmpty()) return Decision.NOT_FOUND
        if (matches.size != 1) return Decision.AMBIGUOUS
        return if (matches.single().host == previous.host) Decision.SAME_ENDPOINT_REVERIFY
            else Decision.MOVED_RESELECT
    }
}
