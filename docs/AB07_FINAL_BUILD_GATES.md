# Final build gates

Status: HOLD. Last verified green CI #258 at db6bbdb. Subsequent changes are untested; owner requested no CI until development is complete.

- Integrate approved raster icon assets and TV launcher banner; verify manifest references.
- Complete power acceptance integration or obtain explicit owner approval to defer it from first test build. Never equate screen-off with actual standby.
- Independently verify vendor protocol against an accessible authoritative source; prior retrieval claims are not evidence.
- Review changed Kotlin, resources, and tests before final CI.
- Default debug and release builds keep physical acceptance disabled. Dedicated controlled debug build: `gradle -PampbridgePhysicalAcceptance=true :app:assembleDebug`. This is a proposed build command, not a successful build.
- Final CI must test and lint, build the intended variant, and record APK hash. No public distribution or live commands without approval.
- Physical acceptance remains separate from software CI. Verify key ownership, fallback, reconnect, optical output, and optional power lifecycle on actual devices.
