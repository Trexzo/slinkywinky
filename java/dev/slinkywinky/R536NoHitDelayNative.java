package dev.slinkywinky;

/**
 * R536: independent JNI read-only decision owner for the first-party
 * native No Hit Delay event-14 controller. It returns proposals only;
 * Java/Forge must separately authenticate and apply any game field.
 *
 * The four-module SprintObservationProbe ABI is NOT changed.
 */
public final class R536NoHitDelayNative implements AutoCloseable {
    static { System.loadLibrary("slinkywinky_jni"); }

    private static native long nativeCreate();
    private static native boolean nativeRequest(long handle,boolean enabled);
    private static native long[] nativeState(long handle);
    private static native long[] nativeEvaluate(long handle,
        long[] clocks,int[] context);
    private static native void nativeClose(long handle);

    private final Thread owner=Thread.currentThread();
    private long handle;

    public static final class State {
        public final boolean requested,active;
        public final long generation;
        State(long[] raw) {
            if(raw==null || raw.length!=4 || raw[0]!=1 ||
               (raw[1]!=0 && raw[1]!=1) ||
               (raw[2]!=0 && raw[2]!=1) ||
               (raw[2]==1 && raw[1]==0) || raw[3]<0)
                throw new IllegalStateException(
                    "R536 malformed independent native module state");
            requested=raw[1]==1;active=raw[2]==1;
            generation=raw[3];
        }
    }

    public static final class Decision {
        public final boolean admitted,requested,active;
        public final boolean clearClickCounter,swingArmProposal;
        public final long generation;
        Decision(long[] raw) {
            if(raw==null || raw.length!=7 || raw[0]!=1 ||
               raw[6]<=0)
                throw new IllegalStateException(
                    "R536 malformed native event14 protocol");
            for(int i=1;i<=5;i++)
                if(raw[i]!=0 && raw[i]!=1)
                    throw new IllegalStateException(
                        "R536 non-boolean JNI decision");
            admitted=raw[1]==1;requested=raw[2]==1;
            active=raw[3]==1;clearClickCounter=raw[4]==1;
            swingArmProposal=raw[5]==1;generation=raw[6];
            if((active && !requested) ||
               (admitted && !active) ||
               ((!admitted) && (clearClickCounter || swingArmProposal)) ||
               (clearClickCounter && swingArmProposal))
                throw new IllegalStateException(
                    "R536 unauthorized or contradictory No Hit Delay proposal");
        }
    }

    public R536NoHitDelayNative() {
        handle=nativeCreate();
        if(handle<=0)throw new IllegalStateException(
            "R536 no native No Hit Delay owner");
    }
    private void checkOwner() {
        if(Thread.currentThread()!=owner || handle<=0)
            throw new IllegalStateException(
                "R536 closed or foreign No Hit Delay JNI owner");
    }
    public synchronized State state() {
        checkOwner();
        return new State(nativeState(handle));
    }
    public synchronized State request(boolean enabled) {
        checkOwner();
        if(!nativeRequest(handle,enabled))
            throw new IllegalStateException(
                "R536 native selection request refused");
        final State after=state();
        if(after.requested!=enabled || (!enabled && after.active))
            throw new IllegalStateException(
                "R536 JNI native No Hit Delay ACK inconsistent");
        return after;
    }

    /**
     * Source fields:
     * [inGame, actualPrimaryPress, observedLeftClickCounter,
     *  policyMode0or1, targetPresent, targetTypeOrdinal, usingItem].
     * This is a typed assertion, not an original LWJGL hook.
     */
    public synchronized Decision evaluate(long generation,
            long eventSequence,int[] source) {
        checkOwner();
        if(generation<=0 || eventSequence<=0 ||
           source==null || source.length!=7)
            throw new IllegalArgumentException(
                "R536 invalid game-source observation dimensions");
        Decision result=new Decision(nativeEvaluate(handle,
            new long[]{generation,eventSequence},source.clone()));
        if(result.generation!=generation)
            throw new IllegalStateException(
                "R536 native source generation not current");
        return result;
    }

    @Override public synchronized void close() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R536 foreign close");
        if(handle!=0) {
            nativeClose(handle);
            handle=0;
        }
    }
}
