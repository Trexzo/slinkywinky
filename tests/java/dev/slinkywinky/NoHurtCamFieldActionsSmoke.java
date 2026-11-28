package dev.slinkywinky;

/** R374: execute actual field writes/restores on disposable owner objects. */
public final class NoHurtCamFieldActionsSmoke {
    private static void need(boolean condition,String message) {
        if (!condition)throw new AssertionError("R374: "+message);
    }
    private static final class FakePort implements NoHurtCamFieldActions.Port {
        final Object world,player;
        int field, writes, failNextWrite;
        boolean ignoreNextWrite;
        FakePort(Object w,Object p,int initial) {
            world=w;player=p;field=initial;
        }
        @Override public Object worldIdentity() {return world;}
        @Override public Object playerIdentity() {return player;}
        @Override public int readMaxHurtTime() {return field;}
        @Override public void writeMaxHurtTime(int value) {
            ++writes;
            if (failNextWrite>0) {
                --failNextWrite;
                throw new IllegalStateException("fixture write failure");
            }
            if (ignoreNextWrite) {
                ignoreNextWrite=false;
                return;
            }
            field=value;
        }
    }
    // Test double for R377's Forge cleanup-only Port: it can restore a
    // previously held MAX, but it cannot write a new sentinel.
    private static final class OldCleanupPort
            implements NoHurtCamFieldActions.Port {
        private final FakePort old;
        private final Thread owner=Thread.currentThread();
        OldCleanupPort(FakePort source){old=source;}
        private void ownerOnly() {
            if(Thread.currentThread()!=owner)
                throw new IllegalStateException("Foreign stale-player cleanup");
        }
        @Override public Object worldIdentity(){ownerOnly();return old.world;}
        @Override public Object playerIdentity(){ownerOnly();return old.player;}
        @Override public int readMaxHurtTime(){ownerOnly();return old.field;}
        @Override public void writeMaxHurtTime(int value) {
            ownerOnly();
            if(value<0 || value==Integer.MAX_VALUE ||
               old.field!=Integer.MAX_VALUE)
                throw new IllegalStateException("Cleanup cannot apply MAX");
            old.writeMaxHurtTime(value);
        }
    }

    private static FakePort port(int initial) {
        return new FakePort(new Object(),new Object(),initial);
    }
    private static void expectRefused(Runnable action,String reason) {
        boolean refused=false;
        try {action.run();}
        catch(IllegalStateException | IllegalArgumentException good) {
            refused=true;
        }
        need(refused,reason);
    }
    public static void main(String[] args) throws Exception {
        NoHurtCamFieldActions owner=new NoHurtCamFieldActions();
        FakePort first=port(10);
        need(owner.preRender(first,4,false,true,true).blocked &&
             owner.preRender(first,4,true,false,true).blocked &&
             owner.preRender(first,4,true,true,false).blocked &&
             first.writes==0 && !owner.hasPendingRestore(),
             "denied/late pre-render performed writes");
        NoHurtCamFieldActions.Result got=
            owner.preRender(first,4,true,true,true);
        need(got.admitted && got.wroteSentinel && !got.restoredOriginal &&
             first.field==Integer.MAX_VALUE && first.writes==1 &&
             owner.hasPendingRestore(),"first sentinel not applied");
        got=owner.preRender(first,4,true,true,true);
        need(got.admitted && first.field==Integer.MAX_VALUE &&
             first.writes==2,"repeated sentinel missing");
        got=owner.release(first,4,true);
        need(got.restoredOriginal && first.field==10 &&
             !owner.hasPendingRestore(),"original 10 not restored");
        need(!owner.release(first,4,true).restoredOriginal,
             "duplicate cleanup performed a write");
        System.out.println("R374_JAVA8_FIELD_WRITE_AND_REPEAT_RESTORE_PASS");

        owner.preRender(first,4,true,true,true);
        first.field=6;  // another subsystem updated maxHurtTime after us
        owner.preRender(first,4,true,true,true);
        got=owner.release(first,4,true);
        need(got.restoredOriginal && first.field==6,
             "external nonsentinel update not tracked");
        owner.preRender(first,4,true,true,true);
        first.field=7;
        int baselineWrites=first.writes;
        got=owner.release(first,4,true);
        need(!got.restoredOriginal && first.field==7 &&
             baselineWrites==first.writes,"non-sentinel value overwritten");
        System.out.println("R374_CONCURRENT_FIELD_AND_DISABLE_PARITY_PASS");

        owner.preRender(first,4,true,true,true);
        FakePort newPlayer=new FakePort(first.world,new Object(),3);
        expectRefused(()->owner.preRender(newPlayer,5,true,true,true),
            "player swap silently abandoned old restore");
        need(owner.hasPendingRestore() && first.field==Integer.MAX_VALUE &&
             newPlayer.field==3 && newPlayer.writes==0,
             "player swap changed new object");
        expectRefused(()->owner.release(newPlayer,5,true),
            "foreign player restored old sentinel");
        got=owner.release(first,4,false);
        need(got.blocked && owner.hasPendingRestore() &&
             first.field==Integer.MAX_VALUE,
             "unverified disable discarded outstanding restore");
        got=owner.release(first,4,true);
        need(got.restoredOriginal && first.field==7 &&
             !owner.hasPendingRestore(),"old player release refused");
        owner.preRender(newPlayer,5,true,true,true);
        need(newPlayer.field==Integer.MAX_VALUE,
             "new player not admitted after old restore");
        owner.release(newPlayer,5,true);
        need(newPlayer.field==3,"new player original not restored");
        System.out.println("R374_IDENTITY_TRANSFER_REQUIRES_OLD_OWNER_CLEANUP_PASS");

        NoHurtCamFieldActions sentinel=new NoHurtCamFieldActions();
        FakePort already=port(Integer.MAX_VALUE);
        sentinel.preRender(already,11,true,true,true);
        int sentinelWrites=already.writes;
        got=sentinel.release(already,11,true);
        need(got.admitted && !got.restoredOriginal &&
             already.field==Integer.MAX_VALUE &&
             already.writes==sentinelWrites,
             "sentinel at entry invented a previous value");
        sentinel.close(already,11,true);
        expectRefused(()->sentinel.preRender(already,12,true,true,true),
            "closed session reactivated");
        System.out.println("R374_SENTINEL_AT_ENTRY_AND_CLOSED_SESSION_PASS");

        NoHurtCamFieldActions failed=new NoHurtCamFieldActions();
        FakePort writes=port(14);
        writes.ignoreNextWrite=true;
        expectRefused(()->failed.preRender(writes,20,true,true,true),
            "unconfirmed sentinel write counted as success");
        need(failed.hasPendingRestore() && writes.field==14,
             "failed field attempt lost cleanup provenance");
        failed.release(writes,20,true);
        need(!failed.hasPendingRestore() && writes.field==14,
             "cleanup overwrote unchanged target");
        failed.preRender(writes,20,true,true,true);
        writes.failNextWrite=1;
        expectRefused(()->failed.release(writes,20,true),
            "failed restore falsely accepted");
        need(failed.hasPendingRestore() &&
             writes.field==Integer.MAX_VALUE,
             "failed restore discarded outstanding sentinel");
        failed.release(writes,20,true);
        need(!failed.hasPendingRestore() && writes.field==14,
             "retry could not recover real original value");
        System.out.println("R374_FAILED_WRITE_RESTORE_RETRY_PASS");

        final boolean[] foreignRejected={false,false};
        failed.preRender(writes,20,true,true,true);
        Thread foreign=new Thread(()->{
            try { failed.release(writes,20,true); }
            catch(IllegalStateException good) { foreignRejected[0]=true; }
            try { failed.preRender(writes,20,true,true,true); }
            catch(IllegalStateException good) { foreignRejected[1]=true; }
        });
        foreign.start();
        foreign.join(4000);
        need(!foreign.isAlive() && foreignRejected[0] && foreignRejected[1] &&
             failed.hasPendingRestore(),
             "foreign thread altered field lease");
        expectRefused(()->failed.close(null,20,true),
            "close with outstanding unverified target succeeded");
        failed.close(writes,20,true);
        need(failed.isClosed() && !failed.hasPendingRestore() &&
             writes.field==14,"clean shutdown failed");
        System.out.println("R374_OWNER_THREAD_FIELD_LEASE_AND_UNLOAD_PASS");

        // R375: recovered Java NoHurtCamModule restores the old entity on
        // change before attempting the new player's field write.
        NoHurtCamFieldActions transfer=new NoHurtCamFieldActions();
        FakePort oldEntity=port(12);
        FakePort nextEntity=port(5);
        transfer.preRender(oldEntity,100,true,true,true);
        got=transfer.handoffPreRender(oldEntity,100,nextEntity,101,
            true,true,true);
        need(got.admitted && got.wroteSentinel && oldEntity.field==12 &&
             nextEntity.field==Integer.MAX_VALUE &&
             transfer.hasPendingRestore(),
             "source-ordered old restore/new write failed");
        // Same identity/generation must not replace the first saved value
        // with the sentinel or force a synthetic disable/enable cycle.
        int oldWrites=nextEntity.writes;
        transfer.handoffPreRender(nextEntity,101,nextEntity,101,
            true,true,true);
        need(nextEntity.writes==oldWrites+1 &&
             nextEntity.field==Integer.MAX_VALUE,
             "same-entity frame did not preserve sentinel contract");
        FakePort thirdEntity=port(8);
        got=transfer.handoffPreRender(nextEntity,101,thirdEntity,102,
            true,false,true);
        need(got.blocked && nextEntity.field==Integer.MAX_VALUE &&
             thirdEntity.writes==0 && transfer.hasPendingRestore(),
             "unverified transfer modified a player");
        expectRefused(()->transfer.handoffPreRender(
            oldEntity,100,thirdEntity,102,true,true,true),
            "wrong previous identity was allowed to restore target");
        need(thirdEntity.writes==0 && nextEntity.field==Integer.MAX_VALUE,
             "wrong old identity touched current or next player");
        nextEntity.failNextWrite=1;
        expectRefused(()->transfer.handoffPreRender(
            nextEntity,101,thirdEntity,102,true,true,true),
            "failed old restoration wrote to new player");
        need(nextEntity.field==Integer.MAX_VALUE &&
             thirdEntity.writes==0 && transfer.hasPendingRestore(),
             "failed old restore lost lease or wrote new player");
        got=transfer.handoffPreRender(nextEntity,101,thirdEntity,102,
            true,true,true);
        need(got.admitted && nextEntity.field==5 &&
             thirdEntity.field==Integer.MAX_VALUE,
             "retry did not restore old before applying new");
        transfer.close(thirdEntity,102,true);
        need(thirdEntity.field==8 && transfer.isClosed(),
             "new player final cleanup failed");
        System.out.println("R375_SOURCE_ORDERED_PLAYER_HANDOFF_AND_RESTORE_PASS");
        System.out.println("R375_WRONG_OWNER_FAILED_RESTORE_AND_PHASE_REFUSAL_PASS");

        // R377: after an actual world swap, the ordinary active-game Port
        // is stale. A pre-captured cleanup-only old-player lease restores
        // exactly the prior entity, and may not synthesize a fresh MAX.
        NoHurtCamFieldActions oldWorldOwner=new NoHurtCamFieldActions();
        FakePort previousPlayer=port(13);
        oldWorldOwner.preRender(previousPlayer,200,true,true,true);
        OldCleanupPort cleanup=new OldCleanupPort(previousPlayer);
        FakePort replacementPlayer=port(6);
        expectRefused(()->cleanup.writeMaxHurtTime(Integer.MAX_VALUE),
            "restoration lease reapplied sentinel to old world");
        got=oldWorldOwner.handoffPreRender(cleanup,200,
            replacementPlayer,201,true,true,true);
        need(got.admitted && got.wroteSentinel &&
             previousPlayer.field==13 &&
             replacementPlayer.field==Integer.MAX_VALUE,
             "old-world cleanup/new-world apply ordering failed");
        oldWorldOwner.close(replacementPlayer,201,true);
        need(replacementPlayer.field==6 &&
             !oldWorldOwner.hasPendingRestore(),
             "replacement cleanup failed");
        System.out.println("R377_STALE_PLAYER_RESTORATION_ONLY_PORT_PASS");
    }
    private NoHurtCamFieldActionsSmoke(){}
}
