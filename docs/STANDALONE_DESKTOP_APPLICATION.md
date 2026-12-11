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
