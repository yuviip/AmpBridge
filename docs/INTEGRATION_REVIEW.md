# Integration review — 2026-12-20

Diagnostic build remains read-only. No live session is constructed by the Android service.

## Fixed in this pass
- Serialize manual volume and status probes within an Activity instance.
- Invalidate displayed status when the address changes.
- Release the volume probe busy state even when its result is stale.

## Open findings before live admission
- FIXED in candidate session: admitted gestures remain owned during throttling or busy transport. Tests added; CI pending.
- Socket writes lack an explicit write deadline. In-flight commands cannot be guaranteed cancelled after disable.
- Recovery probe must verify the fixed endpoint and required capabilities; a response alone is not device identity.
- Activity recreation can overlap a previous instance's probe; move ownership to a lifecycle-safe shared worker.
- Service adapter reset closes its recovery runner; a new live session needs a fresh runner.
- Verify official Rotel protocol and actual feedback, Sony key interception and screen lifecycle on the physical equipment.
- No persistent authorization or automatic power replay. No optical audio changes.

CI success is not physical acceptance. Latest review changes require CI verification.

## Continuous volume MVP
Owner requires continuous volume up/down while held. Android repeat events drive bounded sends (250 ms minimum spacing, no backlog); release stops new sends, not an already admitted in-flight write. Mute never repeats. Verify actual repeat delivery, cadence and release on Sony hardware; if repeat events are absent, design a bounded hold timer only after physical evidence.

## Endpoint identity recovery gate
A candidate identity admission policy and four fixture tests were added. It rejects missing identity, endpoint/device/provenance mismatch and missing required capability responses. No actual identity provider has been established for this Rotel model; do not treat status replies as identity or wire automatic recovery into a live session until a verified provider exists. If none is available, require explicit manual readmission after loss. A DHCP reservation is recommended operationally but is not identity proof. The diagnostic build remains locked. Command transport now has a 3.5-second socket watchdog; CI and physical behavior remain unverified.
