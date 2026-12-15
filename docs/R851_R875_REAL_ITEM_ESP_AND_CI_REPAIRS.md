# R851–R875 — two CI repairs + a real Minecraft Item ESP source-to-GL trial

This consolidated GitHub-only batch continues draft PR #5. It makes no
change to the original client or normal Forge launch profile, and does not
claim the full 66 native modules are functional.

## Grounded CI blockers from R850 (commit `06ba98f1`)

- The R850 fast executable Python driver tests did **not** run. The new
  test source itself had a Python syntax error at line 224: an unparenthesized
  string concat split across physical lines and a line-broken quoted
  shell regression fixture. Four CI failures stemmed from this preflight
  import error, **before** either X11/Minecraft game driver could launch.
- R765's source audit expected exactly three
  `SLINKYWINKY_R751_CHEST_GUI` checks, but the newer R790 profile
  independently checks the same environment consent and there are now
  **four** legitimate source boundaries. The native R301/R297 JNI and
  Java 8 gate jobs passed; only the audit failed.
- R733 completed its eight genuine Minecraft Forge RenderTick START/END
  transactions with field restoration. This is a bounded real-game
  source trial, NOT original commercial renderer parity.

The R842 source test is syntactically repaired. R765 now requires all
four distinct consent boundaries; mutation tests change every one of
them independently and must observe failure. The original source
gates themselves were not weakened.

## New R861 independent Item ESP source-to-game integration

This expands beyond Chest ESP/No Hurt Cam. The repository already has:

- R298 first-party native C++ Item ESP controller, with source-ordered
  eligible item policy and quantity merging.
- R300 immutable, current-client-thread real Minecraft 1.8.9
  `EntityItem` snapshots and the R301 native JNI adapter.
- R304 `ForgeEntityEspDebugRenderer` rendering actual native
  `ItemDraw` geometry in `RenderWorldLastEvent` with GL stack cleanup.

However, earlier R304 acceptance was allowed to render an **empty**
Minecraft world, so no standalone positive dropped-item drawing was
proved.

R861 creates exactly one real `EntityItem` holding a 3-diamond stack
on a genuine **integrated Minecraft server thread**. This one fixture
entity spawn is an explicit test-world write and is *not* made by the
Item ESP module.

The fixture is impossible in normal launches: it needs separate
GitHub Actions environment, `SLINKYWINKY_R861_ITEM_CI=1`,
`-Pr861RealItemEspCi`, fresh exact direct JVM TEMP child
`slinkywinky-r304-independent-forge-R861CI`, dummy `R304Offline`,
first-party same-commit `build-r861/libslinkywinky_jni.so`, and the
R300/R301/R303/R304 source profiles. It refuses overlapping
Chest/No Hurt Cam/Anti Debuff test profiles. No user-side installation,
packet changes or normal-world writes occur.

The real Forge client must then:

1. Request `R304-local-only`, spawn the diamond item from the
   actual integrated server and observe it through R300.
2. Report **positive real R298 C++ JNI Item ESP rows**, including
   the raw observed `EntityItem` count. No Java fake `ItemDraw`.
3. Issue 64 actual `RenderWorldLastEvent` callbacks with a positive
   native `EntityPlan`. `drawVerifiedItems` enforces a positive
   item quantity and calls the existing full R304 GL11 item marker
   renderer between two `GL11.glGetError` witnesses.
4. Retire the native source, record the bounded receipt and close
   the disposable Minecraft client. Missing rows, GL errors or
   altered world owner fail.

R875 separately invokes the actual ForgeGradle 2.14.1 / Java8 client
under Xvfb/Mesa software GL, after a same-commit C++ JNI build,
source mutation preflight and executable synthetic-receipt tests.
Crash reports, FML/game logs and checksums are collected as a bounded
7-day artifact through the extended R785 collector, even on failure.

The test does **not** verify the original commercial event-18
priority, original item count font/colors, exact ESP pixel appearance,
ClickGUI enablement, persistent module state or running inside the
unmodified injected original JVM. GL submission is not pixel parity.

## R872/R875 verification and remaining scope

R872 extracts and actually executes the inline Python acceptance
verifier from the real Item ESP shell driver with normal and adversarial
log receipts, requiring real positive native item rows, 64 GL frames,
the exact fixture, fail-closed invalid provenance and no fake
commercial renderer claims.

R875 source mutation tests require the actual integrated server spawn,
same-commit C++ JNI, genuine R304 entity renderer and exact user/CI
isolation. Existing R850 source and executable receipt checks remain
part of the PR; their previously blocked R738/R780 real-client jobs
must rerun after the R842 syntax repair.

**Acceptance status at authoring:** R733 real Forge eight-frame
No Hurt Cam path passed on R820/R850. R738 X11 No Hurt Cam, R780 X11
Chest ESP and new R861 Item ESP have not passed on this new commit.
The draft PR remains unmerged; the 66-module fidelity goal remains
incomplete.
