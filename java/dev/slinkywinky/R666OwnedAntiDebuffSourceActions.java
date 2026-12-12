package dev.slinkywinky;

/**
 * R666 genuine Forge PlayerTick.END -> independently consented JNI C++
 * Anti Debuff proposal -> R382 exact Java field writer. The source tick
 * is a *surrogate*, NEVER commercial/original event18 attestation.
 *
 * Only a selected native module and fresh client/world/player/input
 * source can propose actual local Minecraft field changes. No potion
 * seeding, GUI/key injection, network writes or cross-module action.
 */
public final class R666OwnedAntiDebuffSourceActions {
    public static final class Input {
        public final long generation,tick,nativeGeneration;
        public final boolean consented,guiSelected,sourceReady,clientThread,
            localSingleplayer,nativeRequested,nativeActive,
            nativeAdmitted,nativeWorldReady,blindnessProposal,nauseaProposal;
        public Input(long generation,long tick,long nativeGeneration,
                boolean consented,boolean guiSelected,boolean sourceReady,
                boolean clientThread,boolean localSingleplayer,
                boolean nativeRequested,boolean nativeActive,
                boolean nativeAdmitted,boolean nativeWorldReady,
                boolean blindnessProposal,boolean nauseaProposal) {
            this.generation=generation;this.tick=tick;
            this.nativeGeneration=nativeGeneration;
            this.consented=consented;this.guiSelected=guiSelected;
            this.sourceReady=sourceReady;this.clientThread=clientThread;
            this.localSingleplayer=localSingleplayer;
            this.nativeRequested=nativeRequested;this.nativeActive=nativeActive;
            this.nativeAdmitted=nativeAdmitted;
            this.nativeWorldReady=nativeWorldReady;
            this.blindnessProposal=blindnessProposal;
            this.nauseaProposal=nauseaProposal;
        }
    }
    public static final class Receipt {
        public final boolean admitted,blindnessWritten,portalWritten;
        public final long generation,tick;
        Receipt(boolean yes,boolean blind,boolean portal,
                long epoch,long observedTick) {
            admitted=yes;blindnessWritten=blind;portalWritten=portal;
            generation=epoch;tick=observedTick;
        }
    }
    private final Thread owner=Thread.currentThread();
    private final AntiDebuffFieldActions fields=new AntiDebuffFieldActions();
    private Object world,player,input;
    // R708 persistent accepted-world lineage survives F7 disable/re-enable.
    private Object lineageWorld,lineagePlayer,lineageInput;
    private long epoch,lastTick,leasedGeneration,highWaterTick;
    private boolean closed;
    private int refused,blindnessWrites,portalWrites,writeFailures,lineageRefusals;

    public Receipt apply(Input next,AntiDebuffFieldActions.Port port,
            Object realMovementInput) {
        ownerOnly();
        if(closed)
            throw new IllegalStateException("R666 native effects owner closed");
        if(next==null || port==null || realMovementInput==null ||
           next.generation<=0 || next.tick<=0 ||
           next.nativeGeneration!=next.generation ||
           !next.consented || !next.guiSelected || !next.sourceReady ||
           !next.clientThread || !next.localSingleplayer ||
           !next.nativeRequested || !next.nativeActive ||
           !next.nativeAdmitted || !next.nativeWorldReady) {
            ++refused;return new Receipt(false,false,false,epoch,lastTick);
        }
        // R693: a Port callback or partial game-field write must never
        // leave this owner capable of a second write. No field rollback:
        // the recovered source never restores blindness/portal state.
        try {
            // R699: release() must retain accepted JNI source history.
            if(leasedGeneration!=0 && next.generation!=leasedGeneration) {
                close();
                ++refused;
                return new Receipt(false,false,false,epoch,lastTick);
            }
            if(next.tick<=highWaterTick) {
                ++refused;
                return new Receipt(false,false,false,epoch,lastTick);
            }
            final Object nextWorld=port.worldIdentity();
            final Object nextPlayer=port.playerIdentity();
            if(nextWorld==null || nextPlayer==null || nextWorld==nextPlayer ||
               nextWorld==realMovementInput || nextPlayer==realMovementInput ||
               (world!=null && (world!=nextWorld || player!=nextPlayer ||
                    input!=realMovementInput || epoch!=next.generation)) ||
               (lineageWorld!=null &&
                    (lineageWorld!=nextWorld || lineagePlayer!=nextPlayer ||
                     lineageInput!=realMovementInput))) {
                // R708: even after release, an existing owner cannot
                // migrate between real player/world/input identities.
                // Reconstructed source requires a fresh world owner.
                if(lineageWorld!=null || world!=null) {
                    ++lineageRefusals;
                    close();
                }
                ++refused;return new Receipt(false,false,false,epoch,lastTick);
            }
            if(next.tick<=lastTick) {
                ++refused;return new Receipt(false,false,false,epoch,lastTick);
            }
            if(world==null) {
                world=nextWorld;player=nextPlayer;input=realMovementInput;
                epoch=next.generation;
                if(lineageWorld==null) {
                    lineageWorld=nextWorld;
                    lineagePlayer=nextPlayer;
                    lineageInput=realMovementInput;
                }
            }
            lastTick=next.tick;
            leasedGeneration=next.generation;
            highWaterTick=next.tick;
            // R710 preflight ALL requested fields before allowing the
            // original R382 writer to change EITHER value. A malformed
            // portal field cannot partially clear a valid blindness effect.
            final boolean blind;
            if(next.blindnessProposal && port.blindnessEffectPresent()) {
                final int duration=port.blindnessDuration();
                if(duration<0)
                    throw new IllegalStateException(
                        "R710 invalid negative blindness duration");
                blind=duration>0;
            } else {
                blind=false;
            }
            final boolean portal;
            if(next.nauseaProposal) {
                final float current=port.timeInPortal();
                final float previous=port.prevTimeInPortal();
                if(Float.isNaN(current) || Float.isInfinite(current) ||
                   Float.isNaN(previous) || Float.isInfinite(previous))
                    throw new IllegalStateException(
                        "R710 nonfinite portal distortion preflight");
                portal=current!=0f || previous!=0f;
            } else {
                portal=false;
            }
            // R710 also rejects identity drift DURING field reads, before
            // any live client write or no-op receipt can be acknowledged.
            if(port.worldIdentity()!=nextWorld ||
               port.playerIdentity()!=nextPlayer)
                throw new IllegalStateException(
                    "R710 effects Port identity moved during preflight");
            if(!blind && !portal)
                return new Receipt(true,false,false,epoch,lastTick);
            final AntiDebuffFieldActions.Result result=fields.apply(
                port,epoch,AntiDebuffFieldActions.SOURCE_EVENT,
                true,true,blind,portal);
            // R701: fields cannot be acknowledged after Port identity drift.
            if(port.worldIdentity()!=nextWorld ||
               port.playerIdentity()!=nextPlayer)
                throw new IllegalStateException(
                    "R701 effects Port identity moved during field write");
            if(!result.admitted ||
               (blind && !result.blindnessDurationCleared) ||
               (portal && !result.portalFieldsCleared))
                throw new IllegalStateException("R666 C++ source field ACK missing");
            if(result.blindnessDurationCleared)++blindnessWrites;
            if(result.portalFieldsCleared)++portalWrites;
            return new Receipt(true,result.blindnessDurationCleared,
                result.portalFieldsCleared,epoch,lastTick);
        } catch (RuntimeException | Error failure) {
            ++writeFailures;
            close();
            throw failure;
        }
    }
    public void release() {
        ownerOnly();
        // Unlike a keyboard or movement modifier, the original effects
        // implementation does not restore blindness or portal values.
        // Active lease resets, but replay watermark survives GUI OFF.
        world=player=input=null;epoch=lastTick=0L;
    }
    public void close() {
        ownerOnly();
        if(closed)return;
        fields.retire();release();
        // Closed owners release references to old game objects. The
        // terminal generation/tick watermark remains diagnostic only.
        lineageWorld=lineagePlayer=lineageInput=null;
        closed=true;
    }
    private void ownerOnly() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R666 foreign game effect owner");
    }
    public int blindnessWrites(){ownerOnly();return blindnessWrites;}
    public int portalWrites(){ownerOnly();return portalWrites;}
    public int refused(){ownerOnly();return refused;}
    public int writeFailures(){ownerOnly();return writeFailures;}
    public int lineageRefusals(){ownerOnly();return lineageRefusals;}
    public long lastAcceptedSourceTick(){ownerOnly();return highWaterTick;}
    public long leasedWorldGeneration(){ownerOnly();return leasedGeneration;}
    public boolean closed(){ownerOnly();return closed;}
}
