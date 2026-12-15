package dev.slinkywinky.instrument;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * R504: explicitly opted-in, finite original Minecraft 1.8.9 GuiScreen
 * lifecycle trial. One source-admitted game tick can OPEN a genuine
 * r503 extends axu and the same tick owner must CLOSE it within 6 ticks.
 * No GL menu, JNI, module actions, packet mutation or input interception.
 *
 * The supervisor ONLY removes/reverifies original source bytecode. It is
 * never allowed to call Minecraft.displayGuiScreen off the game thread.
 */
public final class OriginalVanillaGuiMountedTrial implements Opcodes {
    private static final int MAX_TICKS=128;
    private static final int OPEN_TICKS=6;
    private static final CountDownLatch completed=new CountDownLatch(1);
    private static volatile boolean active;
    private static volatile boolean closedOnOwner;
    private static volatile boolean started;
    private static volatile boolean refused;
    // A worker can request, but cannot execute, native/GuiScreen teardown.
    private static volatile boolean ownerStopRequested;
    private static volatile Thread ownerThread;
    private static Class<?> admittedGame,admittedScreen;
    private static OriginalVanillaScreenOwnerPort port;
    private static Object ownedScreen;
    private static int ticks,openTicks;
    private static int callbackEvents,earlyEscapeClosures;
    // R1293 read-only post-close source continuity, not action authority.
    private static int sameEpochCloseReviews;
    // R1294: independent read-only zero-mask R211 owner, opened only
    // after our original first-party GUI is actually released.
    private static boolean nativeZeroMaskCloseReview;
    private static long nativeZeroMaskHandle;
    private static boolean nativeZeroMaskAcked,nativeZeroMaskClosed=true;
    private static int nativeZeroMaskAttempts,nativeZeroMaskAccepted,
                       nativeZeroMaskRefusals;
    // R1295: same original hook, five total consecutive zero-mask R211
    // policy ticks, including the first R1294 post-close tick.
    private static final int ZERO_MASK_POST_CLOSE_TICKS=5;
    private static boolean nativeZeroMaskSustained,postCloseNativeActive;
    private static int nativeZeroMaskConfirmedTicks;
    private static OriginalVanillaJumpTicks189Port nativeZeroMaskSource;
    // R1296 optionally joins a STILL-CURRENT original first-party GUI
    // callback candidate to the existing zero-mask JNI lifecycle. This
    // proves neither physical mouse origin nor module authority.
    private static boolean sourceGuiCandidateJoinReadOnly;
    private static long sourceGuiJoinedCandidateId;
    private static int sourceGuiCandidateJoinRefusals;
    // R506: read-only one-shot GUI input observed by actual owner tick.
    // No menu hit-testing, JNI, dispatch queue or native module ownership.
    private static int ownerTickCandidates,lastTickButton=-1;
    private static long lastTickCandidateId,lastTickFrameSequence;
    private static int lastTickGuiWidth,lastTickGuiHeight;
    private static OriginalVanillaGuiWglFrameEvidence.SnapshotReader
        wglReader;
    private static OriginalVanillaGuiWglFrameEvidence.Painter gl11Painter;
    private static int wglMatchedClicks,wglRefusedClicks;
    private static int gl11MatchedClicks,gl11RefusedClicks;
    private static int paintedRowHits,paintedRowMisses,lastPaintedRow=-1;
    // R512: local painted switch detection, never native module control.
    private static int previewSwitchHits,previewSwitchMisses,lastPreviewSwitch=-1;
    // R513 actual source game tick -> existing JNI native disabled
    // Sprint owner. Does not publish an editable GUI setting.
    private static boolean nativeOwnerReadOnly;
    private static OriginalVanillaGuiNativeOwnerProbe nativeOwnerProbe;
    private static int nativeOwnerAcceptedTicks;
    private static boolean nativeOwnerClosedOnGameThread;
    // R514: genuine original C++ owner state on the same painted
    // GL11 frame; the toggle geometry still has PREVIEW origin only.
    private static boolean nativeOwnerPaintFrame;
    private static boolean sprintSourcePaintFrame;
    private static boolean sprintInputIntentReadOnly;
    private static boolean sprintOwnerRequestReview;
    private static int ownerRequestDenials;
    private static long lastOwnerRequestId;
    // R518: genuine vanilla EntityPlayerSP.b -> MovementInput.a/b.
    // Key binding and item use remain UNKNOWN, so Sprint stays OFF.
    private static boolean movementReadOnly;
    private static int movementSamples,movementRefusals;
    private static long lastMovementTick,lastMovementGeneration;
    private static float lastForward,lastStrafe;
    // R519: authentic in-game keybinding memory, not hardware input.
    private static boolean sprintBindingReadOnly;
    private static int sprintBindingSamples,sprintBindingRefusals;
    private static long lastSprintKeyTick,lastSprintKeyGeneration;
    private static boolean lastSprintKeyPressed;
    // R520 reads original EntityPlayer.wn.bS()Z item-use state.
    private static boolean itemUseReadOnly;
    private static int itemUseSamples,itemUseRefusals;
    private static long lastItemUseTick,lastItemUseGeneration;
    private static boolean lastUsingItem;
    // R521: no action — same native owner only receives a data receipt.
    private static boolean nativeSourceTripleReadOnly;
    // R523 is an additional explicit read-only owner denial mode.
    private static boolean sprintSourceJoinReadOnly;
    private static OriginalVanillaSprintSourceHandoff.Receipt lastNativeTripleReceipt;
    private static OriginalVanillaSprintSourceHandoff sourceTripleHandoff;
    private static OriginalVanillaSprintMovementReader.Snapshot lastMovementSource;
    private static OriginalVanillaSprintKeyReader.Snapshot lastKeySource;
    private static OriginalVanillaItemUseReader.Snapshot lastItemSource;
    private static int sourceTripleAccepted,sourceTripleRefusals;
    private static long lastTripleTick,lastTripleGeneration;
    private static int nativeIntentAccepted,nativeIntentRejected;
    private static long nativeIntentLastCandidate;
    private static int genuineOwnerPaintedFrames;
    private OriginalVanillaGuiMountedTrial(){}

    // A source-owner stop intent, not a close receipt or restore lease.
    static void requestOwnerStop() {
        if(active)ownerStopRequested=true;
    }

    private static boolean sampleOriginalMovementOwner() {
        if(!movementReadOnly)return true;
        if(port==null || ownedScreen==null || nativeOwnerProbe==null ||
           !port.actionSourceFor(ownedScreen)) {
            ++movementRefusals;
            return false;
        }
        final long[] source=nativeOwnerProbe.ownerSnapshot();
        if(source==null || source.length!=8 || source[0]<=0 ||
           source[1]<=0 || source[2]!=1 || source[5]!=0 ||
           source[6]!=0 || source[7]!=1) {
            ++movementRefusals;
            return false;
        }
        final OriginalVanillaSprintMovementReader.Snapshot sampled=
            port.readSprintMovement(ownedScreen,source[0],source[1]);
        if(sampled==null || sampled.sourceTick!=source[0] ||
           sampled.worldGeneration!=source[1] ||
           sampled.sprintKeyKnown || sampled.itemUseKnown) {
            ++movementRefusals;
            return false;
        }
        ++movementSamples;
        lastMovementSource=sampled;
        lastMovementTick=sampled.sourceTick;
        lastMovementGeneration=sampled.worldGeneration;
        lastForward=sampled.forward;
        lastStrafe=sampled.strafe;
        return true;
    }

    private static boolean sampleOriginalSprintBindingOwner() {
        if(!sprintBindingReadOnly)return true;
        if(!movementReadOnly || port==null || ownedScreen==null ||
           nativeOwnerProbe==null || !port.actionSourceFor(ownedScreen)) {
            ++sprintBindingRefusals;
            return false;
        }
        final long[] source=nativeOwnerProbe.ownerSnapshot();
        if(source==null || source.length!=8 || source[0]<=0 ||
           source[1]<=0 || source[2]!=1 || source[5]!=0 ||
           source[6]!=0 || source[7]!=1 ||
           lastMovementTick!=source[0] ||
           lastMovementGeneration!=source[1]) {
            ++sprintBindingRefusals;
            return false;
        }
        final OriginalVanillaSprintKeyReader.Snapshot sampled=
            port.readSprintKeyBinding(
                ownedScreen,source[0],source[1]);
        if(sampled==null || !sampled.sprintBindingKnown ||
           sampled.itemUseKnown ||
           sampled.sourceTick!=source[0] ||
           sampled.worldGeneration!=source[1]) {
            ++sprintBindingRefusals;
            return false;
        }
        ++sprintBindingSamples;
        lastKeySource=sampled;
        lastSprintKeyTick=sampled.sourceTick;
        lastSprintKeyGeneration=sampled.worldGeneration;
        lastSprintKeyPressed=sampled.pressed;
        return true;
    }

    private static boolean sampleOriginalItemUseOwner() {
        if(!itemUseReadOnly)return true;
        if(!sprintBindingReadOnly || !movementReadOnly ||
           port==null || ownedScreen==null || nativeOwnerProbe==null ||
           !port.actionSourceFor(ownedScreen)) {
            ++itemUseRefusals;
            return false;
        }
        final long[] source=nativeOwnerProbe.ownerSnapshot();
        if(source==null || source.length!=8 || source[0]<=0 ||
           source[1]<=0 || source[2]!=1 || source[5]!=0 ||
           source[6]!=0 || source[7]!=1 ||
           lastMovementTick!=source[0] ||
           lastMovementGeneration!=source[1] ||
           lastSprintKeyTick!=source[0] ||
           lastSprintKeyGeneration!=source[1]) {
            ++itemUseRefusals;
            return false;
        }
        final OriginalVanillaItemUseReader.Snapshot sampled=
            port.readOriginalItemUse(
                ownedScreen,source[0],source[1]);
        if(sampled==null || !sampled.itemUseKnown ||
           sampled.physicalInputOwned || sampled.moduleEnabled ||
           sampled.sourceTick!=source[0] ||
           sampled.worldGeneration!=source[1]) {
            ++itemUseRefusals;
            return false;
        }
        ++itemUseSamples;
        lastItemSource=sampled;
        lastItemUseTick=sampled.sourceTick;
        lastItemUseGeneration=sampled.worldGeneration;
        lastUsingItem=sampled.usingItem;
        return true;
    }

    private static boolean sampleOriginalNativeTriple() {
        if(!nativeSourceTripleReadOnly)return true;
        if(!movementReadOnly || !sprintBindingReadOnly ||
           !itemUseReadOnly || port==null || ownedScreen==null ||
           nativeOwnerProbe==null || !port.actionSourceFor(ownedScreen) ||
           lastMovementSource==null || lastKeySource==null ||
           lastItemSource==null) {
            ++sourceTripleRefusals;
            return false;
        }
        final long[] source=nativeOwnerProbe.ownerSnapshot();
        final long handle=nativeOwnerProbe.nativeHandleForReadOnlyPaint();
        if(source==null || handle<=0) {
            ++sourceTripleRefusals;
            return false;
        }
        if(sourceTripleHandoff==null)
            sourceTripleHandoff=new OriginalVanillaSprintSourceHandoff();
        final OriginalVanillaSprintSourceHandoff.Receipt result=
            sourceTripleHandoff.submit(
                RendererWglEvidence.originalSprintSourceTransport(),
                handle,source,lastMovementSource,lastKeySource,lastItemSource);
        if(result==null) {
            ++sourceTripleRefusals;
            return false;
        }
        ++sourceTripleAccepted;
        lastTripleTick=result.tick;
        lastTripleGeneration=result.generation;
        lastNativeTripleReceipt=result;
        return true;
    }

    /**
     * R1294: invoke the EXISTING first-party R211 JNI controller from
     * the R504 game callback after its own GUI has been closed.
     * Both requested module bits remain ZERO; nothing modifies gameplay.
     * Read the exact original pr.bn input before AND after native policy.
     */
    private static boolean reviewNativeZeroMaskAfterClose(
            Object[] sourceEpochBeforeClose) {
        if(!nativeZeroMaskCloseReview || nativeZeroMaskAttempts!=0 ||
           nativeZeroMaskHandle!=0L || admittedGame==null)
            return false;
        ++nativeZeroMaskAttempts;
        try {
            final OriginalVanillaJumpTicks189Port source=
                OriginalVanillaJumpTicks189Port.bind(
                    admittedGame,admittedGame.getClassLoader());
            // Compare against the ORIGINAL GUI epoch before opening JNI,
            // not merely against any later same-type world/player.
            if(!source.matchesPreCloseEpoch(sourceEpochBeforeClose))
                return false;
            final int before=source.nativeCooldown();
            nativeZeroMaskHandle=InstrumentationProbe.r1270OriginalOwnerOpen();
            if(nativeZeroMaskHandle<=0L) {
                nativeZeroMaskHandle=0L;
                return false;
            }
            nativeZeroMaskClosed=false;
            final long[] receipt=InstrumentationProbe.r1270OriginalOwnerTick(
                nativeZeroMaskHandle,1L,0,before,0.0F,false,false);
            if(receipt==null || receipt.length!=5 ||
               receipt[0]!=1L || receipt[1]!=0L ||
               receipt[2]!=0L || receipt[3]!=0L || receipt[4]!=1L)
                return false;
            // Another authenticated game-field/epoch read follows the
            // native read-only policy proposal, before post-effect ACK.
            final int after=source.nativeCooldown();
            if(after!=before)return false;
            nativeZeroMaskAcked=
                InstrumentationProbe.r1270OriginalOwnerPostEffect(
                    nativeZeroMaskHandle,1L,0,after,
                    false,false,false,false);
            if(nativeZeroMaskAcked) {
                nativeZeroMaskConfirmedTicks=1;
                if(nativeZeroMaskSustained)nativeZeroMaskSource=source;
            }
            return nativeZeroMaskAcked;
        }catch(Throwable failure){return false;}
    }

    /**
     * R1295: after the original GuiScreen has been retired, the SAME
     * source ave.s()V owner retains one bounded, read-only R211 session.
     * Each proposal rechecks the exact original player/world and empty
     * screen before and after the JNI policy receipt. No key/mouse input
     * or gameplay mutation is admitted by this phase.
     */
    private static void advanceNativePostCloseOnOwner() {
        try {
            if(!nativeZeroMaskSustained || !postCloseNativeActive ||
               port==null || !port.retired() ||
               nativeZeroMaskSource==null ||
               nativeZeroMaskHandle<=0L || nativeZeroMaskClosed ||
               nativeZeroMaskConfirmedTicks<1 ||
               nativeZeroMaskConfirmedTicks>=ZERO_MASK_POST_CLOSE_TICKS)
                throw new IllegalStateException("R1295 invalid native owner lease");
            final int before=nativeZeroMaskSource.nativeCooldown();
            final long sequence=(long)nativeZeroMaskConfirmedTicks+1L;
            final long[] receipt=InstrumentationProbe.r1270OriginalOwnerTick(
                nativeZeroMaskHandle,sequence,0,before,0.0F,false,false);
            if(receipt==null || receipt.length!=5 ||
               receipt[0]!=sequence || receipt[1]!=0L ||
               receipt[2]!=0L || receipt[3]!=0L || receipt[4]!=1L)
                throw new IllegalStateException("R1295 native zero-mask receipt denied");
            final int after=nativeZeroMaskSource.nativeCooldown();
            if(after!=before ||
               !InstrumentationProbe.r1270OriginalOwnerPostEffect(
                   nativeZeroMaskHandle,sequence,0,after,
                   false,false,false,false))
                throw new IllegalStateException("R1295 post-effect refused");
            ++nativeZeroMaskConfirmedTicks;
            if(nativeZeroMaskConfirmedTicks==ZERO_MASK_POST_CLOSE_TICKS) {
                postCloseNativeActive=false;
                finish(true);
            }
        }catch(Throwable failure) {
            postCloseNativeActive=false;
            ++nativeZeroMaskRefusals;
            refused=true;
            finish(false);
        }
    }

    /**
     * R1296: callback candidate id is sampled BEFORE closeOwned()
     * revokes the first-party GUI lease, and only on the exact owner
     * thread. No candidate object is retained across GUI teardown.
     */
    private static long currentSourceCandidateIdBeforeClose() {
        return sourceGuiCandidateJoinReadOnly && port!=null &&
               ownedScreen!=null ?
            OriginalVanillaGuiEventBridge
                .currentFrameBoundCallbackCandidateId(
                    port,ownedScreen):0L;
    }
    private static void reviewCloseOnOwner(
            boolean sameEpoch,long candidateId,
            Object[] sourceEpochBeforeClose) {
        if(sameEpoch)++sameEpochCloseReviews;
        if(!nativeZeroMaskCloseReview)return;
        if(sourceGuiCandidateJoinReadOnly &&
           (candidateId<=0L || candidateId!=lastTickCandidateId ||
            ownerTickCandidates<1)) {
            ++sourceGuiCandidateJoinRefusals;
            ++nativeZeroMaskRefusals;
            refused=true;
            return;
        }
        if(!sameEpoch ||
           !reviewNativeZeroMaskAfterClose(sourceEpochBeforeClose)) {
            ++nativeZeroMaskRefusals;
            refused=true;
        }else if(sourceGuiCandidateJoinReadOnly) {
            // Primitive provenance summary only. The native policy
            // always receives ZERO module bits and NO candidate token.
            sourceGuiJoinedCandidateId=candidateId;
        }
    }

    private static void finish(boolean successfullyClosed) {
        // A no-op original displayGuiScreen(null) can leave our exact
        // GuiScreen current. R489 explicitly retains its owner-side
        // cleanup lease; retiring the trial here would strand the screen
        // while leaving the source hook effectively inert. Retry CLOSE
        // only on later original ticks, without any further GUI input,
        // native observation, or module operation.
        if(port!=null && !port.retired()) {
            refused=true;
            ownerStopRequested=true;
            return;
        }
        // Never retire the only source hook while a native R211 registry
        // handle remains. On close uncertainty keep the original callback
        // alive for owner-thread retries; the supervisor has no authority.
        if(nativeZeroMaskHandle!=0L && !nativeZeroMaskClosed) {
            try {
                nativeZeroMaskClosed=
                    InstrumentationProbe.r1270OriginalOwnerClose(
                        nativeZeroMaskHandle);
            }catch(Throwable failure){nativeZeroMaskClosed=false;}
            if(!nativeZeroMaskClosed) {
                refused=true;
                ownerStopRequested=true;
                return;
            }
            nativeZeroMaskHandle=0L;
            if(nativeZeroMaskAcked && !refused &&
               (!nativeZeroMaskSustained ||
                nativeZeroMaskConfirmedTicks==ZERO_MASK_POST_CLOSE_TICKS))
                ++nativeZeroMaskAccepted;
        }
        nativeZeroMaskSource=null;
        postCloseNativeActive=false;
        if(sourceTripleHandoff!=null) {
            sourceTripleHandoff.retire();
            sourceTripleHandoff=null;
        }
        lastMovementSource=null;
        lastKeySource=null;
        lastItemSource=null;
        lastNativeTripleReceipt=null;
        // Close only on the source game owner. The R513 native context
        // is never destroyed from the supervisor or render worker.
        if(nativeOwnerProbe!=null) {
            nativeOwnerAcceptedTicks=nativeOwnerProbe.acceptedTicks();
            nativeOwnerClosedOnGameThread=nativeOwnerProbe.closeOnOwner();
            if(!nativeOwnerClosedOnGameThread) {
                refused=true;
                // Unconfirmed native cleanup retains its admission gate.
                // Never drop the opaque handle or retry on a supervisor.
            } else nativeOwnerProbe=null;
        }
        // A newer vanilla screen may have replaced ours. In that case
        // closeOwned() intentionally returns false while RETIRING the
        // first-party lease; preserving the successor is a clean close.
        closedOnOwner=successfullyClosed ||
            (port!=null && port.retired());
        active=false;
        completed.countDown();
    }

    /**
     * R504 source tick callback. It is invoked on the exact original ave.s
     * owner thread after verified retransformation. No callbacks are ever
     * delivered on a timer/supervisor thread.
     */
    public static void onOriginalTick() {
        if(!active)return;
        try {
            if(ownerThread==null)ownerThread=Thread.currentThread();
            if(ownerThread!=Thread.currentThread()) {
                // A foreign callback cannot retire the game's only valid
                // source hook while its native owner is still open.
                refused=true;
                requestOwnerStop();
                return;
            }
            if(ownerStopRequested) {
                // Proper source owner closes before processing more input,
                // frames or JNI observations; preserve vanilla successors.
                boolean clean=true;
                if(port!=null) {
                    if(port.ownsScreen())
                        clean=port.closeOwned() && port.retired();
                    else {
                        port.closeOwned();
                        clean=port.retired();
                    }
                }
                finish(clean);
                return;
            }
            if(++ticks>MAX_TICKS) {
                if(port!=null && port.ownsScreen()) {
                    finish(port.closeOwned() && port.retired());
                } else finish(true);
                return;
            }
            // R1295 no new GUI, no second hook. A stop request above
            // always precedes any further policy observation.
            if(postCloseNativeActive) {
                advanceNativePostCloseOnOwner();
                return;
            }
            if(!started) {
                // Screen and game are the already authenticated same-loader
                // originals; there is no separate GUI input hook.
                final Object candidate=admittedScreen.newInstance();
                final OriginalVanillaScreenOwnerPort proposed=
                    OriginalVanillaScreenOwnerPort.bind(
                        admittedGame,admittedGame.getClassLoader(),admittedScreen);
                // The original game may be on main menu, inventory or
                // switching dimensions. Refuse without replacing its GUI.
                if(!proposed.open(candidate)) {
                    if(proposed.ownsScreen()) {
                        port=proposed;
                        finish(port.closeOwned() && port.retired());
                    }
                    // If the game isn't in world yet, try only a finite
                    // number of ticks. Avoid repeatedly constructing a
                    // class instance or replacing other GUI screens.
                    return;
                }
                started=true;
                port=proposed;
                ownedScreen=candidate;
                if(!OriginalVanillaGuiEventBridge.begin(port)) {
                    finish(port.closeOwned() && port.retired());
                    return;
                }
                if(wglReader!=null &&
                   !OriginalVanillaGuiWglFrameEvidence.begin(
                        port,ownedScreen,wglReader,gl11Painter)) {
                    refused=true;
                    finish(port.closeOwned() && port.retired());
                    return;
                }
                if(nativeOwnerReadOnly) {
                    if(nativeOwnerProbe==null)
                        nativeOwnerProbe=OriginalVanillaGuiNativeOwnerProbe
                            .production(admittedGame);
                    if(!nativeOwnerProbe.onOwnerTick(
                            port.actionSourceFor(ownedScreen)) ||
                       !port.actionSourceFor(ownedScreen)) {
                        refused=true;
                        finish(port.closeOwned() && port.retired());
                        return;
                    }
                    nativeOwnerAcceptedTicks=nativeOwnerProbe.acceptedTicks();
                }
                if(!sampleOriginalMovementOwner() ||
                   !sampleOriginalSprintBindingOwner() ||
                   !sampleOriginalItemUseOwner() ||
                   !sampleOriginalNativeTriple()) {
                    refused=true;
                    finish(port.closeOwned() && port.retired());
                    return;
                }
                System.out.println("R504_ORIGINAL_GAME_OWNER_GUI_MOUNTED "+
                    "gameThread=1 sameLoader=1 customScreen=r503"+
                    " gl11Preview="+(gl11Painter!=null)+
                    " nativeModuleRequests=0");
                return;
            }
            ++openTicks;
            if(port==null) {
                refused=true;
                finish(false);
                return;
            }
            if(!port.ownsScreen()) {
                // A later original screen (e.g. inventory/ESC) wins. Never
                // replace it, and treat our own input lease as retired.
                port.closeOwned();
                finish(port.retired());
                return;
            }
            // ESC has priority over the 6-tick expiry, but still only
            // on the source-admitted original Minecraft owner thread.
            // If vanilla super already replaced the screen, the
            // !ownsScreen() branch above preserves its successor.
            if(OriginalVanillaGuiEventBridge.consumeEscape(
                    port,ownedScreen)) {
                final OriginalVanillaGuiEventBridge.Receipt receipt=
                    OriginalVanillaGuiEventBridge.snapshot();
                if(receipt!=null)callbackEvents=receipt.accepted;
                ++earlyEscapeClosures;
                // The verified GUI-free source check and vanilla close run
                // together inside THIS original ave.s()V owner callback.
                // Neither a click receipt nor a native gameplay ACK follows.
                final long sourceCandidateId=
                    currentSourceCandidateIdBeforeClose();
                final Object[] sourceEpochBeforeClose=
                    nativeZeroMaskCloseReview?
                    port.sourceEpochForNativeReview(ownedScreen):null;
                reviewCloseOnOwner(
                    port.closeWithSameEpochReview(),sourceCandidateId,
                    sourceEpochBeforeClose);
                if(nativeZeroMaskSustained && nativeZeroMaskAcked &&
                   port.retired() && !refused) {
                    postCloseNativeActive=true;
                    return;
                }
                finish(port.retired());
                return;
            }
            if(!port.actionSourceValid() || openTicks>=OPEN_TICKS) {
                final OriginalVanillaGuiEventBridge.Receipt receipt=
                    OriginalVanillaGuiEventBridge.snapshot();
                if(receipt!=null)callbackEvents=receipt.accepted;
                // A stale world is still cleaned up by this method, but
                // never produces a positive source-handoff review.
                final long sourceCandidateId=
                    currentSourceCandidateIdBeforeClose();
                final Object[] sourceEpochBeforeClose=
                    nativeZeroMaskCloseReview?
                    port.sourceEpochForNativeReview(ownedScreen):null;
                reviewCloseOnOwner(
                    port.closeWithSameEpochReview(),sourceCandidateId,
                    sourceEpochBeforeClose);
                if(nativeZeroMaskSustained && nativeZeroMaskAcked &&
                   port.retired() && !refused) {
                    postCloseNativeActive=true;
                    return;
                }
                finish(port.retired());
                return;
            }
            if(nativeOwnerReadOnly) {
                if(nativeOwnerProbe==null ||
                   !nativeOwnerProbe.onOwnerTick(
                       port.actionSourceFor(ownedScreen)) ||
                   !port.actionSourceFor(ownedScreen)) {
                    refused=true;
                    finish(port.closeOwned() && port.retired());
                    return;
                }
                nativeOwnerAcceptedTicks=nativeOwnerProbe.acceptedTicks();
            }
            if(!sampleOriginalMovementOwner() ||
               !sampleOriginalSprintBindingOwner() ||
               !sampleOriginalItemUseOwner() ||
               !sampleOriginalNativeTriple()) {
                refused=true;
                finish(port.closeOwned() && port.retired());
                return;
            }
            // R506: only the already-admitted SAME game tick may drain
            // the generated GuiScreen's latest released mouse candidate.
            // Escape, replacement GUI, world/player change and expiry
            // all take precedence. One consumed candidate is NOT a
            // painted menu hit or an action request.
            final OriginalVanillaGuiEventBridge.Candidate candidate=
                OriginalVanillaGuiEventBridge.takeFrameBoundCandidate(
                    port,ownedScreen);
            if(candidate!=null) {
                if(candidate.id<=lastTickCandidateId ||
                   candidate.button<0 || candidate.button>7) {
                    refused=true;
                    finish(port.closeOwned() && port.retired());
                    return;
                }
                lastTickCandidateId=candidate.id;
                lastTickFrameSequence=candidate.releaseFrameSequence;
                lastTickGuiWidth=candidate.guiWidth;
                lastTickGuiHeight=candidate.guiHeight;
                lastTickButton=candidate.button;
                ++ownerTickCandidates;
                // R510: real paint matched only as a diagnostic.
                // No menu hit-testing, gameplay actions or module ACK.
                if(wglReader!=null) {
                    final boolean matched=gl11Painter==null?
                        OriginalVanillaGuiWglFrameEvidence.matchesCandidate(
                            port,ownedScreen,candidate):
                        OriginalVanillaGuiWglFrameEvidence.matchesPaintedCandidate(
                            port,ownedScreen,candidate);
                    if(matched)++wglMatchedClicks;
                    else ++wglRefusedClicks;
                    if(gl11Painter!=null) {
                        if(matched)++gl11MatchedClicks;
                        else ++gl11RefusedClicks;
                    }
                    if(gl11Painter instanceof
                            OriginalVanillaGuiWglFrameEvidence.RowPainter) {
                        final int row=matched?
                            OriginalVanillaGuiWglFrameEvidence
                                .paintedRowForConsumedCandidate(
                                    port,ownedScreen,candidate):-1;
                        if(row>=0) {
                            ++paintedRowHits;
                            lastPaintedRow=row;
                        } else ++paintedRowMisses;
                    }
                    if(gl11Painter instanceof
                            OriginalVanillaGuiWglFrameEvidence.TogglePainter) {
                        final int toggle=matched?
                            OriginalVanillaGuiWglFrameEvidence
                                .paintedPreviewToggleForConsumedCandidate(
                                    port,ownedScreen,candidate):-1;
                        if(toggle>=0) {
                            ++previewSwitchHits;
                            lastPreviewSwitch=toggle;
                        } else ++previewSwitchMisses;
                        // R516: only after R512 classified the exact
                        // source-owned Sprint switch from an actual
                        // GL11-painted frame may the existing disabled
                        // owner consume a one-shot intent receipt.
                        if(sprintInputIntentReadOnly && matched &&
                           toggle==25) {
                            final long[] intent=
                                OriginalVanillaGuiWglFrameEvidence
                                    .consumeNativeSprintIntent(
                                        port,ownedScreen,candidate);
                            if(intent!=null) {
                                ++nativeIntentAccepted;
                                nativeIntentLastCandidate=
                                    sprintOwnerRequestReview?intent[2]:intent[1];
                                if(sprintOwnerRequestReview &&
                                   ((sprintSourceJoinReadOnly &&
                                     intent.length==18 && intent[17]==1 &&
                                     intent[11]==1 && intent[12]==0 &&
                                     intent[13]==0 && intent[14]==0 &&
                                     intent[15]==0 && intent[16]==0) ||
                                    (!sprintSourceJoinReadOnly &&
                                     intent.length==11 && intent[10]==1 &&
                                     intent[7]==0 && intent[8]==0 &&
                                     intent[9]==0))) {
                                    ++ownerRequestDenials;
                                    lastOwnerRequestId=intent[1];
                                }
                            } else ++nativeIntentRejected;
                        }
                        // NO local MenuState change and NO native
                        // module owner action: only source diagnostics.
                    }
                }
            }
        } catch(Throwable failure) {
            refused=true;
            // Do not complete a trial while its screen may still be
            // current. Retain the agent gate on uncertain cleanup.
            boolean safe=port==null || !port.ownsScreen();
            if(!safe) {
                try {safe=port.closeOwned() && port.retired();}
                catch(Throwable secondary){safe=false;}
            }
            finish(safe);
            System.err.println("R504_ORIGINAL_GUI_OWNER_REFUSED "+
                failure.getClass().getSimpleName());
        }
    }

    private static byte[] weave(byte[] raw,String owner,String method) {
        if(raw==null || raw.length<32 || raw.length>1000000)
            throw new IllegalArgumentException("Invalid R504 source method");
        ClassReader original=new ClassReader(raw);
        if(!owner.equals(original.getClassName()))
            throw new IllegalArgumentException("Unknown R504 game owner");
        final AtomicInteger matched=new AtomicInteger();
        final AtomicInteger existing=new AtomicInteger();
        ClassWriter writer=new ClassWriter(original,ClassWriter.COMPUTE_MAXS);
        original.accept(new ClassVisitor(ASM5,writer) {
            @Override public MethodVisitor visitMethod(int flags,String name,
                    String descriptor,String signature,String[] exceptions) {
                final MethodVisitor downstream=
                    super.visitMethod(flags,name,descriptor,signature,exceptions);
                final boolean chosen=method.equals(name)&&"()V".equals(descriptor);
                if(chosen){
                    if((flags&ACC_STATIC)!=0 || (flags&(ACC_NATIVE|ACC_ABSTRACT))!=0)
                        throw new IllegalArgumentException(
                            "Unsupported original game input method");
                    matched.incrementAndGet();
                }
                return new MethodVisitor(ASM5,downstream) {
                    @Override public void visitMethodInsn(int opcode,String type,
                            String name,String desc,boolean itf) {
                        if("dev/slinkywinky/instrument/OriginalVanillaGuiMountedTrial"
                            .equals(type) && "onOriginalTick".equals(name))
                            existing.incrementAndGet();
                        super.visitMethodInsn(opcode,type,name,desc,itf);
                    }
                    @Override public void visitCode() {
                        super.visitCode();
                        if(chosen)super.visitMethodInsn(
                            INVOKESTATIC,
                            "dev/slinkywinky/instrument/OriginalVanillaGuiMountedTrial",
                            "onOriginalTick","()V",false);
                    }
                };
            }
        },0);
        if(matched.get()!=1 || existing.get()!=0)
            throw new IllegalArgumentException(
                "Missing, duplicate or already transformed original tick");
        return writer.toByteArray();
    }
    static byte[] fixtureWeave(byte[] raw) {
        return weave(raw,"r504Game","tick");
    }

    private static boolean restore(Instrumentation inst,Class<?> game) {
        final AtomicInteger observed=new AtomicInteger();
        final AtomicInteger equivalent=new AtomicInteger();
        ClassFileTransformer inspector=new ClassFileTransformer() {
            @Override public byte[] transform(ClassLoader loader,String name,
                    Class<?> type,ProtectionDomain domain,byte[] current){
                if(type==game) {
                    observed.incrementAndGet();
                    try {
                        RendererLivePreflight.checkPinnedRuntimeInput(
                            game,current);
                        equivalent.incrementAndGet();
                    } catch(Exception failure) {
                        System.err.println(
                            "R504_ORIGINAL_TICK_RESTORE_SOURCE_MISMATCH");
                    }
                }
                return null;
            }
        };
        boolean registered=false,removed=false;
        try {
            inst.addTransformer(inspector,true);
            registered=true;
            inst.retransformClasses(game);
        } catch(Throwable error) {
            System.err.println("R504_ORIGINAL_TICK_RESTORE_FAILED");
        } finally {
            if(registered) {
                try {removed=inst.removeTransformer(inspector);}
                catch(Throwable failure){removed=false;}
            }
        }
        return registered && removed &&
               observed.get()==1 && equivalent.get()==1;
    }

    public static void start(final Instrumentation inst)throws Exception {
        start(inst,null,false,false);
    }

    static void start(final Instrumentation inst,
                      String nativeWglDll)throws Exception {
        start(inst,nativeWglDll,false,false);
    }

    static void start(final Instrumentation inst,
                      String nativeWglDll,boolean paintGl11)throws Exception {
        start(inst,nativeWglDll,paintGl11,false);
    }

    static void start(final Instrumentation inst,
                      String nativeWglDll,boolean paintGl11,
                      boolean paintedRows)throws Exception {
        start(inst,nativeWglDll,paintGl11,paintedRows,false);
    }

    static void start(final Instrumentation inst,
                      String nativeWglDll,boolean paintGl11,
                      boolean paintedRows,boolean paintedToggles)throws Exception {
        start(inst,nativeWglDll,paintGl11,paintedRows,paintedToggles,false);
    }

    static void start(final Instrumentation inst,
                      String nativeWglDll,boolean paintGl11,
                      boolean paintedRows,boolean paintedToggles,
                      boolean originalNativeOwnerReadOnly)throws Exception {
        start(inst,nativeWglDll,paintGl11,paintedRows,paintedToggles,
              originalNativeOwnerReadOnly,false);
    }

    static void start(final Instrumentation inst,
                      String nativeWglDll,boolean paintGl11,
                      boolean paintedRows,boolean paintedToggles,
                      boolean originalNativeOwnerReadOnly,
                      boolean joinOwnerToGl11Frame)throws Exception {
        start(inst,nativeWglDll,paintGl11,paintedRows,paintedToggles,
              originalNativeOwnerReadOnly,joinOwnerToGl11Frame,false);
    }

    static void start(final Instrumentation inst,
                      String nativeWglDll,boolean paintGl11,
                      boolean paintedRows,boolean paintedToggles,
                      boolean originalNativeOwnerReadOnly,
                      boolean joinOwnerToGl11Frame,
                      boolean readOnlySprintOnRow)throws Exception {
        start(inst,nativeWglDll,paintGl11,paintedRows,paintedToggles,
              originalNativeOwnerReadOnly,joinOwnerToGl11Frame,
              readOnlySprintOnRow,false);
    }

    static void start(final Instrumentation inst,
                      String nativeWglDll,boolean paintGl11,
                      boolean paintedRows,boolean paintedToggles,
                      boolean originalNativeOwnerReadOnly,
                      boolean joinOwnerToGl11Frame,
                      boolean readOnlySprintOnRow,
                      boolean validateInputIntent)throws Exception {
        start(inst,nativeWglDll,paintGl11,paintedRows,paintedToggles,
              originalNativeOwnerReadOnly,joinOwnerToGl11Frame,
              readOnlySprintOnRow,validateInputIntent,false);
    }

    static void start(final Instrumentation inst,
                      String nativeWglDll,boolean paintGl11,
                      boolean paintedRows,boolean paintedToggles,
                      boolean originalNativeOwnerReadOnly,
                      boolean joinOwnerToGl11Frame,
                      boolean readOnlySprintOnRow,
                      boolean validateInputIntent,
                      boolean reviewOriginalOwnerRequest)throws Exception {
        start(inst,nativeWglDll,paintGl11,paintedRows,paintedToggles,
              originalNativeOwnerReadOnly,joinOwnerToGl11Frame,
              readOnlySprintOnRow,validateInputIntent,
              reviewOriginalOwnerRequest,false);
    }

    static void start(final Instrumentation inst,
                      String nativeWglDll,boolean paintGl11,
                      boolean paintedRows,boolean paintedToggles,
                      boolean originalNativeOwnerReadOnly,
                      boolean joinOwnerToGl11Frame,
                      boolean readOnlySprintOnRow,
                      boolean validateInputIntent,
                      boolean reviewOriginalOwnerRequest,
                      boolean readOriginalMovement)throws Exception {
        start(inst,nativeWglDll,paintGl11,paintedRows,paintedToggles,
              originalNativeOwnerReadOnly,joinOwnerToGl11Frame,
              readOnlySprintOnRow,validateInputIntent,
              reviewOriginalOwnerRequest,readOriginalMovement,false);
    }

    static void start(final Instrumentation inst,
                      String nativeWglDll,boolean paintGl11,
                      boolean paintedRows,boolean paintedToggles,
                      boolean originalNativeOwnerReadOnly,
                      boolean joinOwnerToGl11Frame,
                      boolean readOnlySprintOnRow,
                      boolean validateInputIntent,
                      boolean reviewOriginalOwnerRequest,
                      boolean readOriginalMovement,
                      boolean readOriginalSprintKey)throws Exception {
        start(inst,nativeWglDll,paintGl11,paintedRows,paintedToggles,
              originalNativeOwnerReadOnly,joinOwnerToGl11Frame,
              readOnlySprintOnRow,validateInputIntent,
              reviewOriginalOwnerRequest,readOriginalMovement,
              readOriginalSprintKey,false);
    }

    static void start(final Instrumentation inst,
                      String nativeWglDll,boolean paintGl11,
                      boolean paintedRows,boolean paintedToggles,
                      boolean originalNativeOwnerReadOnly,
                      boolean joinOwnerToGl11Frame,
                      boolean readOnlySprintOnRow,
                      boolean validateInputIntent,
                      boolean reviewOriginalOwnerRequest,
                      boolean readOriginalMovement,
                      boolean readOriginalSprintKey,
                      boolean readOriginalItemUse)throws Exception {
        start(inst,nativeWglDll,paintGl11,paintedRows,paintedToggles,
              originalNativeOwnerReadOnly,joinOwnerToGl11Frame,
              readOnlySprintOnRow,validateInputIntent,
              reviewOriginalOwnerRequest,readOriginalMovement,
              readOriginalSprintKey,readOriginalItemUse,false);
    }

    static void start(final Instrumentation inst,
                      String nativeWglDll,boolean paintGl11,
                      boolean paintedRows,boolean paintedToggles,
                      boolean originalNativeOwnerReadOnly,
                      boolean joinOwnerToGl11Frame,
                      boolean readOnlySprintOnRow,
                      boolean validateInputIntent,
                      boolean reviewOriginalOwnerRequest,
                      boolean readOriginalMovement,
                      boolean readOriginalSprintKey,
                      boolean readOriginalItemUse,
                      boolean readNativeSourceTriple)throws Exception {
        // R521: data-only JNI handoff after three original source readers
        // all matched the same native owner tick. No Sprint activation.
        // R520 original EntityPlayer item-use phase, read only,
        // never a fabricated game-input owner or native Sprint ACK.
        // R519 source authenticates in-game keybinding memory only.
        // This is NOT physical keyboard ownership or item use.
        // R518 reads ACTUAL vanilla player movement input, not a
        // synthetic UI switch or a native Sprint activation.
        // R517 actual native Sprint owner reviews a request and
        // explicitly refuses unsupported live game inputs; no ACK.
        // R516 captures original GUI left-mouse input as an INTENT,
        // never as a module request, action or native ACK.
        // R515 paints native source Sprint state ONLY on the actual
        // visible Sprint module row in an isolated Move-tab snapshot.
        // This is NOT a native control or a gameplay activation.
        // R514 adds one true native-disabled Sprint owner state to
        // exactly one preview GL11-painted frame, without actions.
        // R513 samples the original Minecraft tick into the existing
        // disabled R467 Sprint module manager; no module requests.
        // R512 preview switches require the same actual native GL11
        // row paint. No module manager is attached by this mode.
        // R511 gets bounded rows only through the existing native GL11
        // paint. R504 remains JNI-free; R509 remains passive; R510 is
        // the earlier bounded paint with no row data.
        // R1294 consent MUST be checked before admitting classes or
        // defining a first-party GuiScreen in the target classloader.
        final String sustainedSetting=System.getenv(
            "SLINKYWINKY_R1295_NATIVE_POST_CLOSE_TICKS");
        if(sustainedSetting!=null &&
           (!"5".equals(sustainedSetting) ||
            !"1".equals(System.getenv(
                "SLINKYWINKY_R1294_NATIVE_POST_CLOSE_POLICY_READONLY")) ||
            !readNativeSourceTriple))
            throw new IllegalArgumentException(
                "R1295 requires bounded five-tick R1294 native source review");
        final String candidateJoinSetting=System.getenv(
            "SLINKYWINKY_R1296_SOURCE_GUI_CANDIDATE_JOIN_READONLY");
        if(candidateJoinSetting!=null &&
           (!"1".equals(candidateJoinSetting) ||
            !"5".equals(sustainedSetting) ||
            !"1".equals(System.getenv(
                "SLINKYWINKY_R1294_NATIVE_POST_CLOSE_POLICY_READONLY")) ||
            !readNativeSourceTriple))
            throw new IllegalArgumentException(
                "R1296 requires exact original GUI source and bounded native zero-mask review");
        if("1".equals(System.getenv(
                "SLINKYWINKY_R1294_NATIVE_POST_CLOSE_POLICY_READONLY")) &&
           (!readNativeSourceTriple ||
            !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_CONTROLLER_NATIVE")) ||
            !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_NO_JUMP_SOURCE"))))
            throw new IllegalArgumentException(
                "R1294 requires separate original source and native policy consents");
        if("1".equals(candidateJoinSetting)) {
            // R527 has a separately SHA-pinned, passive, two-class
            // original Mouse.next()/axu.k() loaded-bytecode audit.
            // Perform it BEFORE this mode defines the first-party GUI
            // or weaves the admitted ave.s()V owner.
            OriginalMouseLoadedPollingPreflight.run(inst);
        }
        Class<?> originalGui=
            OriginalGuiLoadedClassPreflight.admitGui(inst,true);
        ClassLoader gameLoader=originalGui.getClassLoader();
        Class<?> game=Class.forName("ave",false,gameLoader);
        InstrumentationProbe.verifyCallbackVisibility(game);
        Class<?> firstParty=
            OriginalVanillaGuiSubclassInstaller.defineAfterAdmission(
                originalGui,game);
        if(!inst.isModifiableClass(game))
            throw new IllegalStateException("R504 original tick not modifiable");
        if("1".equals(System.getenv("SLINKYWINKY_R523_SOURCE_MATCHED_DENIAL")) &&
           !readNativeSourceTriple)
            throw new IllegalArgumentException(
                "R523 source-matched denial requires R521 triple and R517");
        if(readNativeSourceTriple && !readOriginalItemUse)
            throw new IllegalArgumentException(
                "R521 native read-only triple requires R520 original item-use");
        if(readOriginalItemUse && !readOriginalSprintKey)
            throw new IllegalArgumentException(
                "R520 item-use audit requires real R519 Sprint key source");
        if(readOriginalSprintKey && !readOriginalMovement)
            throw new IllegalArgumentException(
                "R519 keybinding audit requires real R518 movement input");
        if(readOriginalMovement && !reviewOriginalOwnerRequest)
            throw new IllegalArgumentException(
                "R518 movement audit requires real R517 owner review");
        if(reviewOriginalOwnerRequest && !validateInputIntent)
            throw new IllegalArgumentException(
                "R517 native owner request requires R516 verified intent");
        if(validateInputIntent && !readOnlySprintOnRow)
            throw new IllegalArgumentException(
                "R516 requires authenticated R515 Sprint row");
        if(readOnlySprintOnRow && !joinOwnerToGl11Frame)
            throw new IllegalArgumentException(
                "R515 Sprint row requires authenticated R514 GL11 owner");
        if(joinOwnerToGl11Frame && !originalNativeOwnerReadOnly)
            throw new IllegalArgumentException(
                "R514 painted owner requires real R513 native observer");
        if(originalNativeOwnerReadOnly && !paintedToggles)
            throw new IllegalArgumentException(
                "R513 source owner requires R512 native-painted switches");
        if(paintedToggles && (!paintGl11 || !paintedRows))
            throw new IllegalArgumentException(
                "R512 switch receipt needs authenticated GL11 rows");
        if(paintedRows && !paintGl11)
            throw new IllegalArgumentException(
                "R511 painted rows require actual GL11 painting");
        if(paintGl11 && nativeWglDll==null)
            throw new IllegalArgumentException("R510/R511 exact GL11 DLL missing");
        if(nativeWglDll!=null) {
            if(nativeWglDll.isEmpty())
                throw new IllegalArgumentException("R509/R510 WGL DLL missing");
            wglReader=OriginalVanillaGuiWglFrameEvidence.nativeReader(
                nativeWglDll);
            gl11Painter=reviewOriginalOwnerRequest?
                (readNativeSourceTriple &&
                 "1".equals(System.getenv("SLINKYWINKY_R523_SOURCE_MATCHED_DENIAL"))?
                    OriginalVanillaGuiWglFrameEvidence
                        .nativeSourceMatchedRequestReviewPainter():
                    OriginalVanillaGuiWglFrameEvidence
                        .nativeOwnerRequestReviewPainter()):
                (validateInputIntent?
                    OriginalVanillaGuiWglFrameEvidence.nativeInputLeasePainter():
                    (readOnlySprintOnRow?
                    OriginalVanillaGuiWglFrameEvidence.nativeSprintSourcePainter():
                    (joinOwnerToGl11Frame?
                    OriginalVanillaGuiWglFrameEvidence.nativeOwnerPainter():
                    (paintedToggles?
                    OriginalVanillaGuiWglFrameEvidence.nativeTogglePainter():
                (paintedRows?
                    OriginalVanillaGuiWglFrameEvidence.nativeRowPainter():
                    (paintGl11?
                        OriginalVanillaGuiWglFrameEvidence.nativePainter():null))))));
        } else {
            wglReader=null;
            gl11Painter=null;
        }
        admittedGame=game;
        admittedScreen=firstParty;
        nativeOwnerReadOnly=originalNativeOwnerReadOnly;
        nativeOwnerPaintFrame=joinOwnerToGl11Frame;
        sprintSourcePaintFrame=readOnlySprintOnRow;
        sprintInputIntentReadOnly=validateInputIntent;
        sprintOwnerRequestReview=reviewOriginalOwnerRequest;
        movementReadOnly=readOriginalMovement;
        sprintBindingReadOnly=readOriginalSprintKey;
        itemUseReadOnly=readOriginalItemUse;
        nativeSourceTripleReadOnly=readNativeSourceTriple;
        sprintSourceJoinReadOnly=readNativeSourceTriple &&
            "1".equals(System.getenv("SLINKYWINKY_R523_SOURCE_MATCHED_DENIAL"));
        nativeZeroMaskCloseReview=readNativeSourceTriple &&
            "1".equals(System.getenv(
                "SLINKYWINKY_R1294_NATIVE_POST_CLOSE_POLICY_READONLY"));
        nativeZeroMaskHandle=0L;
        nativeZeroMaskClosed=true;
        nativeZeroMaskAcked=false;
        nativeZeroMaskAttempts=nativeZeroMaskAccepted=nativeZeroMaskRefusals=0;
        nativeZeroMaskSustained="5".equals(sustainedSetting);
        nativeZeroMaskConfirmedTicks=0;
        postCloseNativeActive=false;
        nativeZeroMaskSource=null;
        sourceGuiCandidateJoinReadOnly="1".equals(candidateJoinSetting);
        sourceGuiJoinedCandidateId=0L;
        sourceGuiCandidateJoinRefusals=0;
        final AtomicInteger transformed=new AtomicInteger();
        ClassFileTransformer weaver=new ClassFileTransformer() {
            @Override public byte[] transform(ClassLoader loader,String name,
                    Class<?> type,ProtectionDomain domain,byte[] current) {
                if(type!=game)return null;
                try {
                    RendererLivePreflight.checkPinnedRuntimeInput(game,current);
                    transformed.incrementAndGet();
                    return weave(current,"ave","s");
                } catch(Exception failure) {
                    throw new IllegalStateException(
                        "R504 original Minecraft tick shape rejected",failure);
                }
            }
        };
        boolean installed=false,removed=false;
        try {
            inst.addTransformer(weaver,true);
            installed=true;
            inst.retransformClasses(game);
        } finally {
            if(installed) {
                try {removed=inst.removeTransformer(weaver);}
                catch(Throwable failedRemoval){removed=false;}
            }
        }
        if(!removed)
            throw new RendererLivePreflight.InspectorRemovalUncertain(
                "R504 original tick hook transformer removal uncertain");
        if(transformed.get()!=1) {
            final boolean clean=restore(inst,game);
            InstrumentationProbe.finishRenderDiagnostic(clean);
            throw new IllegalStateException(
                "R504 original tick weave did not execute exactly once");
        }
        active=true;
        final Thread supervisor=new Thread(new Runnable() {
            @Override public void run() {
                boolean signaled=false;
                try {
                    signaled=completed.await(10000L,TimeUnit.MILLISECONDS);
                    if(!signaled) {
                        // Timeout is a stop REQUEST, not proof that the
                        // original game owner has closed GUI/JNI state.
                        refused=true;
                        requestOwnerStop();
                        signaled=completed.await(5000L,TimeUnit.MILLISECONDS);
                    }
                } catch(InterruptedException interruption) {
                    Thread.currentThread().interrupt();
                    refused=true;
                    requestOwnerStop();
                } finally {
                    // Restoring ave.s before owner retirement would strand
                    // the screen/JNI handle without its cleanup callback.
                    // Preserve source hook + agent gate on uncertainty.
                    final boolean ownerRetired=signaled &&
                        (started ?
                            closedOnOwner && nativeZeroMaskClosed &&
                            nativeZeroMaskHandle==0L &&
                            (!nativeOwnerReadOnly ||
                             nativeOwnerClosedOnGameThread) :
                            port==null && nativeOwnerProbe==null &&
                            nativeZeroMaskHandle==0L);
                    final boolean bytecodeRestored=ownerRetired &&
                        restore(inst,game);
                    final boolean done=ownerRetired && started &&
                        !refused && bytecodeRestored;
                    InstrumentationProbe.finishRenderDiagnostic(done);
                    System.out.println(
                        "R504_ORIGINAL_189_GUI_OWNER_LIFECYCLE "+
                        "opened="+started+" ticks="+ticks+
                        " callbacks="+callbackEvents+
                        " escapeClose="+earlyEscapeClosures+
                        " tickClickCandidates="+ownerTickCandidates+
                        " lastTickSourceDraw="+lastTickFrameSequence+
                        " lastTickGui="+lastTickGuiWidth+"x"+lastTickGuiHeight+
                        " wglMatched="+wglMatchedClicks+
                        " wglRefused="+wglRefusedClicks+
                        " gl11Matched="+gl11MatchedClicks+
                        " gl11Refused="+gl11RefusedClicks+
                        " paintedRowHits="+paintedRowHits+
                        " paintedRowMisses="+paintedRowMisses+
                        " lastPaintedRow="+lastPaintedRow+
                        " previewSwitchHits="+previewSwitchHits+
                        " previewSwitchMisses="+previewSwitchMisses+
                        " lastPreviewSwitch="+lastPreviewSwitch+
                        " realNativeSprintOwner="+nativeOwnerReadOnly+
                        " realOwnerTicks="+nativeOwnerAcceptedTicks+
                        " realOwnerClosed="+nativeOwnerClosedOnGameThread+
                        " ownerPaintFrameMode="+nativeOwnerPaintFrame+
                        " sprintSourcePaint="+sprintSourcePaintFrame+
                        " sprintIntentReadOnly="+sprintInputIntentReadOnly+
                        " realOwnerRequestReview="+sprintOwnerRequestReview+
                        " nativeOwnerRequestDenials="+ownerRequestDenials+
                        " lastOwnerRequestId="+lastOwnerRequestId+
                        " authenticMovementSamples="+movementSamples+
                        " movementRefusals="+movementRefusals+
                        " sourceMovementTick="+lastMovementTick+
                        " sourceMovementGeneration="+lastMovementGeneration+
                        " sprintBindingSourceSamples="+sprintBindingSamples+
                        " sprintBindingRefusals="+sprintBindingRefusals+
                        " sprintBindingTick="+lastSprintKeyTick+
                        " sprintBindingGeneration="+lastSprintKeyGeneration+
                        " sprintBindingPressed="+lastSprintKeyPressed+
                        " sprintBindingKnown="+sprintBindingReadOnly+
                        " itemUseSourceSamples="+itemUseSamples+
                        " itemUseRefusals="+itemUseRefusals+
                        " itemUseSourceTick="+lastItemUseTick+
                        " itemUseSourceGeneration="+lastItemUseGeneration+
                        " usingOriginalItem="+lastUsingItem+
                        " itemUseKnown="+itemUseReadOnly+
                        " nativeTripleSamples="+sourceTripleAccepted+
                        " nativeTripleRefusals="+sourceTripleRefusals+
                        " nativeTripleTick="+lastTripleTick+
                        " nativeTripleGeneration="+lastTripleGeneration+
                        " nativeTripleReadOnly="+nativeSourceTripleReadOnly+
                        " physicalKeyProof=false actionAuthority=false"+
                        " nativeIntentAccepted="+nativeIntentAccepted+
                        " nativeIntentRejected="+nativeIntentRejected+
                        " lastNativeIntentCandidate="+nativeIntentLastCandidate+
                        " sameEpochCloseReviews="+sameEpochCloseReviews+
                        " zeroMaskNativeOptIn="+nativeZeroMaskCloseReview+
                        " zeroMaskNativeAttempts="+nativeZeroMaskAttempts+
                        " zeroMaskNativeTicks="+nativeZeroMaskConfirmedTicks+
                        " zeroMaskSustained="+nativeZeroMaskSustained+
                        " zeroMaskNativeAccepted="+nativeZeroMaskAccepted+
                        " zeroMaskNativeRefused="+nativeZeroMaskRefusals+
                        " zeroMaskNativeClosed="+nativeZeroMaskClosed+
                        " sourceGuiJoinOptIn="+sourceGuiCandidateJoinReadOnly+
                        " sourceGuiJoinedCandidateId="+sourceGuiJoinedCandidateId+
                        " sourceGuiJoinRefusals="+sourceGuiCandidateJoinRefusals+
                        " closedOnGameOwner="+closedOnOwner+
                        " bytecodeRestored="+bytecodeRestored+
                        " accepted="+done+
                        " nativeModuleRequests=0");
                    if(!done)System.err.println(
                        "R504_ORIGINAL_GUI_REATTACH_LOCKED");
                    System.out.flush();
                }
            }
        },"slinky-r504-original-gui-restore");
        supervisor.setDaemon(true);
        try {supervisor.start();}
        catch(Throwable failure) {
            active=false;
            final boolean clean=restore(inst,game);
            InstrumentationProbe.finishRenderDiagnostic(
                clean && !started);
            throw new IllegalStateException("R504 supervisor unavailable",failure);
        }
    }

    // R523 provides the currently validated R521 JAVA-source values
    // on the SAME original owner thread. These are not physical input
    // authority, a gameplay action or a module ACK.
    static long[] r523NativeSourceTripleReceipt() {
        if(!sprintSourceJoinReadOnly || port==null || ownedScreen==null ||
           !port.actionSourceFor(ownedScreen) || nativeOwnerProbe==null ||
           lastNativeTripleReceipt==null)return null;
        final long[] current=nativeOwnerProbe.ownerSnapshot();
        final OriginalVanillaSprintSourceHandoff.Receipt sample=
            lastNativeTripleReceipt;
        if(current==null || current.length!=8 ||
           current[0]!=sample.tick || current[1]!=sample.generation ||
           current[5]!=0 || current[6]!=0 || current[7]!=1)return null;
        return new long[]{
            sample.tick,sample.generation,
            Float.floatToRawIntBits(sample.forward)&0xffffffffL,
            Float.floatToRawIntBits(sample.strafe)&0xffffffffL,
            sample.sprintPressed?1L:0L,sample.usingItem?1L:0L
        };
    }

    /** Source-only JNI observation handle; never forwards GUI input. */
    static long r514NativeOwnerHandle() {
        return nativeOwnerPaintFrame && port!=null && ownedScreen!=null &&
               port.actionSourceFor(ownedScreen) &&
               nativeOwnerProbe!=null?
            nativeOwnerProbe.nativeHandleForReadOnlyPaint():0L;
    }
    static long[] r514NativeOwnerSnapshot() {
        return nativeOwnerPaintFrame && port!=null && ownedScreen!=null &&
               port.actionSourceFor(ownedScreen) &&
               nativeOwnerProbe!=null?
            nativeOwnerProbe.ownerSnapshot():null;
    }

    /** Test-only: run exactly same owner callback without real Attach. */
    static void fixtureBegin(Class<?> game,Class<?> screen) {
        fixtureBegin(game,screen,null);
    }
    static void fixtureBegin(Class<?> game,Class<?> screen,
            OriginalVanillaGuiWglFrameEvidence.SnapshotReader reader) {
        fixtureBegin(game,screen,reader,null);
    }
    static void fixtureBegin(Class<?> game,Class<?> screen,
            OriginalVanillaGuiWglFrameEvidence.SnapshotReader reader,
            OriginalVanillaGuiWglFrameEvidence.Painter painter) {
        wglReader=reader;
        gl11Painter=painter;
        if(active || started)throw new IllegalStateException(
            "R504 fixture already active");
        admittedGame=game;
        admittedScreen=screen;
        ownerStopRequested=false;
        sameEpochCloseReviews=0;
        nativeZeroMaskCloseReview=false;
        nativeZeroMaskHandle=0L;
        nativeZeroMaskClosed=true;
        nativeZeroMaskAcked=false;
        nativeZeroMaskAttempts=nativeZeroMaskAccepted=nativeZeroMaskRefusals=0;
        nativeZeroMaskSustained=false;
        nativeZeroMaskConfirmedTicks=0;
        postCloseNativeActive=false;
        nativeZeroMaskSource=null;
        sourceGuiCandidateJoinReadOnly=false;
        sourceGuiJoinedCandidateId=0L;
        sourceGuiCandidateJoinRefusals=0;
        active=true;
    }
    // Fixture-only: real source-shaped owner model with injected JNI fake.
    static void fixtureBegin(Class<?> game,Class<?> screen,
            OriginalVanillaGuiWglFrameEvidence.SnapshotReader reader,
            OriginalVanillaGuiWglFrameEvidence.NativeOwnerPainter painter,
            OriginalVanillaGuiNativeOwnerProbe testOwner) {
        fixtureBegin(game,screen,reader,
            (OriginalVanillaGuiWglFrameEvidence.Painter)painter);
        if(testOwner==null)throw new IllegalArgumentException(
            "R514 fixture needs independent native owner model");
        nativeOwnerProbe=testOwner;
        nativeOwnerReadOnly=true;
        nativeOwnerPaintFrame=true;
        sprintSourcePaintFrame=painter instanceof
            OriginalVanillaGuiWglFrameEvidence.SprintSourcePainter;
        sprintInputIntentReadOnly=painter instanceof
            OriginalVanillaGuiWglFrameEvidence.InputLeasePainter;
        sprintOwnerRequestReview=painter instanceof
            OriginalVanillaGuiWglFrameEvidence.OwnerRequestReviewPainter;
        // Test-only source transport supplied by a synthetic painter,
        // never by the production JVM or its JNI owner.
        sprintSourceJoinReadOnly=painter instanceof
            OriginalVanillaGuiWglFrameEvidence.SourceMatchedRequestReviewPainter;
    }
    // Test-only: no production mode can set this without Attach consent.
    static void fixtureEnableNativeZeroMaskCloseReview() {
        if(!active || started || nativeZeroMaskAttempts!=0)
            throw new IllegalStateException("R1294 fixture already started");
        nativeZeroMaskCloseReview=true;
    }
    static void fixtureEnableSustainedNativeZeroMaskReview() {
        fixtureEnableNativeZeroMaskCloseReview();
        nativeZeroMaskSustained=true;
    }
    static void fixtureEnableSourceGuiCandidateJoin() {
        fixtureEnableSustainedNativeZeroMaskReview();
        sourceGuiCandidateJoinReadOnly=true;
    }
    static long fixtureSourceGuiJoinedCandidateId(){
        return sourceGuiJoinedCandidateId;
    }
    static int fixtureSourceGuiCandidateJoinRefusals(){
        return sourceGuiCandidateJoinRefusals;
    }
    static int fixtureNativeZeroMaskConfirmedTicks(){
        return nativeZeroMaskConfirmedTicks;
    }
    static boolean fixtureNativeZeroMaskPostCloseActive(){
        return postCloseNativeActive;
    }
    static int fixtureNativeZeroMaskAccepted(){return nativeZeroMaskAccepted;}
    static int fixtureNativeZeroMaskRefusals(){return nativeZeroMaskRefusals;}
    static boolean fixtureNativeZeroMaskClosed(){return nativeZeroMaskClosed;}
    static int fixtureSameEpochCloseReviews(){return sameEpochCloseReviews;}
    static int fixtureNativeTripleSamples(){return sourceTripleAccepted;}
    static int fixtureNativeTripleRefusals(){return sourceTripleRefusals;}
    static int fixtureItemUseSamples(){return itemUseSamples;}
    static int fixtureItemUseRefusals(){return itemUseRefusals;}
    static int fixtureSprintBindingSamples(){return sprintBindingSamples;}
    static int fixtureSprintBindingRefusals(){return sprintBindingRefusals;}
    static int fixtureMovementSamples(){return movementSamples;}
    static int fixtureMovementRefusals(){return movementRefusals;}
    static float fixtureLastMovementForward(){return lastForward;}
    static float fixtureLastMovementStrafe(){return lastStrafe;}
    static int fixtureOwnerRequestDenials(){return ownerRequestDenials;}
    static long fixtureLastOwnerRequestId(){return lastOwnerRequestId;}
    static int fixtureNativeIntentAccepted(){return nativeIntentAccepted;}
    static int fixtureNativeIntentRejected(){return nativeIntentRejected;}
    static long fixtureNativeIntentCandidate(){return nativeIntentLastCandidate;}
    static boolean fixtureClosed(){return closedOnOwner;}
    static boolean fixtureRefused(){return refused;}
    static boolean fixtureOpened(){return started;}
    static int fixtureInputEvents(){return callbackEvents;}
    static int fixtureEscapeClosures(){return earlyEscapeClosures;}
    static int fixtureTickCandidates(){return ownerTickCandidates;}
    static long fixtureLastTickCandidateId(){return lastTickCandidateId;}
    static long fixtureLastTickFrame(){return lastTickFrameSequence;}
    static int fixtureLastTickGuiWidth(){return lastTickGuiWidth;}
    static int fixtureLastTickGuiHeight(){return lastTickGuiHeight;}
    static int fixtureWglMatchedClicks(){return wglMatchedClicks;}
    static int fixtureWglRefusedClicks(){return wglRefusedClicks;}
    static int fixtureGl11MatchedClicks(){return gl11MatchedClicks;}
    static int fixtureGl11RefusedClicks(){return gl11RefusedClicks;}
    static int fixturePaintedRowHits(){return paintedRowHits;}
    static int fixturePaintedRowMisses(){return paintedRowMisses;}
    static int fixtureLastPaintedRow(){return lastPaintedRow;}
    static int fixturePreviewSwitchHits(){return previewSwitchHits;}
    static int fixturePreviewSwitchMisses(){return previewSwitchMisses;}
    static int fixtureLastPreviewSwitch(){return lastPreviewSwitch;}
    static int fixtureNativeOwnerAcceptedTicks(){return nativeOwnerAcceptedTicks;}
    static boolean fixtureNativeOwnerClosed(){return nativeOwnerClosedOnGameThread;}
    static int fixtureLastTickButton(){return lastTickButton;}
    static OriginalVanillaScreenOwnerPort fixtureOwner(){return port;}
}
