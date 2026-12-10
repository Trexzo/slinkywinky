# R1083–R1089 — original standalone Minecraft 1.8.9 No Hit Delay source port

**Implemented:** a new strictly read-only vanilla source port and separate
source/Java 8 acceptance lane on draft PR #5. **Not yet accepted** until
exact-head CI completes. This is a material shift away from relying only on
the experimental Forge `MouseInputEvent` vehicle.

## Source-matched owner

Minecraft 1.8.9 original obfuscated runtime:
- `Minecraft ave.ag:I` — `field_71429_W` / `leftClickCounter`.
- `ave.s()V` — original game tick (candidate hook source only).
- `ave.aw()V` — original `clickMouse` method (candidate action callback).
- `ave.A()Lave;` — singleton getter.
- `ave.f:Lbdb;` — WorldClient owner.
- `ave.h:Lbew;` — local player.
- `ave.m:Laxu;` — active GuiScreen.

The SHA-1 and length-pinned Mojang 1.8.9 static audit now validates
all required original class owner/field/method shapes; synthetic
negative controls reject missing/renamed/wrong-type fields, wrong
world and click owners, and an invalid singleton. Nothing downloads,
exports or redistributes game bytes in the Java 8 source-port CI.

The new `OriginalVanillaClickCounter189Port` binds to the original
classloader **only after independent original-source and original-
thread preflight**. The bind and every read require exact singleton,
world/player identity, no GUI, owner thread, a nonnegative bounded
cooldown and no prior retirement. GUI opening, world/player replacement,
bad value or foreign thread never refreshes an old source lease.
The diagnostic can return at most 128 source values. It cannot change
`ave.ag`, synthesize a physical click, send network data, select a
native module or install an agent hook.

The Windows standalone instrument agent JAR build includes this source
port. The synthetic Java 8 test subclasses and fake original-name
`ave/bdb/bew/axu` classes are never packaged. The new
`r1083-original-vanilla-click-counter.yml` workflow compiles and
executes the real first-party source code against those disposable
classes and denies unrelated classloaders, foreign threads, GUI epochs,
world/player swaps, excessive samples and invalid field values.
The separate pre-existing original-JAR audit verifies authentic
Mojang mapping metadata when its CI run passes.

## Critical remaining No Hit Delay steps

1. Recover and authenticate the *real original* click event ownership:
   differentiate one genuine source-accepted primary mouse press
   from an arbitrary call to `ave.aw` or `ave.s`; account for GUI
   ownership, focus loss and Minecraft's normal cooldown semantics.
2. Connect that source to the existing first-party R536
   `NoHitDelayController` C++ JNI owner with monotonically
   increasing source sequence and native generation ACK.
3. Build a **separate** positive, explicitly consented original-runtime
   field writer that clears only `ave.ag` after exact native authority,
   readbacks 0, and never modifies a changed world or competing writer.
4. Verify actual original vanilla 1.8.9 physical input in-world,
   disable/re-enable, GUI input suppression, screen transitions,
   world rejoin, teardown and exact game-class bytecode restoration.
5. Match original Slinky settings, callbacks and observable behavior
   against authenticated historical reference evidence.

R1083–R1089 fulfills **none** of those future positive gameplay gates.
An isolated fixture PASS must not be presented as a completed original
No Hit Delay module. No previously green Forge profile changes.

**100% standalone reconstruction remains blocked:** the complete 66
original modules, authoritative original ClickGUI and native event
dispatcher, persistent runtime configuration, original-input parity
and integrated original-client end-to-end acceptance remain open.
