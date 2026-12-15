package dev.slinkywinky.instrument;

import java.util.concurrent.atomic.AtomicBoolean;

/** R513 fake JNI source owner; no real Minecraft, GL, or module actions. */
public final class R513OriginalGuiNativeOwnerSmoke {
    private static void check(boolean yes,String message) {
        if(!yes)throw new AssertionError("R513 "+message);
    }
    private static final class FakeSource
            implements OriginalVanillaGuiNativeOwnerProbe.Source {
        int calls;
        @Override public ObservedState.Frame sample() {
            ++calls;
            return new ObservedState.Frame(
                1000L+50L*calls,2L,3,new double[6],new float[2],
                true,false,false,0);
        }
    }
    private static final class FakeBackend
            implements OriginalVanillaGuiNativeOwnerProbe.NativeBackend {
        int opened,observed,read,closed;
        boolean forgedSelection,wrongGui,replay,closeFailure;
        @Override public long open() {
            ++opened;
            return 513L;
        }
        @Override public int observe(long handle,ObservedState.Frame frame) {
            check(handle==513L && frame.generation==2L,
                  "native source mismatch");
            ++observed;
            return 1;
        }
        @Override public long[] read(long handle) {
            check(handle==513L,"wrong native handle");
            ++read;
            return new long[]{
                replay && read>1?1L:(long)observed,
                2L,1L,1L,0L,
                forgedSelection && read>1?1L:0L,
                0L,
                wrongGui && read>1?0L:1L
            };
        }
        @Override public boolean close(long handle) {
            check(handle==513L,"wrong native close handle");
            ++closed;
            return !closeFailure;
        }
    }
    public static void main(String[] args)throws Exception {
        final String mode=args.length==0?"ok":
            (args.length==1?args[0]:"unknown");
        check(mode.equals("ok") || mode.equals("selected") ||
              mode.equals("replay") || mode.equals("gui") ||
              mode.equals("foreign") || mode.equals("close"),
              "unknown mode");
        final FakeSource source=new FakeSource();
        final FakeBackend nativeOwner=new FakeBackend();
        nativeOwner.forgedSelection=mode.equals("selected");
        nativeOwner.replay=mode.equals("replay");
        nativeOwner.wrongGui=mode.equals("gui");
        nativeOwner.closeFailure=mode.equals("close");
        final OriginalVanillaGuiNativeOwnerProbe trial=
            OriginalVanillaGuiNativeOwnerProbe.fixture(
                source,nativeOwner);
        check(trial.ownerSnapshot()==null &&
              trial.onOwnerTick(true),
              "first native owner source tick refused");
        final long[] first=trial.ownerSnapshot();
        check(first!=null && first.length==8 &&
              first[0]==1L && first[2]==1L &&
              first[5]==0L && first[6]==0L &&
              first[7]==1L && trial.acceptedTicks()==1,
              "native owner source state was not copied");
        first[5]=1L;
        check(trial.ownerSnapshot()[5]==0L,
              "external write mutated native owner state");
        if(mode.equals("foreign")) {
            final AtomicBoolean denied=new AtomicBoolean();
            Thread wrong=new Thread(new Runnable() {
                @Override public void run() {
                    denied.set(!trial.onOwnerTick(true) &&
                               !trial.closeOnOwner() &&
                               trial.acceptedTicks()==0 &&
                               !trial.refused() &&
                               trial.ownerSnapshot()==null &&
                               trial.nativeHandleForReadOnlyPaint()==0L);
                }
            },"r513-foreign-game-owner");
            wrong.start();wrong.join(3000L);
            check(!wrong.isAlive() && denied.get() &&
                  nativeOwner.observed==1 && !trial.refused() &&
                  trial.ownerSnapshot()!=null &&
                  trial.nativeHandleForReadOnlyPaint()==513L,
                  "foreign owner poisoned genuine JNI source lease");
            check(trial.onOwnerTick(true) && trial.acceptedTicks()==2 &&
                  nativeOwner.observed==2 && !trial.refused() &&
                  trial.closeOnOwner() && nativeOwner.closed==1,
                  "foreign refusal blocked subsequent source-owner tick/close");
        } else {
            final boolean expected=mode.equals("ok") ||
                                   mode.equals("close");
            check(trial.onOwnerTick(true)==expected &&
                  trial.acceptedTicks()==(expected?2:1) &&
                  trial.refused()!=expected,
                  "native state mismatch acceptance");
            if(expected) {
                final long[] newest=trial.ownerSnapshot();
                check(newest!=null && newest[0]==2L &&
                      newest[5]==0L && newest[6]==0L,
                      "second real native owner state absent");
            } else check(trial.ownerSnapshot()==null,
                         "forged owner state reused");
            final boolean closed=trial.closeOnOwner();
            check(closed!=mode.equals("close") &&
                  nativeOwner.closed==1 && trial.ownerSnapshot()==null &&
                  trial.refused()==(!expected),
                  "native close/denial conflated with source acceptance");
            if(mode.equals("close")) {
                nativeOwner.closeFailure=false;
                check(!trial.closeOnOwner() && nativeOwner.closed==1 &&
                      trial.ownerSnapshot()==null &&
                      trial.nativeHandleForReadOnlyPaint()==0L,
                      "ambiguous native close retried or erased quarantine");
            }
        }
        check(!trial.onOwnerTick(true) && !trial.closeOnOwner(),
              "closed native owner session reused");
        System.out.println("R513_ORIGINAL_GAME_NATIVE_DISABLED_SPRINT_OWNER_PASS "+
            "mode="+mode+" nativeOpen=1 ownerTicks="+
            nativeOwner.observed+" close=1 requested=0 active=0 "+
            "gameActions=0 noRealMinecraft=1");
    }
}
