# R500 — exact Mojang GuiScreen press/release branch semantics

The successful R497 official-Mojang-1.8.9 source-audit job
(Windows CI, pinned original JAR) reported:

`R497_OFFICIAL_MOJANG_189_MOUSE_FORK_OBSERVED conditional=153 trueReach=a falseReach=b sourceOnly=1 physicalInput=unverified`

The classfile instruction `IFEQ` has opcode 153. The direct
`Mouse.getEventButtonState()Z` Boolean is consumed by this
conditional. The **true** successor reaches `axu.a(III)V`;
the **false** successor reaches `axu.b(III)V`.

R500 changes the earlier diagnostic into a mandatory regression:
`exactSourcePressRelease` requires exactly this conditional and
exclusive normal-path callback reachability. It rejects inverted
branches and absent immediate Boolean consumption. The official
SHA-1-pinned original JAR workflow must now log
`R500_ORIGINAL_MOJANG_189_MOUSE_SEMANTICS_PASS`. Source bytes
are not modified or exported.

R498 and R499's otherwise dormant first-party GUI receipt layer
may now use the established original-source meaning **press A /
release B** when discussing candidate pairing. That confirms
the *source dispatch contract*, not that a physical user mouse
event has reached the injected screen, or that its held click has
passed native GL11 menu hit-testing and module-owner ACK.

**Not complete:** loaded first-party original GuiScreen installation,
rendering, real physical input acceptance, focus/unload restoration,
JNI connection to `GuiModuleControlHandoff`, source-pinned module
activation and all remaining original runtime modules are
independently unverified and remain disabled.
