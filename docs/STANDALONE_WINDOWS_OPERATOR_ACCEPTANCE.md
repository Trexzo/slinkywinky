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

## Unified Win32 foreground admission and HUD process ownership

The real standalone HUD still accepted background `WM_KEYDOWN` messages
even though the independently accepted GDI and GL11 menus required
foreground and exact window-focus ownership. Consequently a posted
background Escape could dismiss the HUD and held C/A keys could rapidly
flip its local display settings. These are actual input/lifecycle
inconsistencies, not missing gameplay functionality.

The three standalone Windows executables now use the same
`windows_preview_foreground.hpp` predicate. It requires the caller's
own HWND to be visible, not minimized, foreground and exact-focus
owner before treating keyboard events as operator input. GL11 retains
its separate foreground-only predicate for passive hover chronology.
Background keydown now refuses before canceling a pending GL11 mouse
gesture; GDI continues to protect mouse wheel and click inputs.
GL11 clears its canonical focused row on loss of exact focus or
application activation, matching GDI. The HUD ignores repeated C/A
keydown toggles while allowing normal first-press edits.

The existing Windows real-child-process acceptance executable is reused
for an independent, bounded HUD process lifecycle test, registered only
when both standalone menu and HUD preview targets exist. It observes
an actual HUD HWND, posts background Escape with a separately owned
foreground sentinel, verifies the HUD remains running when that
background condition can be observed, and requires a clean child exit.
If foreground acquisition succeeds, a genuinely admitted Escape must
close the HUD with code zero; otherwise the test closes its own child
via WM_CLOSE. No external-window inspection, Minecraft interaction,
process injection or additional graphics test infrastructure is used.
The test records observed foreground and background evidence separately
rather than mistaking CI desktop limitations for acceptance.

The three application's rendering profiles, storage documents, existing
cross-process CAS, C++ ABI and source-provenance boundaries are unchanged.

## Numeric drag lifetime and rapid successive edits

The independent Win32 GL11 controller already admits short, owner-bound
mouse drags, but its shared `MenuMouseGesture` applied a discrete button
double-click fence to all hits, including sliders and range handles. Two
separate valid drags of the same handle inside the 500ms default Windows
double-click interval therefore discarded the second value. The Win32
`WM_LBUTTONDBLCLK` handler also canceled every second press, making
that behavior unavoidable when the class registered `CS_DBLCLKS`.

The gesture controller now treats numeric sliders and ranges as continuous
input: each fresh owner-verified press, current-frame capture and terminal
release can commit, regardless of preceding numeric commits. The established
double-click fence is unchanged for discrete tabs, toggles, expanded rows,
and other button-like actions. The GL11 window routes only verified numeric
double-click downs into its existing common mouse-down handler; all
non-numeric double-click downs remain canceled. Foreground, exact input
focus, render epoch, dragged-widget identity, source geometry and bounded
held time remain independently enforced.

A second real lifecycle issue was identified on Windows capture transfer:
`WM_CAPTURECHANGED` retired the gesture but not its `MenuState`
numeric-drag preview, leaving a temporary tooltip/value active and
preventing subsequent drags. It now retires both leases without recursive
capture release or committing any source value.

The existing cross-platform R148 numeric-drag regression exercises two
rapid successful slider commits with distinct saved typed values and
two independently admitted range-handle drags within the same OS interval.
The established R98 gesture tests continue to enforce duplicate-button
and stale-frame rejection. No new framework, game interaction,
proprietary source correspondence or rendering micro-optimization is
introduced. Windows real-executable lifecycle and resource profiling
remain unchanged acceptance gates; headless process tests do not assert
that physical rapid dragging was observed.
