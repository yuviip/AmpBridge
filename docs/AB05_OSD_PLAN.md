# AB-05 — volume overlay

AB-04 candidate CI #167 (50613643334) completed successfully at b440fb4. Physical admission, protocol verification and cross-session dispatch exclusion remain open.

Implement a non-focusable accessibility overlay at bottom center, rounded translucent surface, blue accent, localized volume/mute labels, RTL support. Show only fresh observed feedback from the active session; no guessed increments or stale target values. Driver scale determines normalized progress. Partial observations must not invent missing fields. Hide on reset, unbind, interruption or unavailable status. Refresh dismissal on each fresh observation; approximately three seconds after last feedback, slide/fade out. No audio path changes.

Implement pure presentation state and tests first, then Android rendering and lifecycle wiring. Diagnostic build remains locked. Batch CI at meaningful milestone.
