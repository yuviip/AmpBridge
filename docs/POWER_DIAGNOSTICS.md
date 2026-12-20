# Power diagnostics (read-only)

No power command is transmitted. Screen broadcasts and interactive state are observations, not proof of standby.

1. Record exact Sony model, firmware, Rotel network standby settings and diagnostic APK commit.
2. Enable diagnostic accessibility service. Capture adb logcat -v time -s RotelDiag:I.
3. Record baseline, then perform three remote standby/wake cycles, noting physical TV and amplifier state. Check whether POWER/TV_POWER keys, SCREEN_OFF/ON and interactive state correlate.
4. Repeat with launcher, streaming app, external input and screen-only/picture-off mode if available. Distinguish picture-off from standby.
5. Check whether service reconnects or is killed and whether network remains available during transition. A missing log is not proof of a missing event.
6. Do not send power commands until official Rotel protocol and standby network behavior are verified and owner approves a controlled test.
7. Disable accessibility service and ADB after testing.

Gate: reliable distinguishable lifecycle signal, no false standby from picture-off, usable network window, verified discrete power commands and recovery. Otherwise power sync stays disabled; volume feasibility is independent.
