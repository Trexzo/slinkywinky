package dev.slinkywinky.instrument;

import dev.slinkywinky.NoHurtCamFieldActions;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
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
    /** This callback only READS the original LWJGL key state. */
    interface StopKey { boolean down() throws Exception; }

    /** Runtime-only: resolve F7 by LWJGL's own symbolic key constant,
     * not a guessed OS virtual-key value. No extra event is polled.
     */
    private static StopKey bindOriginalF7Stop(ClassLoader loader)
            throws ReflectiveOperationException {
        final Class<?> keyboard=Class.forName(
            "org.lwjgl.input.Keyboard",false,loader);
        final Method read=keyboard.getMethod("isKeyDown",Integer.TYPE);
        final Field key=keyboard.getField("KEY_F7");
        if(read.getReturnType()!=Boolean.TYPE ||
           !Modifier.isPublic(read.getModifiers()) ||
           !Modifier.isStatic(read.getModifiers()) ||
           key.getType()!=Integer.TYPE ||
           !Modifier.isStatic(key.getModifiers()) ||
           !Modifier.isPublic(key.getModifiers()))
            throw new IllegalStateException("R1232 original LWJGL F7 API unavailable");
        final int f7=key.getInt(null);
        if(f7<1 || f7>255)
            throw new IllegalStateException("R1232 invalid LWJGL key constant");
        return new StopKey(){
            @Override public boolean down() throws Exception {
                return ((Boolean)read.invoke(null,Integer.valueOf(f7)))
                    .booleanValue();
            }
        };
    }

    static final class Session {
        final Class<?> game;
        final ClassLoader loader;
        final int frameLimit;
        final StopKey stopKey;
        boolean sawReleasedF7,previousF7Down;
        volatile boolean hotkeyStopped,hotkeyFaulted;
        final CountDownLatch finished=new CountDownLatch(1);
        // R480: unlike the action completion latch, this ONLY counts down
        // after the exact render owner has verified old-player release.
        final CountDownLatch ownerReleased=new CountDownLatch(1);
        volatile Thread owner;
        volatile OriginalNoHurtCam189RenderTransaction transaction;
        volatile OriginalNoHurtCam189Port port;
        volatile OriginalGuiScreenProbe originalScreen;
        volatile boolean actionStarted,restored,cleanupSafe,aborted,completed,closed;
        volatile boolean requestedExternalStop;
        volatile int before,accepted;

        Session(Class<?> game,ClassLoader loader,int frameLimit,StopKey key) {
            if(game==null || loader==null || !"ave".equals(game.getName()) ||
               game.getClassLoader()!=loader ||
               (frameLimit!=1 && frameLimit!=8 && frameLimit!=36000))
                throw new IllegalArgumentException("Unadmitted bounded trial");
            this.game=game;
            this.loader=loader;
            this.frameLimit=frameLimit;
            this.stopKey=key;
        }

        synchronized void enter() {
            if(closed || aborted || completed)return;
            if(!RenderFrameGate.hasOriginalCallsite(
                    Thread.currentThread().getStackTrace())) {
                abort();return;
            }
            if(owner!=null){
                // R1232: F7 is a STOP-ONLY local input. A held key before
                // the session starts cannot shut it down: first observe
                // the released state on the original renderer owner, and
                // only then accept a fresh rising edge.
                if(frameLimit==36000 && actionStarted && stopKey!=null) {
                    if(Thread.currentThread()!=owner){
                        abort();
                        OriginalNoHurtCam189RenderHooks.requestStop();
                        return;
                    }
                    try {
                        final boolean down=stopKey.down();
                        if(!down)sawReleasedF7=true;
                        if(down && sawReleasedF7 && !previousF7Down) {
                            hotkeyStopped=true;
                            if(requestExternalStop())
                                OriginalNoHurtCam189RenderHooks.requestStop();
                            return;
                        }
                        previousF7Down=down;
                    } catch(Throwable failedKeyRead) {
                        hotkeyFaulted=true;
                        if(requestExternalStop())
                            OriginalNoHurtCam189RenderHooks.requestStop();
                        return;
                    }
                }
                // R482: a subsequent frame is never independently
                // authorized. It must still be the SAME original render
                // owner/world/player, with no GUI and a held sentinel.
                // If anything changes, request an owner-thread STOP
                // before Hooks is allowed to perform another MAX write.
                boolean valid=false;
                try {
                    valid=Thread.currentThread()==owner &&
                          actionStarted && transaction!=null &&
                          !transaction.isClosed() && port!=null &&
                          originalScreen!=null &&
                          originalScreen.observe()==OriginalGuiScreenProbe.NO_SCREEN &&
                          port.readMaxHurtTime()==NoHurtCamFieldActions.SENTINEL &&
                          transaction.entered()==transaction.paired() &&
                          transaction.paired()<frameLimit;
                }catch(Throwable refused){valid=false;}
                if(!valid){
                    abort();
                    OriginalNoHurtCam189RenderHooks.requestStop();
                }
                return;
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
                    new OriginalNoHurtCam189RenderTransaction(candidate,frameLimit);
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
                // R480: an earlier renderer failure can fire the
                // action latch before its old-player cleanup. The same
                // render owner may later confirm a STOP at callback exit.
                if(aborted){
                    verifyOldPlayerReleased();
                    return;
                }
                if(originalScreen==null ||
                   originalScreen.observe()!=OriginalGuiScreenProbe.NO_SCREEN){
                    // R482: GUI entered mid-frame. It is never a new
                    // gameplay permission. If the lease remains held,
                    // request a stop for its next owner callback.
                    abort();
                    OriginalNoHurtCam189RenderHooks.requestStop();
                    verifyOldPlayerReleased();
                    return;
                }
                if(transaction==null || port==null){
                    abort();return;
                }
                if(!transaction.isClosed()) {
                    // R482: intermediate frames retain MAX; they must
                    // remain paired on the exact world/player and owner.
                    // A missing pair or stale field triggers owner STOP.
                    boolean held=false;
                    try {
                        held=transaction.entered()==transaction.paired() &&
                             transaction.paired()>0 &&
                             transaction.paired()<frameLimit &&
                             port.readMaxHurtTime()==
                                 NoHurtCamFieldActions.SENTINEL;
                    }catch(Throwable refused){held=false;}
                    if(!held) {
                        abort();
                        OriginalNoHurtCam189RenderHooks.requestStop();
                    }
                    return;
                }
                if(!verifyOldPlayerReleased()){
                    abort();return;
                }
                // A verified RELEASE is not action success unless all
                // requested frames completed and the source never moved.
                if(!restored ||
                   transaction.entered()!=frameLimit ||
                   transaction.paired()!=frameLimit ||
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
        synchronized boolean requestExternalStop(){
            // One-shot request; once normal completion, abnormal abort
            // or prior external STOP occurs, a second attach gets REFUSED.
            if(closed || completed || aborted || requestedExternalStop)
                return false;
            requestedExternalStop=true;
            abort();
            return true;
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
        return begin(game,loader,1,null);
    }

    static synchronized Session begin(Class<?> game,ClassLoader loader,
                                      int frameLimit){
        return begin(game,loader,frameLimit,null);
    }

    static synchronized Session begin(Class<?> game,ClassLoader loader,
                                      int frameLimit,StopKey stopKey){
        synchronized(OriginalNoHurtCam189RenderCanary.class) {
            if(active!=null ||
               OriginalNoHurtCam189RenderCanary.observing() ||
               OriginalNoHurtCam189RenderHooks.hasActionLease())
                throw new IllegalStateException("R478 overlapping renderer owner");
            final Session session=new Session(game,loader,frameLimit,stopKey);
            active=session;
            return session;
        }
    }

    static boolean armed(){return active!=null;}

    /**
     * R1230: a second Java Attach request can only mark a live original
     * session for cooperative STOP. It cannot touch Minecraft fields,
     * fake an owner acknowledgment, or restore a renderer off-thread.
     * The next admitted original bfk renderer callback performs release.
     */
    public static boolean requestExternalStop(){
        final Session session=active;
        if(session==null || !session.requestExternalStop())return false;
        // This is a REQUEST, not proof the old player's sentinel was
        // restored. If no action has started, the cleanup supervisor may
        // release the original source without needing a renderer callback.
        if(session.actionStarted)
            OriginalNoHurtCam189RenderHooks.requestStop();
        return true;
    }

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
        start(instrumentation,1);
    }

    public static void start(final Instrumentation instrumentation,
                             final int frameLimit) throws Exception {
        if(frameLimit!=1 && frameLimit!=8 && frameLimit!=36000)
            throw new IllegalArgumentException(
                "Only 1, 8 or 36000 source-verified render frames admitted");
        final Class<?> renderer;
        final Class<?> game;
        final StopKey stopKey;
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
            stopKey=frameLimit==36000 ? bindOriginalF7Stop(loader) : null;
        }catch(RendererLivePreflight.InspectorRemovalUncertain uncertain){
            // Passive inspector may have leaked: keep admission gate held.
            throw uncertain;
        }catch(Exception denied){
            InstrumentationProbe.finishUnmodifiedRenderAdmission();
            throw denied;
        }

        final Session trial;
        try {trial=begin(game,renderer.getClassLoader(),frameLimit,stopKey);}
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
                try {complete=trial.await(frameLimit==36000?3600L:12L);}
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
                    if(frameLimit==36000 && trial.requestedExternalStop &&
                       trial.cleanupSafe)
                        System.out.println(
                            "R1231_ORIGINAL_LONG_SESSION_STOP_RESTORED_PASS "+
                            "oldPlayerRestored=ownerOnly "+
                            "cause="+(trial.hotkeyStopped?"F7_HOTKEY":
                                      trial.hotkeyFaulted?"HOTKEY_SOURCE_FAULT":"EXTERNAL_ATTACH")+
                            " fullFrameCapAction=NOT_CLAIMED");
                    if(recoveryNeeded)
                        System.out.println(
                            "R480_OWNER_STOP_RESTORED_ACTION_NOT_ACCEPTED");
                    System.out.println("R478_ORIGINAL_RENDERER_RESTORE_PASS");
                }
                else
                    System.err.println("R478_ORIGINAL_RENDERER_RESTORE_UNCERTAIN");
                if(pass) {
                    if(frameLimit==36000)
                        System.out.println(
                            "R1230_ORIGINAL_NO_HURT_CAM_LONG_SESSION_ACTION_PASS "+
                            "entered=36000 paired=36000 restored=exact "+
                            "stopAvailable=1 source=ave.h:bew.pr.av");
                    else if(frameLimit==8)
                        System.out.println(
                            "R482_ORIGINAL_NO_HURT_CAM_EIGHT_FRAME_ACTION_PASS "+
                            "entered=8 paired=8 restored=exact "+
                            "source=ave.h:bew.pr.av");
                    else
                        System.out.println(
                            "R478_ORIGINAL_NO_HURT_CAM_ONE_FRAME_ACTION_PASS "+
                            "entered=1 paired=1 restored=exact "+
                            "source=ave.h:bew.pr.av");
                }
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
