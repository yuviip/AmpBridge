# AB-03 integration review

Implemented candidate wizard: explicit discovery/manual selection, read-only verification, accessibility consent and connected-service check, foreground key observation, optional power observation, diagnostic completion and separate preferences. No live admission or command dispatch added.

Reset clears saved diagnostic evidence. Opening a new wizard also clears it (conservative restart policy). Evidence is informational, never authorization. Service polling is not proof of uninterrupted connection. Power key observation is not standby/wake verification. Physical TV focus, key delivery, locale/RTL and service lifecycle remain unverified. Manual verification uses default network routing; discovery binds its sockets to the selected network. Official Rotel protocol evidence remains independently unverified. No release or activation authorized.

Batch CI requested by commit marker. Compilation, unit tests, lint and APK build must pass before claiming CI verification. Physical acceptance remains separate.
