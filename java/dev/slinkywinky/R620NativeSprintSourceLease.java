package dev.slinkywinky;

/**
 * R620: source-to-native Sprint *proposal* lifetime in one actual-world
 * isolated session. No key setters, player motion or Minecraft imports.
 * An independently selected JNI Sprint policy is NOT a game action.
 */
public final class R620NativeSprintSourceLease {
    public static final int CAPACITY=128;
    private final Thread owner=Thread.currentThread();
    private Object world,player,input;
    private long epoch,lastTick;
    private int accepted,denied,nativeProposed,keyObserved,disagreements;
    private boolean closed;

    public boolean observe(Object actualWorld,Object actualPlayer,
            Object actualInput,long generation,long tick,
            boolean clientThread,boolean local,boolean screenClosed,
            boolean nativeRequested,boolean nativeActive,
            long nativeGeneration,boolean sourceAdmitted,
            boolean nativeWorldReady,boolean keyMemoryDown,
            boolean proposedKeyPressed) {
        ownerOnly();
        if(closed || actualWorld==null || actualPlayer==null ||
           actualInput==null || actualWorld==actualPlayer ||
           actualWorld==actualInput || actualPlayer==actualInput ||
           generation<=0 || tick<=lastTick ||
           !clientThread || !local || !screenClosed ||
           !nativeRequested || !nativeActive ||
           nativeGeneration!=generation ||
           !sourceAdmitted || !nativeWorldReady ||
           (epoch!=0 && (generation!=epoch ||
              actualWorld!=world || actualPlayer!=player ||
              actualInput!=input))) {
            ++denied;return false;
        }
        if(epoch==0) {
            epoch=generation;world=actualWorld;
            player=actualPlayer;input=actualInput;
        }
        lastTick=tick;++accepted;
        if(keyMemoryDown)++keyObserved;
        if(proposedKeyPressed)++nativeProposed;
        if(keyMemoryDown!=proposedKeyPressed)++disagreements;
        if(accepted==CAPACITY)close();
        return true;
    }
    private void ownerOnly() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R620 foreign original-game source");
    }
    public void close() {
        ownerOnly();closed=true;
        world=player=input=null;
    }
    public boolean closed(){ownerOnly();return closed;}
    public int accepted(){ownerOnly();return accepted;}
    public int denied(){ownerOnly();return denied;}
    public long generation(){ownerOnly();return epoch;}
    public String summary() {
        ownerOnly();
        return "generation="+epoch+" samples="+accepted+
            " nativeProposed="+nativeProposed+" sprintKeyMemory="+keyObserved+
            " proposalsDiffer="+disagreements+" denied="+denied;
    }
}
