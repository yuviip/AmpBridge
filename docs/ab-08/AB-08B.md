# AB-08B — Accessibility hardening

## Context
Read README, PROGRESS, DECISIONS and relevant current code. Baseline 0706249473a130ec369875b3cce033a78ff4c735; reconcile relevant changes. Physical activation blocked; no real writes or power, no security bypass, preserve package/signing and optical audio.

## Work
Stage initialization after binding; fence key routing; clean partial startup and teardown; isolate minimal diagnostic binding without key filtering or network.

## Acceptance
No pre-bind runtime work; failure leaves no admission; lifecycle regression tests; diagnostic mode cannot compete.

## Evidence
Record commit, actual checks, limitations and next task. No CI per commit or publication without approval.
