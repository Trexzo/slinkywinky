# R525 — original first-party GUI callback provenance, not hardware input authority

R525 adds a **source callback-origin witness** to R516-R524's native Sprint
intent consumption path, retaining the zero-action disabled native owner.

## What changed

The admitted Java 8 original GuiScreen observer now records a monotonic
mouse-callback sequence. When the original game owner tick takes a
frame-bound press/release pair, it retains only the *exact object identity*
of that callback-minted candidate and the accepted mouse sequence.

Before any native Sprint intent is consumed, the R525 gate requires:
- the same admitted screen and game owner on the original owning thread
- the same object originally issued by the Java callback session
- no intervening admitted pointer event, callback cancellation, or
  source replacement
- the original candidate sequence and current GUI dimensions

Copied candidates carrying identical values are NOT admitted, neither
are synthetic candidates, unpaired input, replays or changed worlds.
This does not create or dispatch mouse input, suppress vanilla input,
enable Sprint, issue a module action, or fabricate an ACK.

The new R525 Java8 first-party GUI fixture exercises a complete source
draw, mouse press, mouse release and owner-tick drain, followed by
same-value forgery, wrong screen, foreign thread, new callback,
replacement candidate and world change. It is an isolated source-shaped
test, not a running original Minecraft 1.8.9 client.

## Hard limit

Java callback provenance is *not proof* of a physical mouse event or
exclusive control over real hardware; reflection or agent-generated
callbacks remain possible and cannot be distinguished by this receipt.
R525 does not claim otherwise and leaves physical input authority,
native module apply, post-apply independent verification, and
all-66-module live parity unverified. Draft PR #5 remains unmerged.

A subsequent milestone must separately pin the original LWJGL event
polling/callsite and its original event lifetime to the same owner tick
before contemplating any safe apply/ACK path.
