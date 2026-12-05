# R477 — original player field read-only runtime admission

R476's original renderer canary proves the exact source-pinned
`ave.av→bfk.a(FJ)V` render callbacks execute in a finite original
Minecraft 1.8.9 JVM, but did not yet prove that the *actual* in-world
player field selected for a future No Hurt Cam action can be resolved
on the same renderer thread.

R477 closes that source-identity gap **without enabling gameplay**.

## Admission

The new live R476 canary is required to bind exact `ave.A()`,
`ave.f` world identity, `ave.h:bew` player and
`pr.av:int` maxHurtTime on the admitted original render owner,
through the existing `OriginalNoHurtCam189Port.bind`.

At each verified `bfk.a` entry it reads the field from the
exact original player. The value must be non-negative and not the
MAX sentinel (a conflicting pre-existing field owner is refused).
At the matching exit, the same source-bound Port checks that
the world and player identity have not been replaced, and re-reads
`pr.av` on that same owner thread. A change to the normal numeric
value is allowed; gameplay may change it naturally. No field value,
entity reference, game pointer, inventory data or WGL context is
sent outside the admitted callback. Entity references are released
as soon as the pair closes, or after a failed trial is retired.

The candidate must be run **while already inside a world**. A title
screen or no-player renderer event fails closed. Foreign callbacks,
world swaps within a frame, a preexisting MAX sentinel, unpaired
returns and unexpected exceptions prevent acceptance.

The original-only read-only canary still emits its R476 receipts,
plus a separately ordered exact target-JVM source receipt:

```
R476_ORIGINAL_RENDERER_RESTORE_PASS
R477_ORIGINAL_PLAYER_FIELD_READONLY_PASS enter=8 exit=8 source=ave.h:bew.pr.av fieldWrites=0
R476_ORIGINAL_RENDER_CANARY_READONLY_PASS entered=8 paired=8 fieldWrites=0 moduleActions=0
R81_ORIGINAL_RENDER_ADMISSION_RELEASED_PASS
```

The acceptance checker now requires all four exact fresh lines,
including the R477 original-field source receipt, after source
restoration and before shared instrumentation gate release.
Cross-mode, duplicate, reordered, wrong field or count, truncated
and counterfeit source receipts are rejected.

## Executable tests

The R476 Java 8 original-name ASM smoke now passes exact
source-bound `ave` and loader into `FrameAudit`, asserts
three successful old-player entry/exit field reads, rejects
a foreign renderer callback, an exception inside `bfk`,
a world swap *during* the original body, and an existing
MAX sentinel owned by another writer. No field write is
performed by the canary. The pinned real-original-JAR
ASM audit remains a separate CI gate.

This is NOT a completed original-game live-operator result.
The full standalone original No Hurt Cam module still lacks
an authenticated user ClickGUI request, a corresponding
native module owner ACK and actual original-game write
acceptance. The canary continues to reject all action leases.
No automatic attach or gameplay mutation is introduced.
