package dev.slinkywinky;

/**
 * R642: actual-client-ready, single-thread, reversible *ownership* of
 * one setSprinting(true) proposal from the first-party C++ Sprint owner.
 *
 * The source adapter supplies real player/world identities and writes
 * only when a fourth, separately consented GUI selection was ACKed.
 * On release it stops intervening. It never writes keyboard pressed,
 * movement speed, player motion or packets, and never spoofs a key.
 * In particular, it does not force sprint=false on disable because
 * normal Minecraft logic or the real user may own that state.
 */
public final class R642OwnedSprintActions {
    public interface Port {
        Object worldIdentity();
        Object playerIdentity();
        Object movementIdentity();
        boolean readSprinting();
        void writeSprinting(boolean enabled);
    }
    public static final class Input {
        public final long generation,tick,nativeGeneration;
        public final boolean consented,guiSelected,sourceReady,clientThread,
            localSingleplayer,nativeRequested,nativeActive,
            nativeAdmitted,nativeWorldReady,proposeSetSprinting,
            proposedSprinting;
        public Input(long generation,long tick,long nativeGeneration,
                boolean consented,boolean guiSelected,boolean sourceReady,
                boolean clientThread,boolean localSingleplayer,
                boolean nativeRequested,boolean nativeActive,
                boolean nativeAdmitted,boolean nativeWorldReady,
                boolean proposeSetSprinting,boolean proposedSprinting) {
            this.generation=generation;this.tick=tick;
            this.nativeGeneration=nativeGeneration;
            this.consented=consented;this.guiSelected=guiSelected;
            this.sourceReady=sourceReady;this.clientThread=clientThread;
            this.localSingleplayer=localSingleplayer;
            this.nativeRequested=nativeRequested;this.nativeActive=nativeActive;
            this.nativeAdmitted=nativeAdmitted;
            this.nativeWorldReady=nativeWorldReady;
            this.proposeSetSprinting=proposeSetSprinting;
            this.proposedSprinting=proposedSprinting;
        }
    }
    public static final class Receipt {
        public final boolean admitted,wroteSprinting,alreadySprinting;
        public final long generation,tick;
        Receipt(boolean admitted,boolean written,boolean existing,
                long epoch,long sourceTick) {
            this.admitted=admitted;wroteSprinting=written;
            alreadySprinting=existing;generation=epoch;tick=sourceTick;
        }
    }

    private final Thread owner=Thread.currentThread();
    private Object world,player,movement;
    private long epoch,lastTick;
    private boolean closed;
    private int writes,admitted,refused;

    public Receipt apply(Input next,Port port) {
        ownerOnly();
        if(closed || next==null || port==null)
            throw new IllegalStateException("R642 absent/closed Sprint owner");
        if(next.generation<=0 || next.tick<=0 ||
           next.nativeGeneration!=next.generation ||
           !next.consented || !next.guiSelected || !next.sourceReady ||
           !next.clientThread || !next.localSingleplayer ||
           !next.nativeRequested || !next.nativeActive ||
           !next.nativeAdmitted || !next.nativeWorldReady) {
            ++refused;return new Receipt(false,false,false,epoch,lastTick);
        }
        final Object w=port.worldIdentity();
        final Object p=port.playerIdentity();
        final Object m=port.movementIdentity();
        if(w==null || p==null || m==null || w==p || p==m || w==m) {
            ++refused;return new Receipt(false,false,false,epoch,lastTick);
        }
        if(world!=null &&
           (world!=w || player!=p || movement!=m ||
            next.generation!=epoch)) {
            // Drop old ownership WITHOUT modifying a replaced player.
            close();
            ++refused;
            return new Receipt(false,false,false,epoch,lastTick);
        }
        if(next.tick<=lastTick) {
            ++refused;return new Receipt(false,false,false,epoch,lastTick);
        }
        if(world==null) {
            world=w;player=p;movement=m;epoch=next.generation;
        }
        lastTick=next.tick;++admitted;
        if(!next.proposeSetSprinting || !next.proposedSprinting)
            return new Receipt(true,false,false,epoch,lastTick);
        if(port.readSprinting())
            return new Receipt(true,false,true,epoch,lastTick);
        port.writeSprinting(true);
        if(!port.readSprinting())
            throw new IllegalStateException("R642 source Sprint write not ACKed");
        ++writes;
        return new Receipt(true,true,false,epoch,lastTick);
    }
    public void release() {
        ownerOnly();
        // Vanilla decides subsequent sprint state; never overwrite it.
        world=player=movement=null;epoch=lastTick=0;
    }
    public void close() {
        ownerOnly();release();closed=true;
    }
    private void ownerOnly() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R642 foreign Sprint action source");
    }
    public boolean closed(){ownerOnly();return closed;}
    public int writes(){ownerOnly();return writes;}
    public int admitted(){ownerOnly();return admitted;}
    public int refused(){ownerOnly();return refused;}
}
