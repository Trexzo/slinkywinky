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
    // R631 one privacy-preserving nibble per source tick:
    // bit0 = game's Sprint key-memory, bit1 = native Sprint proposal,
    // bit2 = actual movement, bit3 = actual item use. No raw fields.
    private final StringBuilder maskTrace=new StringBuilder(2*CAPACITY);
    private long maskHash=0xcbf29ce484222325L;
    private static final char[] HEX=
        "0123456789abcdef".toCharArray();
    private int sourceMotion,sourceUsing;

    public boolean observe(Object actualWorld,Object actualPlayer,
            Object actualInput,long generation,long tick,
            boolean clientThread,boolean local,boolean screenClosed,
            boolean nativeRequested,boolean nativeActive,
            long nativeGeneration,boolean sourceAdmitted,
            boolean nativeWorldReady,boolean keyMemoryDown,
            boolean proposedKeyPressed,boolean sourceMoving,
            boolean sourceUsingItem) {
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
        if(sourceMoving)++sourceMotion;
        if(sourceUsingItem)++sourceUsing;
        final int mask=(keyMemoryDown?1:0) |
            (proposedKeyPressed?2:0) |
            (sourceMoving?4:0) |
            (sourceUsingItem?8:0);
        maskTrace.append(HEX[(mask>>>4)&15]);
        maskTrace.append(HEX[mask&15]);
        maskHash=(maskHash^mask)*0x100000001b3L;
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
    public String sourceMaskTrace(){ownerOnly();return maskTrace.toString();}
    public String sourceMaskHash(){ownerOnly();return Long.toHexString(maskHash);}
    public String summary() {
        ownerOnly();
        return "generation="+epoch+" samples="+accepted+
            " nativeProposed="+nativeProposed+" sprintKeyMemory="+keyObserved+
            " proposalsDiffer="+disagreements+" denied="+denied+
            " motion="+sourceMotion+" itemUse="+sourceUsing+
            " sprintMaskTrace="+maskTrace.toString()+
            " sprintMaskHash="+Long.toHexString(maskHash);
    }
}
