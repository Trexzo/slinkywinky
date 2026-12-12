# R1250 original Minecraft 1.8.9: one ASM tick, two field actions

This is a meaningful gameplay-path consolidation, NOT an independent
third competing instrumentation hook. The existing original
`ave.s()V` Java 8 source-authenticated game tick now supports a
**separately enabled Sprint companion to No Jump Delay**.

- Original No Jump Delay retains its existing `pr.bn:I` zero cooldown
  write and immediate same-tick readback.
- The new Sprint port matches original base Entity `pk.aw()Z`
  isSprinting and `pk.d(Z)V` setSprinting, original
  `bew.b:Lbeu;` / `beu.b:F` movement-forward, and original
  `wn.bS()Z` isUsingItem, using exact classloader/CodeSource and
  original world/player/GUI ownership.
- Sprint is written **true only** when movement-forward is at least
  0.8, the player is not using an item and not already sprinting,
  with readback required. It never writes sprint=false, changes
  key bindings or sends its own packets. Vanilla retains control
  over subsequent sprint disabling and network synchronization.
- The game session stops both modules on a fresh F8 press after
  release, owner/GUI/world mismatch, fault, or the finite 36,000
  original-tick bound. A single pinned `ave.s()` retransformation
  restores the original game class.
- Both modules require the existing No Jump Delay consent flags.
  Additionally, choosing the combined option
  `--original-no-jump-and-sprint=36000` requires
  `SLINKYWINKY_ORIGINAL_SPRINT_ACTION=1`. The one ZIP's
  `slinkywinky_no_jump_delay.ps1 -WithSprint` supplies the extra
  consent only for that explicit invocation. Default No Jump Delay
  behavior is unchanged.

**Executable synthetic Java 8 tests** now generate a more accurate
`pk -> pr -> wn -> bet -> bew` original-player hierarchy. The
`r1250_java8_original_combined_jump_sprint` CTest executes actual
production ASM and both source-reflective action ports. It verifies
both field changes, item-use disqualification, idle/forward movement,
no redundant writes, GUI epoch closure, foreign-thread refusal
and shared F8 shutdown.

**Not verified:** a live original Minecraft 1.8.9 client, authenticated
physical hardware input, historical SlinkyWinky Sprint behavior, or
native C++ Sprint owner and original ClickGUI control. The original
66-module target remains incomplete. Synthetic source-shaped fixtures
must never be reported as original-client parity.

## R1250.1 fast independent Java 8 source gate

The existing R1205 original source GitHub workflow now compiles the
**actual production** `OriginalVanillaJumpTicks189Port`, the new
`OriginalVanillaSprint189Port`, and the one-hook trial using Java 8
plus pinned ASM5. It runs both R1241 and R1250 synthetic JVM source
fixtures alongside the original two-class mouse transaction. This is
separate from the heavyweight Windows CMake/JVMTI/CTest package gate,
so a new Java regression fails early rather than relying solely on a
large native rebuild. The separate Java8 source gate cannot attest
behavior inside an unmodified original game process.
