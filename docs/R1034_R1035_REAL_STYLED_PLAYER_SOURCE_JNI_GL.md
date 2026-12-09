# R1034–R1035: Real Minecraft R308 first-party styled Player ESP source trial

## Why another real-game trial

The exact R1033 GitHub head `45ffa37e` passed **37 of 37**
workflows, including a real Minecraft 1.8.9 singleplayer
`EntityOtherPlayerMP` fixture and native R299 C++ JNI
event 0/18/6/7 -> R307 source eight-corner projection -> **64 actual
OpenGL 2D screen frames**, with zero reported GL errors.

R308 native source selection and settings had previously been tested
off-game only. The existing `ForgePlayerEspScreenRenderer.drawStyled`
was intentionally *not* callable from regular ForgePreview because a
normal Minecraft player does not supply original Slinky target,
friend/relationship and RGB settings. This trial leaves that
restriction intact and adds **only a separate explicit GitHub Actions
CI fixture**.

## Narrow, explicit opt-in

- Existing `-Pr1027RealPlayerScreenCi` plus independent
  `-Pr1034StyledPlayerScreenCi` are BOTH mandatory. Same isolated
  canonical JVM TEMP child `slinkywinky-r307-independent-forge-R1027CI`
  and offline `R307Offline` dummy identity; isolated jobs never share
  mutable gameDirs. Neither normal profiles nor the original launcher
  opt into this trial.
- Requires `GITHUB_ACTIONS=true`,
  `SLINKYWINKY_R1027_PLAYER_SCREEN_CI=1`, and
  `SLINKYWINKY_R1034_STYLED_SCREEN_CI=1`. No default feature toggle
  or locally installable gameplay path is created.
- The explicit fixture supplies color mode **manual**, dummy
  relationship flags 0, target=false, RGB enemy
  `(0.20,0.65,0.90)`, name `(0.25,0.75,0.95)`,
  health-bar enabled, bounding box enabled, fill enabled,
  hurt animation enabled and line width `1.5`.
  These values are **CI test inputs, not recovered original
  settings, actual friends, player usernames or commercial UI
  colors**. The C++ R299/R308 controller remains the sole source
  of sorted output rows and the selected post-filter RGB.

## Native stage and row continuity

Inside the original opt-in Forge PlayerTick.END read-only source
path, `ForgeR1034StyledPlayerScreenAdapter.stage` verifies one
owned self player and, after insertion, only one known
`R1027Dummy` UUID. It preserves the exact raw source order and
calls existing first-party `EspNativeReadOnlyPreview.stageScreenStyle`
*after native observe and before source event 0*. R308 C++ code
verifies the same world/player/generation/tick and rejects duplicate
source style stages. Source event 18 then collects filtered players;
source event 6 collects same-tick render data.

At actual `RenderGameOverlayEvent.Text`, native source event 7
produces the same real R299 JNI `ScreenPlan`. In the independent
styled CI path only, `screenStylePlan` uses first-party C++ JNI
`nativeScreenStyleRows`; style metadata is validated for exact
identity and one row, line width, settings and RGB; the existing
`Frame.projectStyledSource` checks source-index alignment.
The separate adapter alone invokes real
`ForgePlayerEspScreenRenderer.drawStyled` and verifies GL errors
on the calling live Forge overlay thread. Ordinary R1027 remains
the unchanged unstyled source-renderer path.

Before the synthetic player arrives, a zero-row screen is rendered
by the pre-existing unstyled source renderer, rather than fabricating
a styled row or failing startup. World and style JNI modules are
read-only: the single test-fixture client-world insertion remains
the only intentional world write.

## Acceptance

`R1035` is an additional real GitHub Actions CI workflow that
builds the exact native JNI library, SHA1-prefetches official Mojang
assets into the exact ForgeGradle cache, launches real Minecraft
1.8.9 with Mesa/Xvfb and requires ordered in-game receipts for
R1034 styled CI admission, native style staging, positive C++ JNI
source event18, actual event7 styled source RGB and **64 consecutive
positive styled GL frames**. It also requires the existing 64-frame
R1029 native unstyled-run contract fields, original pixel nonclaims,
and early abort checks. Strict source-mutation cases test skipped
style staging, forged source identity, mismatched RGB, unapproved
CI opt-in, missing native phase 7, removed row alignment and
incorrect frame retirement.

This acceptance does not imply the original commercial Slinky
client's event dispatcher, real online players, actual target/friend
relationships, GUI settings, module activation or pixel parity.
The repository's 66 registered modules are **not** all reconstructed
or gameplay-enabled. Keep PR #5 draft/unmerged.

## R1040 — platform portability hardening after acceptance

R1039's *unrelated* R875 Item ESP real-game job failed on the
`ubuntu-latest` image after it resolved to Ubuntu 26.04, because
the runner's current package metadata does not offer
`x11-xserver-utils` or `libopenal1`. Its source tests and exact
first-party JNI library build passed before that package step. R1040
pins seven graphics/X11-era Forge 1.8.9 CI game jobs to Ubuntu
`24.04` rather than a moving latest image, without skipping real
OpenGL, JNI, asset integrity, or fixture acceptance. Source-only
jobs can still use latest; only the real-game graphics jobs have the
legacy native dependency constraint.

A new executable 13-case mutation regression test verifies that
each relevant job has exactly one stable real-game runner, explicit
package installation, Mesa/OpenAL, Xvfb, and a real `xvfb-run`
command. R875 and R1035 source and game preflights execute this
test; R1040 must still pass fresh exact-head CI before claiming the
dependency stabilization is accepted.

## Exact-head status

- [x] R1033 2D **unstyled** native JNI+Forge GL 64-frame CI PASS,
      37/37 total successful workflows.
- [x] **R1035 styled first-party JNI source + real Minecraft 1.8.9 GL accepted**:
      exact R1039 head `4785de939fe565741040a9403580269c9f0d883d`,
      workflow `48411832128`, success job `148690561967`.
      Game source saw native R308 style stage, real R299 event18,
      R308 native event7 RGB 0.20/0.65/0.90, line width=1.5,
      one styled source-identity-aligned row and 64 positive GL frames,
      with `glError=0` verified by the shared strict acceptance.
      `originalGuiSettings=UNVERIFIED` remains mandatory.
- [ ] Original standalone client, original screen colors, style options,
      real multiplayer row identity and all-66 lifecycle parity.
