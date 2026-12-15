# R506 — owner-tick one-shot GUI mouse candidate intake (read-only)

R498/R499 paired the original-name \`axu.a(III)V\` press and
\`axu.b(III)V\` release callbacks, but the R504 finite mounted-screen
trial did not consume a completed candidate on the authenticated
\`ave.s()V\` owner tick.

R506 closes that gap: after the original GuiScreen owner identity and
same world/player epoch are verified, and after the R505 Escape and
R504 expiry checks, the owner tick drains at most one currently pending
press/release candidate from
\`OriginalVanillaGuiEventBridge.takeCandidate(port,ownedScreen)\`.
It retains only a primitive count, last candidate sequence and button
for trial diagnostics; no game object reference or typed character is
exported. An old released gesture overwritten by a newer press cannot
be replayed. A held press cannot create a candidate. Escape, replacement
screen, world/player change, tick expiry, foreign thread and owner
mismatch all prevent intake.

This **does not** hit-test a GL11/native ClickGUI row. The consumed
candidate is not a hardware input authentication, module request,
module-owner acknowledgement, or gameplay effect. JNI and native module
actions remain disabled in the finite opt-in mode
\`minecraft-original-guiscreen-mount-r504\`.

Java 8 fixture regressions:
- \`r506_java8_original_gui_tick_candidate\` checks latest-only, one-shot
  draining, unreleased press denial, foreign-thread isolation, Escape
  precedence and owner-thread screen retirement.
- \`r506_java8_original_gui_tick_world_revoke\` checks a released gesture
  is denied and the GUI closes when the original player changes before
  the next owner tick.

Both run in a disposable synthetic original-name JVM, **not** a live
Minecraft client or physical keyboard/mouse test. Source-pinned
original-runtime validation is required before advancing to the painted
native menu and module-owner acknowledgement.

Next integration boundary: authenticate the actually painted menu frame
and event coordinates on the game owner, then transport a separately
validated gesture to the existing native
\`GuiModuleControlHandoff::request_painted_native_toggle\`. Preserve
epoch, capability and ACK gates; do not broaden preview-only modules
into active gameplay claims.
