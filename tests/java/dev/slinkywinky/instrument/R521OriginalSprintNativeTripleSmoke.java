package dev.slinkywinky.instrument;

import java.util.concurrent.atomic.AtomicBoolean;

/** R521: native triple transport protocol ONLY in isolated Java8 test.
 * Fake backend has no JNI, Minecraft bytes or gameplay capability. */
public final class R521OriginalSprintNativeTripleSmoke {
    private static void check(boolean yes,String message) {
        if(!yes)throw new AssertionError("R521 "+message);
    }
    private static final class FakeNative
            implements OriginalVanillaSprintSourceHandoff.Transport {
        String mode="ok";
        long lastTick,lastGeneration;
        float forward,strafe;
        boolean key,item;
        int stores,reads;
        @Override public int store(long handle,long tick,long generation,
                float f,float s,boolean pressed,boolean using) {
            ++stores;
            if("storefail".equals(mode))return 0;
            lastTick=tick;lastGeneration=generation;
            forward=f;strafe=s;key=pressed;item=using;
            return 1;
        }
        @Override public long[] read(long handle,long tick,long generation) {
            ++reads;
            if("exception".equals(mode))
                throw new IllegalStateException("R521 fixture failure");
            if("missing".equals(mode))return null;
            final long[] result={
                1,lastTick,lastGeneration,
                Float.floatToRawIntBits(forward)&0xffffffffL,
                Float.floatToRawIntBits(strafe)&0xffffffffL,
                key?1:0,item?1:0,1,1,1,0,0
            };
            if("wrongbit".equals(mode))result[3]^=1L;
            if("wrongkey".equals(mode))result[5]^=1L;
            if("wrongitem".equals(mode))result[6]^=1L;
            if("permission".equals(mode))result[11]=1L;
            if("physical".equals(mode))result[10]=1L;
            if("unknown".equals(mode))result[9]=0L;
            if("wrongtick".equals(mode))result[1]++;
            if("wronggeneration".equals(mode))result[2]++;
            return result;
        }
    }
    private static long[] owner(long tick,long generation) {
        return new long[]{tick,generation,1,1,0,0,0,1};
    }
    private static OriginalVanillaSprintMovementReader.Snapshot movement(
            long tick,long generation,float forward,float strafe) {
        return new OriginalVanillaSprintMovementReader.Snapshot(
            tick,generation,forward,strafe);
    }
    private static OriginalVanillaSprintKeyReader.Snapshot key(
            long tick,long generation,boolean pressed) {
        return new OriginalVanillaSprintKeyReader.Snapshot(
            tick,generation,pressed);
    }
    private static OriginalVanillaItemUseReader.Snapshot item(
            long tick,long generation,boolean using) {
        return new OriginalVanillaItemUseReader.Snapshot(
            tick,generation,using);
    }
    public static void main(String[] args) throws Exception {
        check(args.length<=1,"unexpected args");
        final String mode=args.length==0?"ok":args[0];
        check(("ok,replay,foreign,stale,epoch,nohandle,active,world,"+
               "nan,storefail,wrongbit,wrongkey,wrongitem,"+
               "permission,physical,unknown,wrongtick,wronggeneration,"+
               "missing,exception,retire").contains(mode),
              "unknown mode");
        final OriginalVanillaSprintSourceHandoff handoff=
            new OriginalVanillaSprintSourceHandoff();
        final FakeNative backend=new FakeNative();
        final OriginalVanillaSprintSourceHandoff.Receipt first=
            handoff.submit(backend,9,owner(1,7),
                movement(1,7,0.5f,-1.0f),key(1,7,true),item(1,7,true));
        check(first!=null && first.tick==1 && first.generation==7 &&
              first.forward==0.5f && first.strafe==-1.0f &&
              first.sprintPressed && first.usingItem,
              "native first source receipt not independently checked");
        final long[] next=owner(2,7);
        long handle=9;
        OriginalVanillaSprintMovementReader.Snapshot m=
            movement(2,7,0.0f,0.25f);
        OriginalVanillaSprintKeyReader.Snapshot k=
            key(2,7,false);
        OriginalVanillaItemUseReader.Snapshot i=
            item(2,7,false);
        boolean expected="ok".equals(mode);
        // Only these modes cross the write/read transport boundary.
        // Rejection after a native attempt must permanently quarantine
        // this owner, not permit an unverified replay of the same tick.
        final boolean attemptedNativeFailure=
            ("storefail,wrongbit,wrongkey,wrongitem,"+
             "permission,physical,unknown,wrongtick,"+
             "wronggeneration,missing,exception").contains(mode);
        if("replay".equals(mode))next[0]=1;
        if("stale".equals(mode))k=key(1,7,false);
        if("epoch".equals(mode))i=item(2,6,false);
        if("nohandle".equals(mode))handle=0;
        if("active".equals(mode))next[6]=1;
        if("world".equals(mode))next[2]=0;
        if("nan".equals(mode))m=movement(2,7,Float.NaN,0.25f);
        if("retire".equals(mode))handoff.retire();
        if("foreign".equals(mode)) {
            // A foreign source races 1000 proposed receipts against a
            // genuine owner-thread commit. None may read/write the handoff
            // or reach the native transport.
            final AtomicBoolean rejected=new AtomicBoolean(true);
            final java.util.concurrent.CountDownLatch begin=
                new java.util.concurrent.CountDownLatch(1);
            Thread t=new Thread(new Runnable() {
                @Override public void run() {
                    try {begin.await();}
                    catch(InterruptedException stopped) {
                        Thread.currentThread().interrupt();
                        rejected.set(false);
                        return;
                    }
                    for(int n=0;n<1000;n++) {
                        if(handoff.submit(backend,9,owner(2,7),
                            movement(2,7,0.0f,0.25f),key(2,7,false),
                            item(2,7,false))!=null) {
                            rejected.set(false);
                            return;
                        }
                    }
                }
            },"R521-foreign-native-triple");
            t.start();
            begin.countDown();
            final OriginalVanillaSprintSourceHandoff.Receipt second=
                handoff.submit(backend,handle,next,m,k,i);
            t.join(3000L);
            check(!t.isAlive() && rejected.get() &&
                  second!=null && second.tick==2 &&
                  backend.stores==2 && backend.reads==2,
                  "foreign handoff altered real source owner/transport");
        }else {
            backend.mode=mode;
            final OriginalVanillaSprintSourceHandoff.Receipt second=
                handoff.submit(backend,handle,next,m,k,i);
            check((second!=null)==expected,
                  "forged readback or wrong owner accepted mode="+mode);
            if(expected)
                check(second.tick==2 && !second.sprintPressed &&
                      !second.usingItem && second.strafe==0.25f,
                      "actual second source values incorrectly copied");
            if(attemptedNativeFailure) {
                final int storesBefore=backend.stores;
                final int readsBefore=backend.reads;
                backend.mode="ok";
                // Even a "store returned 0" may have applied the write.
                // With no matching independent readback, replay is unsafe.
                check(handoff.submit(backend,9,owner(2,7),
                        movement(2,7,0.0f,0.25f),key(2,7,false),
                        item(2,7,false))==null &&
                      handoff.submit(backend,9,owner(3,7),
                        movement(3,7,0.0f,0.25f),key(3,7,false),
                        item(3,7,false))==null &&
                      backend.stores==storesBefore &&
                      backend.reads==readsBefore,
                      "ambiguous native store/readback was replayed");
                // Fresh independent source owner starts a new native
                // source epoch. Never recycle the poisoned handoff.
                final FakeNative recoveredBackend=new FakeNative();
                final OriginalVanillaSprintSourceHandoff recovered=
                    new OriginalVanillaSprintSourceHandoff();
                final OriginalVanillaSprintSourceHandoff.Receipt fresh=
                    recovered.submit(recoveredBackend,10,owner(1,8),
                        movement(1,8,1.0f,0.25f),key(1,8,false),
                        item(1,8,false));
                check(fresh!=null && fresh.tick==1 &&
                      fresh.generation==8 &&
                      recoveredBackend.stores==1 &&
                      recoveredBackend.reads==1,
                      "new source owner could not recover independently");
                recovered.retire();
            }
        }
        handoff.retire();
        check(handoff.submit(backend,9,owner(3,7),
            movement(3,7,0.0f,0.0f),key(3,7,false),
            item(3,7,false))==null,"retired Java source handoff reused");
        System.out.println("R521_ORIGINAL_SPRINT_SOURCE_HANDOFF_PROTOCOL_PASS "+
            "mode="+mode+" dataOnly=1 backendFake=1 "+
            "physicalOwned=0 moduleActions=0 noRealMinecraft=1");
    }
}
