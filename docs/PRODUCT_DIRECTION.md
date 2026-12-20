# Product direction — owner requirements, 2026-12-20

Working name proposal: AmpBridge (not approved or trademark checked). Keep repository and application ID unchanged until migration is planned.

## Requirements
- Vendor-neutral product, multiple supported device families through capability-based drivers. Rotel RC-1590MKII is the first physical acceptance target. No universal compatibility claim. One selected target per TV initially (proposed default; simultaneous targets not yet specified).
- Nontechnical TV-first setup, D-pad navigation, no IP typing on normal discovery path. Manual IP fallback in advanced settings.
- Wizard: Start setup; discover local amplifiers; select device; press remote volume up; volume down; mute; optional power button/lifecycle setup; success only after verified capability checks. Explain Android accessibility permission in context; system consent cannot be bypassed. Power setup verifies both wake and standby; never infer power state from a button alone.
- Continuous volume holds, single mute toggle, unchanged optical audio, no cloud dependency for control.
- Background accessibility service, no routine app interaction; settings/change target/reset/updates. Verify service restart, boot, standby, firmware restrictions and user revocation on physical TVs. Do not promise immortal process.
- Android locale resources: English default and Hebrew, RTL layout and D-pad testing; no hardcoded user-facing strings in new UI.
- Compact animated bottom-center rounded volume/mute OSD, actual observed amplifier state only, nonfocusable accessibility overlay, dismiss animation, no fake numeric state, avoid overlapping native TV UI where possible.
- Scheduled automatic update checks plus manual check. Signed releases, stable signing key, HTTPS metadata, version and integrity verification, no downgrade, no silent sideload installation claim. Android installer consent may be required. Proposed daily check with WorkManager, network constraint and backoff; OS timing is approximate. No auto-install without supported authorized mechanism.
- Conserve Actions quota until 2027-01-01. Workflow manual dispatch only; batch validation at meaningful gates. Do not automatically restore push triggers without owner review.

## Implementation order (proposed)
AB-01 vendor-neutral domain and driver contract; migrate Rotel behind adapter and preserve tests.
AB-02 discovery and capability/identity verification, safe manual fallback; no arbitrary network writes.
AB-03 localized TV-first wizard and diagnostic/controlled acceptance modes.
AB-04 service lifecycle, selected target persistence, explicit admission and recovery.
AB-05 animated feedback OSD.
AB-06 settings/reset and signed release/update pipeline, scheduled checks.
AB-07 batched CI, physical acceptance and release.

Existing diagnostic and live-admission gates remain mandatory. Existing candidate engine code is not proof of device compatibility. No production activation until physical verification. No public hosting or release signing changes yet.

### Owner clarification — discovery and manual selection
Automatic discovery proposes candidates only; never automatically selects or activates a target, even if exactly one candidate responds. The wizard always offers an explicit manual setup option alongside discovery results, including when discovery succeeds. Manual setup supports choosing a supported model/driver and entering the private LAN IP (driver-defined port), then read-only verification, explicit target confirmation and the same controlled admission tests as discovery. A wrong or unsupported candidate can be rejected and selection restarted. Settings expose change amplifier; disarm the previous session before switching, never carry admission to a different target. Missing identity must not enable automatic recovery; manual entry never bypasses safety gates.
