# R502 — opt-in, passive loaded-original GuiScreen admission

R501's independent SHA-1-pinned Mojang Minecraft 1.8.9 JAR audit
established the actual `axu.class` SHA-256:

`2ecd170e6afb3716d5fd35329c44bf77567d9b8662d385ac2269c036945160eb`

Original class flags are `0x0421` (public abstract base),
with a public `<init>()V`, zero remaining abstract methods, and
four override-eligible draw/mouse/keyboard callbacks.

R502 adds a new **explicit, opt-in, read-only** Java 8 Attach mode:

`minecraft-original-guiscreen-loaded-r502`

This runs the existing R73 SHA-pinned `ave`+renderer `bfk`
admission first. It then requires a uniquely already-loaded
`axu` from the exact same original classloader and source JAR.
It validates original source bytes against the fixed `axu` SHA,
checks class modifiers/constructor/callback method shapes,
and verifies that the admitted Minecraft classloader resolves the
same first-party `OriginalVanillaGuiEventBridge` class identity.

A finite passive retransformation inspector samples the loaded
`axu` execution bytes once, returns **null** (unchanged), confirms
the inspector was removed, then checks the loaded-byte execution
shape against the pinned source. An uncertain inspector removal
keeps the existing agent admission lock held to prevent unsafe
re-attach. Successful read-only acceptance releases the lock.

The new Java 8 `r502_java8_original_guiscreen_loaded_source_shape`
fixture covers the real class's expected abstract-base ABI shape
using disposable ASM bytecode, plus negatives for wrong class,
fingerprint, missing constructor, newly abstract methods, final
callbacks and final class. Existing R73 original-game policy
is not relaxed.

**No physical/gameplay claim:** R502 does not define or instantiate
a first-party GUI subclass, display any screen, intercept LWJGL,
render native GL11, take a user gesture, send JNI module toggles,
modify Minecraft bytecode, or activate any gameplay module. The
read-only mode is not on by default and has not been exercised in
the user's original live client. The next acceptance is the actual
loaded original classloader/bridge visibility receipt, followed by
safe subclass definition and GUI ownership.

## R504.2 classloader-policy separation

The ordinary R502 passive mode still does not call
`LaunchClassLoader.addClassLoaderExclusion` or change the loader.
It may therefore refuse a game loader that cannot yet resolve
the first-party callback bridge as the same system-agent Class.
That refusal is a safe, truthful read-only result.

Only explicitly selected R503/R504 modes pass
`permitExplicitLoaderExclusion=true`, invoking the already-existing
R75/R358 allowlisted `InstrumentationProbe.verifyCallbackVisibility`
before the exact bridge Class identity check. These modes
are **not passive** (R503 defines a class, R504 mounts a GUI).
They require the exact loaded-original source admission, not
an arbitrary LaunchClassLoader or reflective type match.
