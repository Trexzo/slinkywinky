package dev.slinkywinky;

/** R378: phase-accurate, source-ordered field mutations on fake old/new owners. */
public final class NoHurtCamRenderLeaseSmoke {
    private static void must(boolean yes,String msg) {
        if (!yes) throw new AssertionError("R378: "+msg);
    }
    private static final class Field implements NoHurtCamFieldActions.Port {
        final Object world,player;
        int value, writes;
        boolean failRestore;
        Field(Object w,Object p,int initial) {
            world=w;player=p;value=initial;
        }
        @Override public Object worldIdentity(){return world;}
        @Override public Object playerIdentity(){return player;}
        @Override public int readMaxHurtTime(){return value;}
        @Override public void writeMaxHurtTime(int next){
            if (next!=Integer.MAX_VALUE && failRestore)
                throw new IllegalStateException("R378 fixture failed restore");
            ++writes;
            value=next;
        }
    }
    private static final class Cleanup implements NoHurtCamFieldActions.Port {
        private final Field old;
        private final Thread owner=Thread.currentThread();
        Cleanup(Field previous){old=previous;}
        private void ownerOnly() {
            if(Thread.currentThread()!=owner)
                throw new IllegalStateException("Foreign cleanup");
        }
        @Override public Object worldIdentity(){ownerOnly();return old.world;}
        @Override public Object playerIdentity(){ownerOnly();return old.player;}
        @Override public int readMaxHurtTime(){ownerOnly();return old.value;}
        @Override public void writeMaxHurtTime(int v){
            ownerOnly();
            if(v<0 || v==Integer.MAX_VALUE || old.value!=Integer.MAX_VALUE)
                throw new IllegalStateException("Cannot create new stale MAX");
            old.writeMaxHurtTime(v);
        }
    }
    private static Field entity(int value) {
        return new Field(new Object(),new Object(),value);
    }
    private static void refuses(Runnable action,String reason) {
        boolean failed=false;
        try {action.run();}
        catch(IllegalStateException | IllegalArgumentException good){failed=true;}
        must(failed,reason);
    }
    public static void main(String[] args) throws Exception {
        Field first=entity(11);
        NoHurtCamRenderLease trial=new NoHurtCamRenderLease(3);
        must(trial.start(first,new Cleanup(first),3,true,true),
             "first pre-render not admitted");
        must(first.value==Integer.MAX_VALUE && trial.hasPendingRestore(),
             "pre-render did not write real field");
        must(trial.end(true),"render end not admitted");
        must(first.value==Integer.MAX_VALUE,
             "source sentinel must survive normal render END");
        must(trial.start(first,new Cleanup(first),3,true,true),
             "second pre-render not admitted");
        must(trial.end(true) && first.value==Integer.MAX_VALUE,
             "second END unexpectedly cleared sentinel");
        must(trial.start(first,new Cleanup(first),3,true,true),
             "third pre-render missing");
        must(trial.end(true) && trial.closed() && !trial.hasPendingRestore(),
             "capped local trial did not cleanup/close");
        must(first.value==11 && trial.starts()==3 && trial.ends()==3,
             "original field not restored after trial");
        must(!trial.start(first,new Cleanup(first),4,true,true) &&
             first.value==11,"closed trial reopened");
        System.out.println("R378_RENDER_START_BEFORE_END_SOURCE_SENTINEL_LIFETIME_PASS");

        Field denied=entity(15);
        NoHurtCamRenderLease noPermission=new NoHurtCamRenderLease(2);
        must(!noPermission.start(denied,new Cleanup(denied),9,true,false) &&
             noPermission.closed() && denied.writes==0,
             "unauthorized world received gameplay writes");
        NoHurtCamRenderLease wrongPhase=new NoHurtCamRenderLease(2);
        must(!wrongPhase.start(denied,new Cleanup(denied),9,false,true) &&
             denied.writes==0,"unverified callback wrote field");
        NoHurtCamRenderLease malformed=new NoHurtCamRenderLease(2);
        refuses(()->malformed.start(denied,new Cleanup(entity(1)),9,true,true),
            "mismatched cleanup capability admitted");
        must(denied.writes==0,"wrong owner mutated game");
        refuses(()->new NoHurtCamRenderLease(61),"unbounded render trial");
        System.out.println("R378_RENDER_PERMISSION_CLEANUP_IDENTITY_AND_BOUNDS_PASS");

        Field oldEntity=entity(12);
        Field newEntity=entity(7);
        NoHurtCamRenderLease changed=new NoHurtCamRenderLease(5);
        must(changed.start(oldEntity,new Cleanup(oldEntity),20,true,true),
             "old world start failed");
        changed.end(true);
        must(changed.start(newEntity,new Cleanup(newEntity),21,true,true),
             "new world start failed");
        must(oldEntity.value==12 && newEntity.value==Integer.MAX_VALUE,
             "old world must restore before new sentinel");
        changed.end(true);
        // A competing native field update is authoritative. Never restore
        // a superseded value on release; next START can adopt the new one.
        newEntity.value=5;
        changed.start(newEntity,new Cleanup(newEntity),21,true,true);
        changed.end(true);
        changed.close();
        must(newEntity.value==5 && oldEntity.value==12,
             "external field update must be retained at shutdown");
        System.out.println("R378_WORLD_SWAP_OLD_OWNER_FIRST_AND_CONCURRENT_FIELD_PASS");

        Field missed=entity(16);
        NoHurtCamRenderLease lostEnd=new NoHurtCamRenderLease(4);
        lostEnd.start(missed,new Cleanup(missed),30,true,true);
        must(missed.value==Integer.MAX_VALUE,"missed END setup");
        // New START must first unwind the unpaired render phase.
        lostEnd.start(missed,new Cleanup(missed),30,true,true);
        must(lostEnd.recoveredMissingEnds()==1 &&
             missed.value==Integer.MAX_VALUE,
             "unpaired END was not recovered");
        lostEnd.end(true);
        lostEnd.close();
        must(missed.value==16 && !lostEnd.hasPendingRestore(),
             "lost END left field modified");
        System.out.println("R378_SKIPPED_RENDER_END_RECOVERY_PASS");

        Field fails=entity(14);
        Field another=entity(9);
        NoHurtCamRenderLease retry=new NoHurtCamRenderLease(3);
        retry.start(fails,new Cleanup(fails),40,true,true);
        retry.end(true);
        fails.failRestore=true;
        refuses(()->retry.start(another,new Cleanup(another),41,true,true),
            "failed old restore was not refused");
        must(retry.hasPendingRestore() && another.writes==0 &&
             fails.value==Integer.MAX_VALUE,
             "failed old restore lost cleanup lease");
        fails.failRestore=false;
        retry.start(another,new Cleanup(another),41,true,true);
        must(fails.value==14 && another.value==Integer.MAX_VALUE,
             "retry did not restore old before new sentinel");
        retry.end(true);
        retry.close();
        must(another.value==9,"new field cleanup missing");
        System.out.println("R378_FAILED_OLD_RESTORE_RETRY_WITHOUT_NEW_WRITES_PASS");

        Field wrongThread=entity(18);
        NoHurtCamRenderLease owned=new NoHurtCamRenderLease(2);
        final boolean[] rejected={false};
        Thread foreign=new Thread(()->{
            try {owned.start(wrongThread,new Cleanup(wrongThread),50,true,true);}
            catch(IllegalStateException expected){rejected[0]=true;}
        });
        foreign.start();
        foreign.join(4000);
        must(!foreign.isAlive() && rejected[0] && wrongThread.writes==0,
             "foreign thread wrote field");
        owned.close();
        System.out.println("R378_RENDER_THREAD_AND_CLEAN_SHUTDOWN_PASS");
    }
    private NoHurtCamRenderLeaseSmoke(){}
}
