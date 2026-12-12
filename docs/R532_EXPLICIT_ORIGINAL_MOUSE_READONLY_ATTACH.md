# R532 — explicit, read-only original Minecraft mouse admission launcher

R526 has authenticated the Mojang Minecraft 1.8.9 static callsite.
R527-R531 have implemented and exercised loaded-bytecode and
input-owner identity checks, first on isolated fixtures and then
on real **disposable** Java 8 JVMs. Until R532, the supported
`AttachMain` Java 8 launcher did not expose the R527 read-only
original-client mode.

R532 adds **only** the explicitly requested launcher option:

```text
--original-mouse-polling-loaded-r527
```

It maps to the existing instrumentation-agent option:

```text
minecraft-original-mouse-polling-loaded-r527
```

## Explicit operator-only use

The launcher requires `SLINKYWINKY_ORIGINAL_MOUSE_POLLING_READONLY=1`
in the *launcher process* environment. A synthetic
`SLINKYWINKY_ATTACH_TEST=1` is refused; no other mode enables
this automatically.

For a **user-authorized live test only**, use the prebuilt Java 8
AttachMain class with the existing launcher command layout:

```powershell
$env:SLINKYWINKY_ORIGINAL_MOUSE_POLLING_READONLY = "1"
& "C:\path\to\jdk8\bin\java.exe" -cp "C:\path\to\Release\attach-classes;C:\path\to\jdk8\lib\tools.jar" dev.slinkywinky.attach.AttachMain attach <PID> "C:\path\to\Release\slinkywinky_agent.dll" --original-mouse-polling-loaded-r527
```

Replace the placeholder paths and PID with the user's own exact
Java 8 installation, preview release folder and **explicitly
selected original Minecraft JVM**. No PID is guessed, and this
is *not* an instruction to run the test automatically.

The existing command still requires the companion
`slinkywinky_agent.dll` path to identify the release folder,
but **this mode does not load that DLL**. It loads only the
`slinkywinky_instrument.jar` file from the same directory
via Java's supported Attach API. It does not use a JNI library.

Before loading the agent, the launcher requires:

- A selected, attachable, same-user JVM PID.
- A Minecraft launcher display name (`net.minecraft.launchwrapper.Launch`
  or `net.minecraft.client.main.Main`) and independently
  reported `sun.java.command` property with the same supported
  launcher family. `GradleStart` and synthetic targets are denied.
- A `java.version` system property beginning with `1.8.`,
  plus the exact standalone agent JAR.
- The separate read-only operator consent. No synthetic bypass.

These are necessary only, not sufficient, for a real-original
claim. The target JVM still independently enforces R502's
pinned vanilla classloader/CodeSource/source hash and loaded
`ave`+`bfk`+`axu` preflight, then R527-R529's passive
capture, original input bytecode and owner identity checks.

## Receipts and limits

The attaching launcher prints
`R532_ORIGINAL_MOUSE_LIVE_ATTACH_API_RETURNED`, **not** a
claim that it saw original Minecraft input. The original process
must separately emit both:

```text
R527_LOADED_ORIGINAL_189_MOUSE_POLL_CHAIN_PASS
R527_PASSIVE_MOUSE_POLLING_ADMISSION_RELEASED
```

Without both, do not claim successful live original JVM
admission. Observer installation/removal ambiguity still
keeps the existing R527 instrumentation gate locked.

The Java 8 test `r532_java8_original_mouse_attach_policy`
runs the **actual production AttachMain policy** without
listing, attaching to or modifying any JVM. Positive cases
exercise supported original launcher identities, and negatives
reject missing/incorrect consent, synthetic modes, unexpected
launchers, mismatched JVM system commands and Java versions.

R532 is not input interception, hardware mouse tracking, a
native apply/ACK, a Sprint enable, or gameplay integration of
the remaining modules. Nothing is executed against the user's
Minecraft process automatically; PR #5 remains an unmerged
draft.
