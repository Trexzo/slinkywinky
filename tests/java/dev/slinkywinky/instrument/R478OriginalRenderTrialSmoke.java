package dev.slinkywinky.instrument;

import dev.slinkywinky.NoHurtCamFieldActions;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * R478: one source-shaped original bfk renderer frame performs an
 * authentic sentinel write BEFORE original render body and an exact old
 * player restore BEFORE returning. All classes are disposable ASM fixtures,
 * NOT the user's original Minecraft JVM. No network, JNI, or GUI changes.
 */
public final class R478OriginalRenderTrialSmoke {
    private static R469OriginalNoHurtCamPortSmoke.Fixture fixture;

    private static void require(boolean valid,String message){
        if(!valid)throw new AssertionError(message);
    }
    private static void nextFixture()throws Exception{
        fixture=new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true);
        R474OriginalRendererWeaveSmoke.bindSyntheticRendererFixture(fixture);
    }
    private static void frame()throws Exception{
        fixture.gameClass.getMethod("av").invoke(fixture.game);
    }
    private static int field()throws Exception{
        return fixture.value.getInt(fixture.originalPlayer);
    }

    public static void main(String[] args)throws Exception{
        require(args.length==0,"External original client not permitted");
        nextFixture();

        // An opted-in one-frame trial cannot coexist with an ordinary
        // passive canary or a second already-armed original action.
        OriginalNoHurtCam189RenderCanary.FrameAudit passive=
            OriginalNoHurtCam189RenderCanary.begin(1);
        boolean denied=false;
        try {OriginalNoHurtCam189RenderTrial.begin(
            fixture.gameClass,fixture.loader);}
        catch(IllegalStateException expected){denied=true;}
        require(denied && field()==7,
            "R478 trial bypassed a read-only source canary");
        OriginalNoHurtCam189RenderCanary.end(passive);

        OriginalNoHurtCam189RenderTrial.Session action=
            OriginalNoHurtCam189RenderTrial.begin(
                fixture.gameClass,fixture.loader);
        denied=false;
        try {OriginalNoHurtCam189RenderTrial.begin(
            fixture.gameClass,fixture.loader);}
        catch(IllegalStateException expected){denied=true;}
        require(denied,"R478 overlapping one-frame action was admitted");
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        require(field()==7 && !action.actionStarted,
            "R478 action happened before original renderer entry");
        frame();
        require(action.await(1L) && action.successful() &&
            action.safeToRestoreSource() &&
            action.accepted==1 &&
            R474OriginalRendererWeaveSmoke.witnessedSentinelBodies==1 &&
            field()==7 &&
            !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R478 synthetic original render body/restore not paired");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(action);
        // Only the first explicitly admitted original frame may have MAX
        // inside its body. The next frame is deliberately unmodified.
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=false;
        frame();
        require(field()==7 &&
            R474OriginalRendererWeaveSmoke.witnessedSentinelBodies==1,
            "R478 one-frame trial executed again after retirement");
        System.out.println("R478_ONE_FRAME_ORIGINAL_RENDER_FIELD_ACTION_JAVA8_PASS "+
            "bodySentinel=1 entered=1 paired=1 restored=exact repeat=denied");

        // An exception from the actual woven original renderer body must
        // escape unchanged and must still recover the ORIGINAL player.
        nextFixture();
        action=OriginalNoHurtCam189RenderTrial.begin(
            fixture.gameClass,fixture.loader);
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        R474OriginalRendererWeaveSmoke.throwBody=true;
        Throwable original=null;
        try {frame();}
        catch(InvocationTargetException wrapped){original=wrapped.getCause();}
        finally{R474OriginalRendererWeaveSmoke.throwBody=false;}
        require(original instanceof IllegalStateException &&
            "R474_ORIGINAL_RENDERER_BODY_THROW".equals(original.getMessage()) &&
            original.getSuppressed().length==0 &&
            action.await(1L) && action.aborted && action.restored &&
            !action.successful() && action.safeToRestoreSource() &&
            R474OriginalRendererWeaveSmoke.witnessedSentinelBodies==1 &&
            field()==7 && !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R478 original Throwable or old-player restore was masked");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(action);

        // A preexisting MAX sentinel belongs to a different source. Do
        // not write it, claim activation, or invent an old baseline.
        nextFixture();
        fixture.value.setInt(fixture.originalPlayer,
            NoHurtCamFieldActions.SENTINEL);
        action=OriginalNoHurtCam189RenderTrial.begin(
            fixture.gameClass,fixture.loader);
        frame();
        require(action.await(1L) && action.aborted &&
            !action.actionStarted && !action.successful() &&
            action.safeToRestoreSource() &&
            field()==NoHurtCamFieldActions.SENTINEL &&
            !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R478 foreign MAX sentinel was overwritten or accepted");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(action);
        fixture.value.setInt(fixture.originalPlayer,7);

        // R479: the original Minecraft world may be replaced DURING the
        // bfk body, AFTER our old player's field was set to MAX. The old
        // owner must be restored, the normal Mojang renderer must return
        // without an instrumented exception, and success must be DENIED.
        nextFixture();
        action=OriginalNoHurtCam189RenderTrial.begin(
            fixture.gameClass,fixture.loader);
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        R474OriginalRendererWeaveSmoke.swapWorld=true;
        frame();
        R474OriginalRendererWeaveSmoke.swapWorld=false;
        require(action.await(1L) && action.aborted && action.restored &&
            action.cleanupSafe && !action.successful() &&
            action.safeToRestoreSource() &&
            R474OriginalRendererWeaveSmoke.witnessedSentinelBodies==1 &&
            field()==7 && !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R479 world replacement must restore OLD player yet deny action");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(action);

        // A genuine original-renderer JVM Throwable after a world swap
        // likewise preserves the CAUSE, restores the old player, but
        // never becomes a successful source action.
        nextFixture();
        action=OriginalNoHurtCam189RenderTrial.begin(
            fixture.gameClass,fixture.loader);
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        R474OriginalRendererWeaveSmoke.swapWorld=true;
        R474OriginalRendererWeaveSmoke.throwBody=true;
        Throwable worldFailure=null;
        try {frame();}
        catch(InvocationTargetException wrapped){
            worldFailure=wrapped.getCause();
        }finally{
            R474OriginalRendererWeaveSmoke.swapWorld=false;
            R474OriginalRendererWeaveSmoke.throwBody=false;
        }
        require(worldFailure instanceof IllegalStateException &&
            "R474_ORIGINAL_RENDERER_BODY_THROW".equals(
                worldFailure.getMessage()) &&
            worldFailure.getSuppressed().length==0 &&
            action.await(1L) && action.aborted && action.restored &&
            action.cleanupSafe && !action.successful() &&
            action.safeToRestoreSource() && field()==7 &&
            !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R479 world-swap exception strand or masked old-player restore");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(action);

        // A legitimate outside writer can store a different non-MAX
        // value DURING the render body. Cleanup must NOT overwrite 37
        // with our saved 7. A no-MAX old field is safe to detach, but
        // the one-frame action may NOT report successful restoration.
        nextFixture();
        action=OriginalNoHurtCam189RenderTrial.begin(
            fixture.gameClass,fixture.loader);
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        R474OriginalRendererWeaveSmoke.foreignFieldValue=37;
        frame();
        R474OriginalRendererWeaveSmoke.foreignFieldValue=-1;
        require(action.await(1L) && action.aborted && !action.restored &&
            action.cleanupSafe && !action.successful() &&
            action.safeToRestoreSource() && field()==37 &&
            !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R479 foreign original field writer was overwritten or accepted");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(action);
        System.out.println("R479_OLD_PLAYER_RESTORE_VS_ACTION_ACCEPTANCE_PASS "+
            "worldSwap=old-restored worldThrowable=old-restored "+
            "outsideWriter=preserved noStaleHook=1");

        // R480: the renderer throws AFTER our MAX write and the old
        // player's field becomes temporarily un-restorable. The original
        // Throwable must be preserved while the lease remains pending.
        // Another thread requests STOP, but may not acknowledge or
        // restore it. Only a later source-shaped bfk owner callback can
        // release the precise OLD player's field and signal cleanup.
        nextFixture();
        action=OriginalNoHurtCam189RenderTrial.begin(
            fixture.gameClass,fixture.loader);
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        R474OriginalRendererWeaveSmoke.poisonOldRestore=true;
        R474OriginalRendererWeaveSmoke.throwBody=true;
        Throwable poisoned=null;
        try {frame();}
        catch(InvocationTargetException wrapped){poisoned=wrapped.getCause();}
        finally{
            R474OriginalRendererWeaveSmoke.poisonOldRestore=false;
            R474OriginalRendererWeaveSmoke.throwBody=false;
            R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=false;
        }
        require(poisoned instanceof IllegalStateException &&
            "R474_ORIGINAL_RENDERER_BODY_THROW".equals(
                poisoned.getMessage()) &&
            poisoned.getSuppressed().length>0 &&
            action.await(1L) && action.aborted &&
            !action.safeToRestoreSource() &&
            OriginalNoHurtCam189RenderHooks.hasActionLease() &&
            field()==-1,
            "R480 unresolved original field was falsely retired");

        final AtomicReference<OriginalNoHurtCam189RenderHooks.StopReceipt> stop=
            new AtomicReference<OriginalNoHurtCam189RenderHooks.StopReceipt>();
        Thread requester=new Thread(new Runnable(){
            @Override public void run(){
                stop.set(OriginalNoHurtCam189RenderHooks.requestStop());
            }
        },"R480-off-owner-stop-request");
        requester.start();
        requester.join(3000L);
        require(!requester.isAlive() && stop.get()!=null &&
            !stop.get().acknowledged() &&
            !stop.get().awaitAcknowledgement(10L) &&
            !action.safeToRestoreSource() &&
            OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R480 non-owner stop request fabricated field restoration");

        // Explicitly repair the test fixture's invalid old value to MAX.
        // A timer or foreign request still cannot write the saved baseline.
        fixture.value.setInt(fixture.originalPlayer,
            NoHurtCamFieldActions.SENTINEL);
        final OriginalNoHurtCam189RenderTrial.Session pending=action;
        final AtomicBoolean cleanupReturned=new AtomicBoolean(false);
        Thread cleanupWorker=new Thread(new Runnable(){
            @Override public void run(){
                cleanupReturned.set(
                    OriginalNoHurtCam189RenderTrial.awaitOwnerStopRecovery(
                        pending,3000L));
            }
        },"R480-foreign-cleanup-barrier");
        cleanupWorker.start();
        // This is the ONLY callback allowed to close and verify the old
        // player; it is a separate source-shaped renderer frame.
        frame();
        cleanupWorker.join(3000L);
        require(!cleanupWorker.isAlive() && cleanupReturned.get() &&
            stop.get().acknowledged() &&
            stop.get().awaitAcknowledgement(10L) &&
            action.cleanupSafe && action.restored &&
            action.safeToRestoreSource() &&
            action.aborted && !action.successful() &&
            field()==7 &&
            !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R480 exact owner stop failed to acknowledge restored old field");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(action);
        frame();
        require(field()==7 && !OriginalNoHurtCam189RenderTrial.armed(),
            "R480 late renderer callback reapplied a retired field lease");
        System.out.println("R480_OWNER_STOP_RECOVERY_EVENT_DRIVEN_JAVA8_PASS "+
            "foreignRequest=unacknowledged untilOwner=restored "+
            "originalThrowable=preserved lateWrite=denied");

        // R481: the original Minecraft GuiScreen must NOT be treated
        // as a native SlinkyWinky ClickGUI approval. Vanilla owns UI
        // interaction while ave.m is non-null, even when world exists.
        nextFixture();
        final Object initialScreen=fixture.loader.loadClass("axu").newInstance();
        fixture.gui.set(fixture.game,initialScreen);
        action=OriginalNoHurtCam189RenderTrial.begin(
            fixture.gameClass,fixture.loader);
        frame();
        require(action.await(1L) && action.aborted &&
            !action.actionStarted && !action.successful() &&
            action.safeToRestoreSource() && field()==7 &&
            !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R481 vanilla GUI open incorrectly activated a renderer write");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(action);

        // If a GUI opens DURING bfk.a after the one-frame sentinel write,
        // restore the exact old field but NEVER claim an action success.
        nextFixture();
        action=OriginalNoHurtCam189RenderTrial.begin(
            fixture.gameClass,fixture.loader);
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        R474OriginalRendererWeaveSmoke.openGuiDuringFrame=true;
        frame();
        R474OriginalRendererWeaveSmoke.openGuiDuringFrame=false;
        require(action.await(1L) && action.aborted &&
            action.restored && action.cleanupSafe &&
            !action.successful() && action.safeToRestoreSource() &&
            field()==7 &&
            fixture.gui.get(fixture.game)!=null &&
            !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R481 mid-frame original screen open should retire without action PASS");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(action);

        System.out.println("R481_ORIGINAL_GUI_SCREEN_FIELD_ACTION_FENCE_JAVA8_PASS "+
            "alreadyOpen=denied midFrameOpen=restored_not_accepted "+
            "nativeGuiAuthorization=absent");

        require(!OriginalNoHurtCam189RenderTrial.armed() &&
            !OriginalNoHurtCam189RenderCanary.observing(),
            "R478 original field trial left a live action session");
        System.out.println("R478_ORIGINAL_FIELD_TRIAL_NEGATIVE_CONTROLS_PASS "+
            "overlap=denied foreignMax=unchanged exception=restored "+
            "testOnly=1 liveRuntime=unverified");
    }
    private R478OriginalRenderTrialSmoke(){}
}
