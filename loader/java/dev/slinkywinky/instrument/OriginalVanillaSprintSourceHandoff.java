package dev.slinkywinky.instrument;

/**
 * R521: authenticated read-only native receipt for the three original-game
 * source readers. The backend is production JNI only in the live mode.
 * Java8 fake transports are TEST ONLY and cannot prove real game presence.
 *
 * A source receipt is NOT an original input-ownership or game-action ACK.
 */
final class OriginalVanillaSprintSourceHandoff {
    interface Transport {
        int store(long handle,long tick,long generation,float forward,
                  float strafe,boolean sprintPressed,boolean usingItem);
        long[] read(long handle,long tick,long generation);
    }
    static final class Receipt {
        final long tick,generation;
        final float forward,strafe;
        final boolean sprintPressed,usingItem;
        Receipt(long tick,long generation,float forward,float strafe,
                boolean pressed,boolean using) {
            this.tick=tick;this.generation=generation;
            this.forward=forward;this.strafe=strafe;
            sprintPressed=pressed;usingItem=using;
        }
    }

    private final Thread owner=Thread.currentThread();
    private long lastTick,lastGeneration;
    private boolean retired;

    Receipt submit(Transport backend,long handle,long[] nativeOwner,
            OriginalVanillaSprintMovementReader.Snapshot movement,
            OriginalVanillaSprintKeyReader.Snapshot key,
            OriginalVanillaItemUseReader.Snapshot item) {
        // Mutable lifetime, source-tick and native receipt state is
        // game-thread confined. Foreign calls are denied before reads.
        if(Thread.currentThread()!=owner || retired || backend==null ||
           handle<=0 || nativeOwner==null || nativeOwner.length!=8 ||
           movement==null || key==null || item==null ||
           movement.sourceTick!=nativeOwner[0]) {
            return null;
        }
        final long tick=nativeOwner[0],generation=nativeOwner[1];
        if(tick<=0 || generation<=0 ||
           nativeOwner[2]!=1 || nativeOwner[3]!=1 ||
           nativeOwner[5]!=0 || nativeOwner[6]!=0 ||
           nativeOwner[7]!=1 ||
           movement.sourceTick!=tick ||
           movement.worldGeneration!=generation ||
           key.sourceTick!=tick || key.worldGeneration!=generation ||
           item.sourceTick!=tick || item.worldGeneration!=generation ||
           !key.sprintBindingKnown || key.itemUseKnown ||
           !item.itemUseKnown || item.physicalInputOwned ||
           item.moduleEnabled ||
           !Float.isFinite(movement.forward) ||
           !Float.isFinite(movement.strafe) ||
           movement.forward< -1.0f || movement.forward>1.0f ||
           movement.strafe< -1.0f || movement.strafe>1.0f ||
           (lastTick!=0 && (tick!=lastTick+1 ||
               generation<lastGeneration)) ||
           (lastTick==0 && tick!=1))
            return null;
        // A store may have reached native state even if the return or
        // independent readback is missing. Quarantine this WHOLE handoff
        // before any transport call (including reentrant callbacks).
        // Only a complete, matching second native readback can reopen it
        // for the next exact source tick. Unknown outcomes are terminal:
        // never replay an ambiguous native transaction in this session.
        retired=true;
        try {
            if(backend.store(handle,tick,generation,
                    movement.forward,movement.strafe,key.pressed,
                    item.usingItem)!=1)return null;
            final long[] receipt=backend.read(handle,tick,generation);
            final long forwardBits=Float.floatToRawIntBits(movement.forward)&0xffffffffL;
            final long strafeBits=Float.floatToRawIntBits(movement.strafe)&0xffffffffL;
            if(receipt==null || receipt.length!=12 ||
               receipt[0]!=1 || receipt[1]!=tick ||
               receipt[2]!=generation ||
               receipt[3]!=forwardBits || receipt[4]!=strafeBits ||
               receipt[5]!=(key.pressed?1L:0L) ||
               receipt[6]!=(item.usingItem?1L:0L) ||
               receipt[7]!=1 || receipt[8]!=1 || receipt[9]!=1 ||
               receipt[10]!=0 || receipt[11]!=0)
                return null;
            final Receipt admitted=new Receipt(
                tick,generation,movement.forward,movement.strafe,
                key.pressed,item.usingItem);
            lastTick=tick;lastGeneration=generation;
            retired=false;
            return admitted;
        }catch(Throwable failedNative){
            return null;
        }
    }
    void retire() {
        if(Thread.currentThread()==owner)retired=true;
    }
}
