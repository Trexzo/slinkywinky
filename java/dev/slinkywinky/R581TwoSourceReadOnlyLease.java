package dev.slinkywinky;

/**
 * R581: one client-thread and world identity lease for observed real
 * Forge render START/END plus player potion state. READ ONLY.
 * No Minecraft imports and no field/action authority.
 */
public final class R581TwoSourceReadOnlyLease {
    private final Thread owner=Thread.currentThread();
    private Object world,player;
    private long epoch,lastRender,lastPlayerTick;
    private boolean betweenPhases,closed;
    private int pairs,playerSamples,denials;

    private void checkOwner() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R581 foreign source thread");
    }
    private boolean active(Object w,Object p,long generation,
            boolean clientThread,boolean local) {
        return !closed && w!=null && p!=null && w!=p &&
            generation>0 && clientThread && local &&
            (epoch==0 ||
              (generation==epoch && w==world && p==player));
    }
    /** Real Forge RenderTick.START must precede camera renderer. */
    public boolean renderStart(Object w,Object p,long generation,
            long frame,boolean clientThread,boolean local,
            int observedMaxHurtTime) {
        checkOwner();
        if(!active(w,p,generation,clientThread,local) ||
           frame<=lastRender || betweenPhases ||
           observedMaxHurtTime<0) {
            ++denials;return false;
        }
        world=w;player=p;epoch=generation;
        lastRender=frame;betweenPhases=true;
        return true;
    }
    /** END is the same frame and source identity, not a later tick. */
    public boolean renderEnd(Object w,Object p,long generation,
            long frame,boolean clientThread,boolean local,
            int observedMaxHurtTime) {
        checkOwner();
        if(!active(w,p,generation,clientThread,local) ||
           !betweenPhases || frame!=lastRender ||
           observedMaxHurtTime<0) {
            ++denials;return false;
        }
        betweenPhases=false;++pairs;return true;
    }
    /**
     * Forge PlayerTick.END is an observable Anti Debuff source surrogate.
     * It must never be treated as an authenticated original event18.
     */
    public boolean observedPlayer(Object w,Object p,long generation,
            long tick,boolean clientThread,boolean local,
            int blindnessDuration,float portalTime,float prevPortalTime) {
        checkOwner();
        if(!active(w,p,generation,clientThread,local) ||
           epoch==0 || tick<=lastPlayerTick ||
           blindnessDuration<0 ||
           Float.isNaN(portalTime)||Float.isInfinite(portalTime) ||
           Float.isNaN(prevPortalTime)||Float.isInfinite(prevPortalTime)) {
            ++denials;return false;
        }
        lastPlayerTick=tick;++playerSamples;return true;
    }
    public void retire() {
        checkOwner();
        betweenPhases=false;world=player=null;closed=true;
    }
    public int renderPairs(){checkOwner();return pairs;}
    public int playerSamples(){checkOwner();return playerSamples;}
    public int denials(){checkOwner();return denials;}
    public boolean closed(){checkOwner();return closed;}
}
