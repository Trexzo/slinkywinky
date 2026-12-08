package dev.slinkywinky;

/**
 * R537: one real Forge MouseInputEvent -> one JNI No Hit Delay native
 * proposal -> one exact Minecraft.leftClickCounter=0 transaction.
 *
 * Pure source identity and monotonic gesture fence; no LWJGL, JNI,
 * Minecraft field or network write exists in this class.
 */
public final class R537ClickCooldownLease {
    public static final class Frame {
        public final Object world,player,game;
        public final long generation,nativeGeneration,sequence;
        public final boolean clientThread,singleplayer,screenClosed,
            sourceAttackPressed,nativeRequested,nativeActive,
            nativeAdmitted,nativeClear;
        public final int observedCooldown;
        public Frame(Object world,Object player,Object game,
                long generation,long nativeGeneration,long sequence,
                boolean clientThread,boolean singleplayer,
                boolean screenClosed,boolean sourceAttackPressed,
                boolean nativeRequested,boolean nativeActive,
                boolean nativeAdmitted,boolean nativeClear,
                int observedCooldown) {
            this.world=world;this.player=player;this.game=game;
            this.generation=generation;
            this.nativeGeneration=nativeGeneration;
            this.sequence=sequence;
            this.clientThread=clientThread;
            this.singleplayer=singleplayer;
            this.screenClosed=screenClosed;
            this.sourceAttackPressed=sourceAttackPressed;
            this.nativeRequested=nativeRequested;
            this.nativeActive=nativeActive;
            this.nativeAdmitted=nativeAdmitted;
            this.nativeClear=nativeClear;
            this.observedCooldown=observedCooldown;
        }
    }

    private final Thread owner=Thread.currentThread();
    private Object lastWorld,lastPlayer,lastGame;
    private long generation,lastSequence;
    private boolean closed;
    private int accepted,refused,actualWrites;

    public boolean admit(Frame frame) {
        requireOwner();
        if(closed || frame==null || frame.world==null ||
           frame.player==null || frame.game==null ||
           frame.generation<=0 || frame.nativeGeneration!=frame.generation ||
           frame.sequence<=0 || !frame.clientThread ||
           !frame.singleplayer || !frame.screenClosed ||
           !frame.sourceAttackPressed || !frame.nativeRequested ||
           !frame.nativeActive || !frame.nativeAdmitted ||
           !frame.nativeClear || frame.observedCooldown<=0) {
            ++refused;return false;
        }
        if(frame.generation<generation ||
           (generation>0 && lastWorld==null &&
            frame.generation<=generation) ||
           (frame.generation==generation &&
            frame.sequence<=lastSequence) ||
           (lastWorld!=null &&
            (frame.world!=lastWorld || frame.player!=lastPlayer ||
             frame.game!=lastGame) && frame.generation<=generation)) {
            ++refused;return false;
        }
        if(frame.generation>generation)lastSequence=0;
        generation=frame.generation;
        lastWorld=frame.world;
        lastPlayer=frame.player;
        lastGame=frame.game;
        lastSequence=frame.sequence;
        ++accepted;
        return true;
    }

    public void actualWrite(int observedBefore,int observedAfter) {
        requireOwner();
        if(closed || lastWorld==null || accepted<=actualWrites ||
           observedBefore<=0 || observedAfter!=0)
            throw new IllegalStateException(
                "R537 native click action had no exact cooldown write");
        ++actualWrites;
    }
    public void retireWorld() {
        requireOwner();
        lastWorld=lastPlayer=lastGame=null;
    }
    public void close() {
        requireOwner();
        retireWorld();
        closed=true;
    }
    private void requireOwner() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException(
                "R537 foreign real mouse source owner");
    }
    public long lastGeneration(){return generation;}
    public int accepted(){return accepted;}
    public int refused(){return refused;}
    public int actualWrites(){return actualWrites;}
}
