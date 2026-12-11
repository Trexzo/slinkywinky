# Real Windows standalone operator executable acceptance

The independent Windows operator executable test launches the built GDI and GL11
desktop windows as real child processes, with a private temporary LOCALAPPDATA.
It identifies only those child-owned HWNDs and tests startup, bounded shutdown,
relaunch, and independent appearance document ownership. It does NOT attach
to Minecraft, control external windows, inject code or synthesize system input.

The GDI frontend now uses the same real foreground/focus admission concept
as the existing GL11 frontend, including keyboard, mouse-click and wheel
controls. Background or stale messages cannot mutate its local profile.
Repeated C/G/W/P/L keydowns are ignored; navigation arrow repeat remains.
Loss of focus clears an in-progress expanded parameter selection.

WM_PRINTCLIENT now routes into the existing GDI render function; this lets
Windows request offscreen rendering of THIS preview without another renderer.
The test asks PrintWindow for this child window's own client pixels, verifies
the default/retained accent when available, and preserves real GL11 painting
acceptance through the existing isolated WGL tests and desktop measurement.

A hosted Windows CI worker may not provide an interactive foreground desktop.
In that case the test reports GDI_focus_admitted=0 or GL11_focus_admitted=0
and does not claim that operator keystrokes or focus transitions were accepted.
Likewise, client pixels are reported individually; Windows environment
limitations are recorded instead of misrepresenting an unavailable display.
Close/reopen and process startup must still pass regardless of foreground.

The fixture uses only its own temporary directory. Only its created child
processes may be terminated during exceptional cleanup. It preserves all
existing source-provenance, configuration-schema and module-authority limits.
Historical authenticated original parity remains 0/66 accepted.

## Canonical GDI keyboard focus and real numeric editing

The GDI standalone executable previously retained a second, ad-hoc
`focusedParameter` selection, while arrow keys only scrolled the viewport.
Its keyboard behavior therefore diverged from GL11's already accepted
`MenuNavigation`: an operator could not reliably select a row and adjust
its numeric parameter without first using the mouse. Focus loss retired
the GDI-only state but not the canonical navigation selection.

GDI now uses its application-owned `MenuNavigation` for tab selection,
mouse row focus, preview switches, expansion, keyboard row navigation and
the existing bounded primary-setting adjustment. Up/Down selects rows and
scrolls when the focus moves beyond the current viewport; Enter expands,
Space toggles only admitted first-party preview flags and +/- adjusts only
the expanded supported parameter. Mouse-wheel scrolling remains available.
A focus loss clears the canonical focus so a stale selected parameter cannot
receive a blind edit after a foreground change. The retained GDI renderer
marks the actual canonical focused row without changing its file format or
adding any gameplay action.

The existing cross-platform navigation regression now exercises focus loss
and owner-thread refusal. The existing real Windows executable acceptance
uses keyboard navigation to select and expand Auto Clicker, increase its
native profile CPS, toggle the local preview setting and verify that the
saved typed profile contains those admitted changes. These operator checks
remain conditional on the worker providing actual foreground/focus ownership,
as explicitly reported by the existing test; they are not falsely reported
as successful physical input when hosted Windows cannot provide it.

This consolidation eliminates a separate mutable selection owner and its
mouse/keyboard synchronization rules rather than expanding the preview
feature set, replay infrastructure, or original-source parity claims.
