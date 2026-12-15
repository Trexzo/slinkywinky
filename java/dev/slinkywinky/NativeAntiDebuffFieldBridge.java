package dev.slinkywinky;

/**
 * R390/R393: owner-thread handoff from the existing JNI/C++ module-control session
 * to R382's actual Java field-action boundary. This class installs NO hook,
 * creates NO event, performs NO Minecraft lookups and is never enabled by
 * the ordinary Forge preview. The caller must independently verify a genuine
 * event-18 owner and an explicitly permitted local singleplayer context.
 *
 * The native decision is a proposal, NOT permission to change game fields.
 * The acknowledged native module selection, world generation, and independently
 * authenticated event must all agree before a Port can be mutated.
 */
public final class NativeAntiDebuffFieldBridge implements AutoCloseable {
    private final Thread owner = Thread.currentThread();
    private final SprintObservationProbe nativeOwner;
    private final AntiDebuffFieldActions actions = new AntiDebuffFieldActions();
    private boolean closed;
    // R393: source event18 receipt lease. A reused or cross-generation receipt
    // must never authorize a second player field mutation.
    private long sourceWorld, sourcePlayer, sourceGeneration, lastSourceTick;
    // R438: separate source-age lease for authenticated R436 C++ E18 claims.
    // The legacy SourceRuntimePreview lease remains for older R416 tests.
    private Object phaseWorld,phasePlayer;
    private long phaseGeneration,lastPhaseTick;
    public interface NativePhaseClaim {
        long[] consume(); // must invoke trusted test-only JNI claim, not forge a boolean
    }

    public NativeAntiDebuffFieldBridge(SprintObservationProbe ownerSession) {
        if (ownerSession == null)
            throw new IllegalArgumentException("R390 native owner is required");
        nativeOwner = ownerSession;
    }

    private void checkOwner() {
        if (Thread.currentThread() != owner || closed)
            throw new IllegalStateException("R390 foreign or retired action owner");
    }

    /**
     * R393: require the pre-existing source JNI manager's native event-18
     * receipt, rather than an arbitrary caller-supplied "verified" boolean.
     *
     * This authenticates dispatch inside our FIRST-PARTY source manager.
     * It does NOT prove the commercial client's original event-18 hook or
     * that the Forge test generated a real original Slinky callback.
     */
    public AntiDebuffFieldActions.Result applyNativeSourceReceipt(
            SourceRuntimePreview.Receipt sourceReceipt,
            long[] clocks, int[] flags, double[] coordinates,
            float[] rotation, float[] movement,
            int[] moduleContext, float[] passiveNoSlowSettings,
            int[] antiContext, AntiDebuffFieldActions.Port gameFields,
            boolean permittedLocalSingleplayer) {
        checkOwner();
        if (!permittedLocalSingleplayer || sourceReceipt == null ||
            !sourceReceipt.ownedByCurrentThread() ||
            sourceReceipt.sourceEvent != AntiDebuffFieldActions.SOURCE_EVENT ||
            sourceReceipt.opcode != SourceRuntimePreview.LAG_RANGE_TICK ||
            sourceReceipt.at(2) != 1.0 ||
            sourceReceipt.world <= 0 || sourceReceipt.player <= 0 ||
            sourceReceipt.world == sourceReceipt.player ||
            sourceReceipt.tick <= 0 || sourceReceipt.generation <= 0 ||
            antiContext == null || antiContext.length != 5 ||
            antiContext[0] != AntiDebuffFieldActions.SOURCE_EVENT ||
            antiContext[1] != 1 || gameFields == null ||
            clocks == null || clocks.length != 2 ||
            sourceReceipt.generation != clocks[1])
            throw new IllegalStateException(
                "R393 missing or contradictory native event-18 field admission");

        if (sourceGeneration != 0 &&
            (sourceReceipt.generation < sourceGeneration ||
             (sourceReceipt.generation == sourceGeneration &&
              (sourceReceipt.world != sourceWorld ||
               sourceReceipt.player != sourcePlayer ||
               sourceReceipt.tick <= lastSourceTick))))
            throw new IllegalStateException(
                "R393 stale, replayed or foreign native source receipt");

        // A validated source receipt is consumed BEFORE any possible native
        // or game-field side effect. Errors cannot cause this event to be
        // replayed later with an older source tick.
        sourceGeneration = sourceReceipt.generation;
        sourceWorld = sourceReceipt.world;
        sourcePlayer = sourceReceipt.player;
        lastSourceTick = sourceReceipt.tick;

        return applyAcknowledgedNativePolicy(clocks,flags,coordinates,
            rotation,movement,moduleContext,passiveNoSlowSettings,
            antiContext,gameFields);
    }

    /**
     * R438: isolated first-party REAL-CALLSITE native Event18 claim path.
     * The claim provider is invoked only after owner/context admission.
     * The native C++ ledger authorizes the tick exactly once; a raw Java
     * boolean or SourceRuntimePreview receipt cannot substitute for it.
     * This is first-party CI only, not an original Slinky callback.
     */
    public AntiDebuffFieldActions.Result applyNativePhaseClaim(
            NativePhaseClaim source,long[] clocks, int[] flags, double[] coordinates,
            float[] rotation, float[] movement,
            int[] moduleContext, float[] passiveNoSlowSettings,
            int[] antiContext, AntiDebuffFieldActions.Port gameFields,
            boolean permittedLocalSingleplayer) {
        checkOwner();
        if(!permittedLocalSingleplayer || source==null ||
           gameFields==null || clocks==null || clocks.length!=2 ||
           clocks[1]<=0 || antiContext==null || antiContext.length!=5 ||
           antiContext[0]!=AntiDebuffFieldActions.SOURCE_EVENT ||
           antiContext[1]!=1)
            throw new IllegalStateException(
                "R438 missing or contradictory native event18 admission");
        final SprintObservationProbe.ControlState prior=
            nativeOwner.moduleState(SprintObservationProbe.ANTI_DEBUFF);
        if(!prior.requestedEnabled)
            throw new IllegalStateException("R390 module is not selected");
        // R443: caller-provided setting flags are merely observations.
        // Compare them with a fresh immutable readback from the same
        // JNI module owner before invoking the one-use C++ phase claim.
        final SprintObservationProbe.AntiDebuffSettingsSnapshot settings=
            nativeOwner.antiDebuffSettings();
        if(!settings.overridden ||
           settings.generation!=prior.worldGeneration ||
           (antiContext[2]!=0 && antiContext[2]!=1) ||
           (antiContext[3]!=0 && antiContext[3]!=1) ||
           antiContext[2]!=(settings.blindness?1:0) ||
           antiContext[3]!=(settings.nausea?1:0))
            throw new IllegalStateException(
                "R443 external settings differ from native GUI owner");
        final Object world=gameFields.worldIdentity();
        final Object player=gameFields.playerIdentity();
        if(world==null || player==null || world==player)
            throw new IllegalStateException("R438 foreign world/player owner");

        // Native C++ event18 phase receipt is consumed INSIDE the bridge,
        // before any downstream native policy decision or Minecraft write.
        final long[] phase=source.consume();
        if(phase==null || phase.length!=4 ||
           phase[3]!=1L)
            throw new IllegalStateException(
                "R440 foreign native Anti Debuff subscriber");
        if(phase[0]!=clocks[1] || phase[1]<=0L ||
           phase[2]!=AntiDebuffFieldActions.SOURCE_EVENT ||
           (phaseGeneration>0 &&
             (phase[0]<phaseGeneration ||
              (phase[0]==phaseGeneration &&
               (phase[1]<=lastPhaseTick || phaseWorld!=world ||
                phasePlayer!=player)))))
            throw new IllegalStateException(
                "R438 stale, replayed or foreign native phase receipt");
        phaseGeneration=phase[0];
        lastPhaseTick=phase[1];
        phaseWorld=world;
        phasePlayer=player;
        return applyAcknowledgedNativePolicy(clocks,flags,coordinates,
            rotation,movement,moduleContext,passiveNoSlowSettings,
            antiContext,gameFields);
    }

    // One JNI-selected module policy and Java field-action implementation
    // shared by both legacy synthetic and R438 authentic native phases.
    private AntiDebuffFieldActions.Result applyAcknowledgedNativePolicy(
            long[] clocks, int[] flags, double[] coordinates,
            float[] rotation, float[] movement,
            int[] moduleContext, float[] passiveNoSlowSettings,
            int[] antiContext, AntiDebuffFieldActions.Port gameFields) {
        // Require an explicit selection BEFORE dispatch. An arbitrary native
        // proposal or GUI visual state cannot authorize a field write.
        SprintObservationProbe.ControlState prior =
            nativeOwner.moduleState(SprintObservationProbe.ANTI_DEBUFF);
        if (!prior.requestedEnabled)
            throw new IllegalStateException("R390 module is not selected");

        // Fail closed on a contradictory external potion observation.
        // This is a read of an admitted Port, not a game-field write.
        if (antiContext[4] != (gameFields.blindnessEffectPresent() ? 1 : 0))
            throw new IllegalStateException(
                "R390 native and field-owner potion observations diverge");

        SprintObservationProbe.FourModuleDecision decision =
            nativeOwner.observeFourModules(
                clocks, flags, coordinates, rotation, movement,
                moduleContext, passiveNoSlowSettings, antiContext);
        SprintObservationProbe.ControlState acknowledged =
            nativeOwner.moduleState(SprintObservationProbe.ANTI_DEBUFF);
        if (!decision.existing.sprint.admitted ||
            !decision.existing.sprint.worldReady ||
            !acknowledged.requestedEnabled || !acknowledged.activeInWorld ||
            acknowledged.worldGeneration != clocks[1])
            throw new IllegalStateException(
                "R390 owner did not acknowledge a live native event-18 frame");

        // These are the ACTUAL native-owned, independently configured policy
        // decisions, not untrusted input checkboxes from the caller.
        return actions.apply(gameFields, clocks[1],
            AntiDebuffFieldActions.SOURCE_EVENT, true, true,
            decision.clearBlindnessDuration, decision.clearPortalFields);

    }

    @Override public void close() {
        checkOwner();
        actions.retire();
        phaseWorld=phasePlayer=null;
        phaseGeneration=lastPhaseTick=0L;
        closed = true;
        // The native session belongs to the caller. Never close it here.
    }
}
