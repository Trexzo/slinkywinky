# R524 — source-shaped end-to-end original GUI Sprint denial regression

This milestone hardens the original-GUI path built in R523 without adding
Sprint activation, new physical-input claims, native module requests, or
gameplay acknowledgement.

## Source boundary

The R523 SourceMatchedRequestReviewPainter now exposes
currentSourceTriple(). In the production implementation the receipt is
read directly from the R521 original-game owner handoff; it is NOT taken
from preview switch geometry. The original owner tick and world
generation must match the painted GUI request.

Before invoking the native denial reviewer, R524 validates the six-field
read-only source receipt: tick/generation, exact unsigned raw IEEE float
bits with finite movement in the domain [-1, 1], and known 0/1 key and
item-use values. Missing, stale, malformed or out-of-range values are
refused without calling the R523 native source-matched reviewer.

After native review it reads the source a second time and compares to
an immutable copy of the pre-review sample. If the owner/source fields
changed in between, the returned denial is rejected. This does NOT
prove physical keyboard/mouse ownership. The original R517 one-shot
request staging and R523 source-matched DENIAL remain unchanged; the
result cannot activate Sprint, acknowledge a game effect or mutate
Minecraft fields.

## Java 8 original-GUI fixture coverage

R524 adds 27 source-shaped original GUI tests. These instantiate the
existing Java 8 generated GuiScreen test double, draw a simulated
GL11-native Sprint row, deliver one original-shaped mouse press/release
candidate, advance the fake original owner tick and independently
check the R523 denial receipt. Both the native owner and the R521
sample are TEST FAKES; no private original game client or JNI is used.

Cases cover valid denial; forged/replayed staging; different native
world generation; outside click; selected owner state; WGL context
replacement; legacy 11-long denial; forged ACK/dispatch/active state;
wrong owner world/candidate; changed movement bits; altered key/item;
forged physical-input and gameplay-permission flags; missing source or
denial flags; absent/stale/mismatched/NaN/out-of-range source; invalid
boolean; and a source changing while the reviewer runs.

These tests are part of the dedicated R503-R504 Windows Java8 workflow,
and the source shape is compiled into the standalone agent fixture.

## Limitations and next gating

These tests demonstrate deterministic, original-shaped GUI request
protocol behavior, not an actual in-world original Minecraft run.
The native Sprint module remains disabled. No physical input
authentication, owner-authorized apply, native gameplay ACK, player
state mutation or all-66-module parity is established. PR #5 remains
a draft and unmerged.
