# R487 — owner-source guarded GUI dequeue in native adapter

The combined PR1/PR2 module GUI architecture had a real stale-source
quarantine bug. R430 added `GuiModuleControlHandoff::
take_on_module_owner_if_current(feed)` to refuse a pending GUI request
if a newer authoritative module-state feed overtook it, without
poisoning the healthy newer feed. However `NativeModuleSnapshotAdapter::
apply_request_on_owner` still called the legacy unchecked
`take_on_module_owner()`, and then could retire the entire feed
on a mismatch. A mere obsolete click could therefore unnecessarily
quarantine a healthy native owner display.

R487 switches the native adapter to the already-existing checked
dequeue. It rechecks source sequence, world generation and the
owner-published requested bit **before** dispatching any native
module request. On an obsolete GUI request, the GUI handoff alone
retires; the newer feed and module manager remain intact.
Native state mismatches that occur *after* accepted dequeue retain
the prior fail-closed quarantine semantics. This change is scoped to
first-party native C++ integration; it adds no original Minecraft
input hook or gameplay actions.

New regression in `test_r246_native_module_snapshot_adapter.cpp` uses
separate GUI/owner threads, an initial published three-module source
at sequence 100, a queued No Slow request, then a valid owner
republication at sequence 101. Applying the old request must return
false, preserve owner selection, keep the adapter and feed healthy,
and retire only the stale handoff. Existing native denial, ambiguous
mutation, world generation and failure tests remain unchanged.

This is an architectural correctness improvement for a future
authenticated ClickGUI → real module-owner path. The current original
standalone client still does not deliver physical input or authorize
gameplay state mutation through this adapter. Verify exact-head CI.
