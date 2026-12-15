# R517 — actual original Sprint owner reviews source-matched GUI request

R516 introduced a real GL11-painted Sprint input intent sourced from the
original Minecraft 1.8.9 GuiScreen press/release pair and authenticated
against the next original game tick. That proves only input intent; no
native module owner had received a source-matched request.

R517 adds an **independently opted-in original-native owner review**
to the SAME source observation context. This is a genuine C++ owner
boundary, not a local Java preview switch, independently copied
ModuleArrayList state or a synthetic module acknowledgement.

## Native control transport

The original in-process \`ObservationRuntime\` now owns a
\`OriginalSprintOwnerRequestGate\` alongside its existing R467
\`OriginalSprintDisabledOwnerBridge\` and R516 input lease. The
new \`nativeConsumeSprintIntentForOwnerReview\` entry verifies the
actual painted Sprint switch/press/release and commits a one-shot
pending enable *request proposal* with the source tick, candidate ID,
world generation and exact original catalog index 25. The native
owner session refuses duplicate or foreign-thread offers.

The original game tick then invokes
\`nativeReviewSprintOwnerRequest\`. It validates the same real
\`OriginalSprintSourceLedger\`, existing C++ disabled Sprint owner,
same source tick and world epoch, unchanged Sprint selection and
actual original GUI state before the owner can review the request.

Critically, the R467 controller still lacks **authenticated original
movement, keybinding state and item-use phase**. Its original-game
adapter intentionally supplies placeholders ONLY while disabled.
So the new owner-side
\`OriginalSprintDisabledOwnerBridge::deny_unverified_sprint_enable\`
checks actual module-owner state and explicitly **denies** the
request. The existing native module controller's selection stays
disabled. The request gate cannot fabricate an ACK, invoke
\`request_module({"Sprint",true})\`, or write a Minecraft field.

The denial wire is fixed at 11 longs:
\`[v1, requestId, candidateId, observedTick, worldGeneration,
SprintCatalog=25,enableProposal=1,dispatchedToLiveController=0,
acknowledged=0,activeInWorld=0,deniedMissingInputs=1]\`.

On the Java game-owner thread the R517 mode checks ALL 11
fields against the originally consumed source intent, and records
a separately authenticated denied request. It cannot treat a
denied owner review as an enabled module; the read-only local
switch retains R515's preview origin 1.

R516's original 9-long input intent JNI export remains unchanged
and cannot stage a request. R515's read-only renderer remains
unchanged. All earlier R510–R516 original diagnostics retain
their opt-in boundaries.

## Original-only launch

- Attach option: \`--original-gui-sprint-owner-review=6\`
- Agent option:
  \`minecraft-original-guiscreen-sprint-owner-review-r517|ABSOLUTE_DLL\`
- Additional explicit consent:
  \`SLINKYWINKY_ORIGINAL_GUI_SPRINT_OWNER_REVIEW=1\`

All preceding R510–R516 opt-in conditions are still required.
The finite original-client six-tick window, same loader and
screen preflight, owner-only JNI context destruction and vanilla
super-first mouse dispatch are retained.

## Verification

- New native regression
  \`r517_original_sprint_request_real_owner_denial\` checks
  genuine C++ original-owner denial, request one-shot replay,
  wrong candidate ID, world/source mismatch, foreign threads
  and no change to the actual disabled native Sprint selection.
- Twelve Java 8 source-shaped regression cases cover the valid
  owner denial, forged live module dispatch/ACK/active bit,
  stale generation/source sequence, wrong request ID,
  non-Sprint input, native selection forgery and WGL context loss.

**Important:** these are source-shaped isolated fixtures,
not a successfully injected and operated original Minecraft
game. R517 advances real native-owner request *review*, not
an in-game working Sprint feature. Original-client module
activation must await real authenticated movement/key/item
inputs, executable source effects, and independently confirmed
native owner application/ACK. The remaining 66 module
reconstruction gaps are not resolved by this milestone.
