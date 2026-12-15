# R472 — protected render entry/exit callback exceptions

After R471, the synthetic `bfk.a(FJ)V` catch-all began **after**
`onEntry()`. That left a gap: if `onEntry` applied the MAX
`maxHurtTime` sentinel, then threw while acknowledging its action,
the handler would not run and the original player's field could
remain modified.

R472 extends the disposable Java 8 bytecode fixture's catch region
to encompass `onEntry`, the renderer body, and `onExit`.
It verifies four exact source-named `ave.av→bfk.a` exceptions:
entry-throw and exit-throw, both with and without a mid-frame
world swap. Every variant preserves the original Java throwable
and restores the previously captured integer field on the old
player. No new or stale player is modified.

Negative controls simulate a second writer setting the old field
to an invalid negative value during the entry callback. The
restoration operation must refuse, retain its pending obligation,
and report the cleanup failure as *suppressed on the original
exception*, not acknowledge success. A later explicit same-thread
repair of that old source owner restores its initial exact value.

This is an executable **Java 8 fixture safety gate**, not proof
of original vanilla render-hook installation or a working GUI
toggle. The production renderer is unchanged and the original
standalone injector cannot activate No Hurt Cam. No defaults,
gameplay, external input or native writes are modified.
