# Final build gates

Status: HOLD pending final build and physical acceptance. Last verified green CI #258 at db6bbdb. Subsequent changes are untested; owner requested no CI until development is complete.

- Icon integration complete: five PNG density resources verified by PNG header and dimensions; manifest wired in 3ec641a; TV banner wired in 9cd3699. Rendering remains untested.
- Owner approved deferral of automatic power sync on 2026-12-20. First build keeps all power controls disabled; incomplete power integration is not a first-build blocker. Never equate screen-off with actual standby.
- Future optional remote-button learning: explicit user selection, verify key interception and conflicts, fresh amplifier power feedback before discrete on/off, no blind toggle or replay, preserve native behavior when unavailable. This is a planned enhancement, not a first-build gate.
- Independently verify vendor protocol against an accessible authoritative source; prior retrieval claims are not evidence.
- Review changed Kotlin, resources, and tests before final CI.
- Default debug and release builds keep physical acceptance disabled. Dedicated controlled debug build: `gradle -PampbridgePhysicalAcceptance=true :app:assembleDebug`. This is a proposed build command, not a successful build.
- Final CI must test and lint, build the intended variant, and record APK hash. No public distribution or live commands without approval.
- Physical acceptance remains separate from software CI. Verify key ownership, fallback, reconnect, optical output, and optional power lifecycle on actual devices.
