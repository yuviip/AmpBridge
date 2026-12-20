# AB-06 update design

Daily background check and manual check; no configured production endpoint yet. Use HTTPS fixed allowlisted origin, reject redirects outside origin, bounded metadata and APK size, monotonic version code, exact package, SHA-256 and installed signing certificate verification before installer handoff. Hash alone is not authenticity. Android installer consent remains required where applicable. No silent install, no downgrade, no public publishing or signing key generation without owner approval.

Current implementation: pure metadata eligibility and unit fixtures only. Download, certificate verification, scheduler, installer, UI and stable signing remain pending. The 100 MiB maximum is a provisional defensive bound. Test hostname is illustrative, not a deployment endpoint.
