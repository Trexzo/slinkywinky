# Single ZIP preview build

The `Injectable Windows Java 8 agent` GitHub workflow builds the
native x64 loader, JVMTI DLL, Java8 Instrumentation JAR, JNI DLL,
retained GUI preview tools and required Java Attach classes.

After ALL registered native and JVM CTests pass, CI writes
`slinkywinky-injectable-x64-preview.zip` and
`slinkywinky-injectable-x64-preview.zip.sha256`. It expands its own
new ZIP and re-verifies every nested `SHA256SUMS.txt` entry before
publishing the two files as ONE GitHub Actions artifact.

This is a user-testable injectable **preview**, not yet a full
commercial-original 66-module reconstruction. The original source
JAR and private reference binary are not redistributed. The build
requires no user-side compilation or installation while CI executes.

The one-ZIP preview also includes
`slinkywinky_no_hurt_cam.ps1`, which accepts explicit
`-Action start|stop -TargetPid ... -Jdk8Home ...`. It sets opt-in
flags only for the chosen invocation and uses native loader for all
source checks. When started, a **fresh F7 press after a release**
requests renderer-owned restoration; the old field is never written
by the launcher. The script is added to the nested SHA256 manifest.
