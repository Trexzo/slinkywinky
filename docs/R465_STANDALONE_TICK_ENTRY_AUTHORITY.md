# R465 — remove the legacy standalone late-JVMTI tick success illusion

R463's Windows standalone agent test demonstrated Java 8 HotSpot returning
`JVMTI_ERROR_NOT_AVAILABLE (98)` for a dynamically attached breakpoint capability.
R464 preserves this as a test-only capability probe and classifies unsupported
runtime capability as **Skipped**, not an installed tick hook.

Independent inspection of the production `slinkywinky_loader.exe` and
`AttachMain` found a further authority violation:

* In normal JVM mode, `--tick-probe` tried the unsupported
  `Agent_OnAttach("minecraft-ticks")` JVMTI breakpoint.
* When `SLINKYWINKY_ATTACH_TEST=1`, the Java wrapper instead invoked
  `Agent_OnAttach("probe")` and could print `ATTACH_RESULT=SUCCESS`.
  That receipt did not establish tick callbacks.

R465 rejects `--tick-probe` **before** launching an attach helper from
the Windows loader, and rejects it again for any direct `AttachMain` caller.
The automatic standalone smoke test checks both synthetic and production
environments require a failure receipt. The isolated `R462NativeTickAttach`
fixture remains available for JVMTI capability research only.

The separately consent-gated Java 8 Instrumentation `--hook-probe`
continues to be the original vanilla tick observation path. R48 tested that
path on the exact owned original 1.8.9 JVM with read-only effects and class
restoration; it does not prove active gameplay modules or full original
Slinky equivalence.

R465 does not install a module, produce packet/game actions, change GUI
controls, unlock synthetic target admission, or imply full reconstruction.
Draft PR #5 remains unmerged until exact-head CI and runtime integration pass.
