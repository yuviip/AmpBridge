# Progress

A in progress: baseline and initial audit committed; full audit pending. B in progress: readiness fence, startup failure cleanup, runtime/handler/executor construction moved to service connection, resource closure on unbind/destroy/startup failure, captured handler for stale restore receipt revocation. Static source check only; compilation and lifecycle regression tests pending. Binding-only probe implemented with separate manifest metadata and diagnostic status; physical and build verification pending. C–J pending. No new CI or physical evidence; release unchanged.

B: isolated cleanup steps, fail-closed reload, disconnect on interrupt, and three cleanup helper regression cases added. Tests not executed. Android lifecycle integration and gesture interruption behavior still require verification.

B: publication callback routed through guarded reload; restore callback requires readiness and current generation, rejects stale target/record, revokes receipt on failed handler post, and disconnects on callback exceptions. Fence unit test added, not executed. Android integration and compilation pending; B remains open.

C in progress: startup history bounded to 64 x 160 characters, process IDs added, own-package API 30+ historical exit metadata (max five) displayed on demand and on screen start, worker result fenced on stop. Two history tests added, not executed. Localization, report state distinctions and Android verification pending.

C: independent registered/configured/enabled/connected observations for both services, unknown on observation exceptions, explicit clipboard report with app/Android version and patch, no target address or raw network/key history. Exit refresh single-flight; report composition test added. Build, localization, TV clipboard usability and lifecycle refresh behavior pending.

C: localized new report controls (English/Hebrew), LTR technical snapshot, large scrollable photo report dialog, and lifecycle-aware single-flight exit refresh with fresh snapshot required for copy/photo. Existing legacy diagnostics labels remain partly English; TV focus, dialog sizing and Android build verification pending.

E in progress: official Rotel V2.00 indexed pages 1, 2 and 14 reviewed against current driver and probes. Core wire vocabulary and TCP port supported by vendor documentation; unsolicited same-field feedback and general text framing remain risks. Full document and physical verification pending. No protocol code or admission changes.

E: test-only stateful loopback simulator with scripted exchanges, fragmented writes, unrelated feedback, malformed/oversized feedback and disconnect after virtual application. Three integration test methods added; not executed. No production transport changes. Timing faults, causal ambiguity and full vendor reconciliation pending.

E: added delayed, duplicate, silent timeout and stale same-field fixture scenarios. Three additional integration/characterization tests authored, not run. Current transport is expected to accept stale matching feedback; characterization deliberately documents the gap, not an acceptance pass. No production change. Gesture-level interruption remains for F.

E: candidate driver now requires independent readback agreement for volume/mute before returning Observed, holding runtime gate across send and read, rechecking admission before/after read. Exceptions become uncertain; no write replay. Three tests added, not run. Agreement is not causal proof; full status read adds latency and may require targeted-query optimization before physical acceptance. Power behavior unchanged and runtime power remains blocked.

E: runtime binding now injects a single targeted readback query (volume or mute), preserving gate and admission checks. Legacy injected full-status reader remains compatible when no field reader is provided. Missing targeted readback does not fall back or replay. Two tests authored, not run. Actual latency and physical compatibility remain unverified.

F started: existing dispatcher has one in-flight slot and drops busy offers. Runtime recovery now waits until all held gestures release; an already-issued probe completing during a gesture is treated as failed rather than rearming. Added regression test, not run. In-flight writes cannot be undone; dispatch-start race and recovery scheduling still need review.

F: dispatcher distinguishes pending repeat from initial tap. Key release cancels a matching repeat before worker admission; initial tap preserved. Single-slot policy unchanged. Deterministic executor-blocking regression authored, not run. Worker admission is the cancellation boundary, not actual socket write; admitted operations cannot be recalled. Further transport admission race review pending.

F: default Rotel driver transport now rechecks live command admission before connect and immediately before writing bytes. Injected fixture send seam preserved. Loopback regression asserts EOF with zero bytes when permission changes between checks; not run. This narrows but does not eliminate check/write race; no claim of atomic revocation or cancellation of admitted writes.

F: authored runtime/driver/loopback recovery integration scenario: uncertain applied write, held repeat suppression, TV ownership on next gesture, wrong identity rejection, correct identity recovery and new tap. Recovery observations are injected fixtures, not real identity probes. Corrected earlier regression's expected initial 2-second recovery delay. Tests not run; exact command list only covers scripted connections.

G started: removed power preference switches from diagnostics; reset clears legacy power flags. Localized remaining control preference labels and admission explanation in English/Hebrew. Read-only power status and diagnostic wizard observation remain unchanged pending review. No Android build or TV navigation test run.

G: setup wizard now completes after ordered volume up/down/mute observation; power capture ignored by UI and legacy saved power observation explicitly false. Legacy enum/methods retained for compatibility but no active transition enters POWER. Updated wizard regression, not run. No admission change.

G: public settings navigation helper opens accessibility, package-specific app details and unknown-source install permission with OEM fallback and localized failure message. Setup retains existing onResume permission recheck. No overlay permission requested (accessibility overlay architecture), no restricted-settings bypass, no automatic installation. Exact Sony screens and D-pad behavior unverified.

G: shared accessibility state classifier and localized labels distinguish unregistered, disabled, enabled but disconnected, connected, unknown. Setup updates on state changes while foreground and rechecks before mapping; main uses same classifier. Connected is not proof of runtime readiness or physical admission. Test authored, not run. OEM UI and polling cost unverified.

G: setup now shows localized state-specific guidance and binding-only troubleshooting dialog with actual probe snapshot, explicit separate-service instructions and diagnostics shortcut. No automatic permission changes or security bypass. Probe status refreshed on reopening dialog; no proof of key filtering. Build/TV tests pending.

G: localized 14 diagnostic screen labels and connection messages; IP entry explicitly LTR; diagnostics uses shared permission snapshot and safe settings navigation. Raw protocol/status reports and legacy ControlStatus text remain English intentionally pending separation of UI and machine diagnostics. Build and TV checks pending.

G: shared TV scroll container with locale direction and native descendant focus, 56dp action targets, explicit focused/pressed/disabled visual states; setup dynamic buttons styled at creation. No custom key interception. Native scrolling/focus and contrast require TV validation; dynamically added non-helper controls not comprehensively audited. Build pending.

G: main screen reads current service runtime phase on main thread, separately displays saved acceptance, localizes phase labels and uses phase colors. Reader installed after startup and cleared before disconnect; no extra network probes. ACTIVE is admission state, not real-time reachability. Build/lifecycle tests pending.
