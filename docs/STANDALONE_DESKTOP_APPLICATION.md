# Independent standalone desktop application consolidation

This is first-party standalone Windows GDI and GL11 preview engineering.
No Minecraft game actions, native module activation, process attach or
proprietary source correspondence are implied.

## Canonical application owner

Both existing preview executables now use StandalonePreviewApplication for
menu/profile/navigation ownership, local initialization, disk settings,
error reporting and explicit shutdown. They retain separate appearance
files menu-preview.conf (GDI) and menu-gl-preview.conf (GL11), but share
module-profile-preview.conf. The GL11-only Piercing sandbox retains the
separate piercing-preview-only.conf. All existing file formats stay unchanged.

Startup validates all existing applicable documents before applying a
configuration. Missing files are first-run defaults; corrupt, unreadable
or non-regular files cause a visible startup error without overwriting the
user file. No partial profile/appearance configuration is applied.
Both renderers now report P/L and appearance persistence failures; the
GL11 F12 Piercing sandbox reports load/save failures. The owner pins UI
thread identity and explicitly retires after renderer resource release.

The cross-platform standalone_preview_application_ownership regression
checks first-run startup, shared profile and independent appearances,
restart, refusal of cross-thread calls, invalid profile/appearance/Piercing
documents, no silent overwrite, and lifecycle shutdown.

## Representative standalone Windows WGL resource and CPU evidence

The Windows test windows_standalone_desktop_application_lifecycle_metrics
opens three actual disposable Win32 WGL contexts and draws 384 measured
first-party menu frames after warmup, alternating two viewports and tabs.
It reports process CPU milliseconds, wall milliseconds, private process
memory before/after, C++ operator-new/new[] counts and requested bytes
during measured draws, and process GDI/USER handles before/after teardown.
The metrics have no artificial speed target and do not measure graphics
driver allocations, GPU time, interactive user FPS or Java/JNI latency.
Existing separate GDI measurements remain in their accepted workload.

## Reference and rights boundaries

Historical supplied archives have verified identities but no established
official commercial developer provenance or blanket redistribution rights.
Current semantic source correspondence is unquantified, and the 66-target
completion matrix remains at 0/66 accepted authenticated original parity.
This independently implemented desktop batch changes no module status.

Exact-head CI must complete before interpreting the new measurement output.

## Cross-window profile persistence ownership

GDI and GL11 both load the same `module-profile-preview.conf`, so
independent windows previously could overwrite each other's changes without
notice. The application owner now captures the **exact on-disk bytes**
during startup or explicit reload. A Save rejects any newer, deleted or
newly created profile rather than overwriting it. The operator is shown a
specific conflict message; current unsaved values remain in memory until
they choose Reload (L) or exit. A successful Save advances its baseline.

Cooperating Windows preview processes serialize the compare-and-save
transaction through a named Windows session mutex. This mutex is
automatically released if a process terminates; the next writer still
checks the file. The Linux portable test uses in-process locking, not a
claim of cross-process filesystem locking for Linux. Other tools that
ignore the mutex, symlink changes and hostile writable directories are
outside this supported trust boundary. The existing `.bak` publication
continues to preserve the preceding valid version on accepted saves.
No module/game action authority is introduced.

The native tests now exercise simultaneous windows with stale settings,
first-run file creation conflicts, explicit reload recovery, malformed
external changes, backup preservation and an actual child Windows
process writing between the parent editor's load and save.

The Windows Release job also runs the previously accepted standalone WGL
measurement program separately from CTest, exposing its CPU, wall,
requested C++ allocation, private memory and GDI/USER-handle numbers in
logs. This deliberately does not repeat the complete test suite or
infer an interactive FPS improvement.

## Cross-translation-unit shutdown order

Real child-process acceptance exposed a Windows access violation on native
preview process exit. Source inspection identified a concrete lifecycle
hazard: the global `StandalonePreviewApplication` holds a `MenuState`
whose destructor accesses ABI-neutral popup maps and a mutex defined as
nonlocal statics in `src/menu.cpp`. If C++ destroys those maps before
the application owner, the destructor dereferences retired storage.

Both desktop entrypoints now explicitly retire an optional application
owner **within their wWinMain stack**, after window/render teardown
but before global static destruction. The normal and early-return paths
share the same scoped cleanup. There is no new runtime/game authority,
no leaked singleton and no change to MenuState's compiled ABI. The real
Windows child-process close/reopen acceptance is the verification gate;
an observed exit-code 0 is required before this fix is accepted.

## One canonical version owner for all local documents

The profile CAS exposed a real gap: two GDI windows (or two GL11 windows)
could previously overwrite each other's valid appearance documents without
a warning, while independent GL11 windows could also clobber Piercing
sandbox preferences. Profile saves were protected but the other document
types still used unconditional replacement.

The `StandalonePreviewApplication` is now the sole version owner for
appearance, profile and GL11-only Piercing persistence. Each document
tracks its exact loaded bytes and whether it existed. Startup, explicit
reload and compare-and-save use the same cooperating-process mutex
(the historical name is retained for compatibility with prior profile
writers). Save rejects any changed, removed or newly created document,
preserves unsaved local values and distinguishes conflicts from I/O errors.
Successful publication advances that document's version only. The existing
profile `.bak` writer, on-disk schemas and independent GDI/GL11 appearance
paths are unchanged.

Each frontend exposes R for an explicit appearance reload following a
conflict. GL11 retains Shift+F12 for Piercing reload and L for profile
reload; menu widths and GDI accent-toggle state resynchronize after R.
No automatic import or overwrite is performed when external changes occur.

The existing application ownership regression now checks two concurrent
GL11 owners, independent GDI appearance, first creation, stale saves,
external malformed documents and recovery for both newly versioned files.
It also runs Windows child processes that update appearance and Piercing
between a parent application's load and save, just as previously done
for the shared profile.

These checks establish cooperating desktop-process serialization only.
Noncooperating writers and malicious writable parent directories remain
outside the supported provenance/trust boundary. No game runtime
activation, original source fidelity or authenticated parity is implied.

## Preview-document commit and ABI-neutral popup ownership

A real model-lifecycle defect remained after the desktop shutdown fixes.
`MenuState::restore_local_preview` staged a validated value copy and
atomically adopted it, but the active color-picker object and dropdown
search buffer are stored in pointer-keyed ABI-neutral maps in
`src/menu.cpp`. Adopting a copy resets the popup descriptor without
destroying the original owner's sidecars. A previously open color picker
can therefore remain active while invisible, and a subsequent legitimate
attempt to reopen the picker is refused. The orphaned search buffer may
also retain text longer than the current popup lifetime.

The model now has one private `clear_transient_popup_sidecars` owner
method used by both its destructor and **successful** preview-document
adoption. Staged parsing, admission and allocation finish before these
sidecars are retired; a refused import leaves existing picker and text
edits untouched. Immediately after cleanup, the existing statically
verified no-throw assignment commits the staged model. The compiled
`MenuState` layout and saved document schema remain unchanged.

The existing R324 portable document acceptance includes an actual open
GUI color picker, rejected import retaining its active state, successful
import retiring it and subsequent picker reopening. No additional replay
framework, Minecraft access or new configuration authority is involved.

## One canonical UI thread for standalone application ownership

A production ownership gap remained even after GDI, GL11 and HUD
foreground checks: `MenuNavigation` and `StandalonePreviewApplication`
each stored their own construction thread ID, while the
`MenuProfileBridge` documented itself as owner-thread bound but accepted
public profile changes from other threads. This allowed direct profile
edits to bypass the admission already enforced by the application save
path and navigation. The same mutable `MenuState` and `ClientSettings`
could therefore be touched from an unrelated thread.

The first-party `MenuProfileBridge` now owns the **one canonical menu
profile thread identity**. All its public mutation and load/save routes
refuse calls from another thread before inspecting mutable menu state,
and its optional/read-only derived setting queries refuse foreign
readers. Navigation borrows that owner rather than pinning another
constructor thread. The standalone application also borrows the profile
owner for startup, saves, reloads and shutdown, removing redundant
thread-ID members from the two dependents.

This is not a general-purpose synchronization framework. Direct raw
`MenuState` and `ClientSettings` references remain UI-owner-only APIs:
the bridge cannot safely make an unsynchronized raw reference shareable.
The existing first-party controllers and real desktop message loops
retain their original owner and permissions. Original-facing
`MenuState` layout and file formats are unchanged.

The existing profile, navigation and standalone-application regression
tests now check that direct foreign-thread mutations, file saves and
freshly foreign-constructed navigators are refused without changing
profile values or writing a foreign file. They retain the existing
Windows executable lifecycle and WGL/GDI resource acceptance inventory.

## Ownership-safe copying and moving of MenuState

The previous import fix correctly retired ABI-neutral popup sidecars on
document adoption, but the public `MenuState` copy/move constructors
and assignments remained compiler-generated. They copied a live color
or searchable choice modal descriptor without transferring its associated
pointer-keyed backing object. Copy-assignment could also leave the
destination's old picker/search sidecar keyed at its address, causing a
future valid open to fail; move operations left stale source sidecars.

All four special members now have explicit ownership semantics without
adding or reordering a single `MenuState` data member. Model values,
saved settings and catalog state are copied/moved normally; **transient
UI leases** (modal descriptors, pending text edits, capture targets,
numeric drag, hover and pending profile actions) are deliberately
retired in the new owner. Copy construction leaves the original owner
and active dialog untouched. Copy assignment stages a complete copy
before no-throw publication, preserving the destination if allocation
fails. Move construction/assignment clears the original source's
sidecar and modal claims, and move assignment also retires any old
destination sidecar. Self-copy and self-move are no-ops.

`restore_local_preview` reuses that one no-throw move-publication rule
instead of managing the same sidecar cleanup a second time. No C++ model
layout, public persisted schema, real Java/Minecraft runtime contract,
rendering or native GUI hook was changed.

The existing R324 portable test exercises each copy/move form with an
active GUI color popup and a searchable Inv Manager dropdown. It
asserts source independence, destination reopening, discarded copied
input leases, and the unchanged transactional import behavior. The
accepted Windows desktop executable, JNI, ASan and resource probes remain
the verification gates for this change.

## Local file and input admission consistency

A shared regular-file reader previously followed symbolic links while
the publisher and desktop document owner rejected them. Direct
profile/appearance/Piercing readers now use non-following object admission.
This is a trusted-directory rule, not a claim against hostile parent
directory replacement races or a crash-durable transaction.

Appearance changes are also refused while a modal editor or a numeric
pointer drag holds input geometry. Desktop startup and explicit reload
observe the same admission rule; a refused reload cannot advance the
document baseline without applying the model. Navigation rejects foreign
threads before reading mutable modal state. Existing model layout, disk
formats, gameplay integration and rendering ownership are unchanged.

## Committed-profile export across the independent host boundary

The preview application is the canonical owner of both the mutable local
profile editor and the exact-byte disk revision. Previously the public
`MenuProfileBridge::settings()` reference could be copied by a cooperating
standalone caller without checking whether the profile was saved, whether
another preview window had advanced the file, or whether the local editor
still had an active modal input lease. That bypassed the established
optimistic persistence transaction without invoking any game actions.

`StandalonePreviewApplication::committed_profile_snapshot()` is a
**read-only, owner-thread value export** using the existing application
lifetime and `DocumentWriteGate`. It succeeds only when:

- the app is running and owns its profile/UI thread, without a modal or
  numeric-drag editor;
- a saved, regular profile document exists and the on-disk bytes still
  exactly match the version captured by the app;
- no previously recorded profile conflict is outstanding; and
- the local typed settings are semantically identical to the validated
  committed document (canonical serialization is compared, not formatting).

The method returns a separate `ClientSettings` value, never a pointer or
runtime handle. Unsaved changes refuse export without falsely flagging a
disk conflict. A changed, removed or newly replaced disk document marks a
persistent conflict, resolved only by explicit successful Reload; refusal
never writes the document or overwrites the local model. Comments and
sparse but valid settings are accepted after normalization. An export
represents a point-in-time comparison, **not** a durable lock or cross-host
transaction. The underlying cooperative Windows process mutex and trusted
parent-directory assumptions are unchanged.

The existing desktop application regression now exercises first-run
absence, accepted saved snapshot, unsaved local edits, simultaneous GDI/GL11
windows and external updates, malformed and missing files, conflict/reload,
modal and foreign-thread refusal, shutdown, sparse settings, and a real
second Windows process updating the shared profile. It also passes an
immutable exported copy to the **existing** `HostSession`, where changed
settings trigger the previously accepted release-before-rearm transaction.
The session remains the sole runtime admission owner: no GUI API can issue
a module acknowledgement, configure a game or claim Minecraft activation.

## Consistent save admission and sticky conflict ownership

The application already refused reload, startup and committed-profile
export during transient UI editors, but **Save** for appearance, profile
and Piercing was still callable while a modal/dropdown or numeric drag
owned the interaction. Saving in that phase could write a value from a
partially resolved editor. All three save routes now reuse the *existing*
`MenuState::appearance_edit_admitted()` predicate, after checking the
canonical application owner. They do no disk I/O if the editor is busy.

A second version-ownership hole allowed a profile or appearance/Piercing
save to clear a detected external byte conflict merely because another
writer had restored the old file bytes. A prior conflict is now **sticky
against every save**, even if the current disk matches again. Only
successful explicit Reload re-admits the current on-disk document and
clears that conflict; failed reloads continue to preserve local edits.
This matches the existing committed-profile export's more conservative
contract without adding a version manager or changing persisted schemas.

The existing standalone application test verifies all three saves are
refused during a live dropdown and numeric drag, that documents remain
unchanged, and that restoring previous bytes does not silently authorize
profile, appearance or Piercing overwrites. Verified reload then permits
saving again. Real Windows child-process and GDI/GL11 ownership tests
remain the authoritative executable acceptance requirements.

These changes address cooperative standalone application correctness;
they do not guarantee durability against a hostile parent directory,
noncooperating writers, or OS crashes, and they neither activate nor
authenticate gameplay modules.

## Canonical profile-backed enabled state in immutable render frames

The first-party render session already treated `MenuProfileBridge` as the
authoritative owner for five supported numeric and seven supported Boolean
widget values, but retained `MenuState::page()`'s mutable `preview_enabled`
bits for the module row switches. Those cached bits are synchronized only
on the current visible page. A valid profile admission can therefore
enable a module while the row is off-screen; a direct `MenuState` scroll
later reveals the stale off bit. Conversely, direct preview-model edits
can paint an enabled state while the profile owner still says disabled.

When `MenuRenderSession::next` receives the correctly owned profile bridge,
it now derives every **visible module row's display-only enabled bit** from
`MenuProfileBridge::enabled()`, using that same owner and snapshot admission
already required for the native-setting overlays. A render without a
profile bridge continues displaying unadmitted local preview bits unchanged.
No changes to `MenuState` ABI, first-party profile storage, file schemas,
module activation, native game-owner receipts or viewport lifecycle.

The existing `menu_render_session` CTest now checks off-screen profile
admission followed by a raw menu scroll, a contradictory raw preview toggle,
subsequent admitted changes, reset, and stability of earlier immutable
snapshots. This removes a real display-authority inconsistency without
another controller or render-copy pipeline. CPU/GDI/WGL and JNI acceptance
remain independent; this is a correctness change, not a measured
performance claim.

## No-op Save avoids redundant filesystem publications

A local Save previously republished an already committed, byte-identical
configuration. On profile saves this also republished `.bak` and created
two temporary scratch files/directories even when the editor had not
changed a single setting. Appearance and Piercing repeated Saves likewise
replaced otherwise unchanged regular files. This is unnecessary disk
write amplification and backup churn during a normal desktop editing
session.

All three document types now share a **byte-identical no-op Save** after
the existing owner/editor admission, cross-process mutex, exact-byte
snapshot and sticky conflict checks. If the file exists and its verified
bytes already equal the intended serialized document, Save succeeds
without filesystem publication or backup rewrite. First creation,
material edits, and a valid noncanonical input that needs
canonicalization keep their prior atomic publication/backup behavior.
A detected conflict cannot be cleared by a no-op, and an absent file
still must actually be created.

The existing `standalone_preview_application` CTest now freezes all
three real document modification times, repeats Save, and checks their
byte content and timestamps remain unchanged with no unnecessary
profile `.bak`. Following a genuinely changed profile Save, it checks
that repeating Save preserves both the published file and its existing
backup—including their modification times. Existing concurrent
GDI/GL11 window and Windows child-process CAS tests remain unchanged.

This is a supported **storage-I/O reduction**, not an inferred FPS/CPU
improvement. It does not change file formats or claim crash-durable
multi-file transactions, hostile-parent resistance, gameplay
authorization, or original source parity.

## Immutable catalog: one canonical native-settings binding index

A profile-backed immutable render frame previously asked the native
profile controller to inspect every one of the 385 source-widget slots
for both Boolean and numeric mappings. Each render therefore repeated
up to **770 module/group/label/kind classification checks** against a
fixed catalog, even though only seven Boolean and five slider controls
were backed by typed native settings.

The existing `menu_profile.cpp` source binding owner now classifies all
385 immutable callsites **once**, on first use, into one fixed-size
`std::array<NativeBinding,385>`. Both read/display and edit/admission
paths continue to use the same `bound_boolean`/`bound_slider`
functions, now with constant-time indexed lookups. The local C++11
initialization is thread-safe, and the index requires no heap storage,
dynamic cache refresh, auxiliary controller, or source schema change.
The module+group+label+kind predicates retain their exact prior meaning;
unsupported 373 callsites remain preview-only.

The existing `menu_source_profile_binding` and
`menu_source_boolean_binding` tests now exercise **every index** in
the 385-entry catalog, verify exactly 5/7 mapped controls and all
unmapped rows, and reject out-of-range indices. Their existing
scroll/expansion, transactional edit, saved-profile, immutable-frame and
wrong-owner checks remain intact. This is measured in work avoided at
the source-inspection level, **not** a claim of a measured CPU/FPS
speed-up: independent representative profile and WGL measurements are
still required for any time-based performance claim.

## Native-bound render overlay: only mapped callsites visited

The earlier immutable catalog index removed repeated string comparisons
but `MenuRenderSession::next()` still iterated two full 385-element
arrays on **every** profile-backed immutable snapshot. All but five
numeric and seven Boolean entries were unmapped. That consumed 770
getter probes per frame despite fixed, known native ownership.

The existing `MenuProfileBridge` now owns one indexed render overlay
alongside its canonical read and edit methods. Its immutable source
binding index also retains a fixed-capacity list of mapped callsite
indices. Each frame copies the same local preview arrays as before;
one owner-checked `overlay_recovered_widget_settings()` visits **only
the twelve mapped entries** and overwrites their typed values using the
existing getter methods. All unmapped preview arrays and GUI fields are
untouched, including direct local preview edits. No new controller,
external cache, mutable singleton, render authority or game interaction
has been introduced.

The existing numeric and Boolean source tests now compare every one
of 385 snapshot slots with the profile owner for mapped values and
the local preview model otherwise. The existing render snapshot test
executable additionally supports `--profile-catalogue-native`: a
65,536-sample CPU-only workload with an admitted profile-backed
catalog page. The existing Linux Release resource baseline invokes
this mode alongside detached, Profiles, resize and lifecycle modes.
Measured native-backed absolute timing is reported separately from
detached timing; differences between these modes are **not** an
apples-to-apples before/after speed-up.

The historical Windows operator `WM_KEYDOWN('G')` delivery failure
seen on the previous checkpoint's JNI preview workflow is distinct
from widget overlay classification; it needs independently established
reproduction or a documented producer/lifecycle defect before changing
its accepted input routing. R1050 is likewise unchanged.

## Explicit, lossless startup recovery from a saved profile backup

The existing standalone profile publisher already retained the preceding
valid document at `module-profile-preview.conf.bak`. Previously, if the
canonical profile later became malformed, both actual GDI and GL11 desktop
executables refused to start and only displayed a file-repair error.
There was no in-application way to use the independently preserved backup.

The existing `StandalonePreviewApplication` is now the sole authority
for `restore_damaged_profile_from_backup(root,renderer)`. Both actual
desktop executables share a single Windows-only startup confirmation
handler. The normal `start()` remains strictly read-only and refuses
invalid files. Only an explicit operator **Yes** on the invalid-profile
message permits recovery; cancelling leaves all files unchanged.

Recovery uses the same cooperating-process `DocumentWriteGate` as normal
startup/CAS/reload. It requires a regular, bounded (64 KiB) malformed
primary and a separately regular, bounded and strictly parsable `.bak`.
Before replacing anything it publishes an **exclusive, byte-identical**
copy of the damaged primary at `module-profile-preview.conf.damaged`,
then `.damaged.1`, `.damaged.2`, etc. for subsequent incidents (up to
sixteen available slots). An empty damaged primary is preserved as an
actual zero-length file, not silently discarded. Existing archives and
the `.bak` are never deleted or overwritten. A symlink/nonregular
archive path, missing primary, invalid backup, failed snapshot, unavailable
archive slot or publisher failure is rejected rather than removing data.
The primary and backup are reread under the cooperative lock after
archive publication; only then does the existing same-filesystem atomic
publisher replace the primary with exactly the validated backup bytes.
The frontend performs a **fresh, complete three-document startup** after
successful publication, so it cannot bypass invalid appearance or
Piercing settings.

There is no claim of a three-file crash-durable transaction, safety from
a hostile parent directory or noncooperating filesystem writers.
A failed/rejected operation may already have published a new immutable
`.damaged` archive; it never retires the original or the existing backup.
No outside process is touched, and this cannot configure or activate any
gameplay capability.

The existing `standalone_preview_application_ownership` executable
tests missing/malformed/nonregular backup refusal, explicit replacement,
exact original and backup retention, valid-profile refusal, active and
foreign-thread refusal, successive corruption episodes across both
renderers, zero-length archival, and refusal to restore a missing primary.
The existing Windows real-operator process lifecycle tests continue to
exercise startup, input and controlled shutdown through both genuine
desktop entrypoints. This is independent supported application recovery,
not evidence of original-client source parity.

## Explicit window retirement on abnormal message-loop exit

The GDI and GL11 desktop entrypoints previously called `DestroyWindow`
after their message loops **only when GetMessage failed** (result less
than zero). But `WM_QUIT` can end `GetMessage` with result zero while the
owned window is still alive, independently of `WM_DESTROY`. In that
case the entrypoint immediately attempted `UnregisterClassW` while an
instance of its class still existed. Windows correctly refuses that
class unregistration, and the window's normal GDI/WGL and application
shutdown callbacks had not executed before process exit.

Both maintained executable entrypoints now destroy any still-live owned
HWND on **either** exit path, and fail closed (exit code 6) if window
destruction or actual class unregistration fails. Normal WM_DESTROY
remains the sole resource cleanup owner, and an already-retired HWND
requires no second teardown. The existing per-entrypoint
`ReleaseDesktopApplication` scope guard additionally calls
`StandalonePreviewApplication::shutdown()` if an application was
successfully started but window-class registration or window creation
failed before WM_DESTROY; the GDI guard also retires its own remaining
paint/session resources. No automatic settings Save is introduced.

The existing real Windows operator executable acceptance now launches
a separate GDI child and a separate GL11 child, posts an actual
`WM_QUIT` thread message while each owned HWND is still alive, and
requires normal child process exit. Requiring successful
`UnregisterClassW` makes that exit independently sensitive to a
still-alive window rather than merely observing that process
termination eventually reclaimed OS resources. Existing foreground,
G-key, display pixel, resize, and WM_CLOSE smoke cases remain intact.

This is local first-party process lifetime work only. It does not
change R1050 world shutdown, injected or original-client process
states, live game rendering, external window hooks, or historical
parity assertions.
