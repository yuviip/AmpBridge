# Independent protocol source check — 2026-12-20

Retrieved https://www.rotel.com/sites/default/files/product/rs232/RC1590MKII%20Protocol.pdf (14 pages).
Revision 2.00 dated July 16 2019; page 2 explicitly includes MKII, TCP 9590, discrete power, volume up/down, mute, range 0–96. Pages 4–5 document power, volume and mute queries; page 6 documents model, MAC, IP and discover queries. Modern feedback uses dollar terminator.
The model example is RC-1590, not a confirmed MKII response. Exact MKII model string remains unverified. Discovery example port 9596 does not establish broadcast transport or discovery port. No broadcast implementation authorized on this evidence. MAC is self-reported, not authentication.
CI #116 passed at 6fd399b; subsequent network binding and shared gate changes are not yet CI validated. No physical activation.
