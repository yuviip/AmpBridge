# AB-01 integration review

Shared dispatch, routing and session cores are implemented; legacy facades preserve existing fixture APIs. Generic recovery requires identity evidence; legacy boolean recovery remains diagnostic-only and must not be wired into production. Recovery now retains only previously admitted capabilities. Power is never automatically restored.

Open gates: compile and execute all regression tests; independently recheck manufacturer protocol source; verify discovery and stable identity; validate physical key ownership and lifecycle. In-flight sends already admitted may finish after disable; no cancellation guarantee is claimed. The service remains diagnostic-only. No CI dispatched in this review. AB-01 is not closed.

CI #88 failed at compileDebugKotlin: command alias resolution and cascading generic inference errors. Removed alias and specified feedback and dispatcher type arguments explicitly. Retry requested; no passing result yet.

2026-12-20: CI #94 at 7c94464 completed successfully (unit tests, debug APK, lint, artifact upload). Official Rotel protocol V2 pages 1, 2 and 4 independently checked at https://www.rotel.com/sites/default/files/product/rs232/RC1590MKII%20Protocol.pdf : TCP 9590, discrete power, relative volume, mute toggle, power and volume queries, dollar feedback delimiter. Physical identity and discovery remain open. Mute query page still requires independent check. No live activation.

Independent source recheck: official RC-1590/RC-1590MKII protocol V2.0, https://www.rotel.com/sites/default/files/product/rs232/RC1590MKII%20Protocol.pdf , printed pages 5–6 explicitly document mute?, model?, mac?, ip?, discover?. Discovery response contains IP, port and MAC; example port differs from TCP control port 9590. Broadcast transport and actual MKII model string are not established by this document. MAC is self-reported continuity evidence, not cryptographic authentication. AB-01 implementation and CI gate closed; physical admission remains blocked. AB-02 may proceed.
