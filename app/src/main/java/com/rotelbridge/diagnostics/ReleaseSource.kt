package com.rotelbridge.diagnostics

import java.net.URI

internal object ReleaseSource {
    const val host = "github.com"
    const val metadata = "https://api.github.com/repos/yuviip/AmpBridge/releases/latest"

    // 0.1.0 started at code 1. Reject other series until a new mapping is defined.
    fun manifest(tag: String, url: String, digest: String, size: Long): UpdateManifest {
        require(tag.matches(Regex("v0[.]1[.](0|[1-9][0-9]{0,5})")))
        require(url == "https://github.com/yuviip/AmpBridge/releases/download/$tag/AmpBridge.apk")
        require(digest.startsWith("sha256:"))
        val result = UpdateManifest(tag.substringAfterLast('.').toLong() + 1,
            "com.rotelbridge.diagnostics", url, digest.removePrefix("sha256:"), size)
        require(result.eligible(0, result.packageName, host))
        return result
    }

    fun redirectAllowed(location: String): Boolean = try {
        val uri = URI(location)
        uri.scheme == "https" && uri.host == "release-assets.githubusercontent.com" &&
            uri.rawUserInfo == null && uri.rawFragment == null && uri.port in listOf(-1, 443) &&
            uri.rawPath.startsWith("/github-production-release-asset/")
    } catch (_: Exception) { false }
}
