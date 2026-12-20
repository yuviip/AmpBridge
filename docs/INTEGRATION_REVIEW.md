# Integration review — 2026-12-20

Diagnostic build remains read-only. No live session is constructed by the Android service.

## Fixed in this pass
- Serialize manual volume and status probes within an Activity instance.
- Invalidate displayed status when the address changes.
- Release the volume probe busy state even when its result is stale.

## Open findings before live admission
- A busy dispatcher or rate-limited initial press currently passes through to TV even while armed. Distinguish unavailable from deliberate throttling; verify gesture ownership in tests.
- Socket writes lack an explicit write deadline. In-flight commands cannot be guaranteed cancelled after disable.
- Recovery probe must verify the fixed endpoint and required capabilities; a response alone is not device identity.
- Activity recreation can overlap a previous instance's probe; move ownership to a lifecycle-safe shared worker.
- Service adapter reset closes its recovery runner; a new live session needs a fresh runner.
- Verify official Rotel protocol and actual feedback, Sony key interception and screen lifecycle on the physical equipment.
- No persistent authorization or automatic power replay. No optical audio changes.

CI success is not physical acceptance. Latest review changes require CI verification.
