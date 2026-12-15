package dev.slinkywinky.instrument;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * R473: dormant original-renderer-to-action bridge. No production code
 * calls admit(): even a SHA-verified offline weave cannot enable gameplay.
 */
public final class OriginalNoHurtCam189RenderHooks {
    /**
     * R475: a request is NOT a cleanup receipt. A foreign producer can only
     * request owner-thread restoration and must not report success until the
     * admitted renderer has actually restored its old field.
     */
    static final class StopReceipt {
        private volatile boolean acknowledged;
        private final CountDownLatch retired=new CountDownLatch(1);

        boolean acknowledged(){return acknowledged;}

        /**
         * R480: waits on a NON-render thread for exact owner-confirmed
         * retirement. Requesting the stop is NEVER a cleanup receipt.
         * No sleep/poll loop or foreign-thread game-field restoration.
         */
        boolean awaitAcknowledgement(long millis) throws InterruptedException {
            if(millis<0L)throw new IllegalArgumentException("Negative stop timeout");
            return retired.await(millis,TimeUnit.MILLISECONDS) && acknowledged;
        }
        private StopReceipt(){}
    }

    private static final class Lease {
        final Thread owner=Thread.currentThread();
        final OriginalNoHurtCam189RenderTransaction transaction;
        final long generation;
        boolean inFrame;
        volatile StopReceipt pendingStop;
        Lease(OriginalNoHurtCam189RenderTransaction transaction,long generation){
            this.transaction=transaction;
            this.generation=generation;
        }
    }
    private static volatile Lease active;

    /** Read-only canary may not coexist with a gameplay action lease. */
    static boolean hasActionLease(){return active!=null;}

    /** Future original renderer and native-owner admission must both agree. */
    static synchronized boolean admit(OriginalNoHurtCam189RenderTransaction txn,
                                      long generation,boolean sourcePinned,
                                      boolean actionPermission,
                                      boolean nativeOwnerSelected){
        if(!sourcePinned || !actionPermission || !nativeOwnerSelected ||
           generation<=0 || txn==null || active!=null ||
           OriginalNoHurtCam189RenderCanary.observing())
            return false;
        txn.entered(); // fail if caller does not own the original transaction
        if(txn.isClosed())return false;
        active=new Lease(txn,generation);
        return true;
    }

    /**
     * Non-owner producers (including a future native GUI) can request stop,
     * but NEVER release gameplay state or acknowledge their own requests.
     * With no active session, null means "nothing was admitted" rather than
     * a synthetic successful stop.
     *
     * A missing future render callback deliberately leaves this pending.
     * The agent must NOT detach/unload while restoration is unconfirmed.
     */
    static synchronized StopReceipt requestStop(){
        Lease lease=active;
        if(lease==null)return null;
        if(lease.pendingStop==null)
            lease.pendingStop=new StopReceipt();
        return lease.pendingStop;
    }

    /**
     * Called solely after owner-thread close has been CONFIRMED, under the
     * same class lock as requestStop(). This atomic ordering prevents a
     * stop request racing with the final frame from being lost or falsely
     * acknowledged.
     */
    private static synchronized void publishRetired(Lease lease){
        if(active!=lease)return;
        if(!lease.transaction.isClosed() ||
           lease.transaction.hasPendingRestore())
            throw new IllegalStateException("R475 field restoration unconfirmed");
        if(lease.pendingStop!=null){
            lease.pendingStop.acknowledged=true;
            lease.pendingStop.retired.countDown();
        }
        active=null;
    }

    /** R473 codegen places this INSIDE the protected bfk method region. */
    public static void onEnter(){
        OriginalNoHurtCam189RenderCanary.onEntry();
        // R478 operator-only field trial binds the actual bfk owner thread.
        OriginalNoHurtCam189RenderTrial.onEntry();
        Lease lease=active;
        if(lease==null)return;
        if(Thread.currentThread()!=lease.owner)
            throw new IllegalStateException("Foreign original renderer entry");
        if(lease.inFrame)throw new IllegalStateException("Reentrant renderer");
        // R475: apply the requested stop on the exact renderer owner BEFORE
        // any further MAX write. No timer, external UI or WGL thread restores.
        if(lease.pendingStop!=null){
            lease.transaction.close();
            publishRetired(lease);
            return;
        }
        final boolean admitted=lease.transaction.preFrame(
            lease.generation,true,true);
        lease.inFrame=admitted;
        if(!admitted && lease.transaction.isClosed())
            publishRetired(lease);
    }

    public static void onExit(){
        Lease lease=active;
        if(lease!=null && lease.inFrame){
            if(Thread.currentThread()!=lease.owner)
                throw new IllegalStateException("Foreign original renderer exit");
            final boolean paired=lease.transaction.postFrame(lease.generation);
            lease.inFrame=false;
            if(lease.pendingStop!=null && !lease.transaction.isClosed())
                lease.transaction.close();
            if(lease.transaction.isClosed()){
                // R479: a changed world or an independent field writer can
                // invalidate an admitted pair AFTER the original old field
                // has been safely retired. Do not throw a NEW renderer
                // exception or strand a correctly closed action lease.
                // The trial itself will deny success when !paired.
                if(lease.transaction.hasPendingRestore())
                    throw new IllegalStateException(
                        "Original renderer closed with pending field restore");
                publishRetired(lease);
            } else if(!paired){
                // Failed restoration is a genuine unresolved obligation:
                // the ASM catch-all gets a chance to clean up and records
                // any remaining failure without claiming success.
                throw new IllegalStateException(
                    "Unpaired original renderer exit and restore unverified");
            }
        }
        // Sample AFTER exact one-frame action restoration; the read-only
        // canary still observes regular unmodified source callbacks.
        OriginalNoHurtCam189RenderCanary.onExit();
        OriginalNoHurtCam189RenderTrial.onExit();
    }

    /** Never replace the original Java Throwable, even on restore failure. */
    public static void onThrowable(Throwable original){
        if(original==null)return;
        Lease lease=active;
        try {
            if(lease==null)return;
            if(Thread.currentThread()!=lease.owner){
                original.addSuppressed(new IllegalStateException(
                    "Foreign renderer restoration owner"));
                return;
            }
            try {
                if(lease.inFrame){
                    int previous=original.getSuppressed().length;
                    if(!lease.transaction.exceptionalExit(
                            lease.generation,original) &&
                       original.getSuppressed().length==previous)
                        original.addSuppressed(new IllegalStateException(
                            "Original renderer exception restoration unverified"));
                } else if(lease.transaction.hasPendingRestore()){
                    // Protect entry-callback failures after their MAX write.
                    lease.transaction.close();
                }
                if(lease.transaction.isClosed())
                    publishRetired(lease);
            }catch(Throwable restorationFailure){
                if(restorationFailure!=original)
                    original.addSuppressed(restorationFailure);
            }finally{lease.inFrame=false;}
        }finally {
            OriginalNoHurtCam189RenderCanary.onThrowable(original);
            OriginalNoHurtCam189RenderTrial.onThrowable(original);
        }
    }

    /** May only be called by the previously admitted render owner. */
    static synchronized void retire(){
        Lease lease=active;
        if(lease==null)return;
        if(Thread.currentThread()!=lease.owner)
            throw new IllegalStateException("Foreign renderer retirement");
        lease.transaction.close();
        publishRetired(lease);
    }
    private OriginalNoHurtCam189RenderHooks(){}
}
