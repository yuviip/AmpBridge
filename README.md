# Rotel Volume Bridge

Local Android TV app to map Sony BRAVIA remote volume keys to Rotel RC-1590MKII network commands while preserving the direct optical audio path. No cloud, root, external hardware or audio processing.

## Status
Diagnostic CI passed on commit a9505ede (run 50570640859). Unit tests, debug APK assembly and lint passed; artifact 17343118270 published. Physical device compatibility remains unverified. Live control disabled until on-site acceptance.

## Roadmap
| ID | Task | Status |
|---|---|---|
| RV-00 | Verify Android API, Rotel protocol and source licenses | In progress |
| RV-01 | Build Kotlin diagnostic APK and CI | Done (CI verified) |
| RV-02 | Read-only key capture and network probe | Implemented; mock TCP tests passed; device verification pending |
| RV-03 | On-site feasibility gate | Blocked: physical access |
| RV-04 | TCP client and bounded command routing with mock tests | In progress: isolated policy, TCP transport, zero-backlog dispatcher and readiness controller implemented; 22 tests authored in total; latest CI pending |
| RV-05 | TV settings UI and explicit activation | Pending |
| RV-06 | On-site acceptance and rollback | Pending |

## Architecture and gates
Use AccessibilityService.onKeyEvent with flagRequestFilterKeyEvents and canRequestFilterKeyEvents=true. Diagnostic mode returns false for every event, logs only volume key codes/actions/repeats, and never sends volume commands. No window content retrieval. Test on launcher, streaming apps and external inputs. Android API support does not prove Sony firmware delivers these keys. If unavailable, stop and evaluate temporary ADB diagnostics; no persistent debugging dependency without approval.

Verify official Rotel protocol before implementing command bytes, framing, port and responses. Test read-only queries first. Keep network I/O off main thread. Production routing requires explicit enablement, bounded queue, repeat throttling, no replay after disconnect, no automatic volume increase or power changes, and fail-open behavior when unavailable. Preserve normal non-volume keys. Test both key-down and key-up handling, mute semantics, standby and reboot. Use local IP only; no port forwarding. Optical path remains untouched.

## Acceptance
Diagnostic APK builds in CI; real remote delivers all three volume keys; read-only Rotel query succeeds; mapping is explicitly enabled at low listening volume; no duplicate commands, no runaway repeats, normal TV keys unaffected; disable/uninstall restores original behavior. Turn off temporary ADB after installation.

## References
- https://developer.android.com/reference/android/accessibilityservice/AccessibilityServiceInfo
- https://rotel.com/sites/default/files/product/rs232/RC1590MKII%20Protocol.pdf (protocol verification pending)

## Decisions
D001: Start with an independent minimal diagnostic implementation using public Android APIs; no third-party code copied until license review. D002: Physical-device feasibility precedes production activation. D003: Zero additional hardware budget; direct optical connection is invariant.

## Deferred distribution
Downloader-compatible direct APK hosting, stable signing and optional update discovery deferred by owner. No public distribution configured.

Controller admission requires a fresh valid read-only probe and explicit arm. Disable invalidates pending admission. No automatic rearm, no live service wiring. A successful probe is not continuous availability; in-flight writes cannot be guaranteed cancellable.

## CI checkpoint
Runs 50583212095 and 50583288142 completed successfully. Isolated RV-04 implementation passes CI; physical protocol and activation gates remain open. RV-05 diagnostic settings implemented; latest stale-result fix awaits CI. Live activation remains unwired.

## Owner-approved scope expansion: power synchronization
Mute remains part of MVP. Add RV-10: verify Sony standby/wake lifecycle signals and official Rotel discrete power protocol; implement isolated power synchronization with independent opt-in, no toggle, no stale replay, no automatic power-on at app launch, and mock tests. RV-11: on-site acceptance for TV wake/standby, background execution and recovery. No live activation until physical gates pass. Optical audio path remains unchanged. Power synchronization is planned, not implemented.

## Unified engine checkpoint
CI run 50584567973 succeeded for commit 21c314d (40 authored unit tests). The diagnostic UI now stores four independent control preferences; they are not activation permissions and are never consumed by the accessibility service. Restart does not arm control. Latest UI change awaits CI and physical D-pad validation.

## Install on Android TV / Google TV

Open the **Downloader** app on your TV and enter the following code:

**`8347511`**

Alternatively, open [http://aftv.news/8347511](http://aftv.news/8347511) in Downloader.

This is the user-provided download shortcut for the physical test build. Power control is disabled in this version; follow the setup wizard and complete physical acceptance before enabling amplifier control.
