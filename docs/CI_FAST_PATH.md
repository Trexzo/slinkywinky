# CI fast path for current standalone injector

The long-lived PR #5 diff matched dozens of historical feature
workflows on every new commit. This delayed validation of the latest
Windows executable.

The primary Windows Java8 loader/JVMTI/JNI build, complete native
and JVM CTests, artifact SHA256, core C++ suite, Forge build and key
real Minecraft GUI/ESP checks remain automatic pull-request checks.

41 specialized feature workflows now use path-scoped push triggers
and `workflow_dispatch` instead of broad `pull_request` triggers.
Their jobs and negative tests are preserved. Editing a workflow
or listed source path still runs its push checks; every specialized
workflow remains available manually for a full review. The PR-only
native effects workflow was not modified.

This is CI scheduling work, NOT original-client parity or a
complete 66-module injectable release.
