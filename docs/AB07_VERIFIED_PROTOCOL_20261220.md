# Vendor protocol verification — 2026-12-20

Official PDF successfully retrieved and inspected: https://www.rotel.com/sites/default/files/product/rs232/RC1590MKII%20Protocol.pdf

14 pages, revision 2.00 dated 2019-07-16. Sections 1 and 2 explicitly apply to RC-1590MKII. Printed pages 2–6 document TCP 9590, vol_up!, vol_dwn!, mute!, power_on!, power_off!, volume?, power?, mute?, model?, mac?, ip?, discover?. V2 feedback uses dollar terminator; volume 00–96. Power states on and standby. The discovery example advertises 9596, while the explicit TCP control setting is 9590; do not infer discovery transport from that example. Model example is RC-1590, not a captured MKII response.

This closes documentary retrieval only and supersedes unsupported earlier retrieval claims. Actual model response, standby network reachability, Sony lifecycle, and command behavior remain physical gates. No live commands or CI performed.
