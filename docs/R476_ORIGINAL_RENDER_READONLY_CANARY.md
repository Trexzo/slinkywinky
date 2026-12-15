# R476 — original Minecraft 1.8.9 No Hurt Cam renderer CANARY (read-only)

R473 verified the exception-safe ASM transformation against the
byte-for-byte pinned Mojang `bfk.class` source. R474 exercised the same
weaver in a disposable Java 8 VM. R476 adds an **opt-in original-only
live attachment path** so the actual renderer method can be instrumented
and observed before any original-client No Hurt Cam gameplay action is
considered.

## What this implementation actually does

- A new standalone loader option
  `--no-hurt-cam-render-canary=8` requires all three explicit
  environment flags `SLINKYWINKY_NO_HURT_CAM_CANARY=1`,
  `SLINKYWINKY_RENDER_PREFLIGHT=1` and
  `SLINKYWINKY_RENDER_CALLBACK=1`. The Java Attach helper rejects
  synthetic Attach-test mode and non-Minecraft targets.
- `InstrumentationProbe` acquires the shared instrumentation gate
  and invokes `OriginalNoHurtCam189RenderCanary.start` exclusively.
- **Before** installing a bytecode-changing transformer, the existing
  R73/R90 preflight checks the exact original loaded `ave` and `bfk`
  classes, their common code-source/JAR and the unchanged original
  execution shape; the agent checks callback classloader visibility.
- The source verification for actual VM reserialized class bytes is
  `RendererLivePreflight.checkPinnedRuntimeRenderer`, not an
  incorrect assumption that HotSpot bytes equal the source JAR SHA.
  After it passes, the same R473 ASM original-renderer transformation
  is used. The module-action bridge has **no active action lease**.
- A passive Java 8 listener observes up to eight verified
  `ave.av→bfk.a(FJ)V` entry/exit pairs on one render-owner thread.
  It never reads or writes a player field, invokes JNI, performs
  native graphics, installs a GUI hook or changes module selection.
  An unexpected thread, reentrant frame or renderer exception aborts
  the sample; late callbacks become inert.
- The changing transformer must be removed before the existing
  source-verified R90 restoration runs. Only after confirmed restoration
  does the shared agent gate release. If a transformer leaks or
  source restoration is unconfirmed, action admission remains blocked
  and the original JVM remains fail-closed.

On genuine completion, fresh **target JVM stdout** emits exactly:

```
R476_ORIGINAL_RENDERER_RESTORE_PASS
R476_ORIGINAL_RENDER_CANARY_READONLY_PASS entered=8 paired=8 fieldWrites=0 moduleActions=0
R81_ORIGINAL_RENDER_ADMISSION_RELEASED_PASS
```

This is *not* gameplay or source-module activation evidence: the
`fieldWrites=0` marker states the mode's read-only design, not
instrumented bytecode write counts. Exact-current-source and
eight verified callback pairs must precede those receipts.

The existing operator-only
`tests/original_189_live_render_acceptance.py --mode canary`
stage independently checks the exact original local JAR hash, PID/birth
identity, fresh ordered single-line target evidence, external Attach
result and no negative markers. Plan-only remains the default.

## Automated coverage

CTest `r476_java8_original_readonly_renderer_canary` executes
the SAME ASM transformation against an isolated synthetic
`ave.av→bfk.a` Java 8 source shape. Positive proof: three matched
frames and no player field changes. Negatives: foreign callback owner,
real JVM body exception and any attempted gameplay action admission
while the passive canary is armed. The separately existing R473 exact
Mojang JAR memory audit still guards original bytecode provenance.

**Not demonstrated yet:** a completed live original-client R476
canary operator acceptance; a verified native GUI/user-input to
module-owner authorization; original standalone No Hurt Cam action
activation; or 66-module parity. This commit makes a tightly
bounded real-game verification path possible but does not claim
it was run or passed.
