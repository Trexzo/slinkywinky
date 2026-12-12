package dev.slinkywinky.instrument;

import dev.slinkywinky.NoHurtCamFieldActions;

/**
 * R470: finite original-render No Hurt Cam action/restore transaction.
 * No production hook invokes this class. External authorization, module
 * selection and pinned original bytecode MUST be independently verified.
 */
public final class OriginalNoHurtCam189RenderTransaction {
    private final Thread owner=Thread.currentThread();
    private final OriginalNoHurtCam189Port live;
    private final NoHurtCamFieldActions.Port restoration;
    private final NoHurtCamFieldActions actions=new NoHurtCamFieldActions();
    private final int limit;
    private long generation;
    private int entered,paired;
    private boolean between,closed;

    public OriginalNoHurtCam189RenderTransaction(
            OriginalNoHurtCam189Port source,int maxFrames) {
        if(source==null || maxFrames<1 || maxFrames>36000)
            throw new IllegalArgumentException("Invalid bounded original render trial");
        live=source;
        restoration=source.restorationPort();
        limit=maxFrames;
    }

    private void ownerOnly() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("Foreign renderer callback");
    }

    private static boolean verifiedRenderStack() {
        return RenderFrameGate.hasOriginalCallsite(
            Thread.currentThread().getStackTrace());
    }

    public boolean preFrame(long currentGeneration,boolean permitted,
                            boolean ownerSelected) {
        ownerOnly();
        if(closed)return false;
        if(!permitted || !ownerSelected || currentGeneration<=0 ||
           !verifiedRenderStack()) {
            if(actions.hasPendingRestore())close();
            return false;
        }
        if(between || (generation!=0 && generation!=currentGeneration)) {
            close();
            return false;
        }
        generation=currentGeneration;
        try {
            NoHurtCamFieldActions.Result r=
                actions.preRender(live,currentGeneration,true,true,true);
            if(!r.admitted || !r.wroteSentinel ||
               live.readMaxHurtTime()!=NoHurtCamFieldActions.SENTINEL) {
                close();
                return false;
            }
            entered++;
            between=true;
            return true;
        }catch(RuntimeException refused) {
            // The release-only port retains the exact OLD player even if
            // Minecraft replaced its active world/player during this frame.
            close();
            return false;
        }
    }

    public boolean postFrame(long currentGeneration) {
        ownerOnly();
        if(closed || !between)return false;
        if(currentGeneration!=generation || !verifiedRenderStack()) {
            close();
            return false;
        }
        try {
            if(live.readMaxHurtTime()!=NoHurtCamFieldActions.SENTINEL) {
                close();
                return false;
            }
            between=false;
            paired++;
            if(paired==limit)close();
            return true;
        }catch(RuntimeException refused) {
            close();
            return false;
        }
    }

    /**
     * R471: independently admitted exception unwind for bfk.a(FJ)V.
     * An abnormal renderer exit must release the old entity immediately,
     * even if Minecraft changed its active player during the callback.
     * The caller rethrows its original Throwable after this returns.
     * Refuse non-render callers rather than inventing a cleanup receipt.
     */
    public boolean exceptionalExit(long currentGeneration,Throwable original) {
        ownerOnly();
        if(original==null || !between || closed ||
           currentGeneration!=generation || !verifiedRenderStack()){
            if(between && !closed)close();
            return false;
        }
        // On failed restoration, do NOT mark closed. The exception-hook
        // caller can record the failure; the pending lease remains held.
        try {
            close();
            return !actions.hasPendingRestore() && closed;
        }catch(RuntimeException restoreFailure){
            original.addSuppressed(restoreFailure);
            return false;
        }
    }

    /** Must be called by the previously admitted render owner. */
    public void close() {
        ownerOnly();
        if(closed)return;
        actions.close(restoration,generation,true);
        between=false;
        closed=true;
    }

    public int entered(){ownerOnly();return entered;}
    public int paired(){ownerOnly();return paired;}
    public boolean isClosed(){ownerOnly();return closed;}
    public boolean hasPendingRestore(){ownerOnly();return actions.hasPendingRestore();}
}
