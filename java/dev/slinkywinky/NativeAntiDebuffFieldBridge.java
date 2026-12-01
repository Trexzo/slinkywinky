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
        closed = true;
        // The native session belongs to the caller. Never close it here.
    }
}
