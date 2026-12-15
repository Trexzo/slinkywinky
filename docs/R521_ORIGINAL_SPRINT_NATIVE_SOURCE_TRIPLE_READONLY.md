# R521 — source-matched three-input receipt in actual disabled native Sprint owner

R521 adds a read-only handoff of the three exact original Minecraft 1.8.9
source observations to the already-existing genuine JNI C++ Sprint owner
after an authenticated original game-owner tick, with a second JNI readback.

## Java original source to native admission

On the source-pinned, finite `ave.s()V` owner tick, the Java-side
`OriginalVanillaGuiMountedTrial` obtains all of:

- R518 original `bew.b -> beu.a/b` movement floats
- R519 original `ave.t -> avh.ae -> avb.h` Sprint key-binding memory
- R520 original `wn.bS()Z` item-use state
- R513 genuine JNI Sprint owner frame tick/world generation and disabled module state

`OriginalVanillaSprintSourceHandoff` requires all three observations
from exactly that native owner tick and world generation, and refuses
nonfinite/out-of-bounds inputs, foreign thread, missing inputs,
replays and mismatches. It submits only source values to
`RendererWglEvidence.nativeStoreOriginalSprintSourceTriple`.

On the C++ side, the new `OriginalSprintReadOnlyInputLedger` exists
INSIDE the same `ObservationRuntime` as the native source ledger,
real disabled Sprint owner, original painted-intent lease and R517
request denial gate. JNI independently verifies that the current
original source and disabled Sprint owner have identical coordinates
and no requested/active Sprint state. It then records a read-only
movement/key/item-use snapshot; this has NO C++ activation code.

The independent `nativeReadOriginalSprintSourceTriple` endpoint
returns a 12-long value receipt:

`[admitted,tick,generation,forwardRawBits,strafeRawBits,keyPressed,itemUse,movementKnown,keyKnown,itemKnown,physicalInputOwned,gameplayPermission]`

The final two fields are ALWAYS zero, and this receipt has no
native module-activation or game-action acknowledgement bit.
Java must independently reread and verify the full receipt, including
exact IEEE float bits, source coordinates, booleans and both zero
permission flags, before counting the source sample. Invalid transport
data fails closed and retires the bounded original GUI lease.

Importantly, the C++ check is authentic for its own native owner tick
and disabled Sprint state but does NOT independently validate the
Java-reflected Minecraft input field contents. The latter are
assertions from source-admitted original Java observers. Neither
layer certifies exclusive physical keyboard/mouse ownership.

## Separate R521 opt-in

- Attach `--original-gui-native-source-triple=6`
- Agent `minecraft-original-guiscreen-native-source-triple-r521|ABSOLUTE_DLL`
- Additional consent `SLINKYWINKY_ORIGINAL_GUI_NATIVE_SOURCE_TRIPLE_READONLY=1`
- Every R510–R520 original source, native owner and input consent remains required.

## Verification boundaries

- C++ first-party native ledger regression tests: current tick, values, replay,
  wrong source/epoch, nonfinite floats, out-of-range movement, foreign thread,
  zero permissions, cleanup and disabled manager state.
- 21 Java8 source/transport tests: real triple shape, replay, foreign
  thread, skipped epoch, missing source, false/forged permission bits,
  changed raw float bits, tampered key and item values, native error,
  failing store, and owner closure. The transport is a TEST-ONLY FAKE.
- The existing R518–R520 official Mojang 1.8.9 SHA-pinned static
  classfile audit remains unchanged and is not an in-world client run.

The source handoff is not an enabled module, physical-input control,
original Minecraft gameplay effect, or SlinkyWinky parity demonstration.
The native Sprint owner continues to reject all activation requests
through R517. Later work must establish a separate source-authenticated
module control transaction, post-apply independent acknowledgement
and real original-game effect parity before claiming Sprint works.
The remaining registered modules are still not fully original-runtime integrated.
Draft PR #5 remains unmerged.

## Ambiguous JNI transport — terminal R521 source quarantine

A Java `Transport.store()` call may have reached native memory even if it
returns failure or the separate native `read()` returns no matching receipt.
Previously the R521 handoff left `lastTick` unchanged on such an attempt,
meaning a later call could re-submit that same tick and falsely treat the
second write as proof of the first one. This now fails closed: the handoff
enters a terminal quarantine *before* invoking the transport, also denying
any reentrant call; only an independently matching native readback commits
its source tick and restores eligibility for the next tick. All uncertain
outcomes are permanently denied for that particular handoff. No JNI close,
world transition or hardware operation is attempted by this component.

The existing Java8 R521 scenario tests now try to replay every failed native
transport/store/readback variation, require zero further backend calls, and
verify a distinct new owner/epoch can still establish a fresh read-only
receipt. These are fixture-backed transport tests, not original Minecraft
client parity or an original in-game module acknowledgement.
