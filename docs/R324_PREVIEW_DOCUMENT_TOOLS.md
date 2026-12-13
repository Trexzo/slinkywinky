# R324 integration — standalone preview document tools

Companion to the consolidated codec commit 8296ba23feec0c1e7ca129553151b1a8be6b613e. The independent Windows GL1.1 desktop demo now exposes Ctrl+Shift+S (export) and Ctrl+Shift+O (import) through explicit file selection; the shortcuts are below the existing text, bind, dropdown and confirmation ownership gates. Neither the launcher nor injected/native game routes call the document API. Import resets transient preview gestures, preserves the independent native profile bridge and allow-input policy, and adjusts preview dimensions. Existing startup profile files are unchanged; no automatic save/import or profile-modal callback behavior is added. The application still rejects external process arguments.

A cross-platform console tool supports create, inspect and canonical copy of local preview documents. Inspect prints summary counts and catalog identity without names or entered text. Create/copy reject an output already present when checked; this is not exclusive cross-process creation. CLI paths follow the platform narrow argument encoding. Explicit Windows file dialogs use native Unicode paths. The CLI CTest verifies the default document, canonical copy identity, failed overwrite preservation, invalid input and absent files.

The standalone GUI persists recovered preview data, not the separate ClientSettings profile; the latter remains authoritative for its existing mapped controls. This does not establish native Slinky profile format parity or operational game modules. Windows dialog interactions need manual testing; CI covers build and CLI/codec tests. No merge.

## R1281 · shared cooperative document transaction (candidate)

The existing standalone preview app serializes appearance/profile/Piercing
read-CAS-write and recovery operations under the historical Windows named
mutex `Local\\SlinkyWinky-Standalone-Preview-Profile-v1`. The explicit
`.swp` document export/create and backup-before-replace code previously
used the atomic publisher but not that same transaction gate. Two cooperating
writers could each back up the same outdated destination, so one successful
replacement could destroy the previous writer's revision without preserving
its immediately preceding bytes.

R1281 moves the **existing** `DocumentWriteGate` to the canonical shared
`prefs_file_io.hpp` owner (no new mutex name and no new persistence layer).
The standalone app and explicit `.swp` create/save/replacement calls now
reuse it. The entire `replace-with-backup` read -> validated exact backup ->
replacement stays inside one cooperative critical section. Its existing
no-overwrite backup semantics are unchanged. The portable R324 executable
regression starts two replacement writers together with distinct backups,
accepts either serial order and requires each immutable backup to contain
the exact immediately preceding document. It also checks failed attempts
cannot overwrite an existing backup or change the destination.

**Limits:** Windows named mutex provides cooperative cross-process
serialization; the Linux/macOS test build uses only an in-process mutex.
Uncooperative filesystem writers, hostile/symlinked parent-directory races,
and power-loss durability across both separately published files are NOT
solved. No game input, original source parity, or authorized module count
is changed. At source preparation time, exact-head CI for this candidate
remains unverified.
