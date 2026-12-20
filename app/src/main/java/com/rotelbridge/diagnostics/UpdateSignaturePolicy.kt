package com.rotelbridge.diagnostics

internal object UpdateSignaturePolicy {
    fun accepts(expectedPackage: String, installedVersion: Long, manifest: UpdateManifest,
        archivePackage: String?, archiveVersion: Long, installedSigners: Set<String>,
        archiveSigners: Set<String>): Boolean =
        manifest.packageName == expectedPackage && archivePackage == expectedPackage &&
            archiveVersion == manifest.versionCode && archiveVersion > installedVersion &&
            installedSigners.isNotEmpty() && installedSigners == archiveSigners
}
