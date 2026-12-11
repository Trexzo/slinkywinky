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
