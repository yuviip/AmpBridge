package com.rotelbridge.diagnostics

/** No network activity or admission here. Caller supplies the actual LAN prefix. */
internal object DiscoveryCandidates {
    private fun ipv4(host: String): Long {
        val parts = host.split(".")
        require(parts.size == 4 && parts.all { it.matches(Regex("[0-9]{1,3}")) && it.toInt() in 0..255 })
        return parts.fold(0L) { acc, part -> (acc shl 8) or part.toLong() }
    }
    private fun format(value: Long) = (3 downTo 0).joinToString(".") { ((value shr (it * 8)) and 255).toString() }

    /** Refuse broad networks instead of silently scanning unrelated subnets. */
    fun hosts(localIp: String, prefix: Int): List<String> {
        require(prefix in 24..30)
        RotelStatusProbe.privateEndpoint(localIp)
        val local = ipv4(localIp)
        val size = 1L shl (32 - prefix)
        val base = local and (0xffffffffL xor (size - 1))
        require(local > base && local < base + size - 1)
        return (base + 1 until base + size - 1).filter { it != local }.map(::format)
    }

    data class Candidate(val host: String, val evidence: RotelIdentityProbe.Evidence)
    /** Exact MKII match only; ambiguous model strings require further evidence. */
    fun supported(candidate: Candidate): Boolean =
        candidate.evidence.model?.trim()?.uppercase(java.util.Locale.ROOT) == "RC-1590MKII"

    /** Keep conflicting endpoints visible; never silently select by MAC. */
    fun results(candidates: List<Candidate>): List<Candidate> =
        candidates.filter(::supported).distinct().sortedBy { ipv4(it.host) }
}
