# R495 — deterministic retirement of dormant original GuiScreen receipt sessions

The R492/R493 passive `OriginalVanillaGuiEventBridge` carries a
thread-local reference to an authenticated first-party
`OriginalVanillaScreenOwnerPort`. It historically required a
separate explicit `end()` to release this reference, even if the
screen had already closed, been replaced by another vanilla screen,
or changed world/player epoch. If later used in a real input bridge,
that could pin obsolete GUI state and obstruct an otherwise valid
next first-party screen.

R495 introduces two narrow, fail-closed retirement paths:

1. `OriginalVanillaScreenOwnerPort.closeOwned()` removes only its own
   exact thread-local receipt session on successful close **or**
   supersession by another vanilla GUI. If Minecraft refuses to close
   our screen and it remains current, the cleanup lease is not
   prematurely discarded.
2. On the first stale-world, stale-player, stale-screen or retired-owner
   callback, `OriginalVanillaGuiEventBridge.observed()` removes its
   session. Vanilla's superclass callback still runs; no input is
   suppressed. Invalid event kinds simply refuse that event.

R492 and R493 tests now explicitly demand immediate receipt removal
after stale callbacks, rather than a lingering counter until explicit
`end()`. A new Java 8 fixture
`r495_java8_original_gui_receipt_retirement` covers direct close
without another frame, stale-world invalidation, successor-screen
preservation, and fresh first-party owner admission on the same thread
after cleanup. No Minecraft process or native gameplay integration
is exercised.

**Limitations:** the bridge remains a disposable diagnostic,
not a verified physical-input listener. The original source scan,
actual GUI instance creation in Minecraft's authenticated owner thread,
rendering, settings, module ACK and unload-safe original client
integration remain unresolved.
