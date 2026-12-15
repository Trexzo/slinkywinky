# R509 — original first-party GUI callback / passive WGL surface correlation

R508 proves that the original \`axu\` instance supplies bounded
scaled GUI dimensions and that its mouse gestures cannot survive
an unannounced resize.

R509 adds a **separate explicit native read-only observation mode**:
\`minecraft-original-guiscreen-wgl-r509|ABSOLUTE_PATH_TO_slinkywinky_jni.dll\`.
It is intentionally not an automatic mode or a module toggle.

After the same R502/R504 original loaded-class SHA/ABI admission,
the mode uses the existing R78 \`RendererWglEvidence.open()\` exact
canonical DLL check and the unmodified native JNI
\`nativeCurrentWglSnapshot\` method. On the first-party \`r503 extends
axu\` virtual draw callback, **after vanilla super**, it samples the
current thread's WGL context/DC and GL viewport, and checks the exact
source GUI draw coordinate mapping. Both native opaque handles stay
inside Java's private read-only lease and are not logged or exported.

The single finite screen session pins context, DC, framebuffer size
and the callback thread. No WGL context or invalid view, changed
handles, changed viewport, foreign thread, changed source screen or
world/player can continue correlating a source click. The trial's
owner-tick consumes each candidate normally and records a separate
diagnostic match only if the mouse press/release belong to the exact
last WGL-sampled original source draw and GUI dimensions. It never
converts this observation into a menu hit or request/ACK.

The original R504 mount trial WITHOUT the R509 opt-in does not load a
JNI DLL, call native WGL, or modify its prior source owner cleanup.
The R509 extension still closes after six owner ticks and must prove
source bytecode restoration before allowing re-attachment.

Tests: \`r509_java8_original_gui_wgl_readonly\` and
\`r509_java8_original_gui_wgl_context_change\` run an actual generated
original-name GuiScreen virtual callback and injected passive snapshot
reader in a disposable Java 8 JVM. They exercise same-draw matching,
foreign-thread refusal, differing press/release frames, missing WGL,
changed context and safe screen successor cleanup. They **do not**
open a real WGL graphics context or load JNI. Exact-head CI is
required for synthetic acceptance.

Still outstanding: a live original Minecraft 1.8.9 WGL callback
capture, HWND/foreground origin, GL11 native painted frame with
immutable module-source receipt, actual hardware/LWJGL input ownership,
real module owner request and ACK, restoration under all runtime
transitions, and parity across the remaining 66 modules. No native
menu drawing or gameplay actions are enabled by R509.
