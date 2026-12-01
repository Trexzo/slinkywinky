package dev.slinkywinky;

/**
 * R382: actual Java 8 field writes for the archived AntiDebuffModule's
 * source event 18, with explicit event and owner admission.
 *
 * Source reference:
 * if blindness && Potion.blindness is active, set its duration to 0;
 * if nausea, set BOTH timeInPortal and prevTimeInPortal to 0.
 * The reference does NOT restore these fields on disable; this class
 * deliberately avoids inventing a restoration action.
 *
 * No Minecraft imports or callbacks. An attested original event-18
 * dispatcher must supply a typed Port; none is attached by default.
 */
public final class AntiDebuffFieldActions {
    public static final int SOURCE_EVENT = 18;

    public interface Port {
        Object worldIdentity();
        Object playerIdentity();
        boolean blindnessEffectPresent();
        int blindnessDuration();
        void setBlindnessDuration(int ticks);
        float timeInPortal();
        float prevTimeInPortal();
        void setTimeInPortal(float value);
        void setPrevTimeInPortal(float value);
    }

    public static final class Result {
        public final boolean admitted;
        public final boolean blindnessDurationCleared;
        public final boolean portalFieldsCleared;
        public final long generation;

        private Result(boolean admitted,boolean blindness,boolean portal,
                long worldGeneration) {
            this.admitted=admitted;
            this.blindnessDurationCleared=blindness;
            this.portalFieldsCleared=portal;
            this.generation=worldGeneration;
        }
    }

    private final Thread owner=Thread.currentThread();
    private Object world,player;
    private long generation;
    private boolean closed;

    public Result apply(Port port,long worldGeneration,int sourceEvent,
            boolean eventAuthenticated,boolean moduleSelected,
            boolean blindnessSetting,boolean nauseaSetting) {
        ownerOnly();
        if(closed)
            throw new IllegalStateException("R382 Anti Debuff owner closed");
        if(!eventAuthenticated || sourceEvent!=SOURCE_EVENT || !moduleSelected)
            return new Result(false,false,false,generation);
        if(port==null || worldGeneration<=0 ||
           port.worldIdentity()==null || port.playerIdentity()==null)
            throw new IllegalArgumentException("Unverified Anti Debuff source event owner");
        final Object nextWorld=port.worldIdentity();
        final Object nextPlayer=port.playerIdentity();
        if(generation!=0 && worldGeneration<generation)
            throw new IllegalStateException("Stale Anti Debuff world generation");
        if(generation==worldGeneration &&
           (world!=nextWorld || player!=nextPlayer))
            throw new IllegalStateException("R382 player/world identity drift");
        // Source does not retain prior field values or install a lease.
        // On a distinct higher generation, new-world ownership starts anew.
        world=nextWorld;
        player=nextPlayer;
        generation=worldGeneration;
        boolean blindness=false,portal=false;
        if(blindnessSetting && port.blindnessEffectPresent()) {
            final int duration=port.blindnessDuration();
            if(duration<0)
                throw new IllegalStateException("Negative blindness duration");
            port.setBlindnessDuration(0);
            if(port.blindnessDuration()!=0)
                throw new IllegalStateException("Blindness field write unconfirmed");
            blindness=true;
        }
        if(nauseaSetting) {
            final float portalTime=port.timeInPortal();
            final float prevPortalTime=port.prevTimeInPortal();
            if(Float.isNaN(portalTime)||Float.isNaN(prevPortalTime)||
               Float.isInfinite(portalTime)||Float.isInfinite(prevPortalTime))
                throw new IllegalStateException("Invalid portal-distortion fields");
            port.setTimeInPortal(0.0F);
            port.setPrevTimeInPortal(0.0F);
            if(port.timeInPortal()!=0.0F ||
               port.prevTimeInPortal()!=0.0F)
                throw new IllegalStateException("Portal field write unconfirmed");
            portal=true;
        }
        return new Result(true,blindness,portal,generation);
    }

    public void retire() {
        ownerOnly();
        closed=true;
        world=player=null;
        generation=0L;
        // No restore: original AntiDebuffModule does not restore potion
        // duration or portal-time fields on world unload/disable.
    }
    public boolean isClosed(){return closed;}
    private void ownerOnly(){
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("Foreign Anti Debuff source event owner");
    }
}
