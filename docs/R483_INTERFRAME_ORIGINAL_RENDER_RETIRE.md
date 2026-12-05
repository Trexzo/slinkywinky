# R483 — original renderer interframe retirement regressions

R482's finite eight-frame No Hurt Cam action must not persist a field lease
across a loss of original-game source ownership. This adds three Java 8
executable negative controls to the existing `r482_java8_original_eight_frame_field_action`
CTest target. It does **not** add a live-game input hook or a module toggle.

The test executes the production ASM renderer callback against isolated,
bytecode-generated `ave`/`bfk` fixtures, with a successful first frame
and then a state change **between** renderer invocations:

1. Vanilla `ave.m` GuiScreen opens. The next callback must stop before
   another MAX write, release the saved old-player value, and refuse PASS.
2. Another writer replaces MAX with the legitimate value `37`. Cleanup
   must preserve `37`, reject successful action restoration, and safely
   retire the obsolete lease.
3. `ave.f` world identity is replaced. The next callback must refuse
   another write and restore the old player's value, without treating a
   new world as an authorized player.

The expected test-only receipt is
`R483_INTERFRAME_SOURCE_RETIRE_JAVA8_PASS`. The assertions require exactly
one admitted and paired field action, no remaining lease, and rejection
of successful eight-frame completion in all three cases.

These additions close an *executable regression-coverage gap*, not the
standalone reconstruction gap. Original-client WGL mouse/keyboard ownership,
ClickGUI → native module ACK, persistent original gameplay activation,
and independent live-client acceptance remain outstanding. A GitHub test
PASS validates only this disposable-JVM fixture, not 66-module parity.
