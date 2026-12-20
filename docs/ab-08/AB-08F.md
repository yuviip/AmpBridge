# AB-08F — Runtime reliability

## Context
Read README, PROGRESS, DECISIONS and relevant current code. Baseline 0706249473a130ec369875b3cce033a78ff4c735; reconcile relevant changes. Physical activation blocked; no real writes or power, no security bypass, preserve package/signing and optical audio.

## Work
Review gesture ownership, zero backlog, cancellation, uncertain writes, recovery, stale callbacks and probe gate.

## Acceptance
Regression tests for races and fallback; no replay or power; identity-bound admission.

## Evidence
Record commit, actual checks, limitations and next task. No CI per commit or publication without approval.
