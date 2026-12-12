# R543 — two-native-module live-session log consistency gate

R541 provides an isolated Forge 1.8.9 launcher for a single
user-operated R539 No Jump Delay + No Hit Delay session. The
R540 actual Java8 JNI test proves two native owners coexist on
synthetic source data, but neither proves the real Minecraft
field-action trace. R543 provides a deliberately conservative
offline audit for the next acceptance step.

## Usage (does not launch the game)

After manually executing the documented R541 isolated launcher
and a supervised local singleplayer test, save the **unmodified**
Minecraft process stdout log. Then run:

```powershell
python tools/audit_r543_two_native_trial.py --log C:\path\to\local-r539-stdout.log --json-out C:\path\to\r543-report.json
```

This command reads one UTF-8 log (max 2MB), produces a JSON
report and returns exit code 2 on failure. It never uses Java
Attach, a native DLL, OS input hooks or a Minecraft launcher.

## What must appear in order

Both isolated R539 source gates must report `unifiedR539=1`.
The actual `R534_REAL_MINECRAFT_GUISCREEN_JUMP_NATIVE_ACK`
and `R538_REAL_MINECRAFT_GUISCREEN_NO_HIT_NATIVE_ACK`
receipts must each contain one `requested=1 active=1`
followed by one `requested=0 active=0`, with original
`vanilla_gui_actionPerformed` source and unchanged module
world generation.

Inside each enabled interval, the Jump owner must report
`R533_NATURAL_JUMP_LOCAL_REPEATED_HOPS_OBSERVED` with
at least two same-held-key hops and at least one approved
cooldown write, while the Hit owner must report
`R537_REAL_MINECRAFT_CLICK_COOLDOWN_NATIVE_CLEAR`
with `FML_MouseInputEvent`, exact pre-clear field state
and native active/requested acknowledgements.

Both owners must independently retire after disable, with
consistent nonzero write/event counts. No Hit Delay may emit any
positive number of source-owned clicks during the enabled interval;
each original FML mouse event ID must be strictly increasing,
in the admitted world epoch, with a matching retirement clear count.
Duplicate/replayed event IDs, missing receipts, stale epochs,
action-after-disable and any abort or uncertain cleanup are rejected. The auditor does not modify
source receipts or silently invent missing counters.

## Interpretation

`status=PASS` means **only the provided text passed
the known log-consistency policy**. Logs can be fabricated,
truncated, reordered, replayed or lack hardware provenance;
this is NOT a cryptographic attestation of the Minecraft
client, real keyboard/mouse events, visual behavior, or
standalone original 66-module reconstruction.

The report explicitly sets
`physical_input_proven=false`,
`original_minecraft_attested=false` and
`original_runtime_parity_verified=false`.
The user must separately verify the actual game behavior,
original source fidelity, and clean world changes.

`tests/test_r543_two_native_trial_audit.py` contains a
positive synthetic trace and independent negative cases
for missing owners, duplicated actions, stale session,
invalid source, missing input counters, retirement failures,
aborts, oversized/binary logs and misleading claims.
The tests run in the Windows Java8 agent workflow, without
launching Minecraft.

Draft PR #5 remains unmerged; only two of the 66 target
modules have these Forge native gameplay integration paths,
and even those remain pending full original-client parity.

## R544 multi-click correction

R543 originally expected exactly one cooldown-clear event, which
would falsely reject normal repeated clicking in a user-supervised
session. R544 allows multiple strictly increasing source-owned click
receipts while rejecting duplicate source event IDs, late clicks,
foreign world epochs, and a mismatch between the actual clear count
and the final native owner retirement counter. The separate jump
repeated-hop milestone remains one bounded proof marker. A successful
trace still does **not** attest real physical mouse provenance.

## R545 cross-owner session integrity

The offline auditor now treats receipt names as whole tokens rather than
accepting substrings embedded in unrelated lines. It parses only fields
following a receipt label, rejects duplicate field names and lines containing
multiple known receipt labels, while still accepting the ordinary Forge
stdout timestamp prefix. Both original-source readiness receipts must contain
their documented opt-in and disabled/default source flags, precede native GUI
activation, and agree on a positive shared Minecraft world epoch across both
owners. The No Hit Delay retirement must account for **every** admitted
left-click source press as either a cooldown clear or an explicit denial.

These checks reduce accidental false acceptance of malformed or mixed logs.
They are **not** anti-forgery security: an arbitrary text file cannot establish
the real executable, keyboard or mouse provenance. Neither this patch nor its
CI tests launches a game, adds another reconstructed module, or proves
full original-client parity.
