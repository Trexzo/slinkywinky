# R738–R750 — real Minecraft keyboard/mouse event path for No Hurt Cam

This single GitHub-only combined batch advances the R717 finite
No Hurt Cam Forge 1.8.9 trial from a directly simulated GUI callback
to a **separate, real operating-system input integration path**.

## Two distinguishable CI profiles

**R733** remains the simpler first-party programmatic callback witness:
a real Minecraft integrated world and real `GuiScreen.actionPerformed`
invoked directly by a CI-only helper, NOT an OS mouse event or
physical human click.

**R738** is now an independent profile. In a separate fresh direct child
of JVM TEMP, GitHub's Xvfb software display runs real Minecraft 1.8.9.
The client creates the integrated singleplayer world (in CI ONLY),
prints a readiness witness, then **waits** for XTEST OS input. The
workflow's `xdotool` driver finds and focuses the actual LWJGL window,
presses F6 over X11, waits for the real Minecraft key binding and
`GuiScreen` opening receipt, and sends an X11 mouse click to the
center of the actual button. The normal Minecraft GUI dispatch must
then call `GuiScreen.actionPerformed`; the R733 direct-callback helper
is not part of this execution path.

Only after a genuine Forge `RenderTickEvent.START` has applied the
`maxHurtTime` sentinel, eight camera-render END readbacks,
and restoration of the pre-test player value, may the client print
`R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS` and shut down.

**OS-injected input is automated input, not a physical human click**;
the native commercial Slinky GUI is not attested. Every R738 receipt
includes `physicalClickVerified=0` and `originalRenderer=UNVERIFIED`.

The test cannot run without all CI consent controls: `GITHUB_ACTIONS`
and `SLINKYWINKY_R717_NO_HURT_GUI=1`, exclusive
`-Pr738NoHurtCamOsInputCi` ForgeGradle option, runtime
`-Dslinkywinky.r738NoHurtCamOsInputCi=true`, the distinct
`R717Offline` identity, and a fresh named `R738CI` TEMP gameDir.
It refuses simultaneous R733/R381/R386/R391 trials and is OFF in
ordinary preview and user/game launch.

## Verification included

- R737 source contract updated for the two explicitly distinguished
  CI profile world names (R733/R738); the R733 no-human-click
  nonclaim remains.
- R744 has 1,024 *successful* eight-frame field/GUI sessions plus
  1,024 *interrupted* sessions, each verifying old-player restoration.
- R750 adds source mutation tests ensuring real X11 key and mouse
  events, actual LWJGL focus/window selection, no programmatic callback,
  exact ordered in-game receipts, independent TEMP/consent gates,
  and CTest/Java 8 wiring.
- The dedicated GitHub Actions workflow builds/runs a Java8 session
  stress suite and a real isolated Minecraft 1.8.9 Xvfb client.

The original 66-module reconstruction is **NOT complete**. R738
does not authenticate the original JNI/module dispatcher or compare
the original commercial renderer's visual behavior to Minecraft
screenshots. Exact-head real OS-input CI must pass before claiming
that this stronger integration path actually worked.
