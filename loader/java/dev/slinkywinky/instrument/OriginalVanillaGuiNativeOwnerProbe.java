package dev.slinkywinky.instrument;

/**
 * R513: bounded original Minecraft 1.8.9 GuiScreen -> real native
 * R467 disabled Sprint owner. Samples from the exact game tick and
 * obtains a fresh native owner receipt after an accepted zero-action
 * JNI observation. No GUI toggle, game action or GL paint authority.
 *
 * The caller must first admit the original loaded ave class and
 * independently verify the exact owned GuiScreen/world/player identity.
 */
final class OriginalVanillaGuiNativeOwnerProbe {
    interface Source {
        ObservedState.Frame sample() throws Exception;
    }
    interface NativeBackend {
        long open();
        int observe(long handle,ObservedState.Frame frame);
        long[] read(long handle);
        boolean close(long handle);
    }
    private static final NativeBackend NATIVE=new NativeBackend() {
        @Override public long open() {
            return InstrumentationProbe.r513OpenNativeOwner();
        }
        @Override public int observe(long handle,ObservedState.Frame frame) {
            return InstrumentationProbe.r513ObserveNativeOwner(handle,frame);
        }
        @Override public long[] read(long handle) {
            return InstrumentationProbe.r513ReadNativeOwner(handle);
        }
        @Override public boolean close(long handle) {
            return InstrumentationProbe.r513CloseNativeOwner(handle);
        }
    };
    private final Thread owner=Thread.currentThread();
    private final Source source;
    private final NativeBackend backend;
    private final boolean originalSourceBound;
    private long handle,lastTime,lastGeneration;
    private int acceptedTicks;
    private long[] last;
    private boolean closed,refused,closeAttempted;

    private OriginalVanillaGuiNativeOwnerProbe(Source source,
            NativeBackend backend,boolean originalSourceBound) {
        if(source==null || backend==null)
            throw new IllegalArgumentException("R513 null source or backend");
        this.source=source;
        this.backend=backend;
        this.originalSourceBound=originalSourceBound;
    }

    static OriginalVanillaGuiNativeOwnerProbe production(Class<?> game)
            throws Exception {
        if(game==null || !"ave".equals(game.getName()) ||
           game.getClassLoader()==null)
            throw new IllegalArgumentException("R513 unadmitted original game");
        // This is invoked ONLY on the source-admitted original game tick,
        // never from the Java Attach loader/supervisor thread.
        ObservedState.admit(game);
        return new OriginalVanillaGuiNativeOwnerProbe(new Source() {
            @Override public ObservedState.Frame sample() throws Exception {
                return ObservedState.sample();
            }
        },NATIVE,true);
    }

    /** Test-only: fake native owner and source reader, never loads JNI. */
    static OriginalVanillaGuiNativeOwnerProbe fixture(
            Source source,NativeBackend backend) {
        return new OriginalVanillaGuiNativeOwnerProbe(source,backend,false);
    }

    boolean onOwnerTick(boolean verifiedExactScreenAndWorld) {
        // A foreign render/Attach callback cannot read the mutable source
        // lease OR turn its owner-thread session into a permanent refusal.
        // The outer GUI lifecycle decides whether a foreign callback
        // requests source-owner teardown; this lower-level probe does not.
        if(Thread.currentThread()!=owner)return false;
        if(closed || closeAttempted || refused ||
           !verifiedExactScreenAndWorld) {
            refused=true;
            last=null;
            return false;
        }
        try {
            final ObservedState.Frame frame=source.sample();
            if(frame==null || frame.generation<=0 || frame.timeMs<0 ||
               frame.xyz==null || frame.xyz.length!=6 ||
               frame.angles==null || frame.angles.length!=2 ||
               (frame.flags&3)!=3 || (frame.flags&~7)!=0 ||
               (frame.sprinting && !frame.sprintKnown) ||
               (acceptedTicks>0 && (frame.timeMs<=lastTime ||
                                    frame.generation<lastGeneration))) {
                refused=true;
                last=null;
                return false;
            }
            if(handle==0) {
                handle=backend.open();
                if(handle==0) {
                    refused=true;
                    last=null;
                    return false;
                }
            }
            if(backend.observe(handle,frame)!=1) {
                refused=true;
                last=null;
                return false;
            }
            final long[] state=backend.read(handle);
            if(state==null || state.length!=8 ||
               state[0]!=acceptedTicks+1L ||
               state[1]!=frame.generation ||
               state[2]!=1L ||
               state[3]!=(frame.sprintKnown?1L:0L) ||
               state[4]!=(frame.sprinting?1L:0L) ||
               state[5]!=0L || state[6]!=0L ||
               state[7]!=1L) {
                // In particular a GUI-selected/native-active Sprint value
                // is a REFUSAL, not proof this diagnostic can toggle it.
                refused=true;
                last=null;
                return false;
            }
            ++acceptedTicks;
            lastTime=frame.timeMs;
            lastGeneration=frame.generation;
            last=state.clone();
            return true;
        }catch(Throwable failure) {
            refused=true;
            last=null;
            return false;
        }
    }

    int acceptedTicks() {
        return Thread.currentThread()==owner?acceptedTicks:0;
    }
    boolean refused() {
        return Thread.currentThread()==owner && refused;
    }
    long[] ownerSnapshot() {
        return !closed && !closeAttempted && !refused &&
               Thread.currentThread()==owner &&
               last!=null ? last.clone():null;
    }

    /** R514: opaque native observation handle, never a GUI action token. */
    long nativeHandleForReadOnlyPaint() {
        return !closed && !closeAttempted && !refused &&
               Thread.currentThread()==owner &&
               handle>0 && last!=null ? handle:0L;
    }

    boolean closeOnOwner() {
        // Owner check FIRST: otherwise a foreign thread races status
        // reads against an in-flight close or native tick.
        if(Thread.currentThread()!=owner || closed || closeAttempted)
            return false;
        // An ambiguous native close might have already freed the handle.
        // Never repeat the operation, discard that identity, or release
        // its original source gate unless native closure was confirmed.
        closeAttempted=true;
        last=null;
        if(handle!=0) {
            boolean nativeClosed=false;
            try {nativeClosed=backend.close(handle);}
            catch(Throwable failure){nativeClosed=false;}
            if(!nativeClosed)return false;
            handle=0;
        }
        closed=true;
        if(originalSourceBound)ObservedState.release();
        // A source refusal is distinct from an ambiguous close; the
        // one-shot closeAttempted fence quarantines either outcome.
        return true;
    }
}
