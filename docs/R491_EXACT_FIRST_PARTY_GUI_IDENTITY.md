# R491 — exact first-party vanilla screen identity admission

R485/R490 discover only original Minecraft 1.8.9 GuiScreen source
shapes. The dormant Java 8 original-owner port in R486-R489
previously accepted any non-base `axu` subclass from the pinned
game classloader. That was insufficient to identify the specific
first-party SlinkyWinky GUI: other vanilla, Forge, or modded screens
could satisfy the same assignability and loader checks.

R491 changes the package-local owner binding to require a separately
admitted, **exact** first-party screen `Class<?>` identity. The
class must be a concrete, direct subclass of original `axu` from
the same loader and be the exact class resolved by that loader.
`open(candidate)` then accepts only objects whose runtime class
equals that admitted identity, never an arbitrary `axu` subclass,
base screen, or sibling class. No reflective source shape or
classloader membership is represented as proof of authenticity.

Original class SHA/source identity, the new first-party subclass's
bytecode provenance, loaded-class uniqueness, and legitimate game
thread remain external prerequisites. No production attach path
creates or binds this class yet, and no physical input is captured.

The disposable Java 8 R486 smoke now supplies explicit `r486`
first-party fixture class identity and checks that `axu`, a
separate loader's `r486`, null identity and same-loader sibling
`r491` are all rejected. Existing world/player epoch and
disconnected-menu close/retry checks remain in place.

This is a provenance hardening prerequisite for a future real-game
owned screen; it does not demonstrate original Minecraft physical
input or native module activation. All modules remain gated pending
runtime acceptance.
