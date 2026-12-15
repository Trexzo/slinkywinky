# R522 — original Sprint source/control join (still DENIED)

This milestone adds an additive native C++ integration boundary.
A pending R517 painted Sprint-row request is matched against the
current R521 read-only movement, Sprint-key and item-use receipt. Both
must match the same original source tick, world generation, disabled
owner and GUI-open state.

- The new OriginalSprintSourceControlJoin::review accepts only a
  pending original owner request and its current native read-only sample.
- Wrong epoch, stale sample, wrong candidate and foreign-thread attempts
  are refused. Local stale or mismatched samples retire pending requests.
- It invokes the existing real R517 owner denial and returns a distinct
  source-matched DENIAL receipt. Original input observation does not
  independently authenticate physical keyboard or mouse ownership.
- No native/Java module-control acknowledgement, Sprint enable, packet,
  OS input, or Minecraft field mutation is added.
- The existing JNI and R517 ABI are unchanged; the new join currently
  has offline C++ test coverage, not an original-game call site.

The legacy R517 missing-input label describes the old enable gate;
it must not be interpreted as absence of the now-present R521 Java
read-only source data.

The new r522_original_sprint_source_control_join_denied regression
covers stale tick, wrong generation, wrong candidate, foreign thread,
valid same-tick input, single-use denial, cleanup and disabled Sprint.

Draft PR #5 remains unmerged and 66-module full-original runtime parity
is unverified. A later step must connect the join to a genuine original
GUI request, independently verify physical event ownership and then
establish an apply-and-post-effect acknowledgement path.
