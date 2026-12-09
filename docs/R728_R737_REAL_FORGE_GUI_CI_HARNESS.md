# R728–R737: real Forge runtime GUI/render integration and CI acceptance

Combined GitHub-only implementation on draft PR #5. No local
installation, no enabled default behavior, no merge. This builds on
R717–R727 and repairs its source-audit failures.

## What changes

The R717 manually consented local-world F6 trial remains intact.
A **new, explicitly CI-only** `-Pr733NoHurtCamGuiCi` ForgeGradle
runClient profile can now start a **real Minecraft 1.8.9 integrated
world** and exercise the real `GuiScreen.actionPerformed` and
`FML RenderTickEvent.START/END` callbacks with an eight-frame
`EntityLivingBase.maxHurtTime` sentinel/restore transaction.

Unlike user-driven F6, the CI profile calls the actual screen's
protected callback via a specially gated method. **This is a
synthetic GUI click made inside the running Minecraft client, not a
physical mouse click.** Logs say
`simulatedGuiClick=1 physicalClickVerified=0` so they cannot be
promoted to evidence of actual human UI input or original Slinky GUI.

The CI profile is impossible to activate without **all** of:
`GITHUB_ACTIONS=true`,
`SLINKYWINKY_R717_NO_HURT_GUI=1`,
`-Pr733NoHurtCamGuiCi`, the distinct
`-Dslinkywinky.r733NoHurtCamCi=true` runtime flag provided by
ForgeGradle, R717 property, `R717Offline` dummy session and a new
named direct-child-of-TEMP gameDir. It refuses R381/R386/R391
parallel field/action profiles. No user/peer installation can select
this profile through the default launcher.

On CI completion the trial checks that the original old-player
field value is restored after eight verified render END readbacks,
prints R724 and R733 receipts, and exits the actual client. On
source drift, missing END, or failed restore, it logs an abort and
cannot produce a successful acceptance receipt.

## Exact gates

- R716 source audit now requires **both** JNI callsites and **both**
  511-mask assertions, so mutating the first cannot be masked by
  a still-present second.
- R727 source audit now requires the actual render-phase END guard
  (not just the client tick END) and the precise R379 conflict guard.
- R737 static audit checks the build.gradle exclusivity, real CI
  source entrypoint, simulated-click nonclaim, actual JVM runClient
  workflow, isolated world launch and ordered receipt parsing.
- Existing R720/R721 Java8 game-field admission regressions are
  unchanged and remain executable.
- The independent real Forge 1.8.9 JAR build continues verifying
  source compatibility. The dedicated R733 GitHub workflow **must
  actually pass** before reporting runtime acceptance.

## Remaining verification

This is neither the original commercial client's renderer event
registration nor an authenticated reconstruction of the original
injected SlinkyWinky GUI. The target of 66 original modules remains
incomplete. CI software-rendered integrated-world acceptance does
not substitute for manual real-user F6 testing or parity against
the original standalone Slinky runtime.
