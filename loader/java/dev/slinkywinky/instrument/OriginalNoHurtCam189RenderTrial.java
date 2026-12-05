package dev.slinkywinky.instrument;

import dev.slinkywinky.NoHurtCamFieldActions;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * R478: explicit ORIGINAL 1.8.9, one-frame, owner-thread field action.
 * This is a finite operator-initiated runtime acceptance trial, NOT a
 * persistent module, GUI privilege, source bypass, or default attach.
 *
 * The JNI/WGL preview and all background agents have NO route to begin().
 * Production start() requires the exact original preflight before arming.
 */
public final class OriginalNoHurtCam189RenderTrial {
    static final class Session {
        final Class<?> game;
        final ClassLoader loader;
        final CountDownLatch finished=new CountDownLatch(1);
        // R480: unlike the action completion latch, this ONLY counts down
        // after the exact render owner has verified old-player release.
        final CountDownLatch ownerReleased=new CountDownLatch(1);
        volatile Thread owner;
        volatile OriginalNoHurtCam189RenderTransaction transaction;
        volatile OriginalNoHurtCam189Port port;
        volatile OriginalGuiScreenProbe originalScreen;
        volatile boolean actionStarted,restored,cleanupSafe,aborted,completed,closed;
        volatile int before,accepted;

        Session(Class<?> game,ClassLoader loader) {
            if(game==null || loader==null || !"ave".equals(game.getName()) ||
               game.getClassLoader()!=loader)
                throw new IllegalArgumentException("Unadmitted trial owner and loader");
            this.game=game;
            this.loader=loader;
        }

        synchronized void enter() {
            if(owner!=null || closed || aborted || completed)return;
            if(!RenderFrameGate.hasOriginalCallsite(
                    Thread.currentThread().getStackTrace())) {
                abort();return;
            }
            try {
                owner=Thread.currentThread();
                // R481: this ORIGINAL world action must not run while
                // vanilla's GuiScreen owns the Minecraft UI. An unrelated
                // overlay preview never constitutes GUI authorization.
                final OriginalGuiScreenProbe boundScreen=
                    OriginalGuiScreenProbe.bind(game,loader);
                if(boundScreen.observe()!=OriginalGuiScreenProbe.NO_SCREEN){
                    abort();return;
                }
                originalScreen=boundScreen;
                final OriginalNoHurtCam189Port candidate=
                    OriginalNoHurtCam189Port.bind(game,loader);
                before=candidate.readMaxHurtTime();
                if(before==NoHurtCamFieldActions.SENTINEL) {
                    // Unknown existing MAX belongs to the game or another
                    // writer; never overwrite it with an invented baseline.
                    abort();return;
                }
                final OriginalNoHurtCam189RenderTransaction transactionCandidate=
                    new OriginalNoHurtCam189RenderTransaction(candidate,1);
                if(!OriginalNoHurtCam189RenderHooks.admit(
                        transactionCandidate,1L,true,true,true)) {
                    abort();return;
                }
                port=candidate;
                transaction=transactionCandidate;
                actionStarted=true; // MAY write after returning to Hooks
                ++accepted;
            }catch(Throwable failure){abort();}
        }

        /**
         * R479: source action success is STRICTER than safe release.
         * The exact old-player restoration Port remains valid even when
         * a world unload replaces ave.f/h. If another writer stored a
         * legitimate nonsentinel value, we must not overwrite it, but
         * the absence of our sentinel permits safe source restoration.
         *
         * This is render-owner only, after the transaction CLOSED and
         * reported no remaining restoration obligation. No timeout or
         * foreign producer can invent a cleanup receipt.
         */
        private boolean verifyOldPlayerReleased(){
            if(transaction==null || port==null ||
               !transaction.isClosed() || transaction.hasPendingRestore())
                return false;
            final int old=port.restorationPort().readMaxHurtTime();
            if(old==NoHurtCamFieldActions.SENTINEL)return false;
            restored=old==before;
            cleanupSafe=true;
            ownerReleased.countDown();
            return true;
        }

        synchronized void exit() {
            if(!actionStarted || closed || completed)return;
            try {
                if(Thread.currentThread()!=owner ||
                   !RenderFrameGate.hasOriginalCallsite(
                       Thread.currentThread().getStackTrace())){
                    abort();return;
                }
                // R480: an earlier renderer failure may have caused the
                // action's completion latch to fire before restoration.
                // A later explicit stop completes on the SAME owner at
                // bfk.a entry; its matching exit can confirm old-field
                // release without resurrecting a failed action.
                if(aborted){
                    verifyOldPlayerReleased();
                    return;
                }
                if(!verifyOldPlayerReleased()){
                    abort();return;
                }
                // A verified RELEASE is not evidence that the action
                // succeeded: the same original game world/player, one
                // exact entry/exit pair and baseline value are mandatory.
                if(!restored || transaction.entered()!=1 ||
                   transaction.paired()!=1 ||
                   originalScreen==null ||
                   originalScreen.observe()!=OriginalGuiScreenProbe.NO_SCREEN ||
                   port.readMaxHurtTime()!=before){
                    abort();return;
                }
                completed=true;
                finished.countDown();
            }catch(Throwable failure){abort();}
        }

        synchronized void exceptional(Throwable cause) {
            if(closed || completed)return;
            if(Thread.currentThread()!=owner) {abort();return;}
            try {verifyOldPlayerReleased();}
            catch(Throwable unconfirmed){cleanupSafe=false;restored=false;}
            // The original exception NEVER proves successful module action.
            abort();
        }

        synchronized void abort() {
            aborted=true;
            finished.countDown();
        }
        synchronized void closeAfterRestore(boolean sourceRestored){
            closed=true;
            if(!sourceRestored)aborted=true;
        }
        boolean safeToRestoreSource(){
            // If a write may have begun, only the original render OWNER
            // may confirm our sentinel no longer occupies the exact OLD
            // player. A changed world or outside nonsentinel writer denies
            // action success, but does not strand a safely retired hook.
            return !actionStarted || cleanupSafe;
        }
        boolean successful(){
            return completed && restored && cleanupSafe && !aborted &&
                   accepted==1 && actionStarted;
        }
        boolean await(long seconds)throws InterruptedException{
            return finished.await(seconds,TimeUnit.SECONDS);
        }
        boolean awaitOwnerRelease(long millis)throws InterruptedException {
            if(millis<0L)throw new IllegalArgumentException("Negative owner timeout");
            return ownerReleased.await(millis,TimeUnit.MILLISECONDS);
        }
    }

    private static volatile Session active;

    /** Package-local synthetic JVM testing seam, not a production attach. */
    static synchronized Session begin(Class<?> game,ClassLoader loader){
        synchronized(OriginalNoHurtCam189RenderCanary.class) {
            if(active!=null ||
               OriginalNoHurtCam189RenderCanary.observing() ||
               OriginalNoHurtCam189RenderHooks.hasActionLease())
                throw new IllegalStateException("R478 overlapping renderer owner");
            final Session session=new Session(game,loader);
            active=session;
            return session;
        }
    }

    static boolean armed(){return active!=null;}

    static void onEntry(){
        final Session session=active;
        if(session!=null)session.enter();
    }
    static void onExit(){
        final Session session=active;
        if(session!=null)session.exit();
    }
    static void onThrowable(Throwable original){
        final Session session=active;
        if(session!=null)session.exceptional(original);
    }

    /**
     * R480: only a separate cleanup worker calls this method. If an
     * abnormal renderer exit left MAX pending, the sole permitted action
     * is to request a stop, then await the SAME owner's closure receipt
     * and its subsequent source-callsite old-player readback.
     *
     * A late/missing renderer callback returns FALSE and intentionally
     * leaves the source hook/admission gate installed. No foreign thread
     * writes pr.av or falsely reports success.
     */
    static boolean awaitOwnerStopRecovery(Session trial,long millis) {
        if(trial.safeToRestoreSource())return true;
        trial.abort(); // Recovered cleanup must never turn into PASS.
        final OriginalNoHurtCam189RenderHooks.StopReceipt request=
            OriginalNoHurtCam189RenderHooks.requestStop();
        try {
            // A lease can already have retired between the first check
            // and stop request; still require the session's independent
            // owner release, never infer cleanup from a missing lease.
            if(request!=null && !request.awaitAcknowledgement(millis))
                return false;
            return trial.awaitOwnerRelease(millis) &&
                   trial.safeToRestoreSource();
        }catch(InterruptedException stopped){
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static synchronized void finished(Session session,boolean restored) {
        session.closeAfterRestore(restored);
        // Keep a permanent source/action admission lock on an uncertain
        // JVM restore. A fresh operator request must never bypass it.
        if(restored && active==session)active=null;
    }

    /**
     * R478 disposable test-JVM only: release after an already verified
     * restore, or when no field action ever began. Never synthesize a
     * successful receipt for an outstanding MAX write.
     */
    static void finishSyntheticTest(Session session){
        if(!session.safeToRestoreSource())
            throw new IllegalStateException(
                "Synthetic field trial cannot retire pending restore");
        finished(session,true);
    }

    public static void start(final Instrumentation instrumentation)
            throws Exception {
        final Class<?> renderer;
        final Class<?> game;
        try {
            renderer=RendererLivePreflight.admit(instrumentation);
            InstrumentationProbe.verifyCallbackVisibility(renderer);
            final ClassLoader loader=renderer.getClassLoader();
            if(Class.forName(OriginalNoHurtCam189RenderTrial.class.getName(),
                             false,loader)!=OriginalNoHurtCam189RenderTrial.class ||
               Class.forName(OriginalNoHurtCam189RenderHooks.class.getName(),
                             false,loader)!=OriginalNoHurtCam189RenderHooks.class)
                throw new IllegalStateException("Wrong original field callback loader");
            game=Class.forName("ave",false,loader);
        }catch(RendererLivePreflight.InspectorRemovalUncertain uncertain){
            // Passive inspector may have leaked: keep admission gate held.
            throw uncertain;
        }catch(Exception denied){
            InstrumentationProbe.finishUnmodifiedRenderAdmission();
            throw denied;
        }

        final Session trial;
        try {trial=begin(game,renderer.getClassLoader());}
        catch(RuntimeException denied){
            InstrumentationProbe.finishUnmodifiedRenderAdmission();
            throw denied;
        }

        final AtomicInteger changed=new AtomicInteger();
        final ClassFileTransformer weave=new ClassFileTransformer(){
            @Override public byte[] transform(ClassLoader owner,String name,
                    Class<?> type,ProtectionDomain domain,byte[] raw) {
                if(type!=renderer)return null;
                changed.incrementAndGet();
                try {
                    // The running VM may reserialize the original pool.
                    // Enforce independently SHA-pinned source and original
                    // executable shape before weaving any runtime bytes.
                    return OriginalNoHurtCam189RendererWeaver.weavePinnedRuntime(
                        renderer,raw);
                }catch(Exception rejected) {
                    throw new IllegalStateException(
                        "R478 original renderer source changed",rejected);
                }
            }
        };
        boolean registered=false,removed=false;
        Throwable failure=null;
        try {
            instrumentation.addTransformer(weave,true);
            registered=true;
            instrumentation.retransformClasses(renderer);
        }catch(Throwable error){failure=error;}
        finally {
            if(registered) {
                try {removed=instrumentation.removeTransformer(weave);}
                catch(Throwable leak){failure=leak;}
            }
        }
        if(failure!=null || changed.get()!=1 || !removed){
            trial.abort();
            // The one-frame action has not had an opportunity to execute
            // in a successfully admitted program when the weave failed.
            final boolean safe=trial.safeToRestoreSource();
            final boolean restored=removed && safe &&
                RendererFrameDiagnostic.restore(instrumentation,renderer);
            finished(trial,restored);
            InstrumentationProbe.finishRenderDiagnostic(restored);
            throw new IllegalStateException(
                "R478 original field-trial instrumentation refused",failure);
        }

        Thread restore=new Thread(new Runnable(){
            @Override public void run(){
                boolean complete=false;
                try {complete=trial.await(12L);}
                catch(InterruptedException stopped){
                    Thread.currentThread().interrupt();
                }
                final boolean recoveryNeeded=!trial.safeToRestoreSource();
                if(recoveryNeeded &&
                   !awaitOwnerStopRecovery(trial,12000L)){
                    // Owner never confirmed BOTH lease retirement AND the
                    // precise OLD player's field readback. The original
                    // hook must remain installed, and a future Attach
                    // must not be admitted based on a timeout.
                    System.err.println(
                        "R478_OLD_PLAYER_RESTORE_UNCERTAIN_NO_DETACH");
                    System.err.flush();
                    return;
                }
                final boolean originalRestored=RendererFrameDiagnostic.restore(
                    instrumentation,renderer);
                final boolean pass=complete && trial.successful() &&
                    originalRestored;
                finished(trial,originalRestored);
                InstrumentationProbe.finishRenderDiagnostic(originalRestored);
                if(originalRestored){
                    if(recoveryNeeded)
                        System.out.println(
                            "R480_OWNER_STOP_RESTORED_ACTION_NOT_ACCEPTED");
                    System.out.println("R478_ORIGINAL_RENDERER_RESTORE_PASS");
                }
                else
                    System.err.println("R478_ORIGINAL_RENDERER_RESTORE_UNCERTAIN");
                if(pass)
                    System.out.println(
                        "R478_ORIGINAL_NO_HURT_CAM_ONE_FRAME_ACTION_PASS "+
                        "entered=1 paired=1 restored=exact "+
                        "source=ave.h:bew.pr.av");
                else
                    System.err.println(
                        "R478_ORIGINAL_NO_HURT_CAM_ACTION_UNVERIFIED "+
                        "complete="+complete+" entered="+trial.accepted);
                if(originalRestored)
                    System.out.println(
                        "R81_ORIGINAL_RENDER_ADMISSION_RELEASED_PASS");
                System.out.flush();
            }
        },"SlinkyWinky-R478-Original-Field-Restore");
        restore.setDaemon(true);
        try {restore.start();}
        catch(Throwable workerFailure) {
            // Cannot outsource an in-flight field write to an unstarted
            // restoration worker. Keep the whole process locked out.
            trial.abort();
            System.err.println("R478_CLEANUP_WORKER_UNAVAILABLE_NO_DETACH");
            throw new IllegalStateException(
                "R478 original renderer cleanup worker unavailable",
                workerFailure);
        }
    }
    private OriginalNoHurtCam189RenderTrial(){}
}
