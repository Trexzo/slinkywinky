# R1270 — original source -> real R211 native module owner

This introduces an isolated, real C++ module-owner source boundary.

The first-party R211 `SprintObservationPreview` is used directly. Its
historical Sprint ON initialization is explicitly reset to OFF; the
owner will admit original-source logical tick sequences 1..36,000 only,
with consistent world lease (generation 1), bounded jump cooldown,
finite forward movement and the Java source's own item-use and sprint
readback. It admits one source tick and returns native requested,
active-in-current-source-world and policy-proposal masks for No Jump
Delay and Sprint. Replay, foreign-thread callers, native-owner failures
and invalid movement permanently reject further source commands.

Native policy proposals and module-state acknowledgements are NOT
Minecraft field writes. The JNI symbol family
`nativeR1270OriginalOwnerOpen/Tick/Close` exposes the owner via opaque
monotonic handles and a five-long immutable acknowledgement array.
It cannot accept JVM pointers or synthesize original game callbacks.

Root CTest `r1270_original_two_module_cpp_owner` exercises the real
first-party C++ engine through disabled, Jump, combined, Sprint,
disabled, replay, invalid and foreign-owner transitions.

**Remaining integration:** the Java agent's separately gated original
`ave.s()` callback must bind these JNI calls using real source input
values and refuse field writes without a matching native receipt.
No new operator mode is exposed by this commit; existing R1264 Java
actions remain unchanged. Actual game runtime acceptance, original
ClickGUI authority and 66-module reconstruction are unverified.

## Reconciliation after native Java integration

At assessed source commit `b1b460c12625dcc1e1ecbe38a964bfa99a586a70`, `OriginalVanillaNoJumpDelay189Trial` calls the real native R211 owner before Java field actions when its separately gated `nativeOwnerMode` is active. The Windows loader and `AttachMain` have **not** yet exposed that dormant mode, and no authorized original standalone real-game JNI acceptance test establishes parity. The prior text saying Java still needs a JNI connection refers to an earlier revision. A source-wired JNI proposal is not an enabled or released original module.

## R1271 — independently opted-in native-owner launcher route

The previously dormant original-game-thread / R211 JNI controller mode now
has an explicit Windows launcher selector:
`--original-module-hotkeys-native=36000`.
The existing No Jump action/source, Sprint action and controller opt-ins
remain necessary, with an additional R1271 native consent. The
`slinkywinky_jni.dll` must be adjacent to the existing native agent.
The original SHA-pinned Java8 game source and native tick/close receipts
remain the only admitted game action route. Both modules start OFF.

**Target-side consent is not interchangeable with launcher consent.**
The existing Java agent requires
`SLINKYWINKY_ORIGINAL_CONTROLLER_NATIVE=1` in the TARGET Minecraft
JVM environment, inherited before the game starts. Setting this variable
on the PowerShell launcher after the game is already running cannot satisfy
that agent check. The helper explicitly warns about this requirement.

The Java8 production AttachMain policy test uses disposable local fixture
files only, never loads those files, discovers a PID or attaches to
Minecraft. Its results cannot establish native action, source restoration
or original historical parity. Live source-mode acceptance requires the
actual target-JVM consent, native ACK and separate real-game evidence.

## Cooperative native-owner termination (follow-up)

The original-game No Jump Delay/Sprint Java8 controller now treats an off-thread
stop request as **pending**, not as evidence that the first-party R211 JNI
handle has closed. An existing `ave.s()V` owner callback consumes the request
before any new keyboard read, native tick or game-field action and invokes the
existing native close operation on its bound source thread. A supervisor timeout
first requests that owner-thread close and permits a bounded five-second
completion opportunity. If the callback does not arrive, the native restoration
and agent admission remain fail-closed; the supervisor does **not** invent a
successful close or restore. The existing actual-JNI Java8 fixture covers both
cooperative supervisor requests and a legacy foreign `stop()` invocation, plus
no post-request native tick or gameplay write. This is native-lifecycle safety
in the original-shaped test environment, not standalone original-game parity.

## Owner-thread JNI registry and failure-path integrity

The existing original two-module R211 controller is thread-confined. Its
`ready()` and `retired()` getters now refuse foreign threads before
reading mutable manager state; the tick path also checks the bound owner
before any state access. The C++ regression exercises simultaneous foreign
status probes and denied ticks while the genuine owner repeatedly changes
selection and advances source epochs, then confirms terminal retirement.

The original Java8 JNI opener catches native C++ exceptions at its own
boundary, returning an invalid handle rather than unwinding into the JVM.
The existing R1272 **real DLL** test opens two independent sessions, confirms
the third is refused, denies a foreign-thread close, and proves exact handle
nonreuse plus slot recovery after owner-thread close. The registry still
never grants GUI/module action authority or verifies historical original
Minecraft parity. An exact-head Windows JNI CI pass is required before
this batch is accepted.

## Release-build acceptance of first-party R211 source checks

The existing R1270 native C++ executable used ordinary `assert()` checks.
In the Windows Release configuration, `NDEBUG` disables those checks and
eliminates test-side calls such as `tick()` when embedded inside assertions.
This could produce a false green CI result without actually testing the
owner's state transitions. The test now uses exception-throwing `REQUIRE`
checks, active in both Debug and Release, for existing owner/thread/selection
coverage and independently added missing-tick, cooldown, movement bounds and
nonfinite-source terminal-denial cases. These are first-party source-owner
contracts and do not establish original commercial runtime parity.

## Native JNI source-denial transaction (exact R211 owner)

The native R1270 JNI tick previously returned `null` for invalid tick
numbers or requested masks BEFORE locating the registered native manager.
As a result a malformed source attempt could leave that same owner and its
next sequence usable, contradicting terminal fail-closed R211 admission.
The JNI entry now first looks up the handle under the existing registry
mutex, rejects foreign threads without touching the owner, and passes
signed source values through the already-existing R211 epoch/mask/value
gate. Malformed boolean JNI encodings also retire only on the owning
thread. Registry/C++ exceptions do not unwind into the JVM. The same
native handle remains reserved until explicit owner-thread Close, so a
quarantined handle cannot be reused or replaced by an unstated authority.

The production-DLL Java8 smoke checks negative module mask, zero/negative
source ticks and invalid cooldown as terminal failures; it also checks
that a malformed foreign JNI probe cannot poison the original owner or
consume its next valid tick, and a fresh independent manager still opens
after the previous source owners are correctly closed. These tests are
source-shaped and do not authenticate the commercial original client.

## R1291 — source post-effect acknowledgement (not independent parity)

The original R1271 Java game-thread action now follows the C++ R211
policy proposal with a second JNI call on that SAME original source tick.
The real Java action ports read back the No Jump Delay counter and Sprint
state, and supply their confirmed-write deltas. The C++ owner retains the
pre-action jump counter, movement, item-use and sprint flags, and refuses
missing, duplicate, stale, wrong-mask, implausible-write or wrong-value
post-effect observations. A failed owner-thread post-effect witness
terminally retires the native manager. A foreign caller cannot consume or
poison the source session. The next native tick is forbidden until the
previous post-effect has been witnessed. No existing game field write is
moved ahead of the first native policy proposal.

This is **a Java source readback reported to C++**, not independent C++
observation of the original game and not an atomic rollback guarantee.
An action failure after a first game field write can still partially
mutate that single tick; the session quarantines rather than inventing
rollback. Original GuiScreen Sprint requests remain denied under R524.
R1291 does not change module availability, bypass the agent consent gates,
or establish original client acceptance or 66-module parity. Both the
C++ Release/Debug and real Java8 JNI original-shaped regression must pass
at an exact commit before promotion of this limited source transaction.

## R1292 — distinguish missing Sprint data from observed false

The R1291 C++ post-effect reply now carries an explicit `sprintObserved`
flag. Java reads the original Sprint state only when that module is
selected, because demanding its binding in Jump-only sessions would
break No Jump Delay's independently controlled source contract. A
non-observed Sprint state must never be treated as an observed false.
The real C++ owner requires a source observation when Sprint is enabled,
rejects an invented observation when disabled, and rejects a true value
without an observation. Neither path authorizes a new gameplay action.

The Java session's existing diagnostic snapshot and supervisor acceptance
check now count successful **post-effect** receipts separately from
native policy proposals and demand exact equality before reporting a
source-accepted action. This is diagnostic integrity, not proof of original
commercial-client equivalence. The native registry, original Java8
source-shaped tests, and no-JNI R1205 workflow stub all share the new
explicit ABI. The two-module historical parity remains 0/66; no live
original-game run or GUI enablement is implied.

## R1294 — source-owned original-GUI close to actual R211 JNI policy (zero mask)

This is the first opt-in source callback that uses the **existing R504
`ave.s()V` GUI hook** and also reaches the **real R1270/R211 C++ module
owner** without installing R1271's mutually exclusive second hook.

After R1293 authenticates the same owner thread, completed GUI removal,
null original `ave.m`, unchanged source world and player, the R504
callback rebinds the independently verified original `pr.bn:I` reader
in read-only mode. It opens the *existing* R211 JNI registry, supplies
one sequenced source tick with requested module mask exactly **0**, reads
the original cooldown again (no writes), submits the exact post-effect
witness with both modules disabled and both write flags false, then
closes the native registry on the same game-thread callback. The native
handle is never transported to a worker.

Unexpected source epoch changes, a failed native receipt, missing JNI,
failed post-effect confirmation, a replaced vanilla GUI or inability to
bind the original `pr.bn` all refuse the review. An uncertain JNI close
keeps the existing R504 original-source callback and restoration gate
alive for game-owner retry, rather than treating an off-thread supervisor
as cleanup authority. The ordinary R513 read-only native owner remains
separate and must still be closed in the same R504 teardown.

Production admission defaults OFF. It requires the already separately
consented original GUI native source-triple mode plus
`SLINKYWINKY_R1294_NATIVE_POST_CLOSE_POLICY_READONLY=1`,
`SLINKYWINKY_ORIGINAL_CONTROLLER_NATIVE=1`, and the separately
consented original jump source read. These flags authorize **read-only
zero-mask review** only: no GUI click becomes a module toggle, and
none of the gameplay action flags are enabled by this change.

The disposable Java 8 R1241 source fixture now provides original-name
GUI slots and a first-party test screen, enabling the *existing* R1272
real Windows JNI suite to exercise the exact production R504 callback,
actual native R211 open/tick/post-effect/close and a verified unchanged
source cooldown. The added test never launches Minecraft or supplies
original commercial game assets. A valid policy receipt is **not**
physical-input attribution, historical event-17 acceptance, action
application or a source-parity promotion; 0/66 original parity still
applies.

### R1294.1 launcher and pre-definition admission

The exact GUI triple option and all required source/native opt-ins are
now also checked by `AttachMain` **before** invoking the JVM Attach API.
The original GUI trial repeats the consent check **before** loaded-class
admission or first-party `r503` class definition, including direct
entrypoints that bypass the ordinary launcher. The existing R1271
Java 8 Attach policy smoke tests the allowed read-only combination,
disabled default and six refused combinations without inspecting a PID,
loading a DLL, attaching, or modifying source classes.

## R1295 — bounded five-tick same-hook post-GUI JNI session

The R1294 source-to-native receipt completed on the **same tick the
GUI closed**, and always closed its native owner immediately. This
could not test sequential source ticks or revocation of a retained
game-thread-native owner after another vanilla screen, world or player
replaced the admitted source.

R1295 introduces an **additional, disabled-by-default** mode:
`SLINKYWINKY_R1295_NATIVE_POST_CLOSE_TICKS=5`. It only exists
alongside exact R1294 original GUI source and R211 native zero-mask
consent. The Java8 launcher refuses missing or malformed consent,
other hook-selection modes, a synthetic target, and any tick count
except five **before attaching to a target JVM**. The GUI agent
independently checks the same setting before loaded-original class
admission and first-party GUI definition.

On the exact original R504 `ave.s()V` client-thread callback:

1. The first-party GUI closes, original same-world/player identity
   remains true and `ave.m` is null; R1294's first actual JNI R211
   zero-mask tick and post-effect readback are accepted.
2. Instead of prematurely retiring the game's only source hook, R1295
   retains only the original jump-cooldown epoch reader and one opaque
   native JNI handle. **No GUI input lease is retained or promoted.**
3. Each next original game tick supplies the next exact sequence number
   (2 to 5) to R211 with requested mask `0`; both source cooldown
   readbacks must match, `ave.m` must stay null, and exact world/player
   identity and owner thread are independently rechecked. A native
   policy ACK by itself cannot count as a game-effect confirmation.
4. Any world/player replacement, competing vanilla GUI, owner stop or
   foreign-thread attempt prevents further admitted JNI ticks. The
   original game thread alone closes the handle. An uncertain close
   retains the source callback and restore gate for further owner
   cleanup; a failed/partial session is not counted as accepted.
5. The fifth confirmed post-effect receipt closes the same JNI owner,
   releases the source reader and returns to the existing verified
   original bytecode restoration path.

No second original `ave.s()V` weaver is installed. There is no
mouse/key activation, gameplay field write, control-state enablement,
GUI-to-module request or claim that a native zero-mask policy
constitutes original historical module parity.

The *existing* Windows Java8 injectable-agent CI compiles and executes
five new CTests using the real JNI library and disposable original-name
classes: `normal`, `world`, `gui`, `stop`, `foreign`. Each
scenario uses a fresh Java process, so no first-party screen, static
source session or JNI owner is inherited between scenarios. This
is a source/JNI integration test, **not** a real Minecraft 1.8.9
integration witness; original historical parity remains 0/66 until
separately accepted.

## R1296 — source-shaped GUI callback candidate → zero-mask native lifecycle

**No hardware attestation or gameplay activation.** The R1295 source
hook now supports an additional optional **read-only callback join**:
`SLINKYWINKY_R1296_SOURCE_GUI_CANDIDATE_JOIN_READONLY=1`. This is
valid only with the exact existing original-GUI native-source-triple
launch mode and **all** R1294/R1295 source and zero-mask consents.
Launcher policy refuses malformed flags, missing downstream consents,
second-hook module modes and synthetic targets before JVM Attach.

**Before** the first-party GUI subclass is defined and **before** the
single original `ave.s()V` method is woven, the existing independent
R527 passive original-JVM mouse-polling audit executes. That audit
compares pinned loaded game and GuiScreen bytes and confirms exactly
one original `Mouse.next()Z` polling site, `axu.k()V` callsite,
mouse event-field readers and vanilla press/release dispatch in the
original mouse handler. It returns no modified source bytecode. This
is a static and loaded-bytecode identity proof, **not** evidence that
any particular callback originated at the physical mouse device.

While the first-party screen remains open, the existing R525 bridge
may produce an original-owner, source-frame-bounded press/release
candidate, consumed on the actual R504 owner callback. Immediately
**before** closing the GUI, R1296 revalidates the *same reference*
against the exact owner, screen, world/player source and current mouse
callback/frame sequence, copying **only its primitive candidate id**.
Missing input, a later repaint, callback invalidation, wrong owner,
different GUI or stale source causes an unconditional refusal of
native admission; the GUI still closes safely. The candidate object
and ThreadLocal callback lease are retired by the preexisting screen
cleanup and never passed into R211 JNI.

Once the GUI is closed, the previously accepted R1295 original-world
and GUI-free source epoch and five sequential R211 zero-mask ticks
apply unchanged. **Every native module request mask remains 0.**
Neither the candidate id nor original callback receipt can enable
Sprint, No Jump Delay or any module. No physical or OS input ownership
is inferred, and zero-mask policy acceptance cannot become an action
authorization or historical game parity.

The real-Windows-JNI Java 8 suite reuses the established disposable
R1295 source-shaped JVM fixture. Four additional independent CTests
exercise a valid copied-primitive candidate, a later source repaint
that invalidates a drained candidate, completely missing candidate
and foreign-thread mouse callbacks. Only the valid still-current
candidate may start the five-tick native session; all other scenarios
must close the original GUI without opening R211. The R525 Java8
fixture additionally tests the new primitive-id accessor's positive,
repaint-revoked and superseded-candidate identities.

Production evidence still requires a genuine original JVM run and
authenticated physical input. The R527 polling static audit and
synthetic callback fixtures do **not** bridge that final input gap;
original historical parity stays 0/66 accepted.

## R1298 — bounded original-GUI callback overflow revokes the source lease

The R525/R1296 callback recorder has a strict 32-admitted-event
budget. Previously, event 33 was ignored without revoking an
already-drained frame-bound mouse witness. A later owner-side GUI
close could therefore reuse that earlier candidate even though a
subsequent first-party callback was no longer represented in the
bounded observer. This is a source-lifecycle bug, **not** evidence
of hardware input or a demonstrated production exploit.

The existing `OriginalVanillaGuiEventBridge.observed()` now retires
the complete thread-local source session and revokes its associated
read-only WGL evidence on the first otherwise-valid callback after
the budget is exhausted. It leaves the original vanilla callback
unsuppressed. The first 32 callbacks remain observable; callback
33 cannot silently preserve a pending, held or drained candidate.

The existing **real Windows JNI / disposable Java 8** R1295 suite now
covers `capExact` (32 callbacks, still-current candidate, five native
zero-mask ticks) and `capOverflow` (33 callbacks, source lease
retired before GUI closure, zero native opens). Both use the same
source-shaped GUI owner; no additional hook, gameplay action,
input spoofing, native module enablement or original-client run
was added. Exact-head CI is required before accepting this patch.
Historical original parity remains **0/66 accepted**.

## R1299 — original-GUI epoch identity persists through JNI admission

The R1293 GUI close establishes immediate same-world/player continuity.
The subsequent R1294/R1295 source binding formerly proved only that a
newly bound source had a valid *current* vanilla world and player. A
world/player replacement or changed game singleton between those steps
could be accepted as a later source belonging to a now-retired GUI
candidate.

R1299 takes the exact original game, world and player identities before
the GUI close, on the admitted owner thread. The fresh R1241 GUI-free
reader must match these same three objects before R211 is opened. The
read-only source identity array is stack-local: no static storage,
other thread, future-tick token, JNI input or module permission.
Existing R1295 subsequent ticks still revalidate their own bound
world/player. All module masks remain zero.

The existing disposable Java8 / real-Windows-JNI R1295 suite now tests
the positive same-epoch admission, malformed and different source
identities, plus a world-swapped newly rebound reader that must reject
the earlier epoch. No new hook or gameplay actions. New exact-head CI
is required for acceptance. Authenticated original parity stays 0/66.
