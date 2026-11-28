package dev.slinkywinky;

/**
 * R374: reversible, owner-thread-only maxHurtTime field action.
 *
 * Source reference: recovered NoHurtCamModule.State.applyPreRender/restore.
 * This class has no Minecraft imports, hooks, JNI calls, or automatic
 * injection. A source-attested pre-render owner must explicitly supply
 * an identity-bound Port and grant phase/action authority.
 *
 * The old entity must be released before a new world/player is admitted.
 * Refusal preserves the outstanding restoration obligation rather than
 * silently abandoning the original sentinel on player replacement.
 */
public final class NoHurtCamFieldActions {
    public static final int SENTINEL = Integer.MAX_VALUE;

    public interface Port {
        Object worldIdentity();
        Object playerIdentity();
        int readMaxHurtTime();
        void writeMaxHurtTime(int value);
    }

    public static final class Result {
        public final boolean admitted;
        public final boolean wroteSentinel;
        public final boolean restoredOriginal;
        public final boolean blocked;
        public final long generation;

        private Result(boolean admitted, boolean wroteSentinel,
                boolean restoredOriginal, boolean blocked, long generation) {
            this.admitted = admitted;
            this.wroteSentinel = wroteSentinel;
            this.restoredOriginal = restoredOriginal;
            this.blocked = blocked;
            this.generation = generation;
        }
    }

    private final Thread owner = Thread.currentThread();
    private Object world, player;
    private long generation;
    private int savedValue;
    private boolean held, closed;

    /**
     * Called only after a distinct source-attested pre-render admission.
     * Disabled or unverified callbacks never write and do not pretend
     * an earlier sentinel has been restored.
     */
    public Result preRender(Port port,long worldGeneration,
            boolean allowActions,boolean preRenderPhaseVerified,
            boolean selected) {
        assertOwner();
        ensureOpen();
        if (!allowActions || !preRenderPhaseVerified || !selected)
            return receipt(false,false,false,true);
        requirePort(port,worldGeneration);
        final Object nextWorld = port.worldIdentity();
        final Object nextPlayer = port.playerIdentity();
        if (held && (nextWorld != world || nextPlayer != player ||
                     worldGeneration != generation))
            throw new IllegalStateException(
                "Restore old No Hurt Cam owner before replacing world/player");
        final int observed = port.readMaxHurtTime();
        if (observed < 0)
            throw new IllegalArgumentException("Invalid maxHurtTime field");
        if (!held) {
            world = nextWorld;
            player = nextPlayer;
            generation = worldGeneration;
        }
        // Exact recovered source semantics: preserve the first nonsentinel
        // value across repeated MAX observations, but accept a later
        // nonsentinel external change as the new restoration baseline.
        if (!held || observed != SENTINEL) savedValue = observed;
        held = true; // capture restoration ownership BEFORE a potentially throwing write
        port.writeMaxHurtTime(SENTINEL);
        if (port.readMaxHurtTime() != SENTINEL)
            throw new IllegalStateException("No Hurt Cam write unconfirmed");
        return receipt(true,true,false,false);
    }

    /**
     * R375: explicit old-entity -> new-entity pre-render handoff, matching
     * the ordering in archived OpenSlinky NoHurtCamModule.applyPreRender.
     * Both Ports must be independently authenticated by their caller.
     * Refuse a stale/unverified old target; never invent successful cleanup.
     */
    public Result handoffPreRender(Port previous,long previousGeneration,
            Port incoming,long nextGeneration,
            boolean allowActions,boolean preRenderPhaseVerified,
            boolean selected) {
        assertOwner();
        ensureOpen();
        if (!allowActions || !preRenderPhaseVerified || !selected)
            return receipt(false,false,false,true);
        requirePort(incoming,nextGeneration);
        if (incoming.readMaxHurtTime() < 0)
            throw new IllegalArgumentException("Invalid incoming maxHurtTime");
        if (held) {
            requirePort(previous,previousGeneration);
            if (previous.worldIdentity() != world ||
                previous.playerIdentity() != player ||
                previousGeneration != generation)
                throw new IllegalStateException(
                    "Old No Hurt Cam owner identity is unverified");
            // If the identity is unchanged, retain the original baseline
            // rather than performing a synthetic disable/enable cycle.
            if (incoming.worldIdentity() == world &&
                incoming.playerIdentity() == player &&
                nextGeneration == generation)
                return preRender(incoming,nextGeneration,true,true,true);
            // Recover the OLD field before any attempt to modify the new
            // entity. If restoration fails, the new entity stays untouched
            // and the old restoration lease remains outstanding.
            release(previous,previousGeneration,true);
        }
        return preRender(incoming,nextGeneration,true,true,true);
    }

    /**
     * Releasing a sentinel requires the same source owner and old entity.
     * A failed/mismatched release never destroys the cleanup obligation.
     */
    public Result release(Port port,long worldGeneration,
            boolean ownerPhaseVerified) {
        assertOwner();
        ensureOpen();
        if (!held) return receipt(true,false,false,false);
        if (!ownerPhaseVerified)
            return receipt(false,false,false,true);
        requirePort(port,worldGeneration);
        if (port.worldIdentity() != world ||
            port.playerIdentity() != player ||
            worldGeneration != generation)
            throw new IllegalStateException(
                "No Hurt Cam restore target changed");
        final int observed = port.readMaxHurtTime();
        if (observed < 0)
            throw new IllegalArgumentException("Invalid maxHurtTime restore value");
        boolean wrote = false;
        // Never overwrite another writer's more recent nonsentinel value.
        if (observed == SENTINEL && savedValue != SENTINEL) {
            port.writeMaxHurtTime(savedValue);
            if (port.readMaxHurtTime() != savedValue)
                throw new IllegalStateException("No Hurt Cam restore unconfirmed");
            wrote = true;
        }
        final long oldGeneration=generation;
        discardOwnership();
        return new Result(true,false,wrote,false,oldGeneration);
    }

    public void close(Port port,long worldGeneration,boolean ownerPhaseVerified) {
        assertOwner();
        if (closed) return;
        if (held) {
            final Result outcome=release(port,worldGeneration,ownerPhaseVerified);
            if (!outcome.admitted || held)
                throw new IllegalStateException("No Hurt Cam cleanup incomplete");
        }
        closed=true;
    }

    public boolean hasPendingRestore() {
        assertOwner();
        return held;
    }
    public boolean isClosed() { return closed; }

    private Result receipt(boolean admitted,boolean sent,
            boolean restored,boolean blocked) {
        return new Result(admitted,sent,restored,blocked,generation);
    }
    private void discardOwnership() {
        held=false;
        world=player=null;
        generation=0L;
        savedValue=0;
    }
    private void ensureOpen() {
        if (closed)throw new IllegalStateException("No Hurt Cam owner closed");
    }
    private void requirePort(Port port,long worldGeneration) {
        if (port==null || worldGeneration<=0 ||
            port.worldIdentity()==null || port.playerIdentity()==null)
            throw new IllegalArgumentException("Unverified No Hurt Cam target");
    }
    private void assertOwner() {
        if (Thread.currentThread()!=owner)
            throw new IllegalStateException("Foreign No Hurt Cam owner thread");
    }
    public NoHurtCamFieldActions() {}
}
