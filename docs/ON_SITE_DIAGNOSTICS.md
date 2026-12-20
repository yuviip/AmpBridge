# RV-03 — On-site feasibility gate

Known green diagnostic build: https://github.com/yuviip/Rotel-Volume-Bridge/actions/runs/50570640859
Artifact: https://github.com/yuviip/Rotel-Volume-Bridge/actions/runs/50570640859/artifacts/17343118270

## Setup
- Record exact Sony model, firmware and remote model if available.
- Keep optical connection unchanged. Set a comfortable low listening volume.
- Connect TV and Rotel to the same private LAN; obtain Rotel IPv4 from router or device settings.
- Extract app-debug.apk from artifact. Enable temporary TV debugging only as needed; authorize a trusted computer. Use the pairing/connect procedure shown by the TV, then adb install -r app-debug.apk.
- Open diagnostics, enable only Rotel volume diagnostics accessibility service, return to app.

## Key capture
- Clear events. Press volume up, down and mute once each. Record key code, action and repeat values.
- Hold up and down briefly; verify release and repeat behavior. Diagnostic mode must not consume keys.
- Test launcher, streaming app and external input; return to diagnostics to inspect recent events or use adb logcat -s RotelDiag:I.
- Verify non-volume keys still behave normally.

## Read-only network
- Enter Rotel private IPv4 and press Read Rotel volume (no changes).
- Record exact response or error. Compare with amplifier display without changing volume via the app.
- If failure, record network reachability and model/firmware; do not assume protocol compatibility.

## Gate
PASS only when all three volume keys are observable in relevant contexts and actual Rotel read-only query returns valid matching volume. Otherwise HOLD. No live command routing is authorized by this diagnostic build.

## Cleanup
Disable accessibility service and temporary debugging. Uninstall diagnostics if desired (adb uninstall com.rotelbridge.diagnostics before disabling debugging). Verify original TV behavior. No optical or amplifier settings changes required.

## Capability admission checkpoint
The diagnostic build remains read-only. ControlAdmission evaluates session-only evidence independently for volume, mute, wake and standby. Preferences alone cannot authorize writes. Owner reports official Rotel app can wake this particular amplifier; record as reported evidence, not a verified TCP wake test. Verify endpoint and discrete TCP wake/recovery before admitting standby. No persisted activation or automatic replay. A separate controlled live-test build is still required after physical diagnostics.
