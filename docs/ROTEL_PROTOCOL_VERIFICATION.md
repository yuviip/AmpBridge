
# Rotel protocol verification — 2026-12-20

Official source: https://www.rotel.com/sites/default/files/product/rs232/RC1590MKII%20Protocol.pdf

Revision 2.0 (2019-07-16), sections 1–2, applies to RC-1590MKII. Verified TCP 9590, ASCII, no CR/LF, dollar-terminated feedback, vol_up!, vol_dwn!, mute!, power_on!, power_off!, volume range 00–96, power? and volume?. The mute? query is verified on page 5 of the manufacturer's PDF (https://rotel.cn/sites/default/files/product/rs232/RC1590MKII%20Protocol.pdf#page=5): mute=on$ or mute=off$. All currently implemented command and mute feedback literals match the V2 documentation. Discrete power commands are documented but standby network availability remains physically unverified.

No discovery or stable identity mechanism established by the reviewed pages. Status response alone is not identity. No live admission or service wiring authorized. Existing generic and legacy implementations remain parallel pending regression validation. No CI dispatched.
