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
