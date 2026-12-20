# Rotel protocol evidence — 2026-12-20

Primary source: https://rotel.com/sites/default/files/product/rs232/RC1590MKII%20Protocol.pdf
Official product: https://www.rotel.com/product/rc-1590mkii
Document revision 2.00, July 16 2019; sections 1–2 apply to RC-1590MKII. Reviewed indexed pages 1, 2, 14; full document reconciliation remains pending.

| Item | Vendor evidence | Code comparison |
|---|---|---|
| TCP 9590 | p2 | matches all three transports |
| Relative volume and mute toggle | p2 | matches feedback transport |
| Status queries for volume, mute, power | p14 | matches status probe |
| Model and MAC queries | p14 | matches identity probe |
| IP and discovery queries | p14 | documented; not needed for this change |
| Volume bounds | p1–2 | minimum 0, upper 96; matches parser |
| V2 feedback terminator | p1–2 | matches dollar-delimited parser for basic status |
| Query termination | p1 generic exclamation rule vs p14 explicit question-mark queries | preserve explicit query syntax pending full section 2 review |
| Unsolicited status | p2 | transport cannot prove causal attribution from matching field alone |
| Variable-length text | p1 | current delimiter-only parser does not implement general text framing |

Vendor documentation is not physical evidence. Actual firmware, identity response formatting, standby behavior, unsolicited same-field feedback and safe operating limits remain unverified. Do not enable real writes. Power remains deferred. No protocol code changed in this commit.

Next: inspect existing socket fixtures, add shared loopback-only simulator and fault scenarios, reconcile full query section and framing, assess ambiguous feedback before admission.
