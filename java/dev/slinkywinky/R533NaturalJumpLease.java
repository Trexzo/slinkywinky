package dev.slinkywinky;

/**
 * R533: source-owner fence for one explicitly opted-in, local-only
 * No Jump Delay action. This pure Java8 policy owns no Minecraft
 * reference, native library, keyboard event or game field.
 *
 * The caller must independently obtain a current JNI owner ACK
 * and use the existing OwnedModuleActions port for any write.
 */
public final class R533NaturalJumpLease {
    public static final class Frame {
        public final Object world,player,input;
        public final long generation,nativeGeneration;
        public final boolean clientThread,singleplayer,screenClosed,
            jumpKeyDown,requested,active,decisionAdmitted,worldReady,
            hasJumpTicks;
        public final int proposedJumpTicks;
        public Frame(Object world,Object player,Object input,
                long generation,long nativeGeneration,
                boolean clientThread,boolean singleplayer,
                boolean screenClosed,boolean jumpKeyDown,
                boolean requested,boolean active,
                boolean decisionAdmitted,boolean worldReady,
                boolean hasJumpTicks,int proposedJumpTicks) {
            this.world=world;this.player=player;this.input=input;
            this.generation=generation;
            this.nativeGeneration=nativeGeneration;
            this.clientThread=clientThread;
            this.singleplayer=singleplayer;
            this.screenClosed=screenClosed;
            this.jumpKeyDown=jumpKeyDown;
            this.requested=requested;this.active=active;
            this.decisionAdmitted=decisionAdmitted;
            this.worldReady=worldReady;
            this.hasJumpTicks=hasJumpTicks;
            this.proposedJumpTicks=proposedJumpTicks;
        }
    }

    private final Thread owner=Thread.currentThread();
    private Object lastWorld,lastPlayer,lastInput;
    private long generation;
    private boolean closed;
    private int admittedWrites,deniedFrames;

    /**
     * R535 fidelity: native No Jump Delay event-17 policy proposes
     * jumpTicks=0 whenever enabled in-game. It must NOT require
     * Space to be held; jumpKeyDown remains observation-only for
     * measuring real repeated jumps and must never be synthesized.
     *
     * A new world/player requires a strictly increasing generation.
     * Denials cannot create permissions or change the native owner.
     */
    public boolean admit(Frame frame) {
        assertOwner();
        if(closed)return false;
        if(frame==null || frame.world==null || frame.player==null ||
           frame.input==null || frame.generation<=0 ||
           frame.nativeGeneration!=frame.generation ||
           !frame.clientThread || !frame.singleplayer ||
           !frame.screenClosed ||
           !frame.requested || !frame.active ||
           !frame.decisionAdmitted || !frame.worldReady ||
           !frame.hasJumpTicks || frame.proposedJumpTicks!=0) {
            ++deniedFrames;
            return false;
        }
        if(generation>frame.generation ||
           (lastWorld==null && generation>0 &&
            frame.generation<=generation)) {
            ++deniedFrames;
            return false;
        }
        if(lastWorld!=null &&
           (lastWorld!=frame.world || lastPlayer!=frame.player ||
            lastInput!=frame.input)) {
            if(frame.generation<=generation) {
                ++deniedFrames;return false;
            }
        }
        if(lastWorld==null || frame.generation!=generation ||
           lastPlayer!=frame.player || lastInput!=frame.input) {
            lastWorld=frame.world;
            lastPlayer=frame.player;
            lastInput=frame.input;
            generation=frame.generation;
        }
        return true;
    }

    public void recordWrite(boolean actualWrite) {
        assertOwner();
        if(closed)throw new IllegalStateException("R533 closed lease");
        if(actualWrite)++admittedWrites;
    }
    public void retireWorld() {
        assertOwner();
        lastWorld=lastPlayer=lastInput=null;
        // Never allow an older generation to become current again.
    }
    public void close() {
        assertOwner();
        retireWorld();
        closed=true;
    }
    public int admittedWrites(){return admittedWrites;}
    public int deniedFrames(){return deniedFrames;}
    public long lastGeneration(){return generation;}
    public boolean closed(){return closed;}
    private void assertOwner() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R533 foreign action owner");
    }
}
