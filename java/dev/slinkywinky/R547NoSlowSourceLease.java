package dev.slinkywinky;

/**
 * Java 8 source lifetime guard; cannot independently grant native action,
 * write Minecraft fields, inject input or prove original-runtime parity.
 */
public final class R547NoSlowSourceLease {
    public static final class Frame {
        public final Object world,player,movement;
        public final long generation,nativeGeneration,sequence;
        public final boolean clientThread,singleplayer,screenClosed,
            correctPhase,usingItem,requested,active,admitted,ready,
            evaluated,replaceInput;
        public final float beforeForward,beforeStrafe,
            proposedForward,proposedStrafe;
        public Frame(Object world,Object player,Object movement,
                long generation,long nativeGeneration,long sequence,
                boolean clientThread,boolean singleplayer,boolean screenClosed,
                boolean correctPhase,boolean usingItem,
                boolean requested,boolean active,boolean admitted,
                boolean ready,boolean evaluated,boolean replaceInput,
                float beforeForward,float beforeStrafe,
                float proposedForward,float proposedStrafe) {
            this.world=world;this.player=player;this.movement=movement;
            this.generation=generation;this.nativeGeneration=nativeGeneration;
            this.sequence=sequence;this.clientThread=clientThread;
            this.singleplayer=singleplayer;this.screenClosed=screenClosed;
            this.correctPhase=correctPhase;this.usingItem=usingItem;
            this.requested=requested;this.active=active;
            this.admitted=admitted;this.ready=ready;
            this.evaluated=evaluated;this.replaceInput=replaceInput;
            this.beforeForward=beforeForward;this.beforeStrafe=beforeStrafe;
            this.proposedForward=proposedForward;
            this.proposedStrafe=proposedStrafe;
        }
    }

    private final Thread owner=Thread.currentThread();
    private Object lastWorld,lastPlayer,lastMovement;
    private long epoch,lastSequence;
    private int accepted,denied,writes;
    private boolean closed;

    public boolean admit(Frame f) {
        assertOwner();
        if(closed)return false;
        if(f==null || f.world==null || f.player==null ||
           f.movement==null || f.generation<=0 ||
           f.nativeGeneration!=f.generation || f.sequence<=0 ||
           !f.clientThread || !f.singleplayer ||
           !f.screenClosed || !f.correctPhase || !f.usingItem ||
           !f.requested || !f.active || !f.admitted || !f.ready ||
           !f.evaluated || !f.replaceInput ||
           !bounded(f.beforeForward) || !bounded(f.beforeStrafe) ||
           !bounded(f.proposedForward) || !bounded(f.proposedStrafe) ||
           f.generation<epoch ||
           (epoch>0 && f.generation==epoch &&
               (f.world!=lastWorld || f.player!=lastPlayer ||
                f.movement!=lastMovement || f.sequence<=lastSequence)) ||
           (epoch>0 && f.generation>epoch && f.sequence<=lastSequence)) {
            ++denied;return false;
        }
        epoch=f.generation;lastSequence=f.sequence;
        lastWorld=f.world;lastPlayer=f.player;lastMovement=f.movement;
        ++accepted;
        return true;
    }

    private static boolean bounded(float x) {
        return !Float.isNaN(x) && !Float.isInfinite(x) && Math.abs(x)<=32f;
    }
    public void actualWrite(boolean write) {
        assertOwner();
        if(closed)throw new IllegalStateException("R547 source lease closed");
        if(write)++writes;
    }
    public void retireWorld() {
        assertOwner();
        lastWorld=lastPlayer=lastMovement=null;
    }
    public void close() {
        assertOwner();retireWorld();closed=true;
    }
    public int accepted(){return accepted;}
    public int denied(){return denied;}
    public int writes(){return writes;}
    public boolean closed(){return closed;}
    private void assertOwner() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R547 foreign source owner");
    }
}
