package dev.slinkywinky;

/**
 * R378: source-shaped No Hurt Cam lifecycle across client render START/END.
 *
 * The archived Java reference holds the MAX sentinel until disable, not
 * merely for one render event. START refreshes it, END validates the tick
 * pair, and an explicitly capped local trial releases the old value.
 *
 * This class has no Minecraft imports, hooks, native calls or scheduling.
 * A caller must supply independently verified render phase and old-owner
 * cleanup Ports; the only consumer is the separately gated Forge trial.
 */
public final class NoHurtCamRenderLease {
    private final Thread owner=Thread.currentThread();
    private final NoHurtCamFieldActions actions=new NoHurtCamFieldActions();
    private final int limit;
    private NoHurtCamFieldActions.Port cleanup;
    private long generation;
    private int starts, ends, recoveredMissingEnds;
    private boolean betweenPhases, closed;

    public NoHurtCamRenderLease(int maximumFrames) {
        if (maximumFrames<1 || maximumFrames>60)
            throw new IllegalArgumentException("Invalid bounded render trial");
        limit=maximumFrames;
    }

    /**
     * Caller guarantees Forge RenderTickEvent.START is dispatched on the
     * current client thread before EntityRenderer.updateCameraAndRender.
     * restorationPort must represent the same player and world as livePort
     * but must remain usable for restoring the *old* player after a swap.
     */
    public boolean start(NoHurtCamFieldActions.Port livePort,
            NoHurtCamFieldActions.Port restorationPort,
            long worldGeneration, boolean preRenderVerified,
            boolean authorizedLocalWorld) {
        assertOwner();
        if (closed) return false;
        if (!preRenderVerified || !authorizedLocalWorld) {
            close();
            return false;
        }
        if (worldGeneration<=0 || livePort==null || restorationPort==null ||
            livePort.worldIdentity()==null || livePort.playerIdentity()==null ||
            livePort.worldIdentity()!=restorationPort.worldIdentity() ||
            livePort.playerIdentity()!=restorationPort.playerIdentity())
            throw new IllegalArgumentException("No Hurt Cam unverified new owner");
        if (betweenPhases) {
            // A skipped END cannot be mistaken for an ordinary repeat tick.
            // Retire that old frame before admitting the next one.
            releaseOld();
            betweenPhases=false;
            ++recoveredMissingEnds;
        }
        final NoHurtCamFieldActions.Port previous=cleanup;
        final long previousGeneration=generation;
        // Hold the new cleanup capability BEFORE any possible write failure.
        // On failed old-owner restore, retain the prior cleanup obligation.
        final boolean oldHeld=actions.hasPendingRestore();
        if (oldHeld && previous==null)
            throw new IllegalStateException("Missing old render cleanup lease");
        final boolean newIdentity=oldHeld &&
            (previous.worldIdentity()!=livePort.worldIdentity() ||
             previous.playerIdentity()!=livePort.playerIdentity() ||
             previousGeneration!=worldGeneration);
        if (!oldHeld) {
            cleanup=restorationPort;
            generation=worldGeneration;
            actions.preRender(livePort,worldGeneration,true,true,true);
        } else if (newIdentity) {
            // Split source-ordered restore/apply so the cleanup identity
            // remains correct if either individual field write throws.
            // A failed OLD restore leaves the previous lease untouched;
            // a failed NEW write leaves the new cleanup Port installed.
            actions.release(previous,previousGeneration,true);
            cleanup=restorationPort;
            generation=worldGeneration;
            actions.preRender(livePort,worldGeneration,true,true,true);
        } else {
            // Repeated frame on the same player must retain its old baseline.
            actions.preRender(livePort,worldGeneration,true,true,true);
            cleanup=restorationPort;
        }
        betweenPhases=true;
        ++starts;
        return true;
    }

    /**
     * Forge END follows the vanilla renderer. Do not clear the MAX sentinel
     * on every END: the Java reference keeps it until actual disable.
     */
    public boolean end(boolean verifiedAfterRenderer) {
        assertOwner();
        if (closed) return false;
        if (!verifiedAfterRenderer || !betweenPhases)
            throw new IllegalStateException("No Hurt Cam render phase mismatch");
        betweenPhases=false;
        ++ends;
        if (ends==limit) close();
        return true;
    }

    public void close() {
        assertOwner();
        if (closed)return;
        releaseOld();
        actions.close(cleanup,generation,true);
        cleanup=null;
        generation=0L;
        betweenPhases=false;
        closed=true;
    }

    private void releaseOld() {
        if (actions.hasPendingRestore()) {
            if (cleanup==null || generation<=0)
                throw new IllegalStateException("No Hurt Cam cleanup owner lost");
            final NoHurtCamFieldActions.Result r=
                actions.release(cleanup,generation,true);
            if (!r.admitted || actions.hasPendingRestore())
                throw new IllegalStateException("No Hurt Cam cleanup unconfirmed");
        }
    }

    public int starts(){assertOwner();return starts;}
    public int ends(){assertOwner();return ends;}
    public int recoveredMissingEnds(){assertOwner();return recoveredMissingEnds;}
    public boolean hasPendingRestore(){assertOwner();return actions.hasPendingRestore();}
    public boolean closed(){assertOwner();return closed;}

    private void assertOwner() {
        if (Thread.currentThread()!=owner)
            throw new IllegalStateException("Foreign No Hurt Cam render owner");
    }
}
