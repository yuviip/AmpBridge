# AB-02 integration review

Candidate implementation: bounded private IPv4 discovery, read-only model/MAC probes, explicit manual target verification, Android LAN scope, cancellation and continuity classification. No service activation or UI wiring.

CI requested for unit tests, debug APK and lint. Passing CI does not establish physical discovery or identity. Exact model string and MAC format remain physical verification gates. Protocol source claims in prior notes require independent source retrieval before relying on them.

Known limitations: /24 through /30 only; 45-second scheduling window plus cleanup, incomplete scans possible; default-route sockets are not bound to the selected Android Network; polling can miss transient network changes; socket interruption is not guaranteed; process scan gate does not yet coordinate manual probes. Self-reported MAC is not authentication. Changed endpoint requires explicit reselection and fresh admission. Manual fallback must remain available. No automatic target selection.

Owner CI policy: ordinary commits skip runner execution; [run ci] opts in to a consolidated validation; manual dispatch remains available.

M1 remains open pending CI and review of outstanding safety constraints. Physical acceptance remains separate.
