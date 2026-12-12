package dev.slinkywinky.instrument;

import dev.slinkywinky.NoHurtCamFieldActions;
import java.util.concurrent.atomic.AtomicReference;

/**
 * R482: finite eight-frame original-name ASM smoke. This does not start
 * Minecraft or install a live client hook. It executes the EXACT tested
 * R473 renderer weave on isolated original-name Java 8 source classes.
 */
public final class R482OriginalEightFrameSmoke {
    private static R469OriginalNoHurtCamPortSmoke.Fixture fixture;
    private static void require(boolean valid,String message){
        if(!valid)throw new AssertionError(message);
    }
    private static void nextFixture()throws Exception{
        fixture=new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true);
        R474OriginalRendererWeaveSmoke.bindSyntheticRendererFixture(fixture);
    }
    private static void frame()throws Exception {
        fixture.gameClass.getMethod("av").invoke(fixture.game);
    }
    private static int field()throws Exception {
        return fixture.value.getInt(fixture.originalPlayer);
    }
    private static OriginalNoHurtCam189RenderTrial.Session arm(){
        return OriginalNoHurtCam189RenderTrial.begin(
            fixture.gameClass,fixture.loader,8);
    }

    public static void main(String[] args)throws Exception {
        require(args.length==0,"Original-client runtime not available");
        nextFixture();
        // Eight explicit frames, same classloader, original render owner,
        // GUI-closed world and old-player lease. MAX really appears
        // inside bfk.a's body each time; only final frame restores.
        OriginalNoHurtCam189RenderTrial.Session trial=arm();
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        for(int i=1;i<=8;i++){
            frame();
            require(R474OriginalRendererWeaveSmoke.witnessedSentinelBodies==i &&
                field()==(i==8?7:NoHurtCamFieldActions.SENTINEL) &&
                !trial.aborted,
                "R482 eight-frame original renderer held-field mismatch "+i);
        }
        require(trial.await(1L) && trial.successful() &&
            trial.frameLimit==8 && trial.transaction.entered()==8 &&
            trial.transaction.paired()==8 && trial.cleanupSafe &&
            !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R482 original action did not finish exactly eight frames");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(trial);
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=false;
        frame();
        require(field()==7 &&
            R474OriginalRendererWeaveSmoke.witnessedSentinelBodies==8,
            "R482 retired trial unexpectedly wrote in ninth frame");
        System.out.println("R482_ORIGINAL_EIGHT_FRAME_RENDER_FIELD_ACTION_JAVA8_PASS "+
            "bodySentinel=8 entered=8 paired=8 restore=exact ninth=unchanged");

        // Explicit off-render stop after three real frames: the STOP
        // requester cannot restore or ACK; next owner callback restores
        // old value BEFORE original game render code executes.
        nextFixture();
        trial=arm();
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        for(int i=0;i<3;i++)frame();
        require(field()==NoHurtCamFieldActions.SENTINEL &&
            !trial.await(0L) && !trial.completed,
            "R482 early stop fixture no longer held source action");
        final AtomicReference<OriginalNoHurtCam189RenderHooks.StopReceipt> stop=
            new AtomicReference<OriginalNoHurtCam189RenderHooks.StopReceipt>();
        Thread external=new Thread(new Runnable(){
            @Override public void run(){
                stop.set(OriginalNoHurtCam189RenderHooks.requestStop());
            }
        },"R482-foreign-stop-request");
        external.start();
        external.join(2000L);
        require(!external.isAlive() && stop.get()!=null &&
            !stop.get().acknowledged() &&
            !stop.get().awaitAcknowledgement(10L) &&
            field()==NoHurtCamFieldActions.SENTINEL,
            "R482 nonowner action stop fabricated a release");
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=false;
        frame();
        require(trial.await(1L) && trial.aborted && !trial.successful() &&
            trial.cleanupSafe && trial.restored &&
            trial.transaction.entered()==3 && trial.transaction.paired()==3 &&
            stop.get().acknowledged() &&
            stop.get().awaitAcknowledgement(10L) &&
            field()==7 && !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R482 owner-thread early STOP did not restore and deny PASS");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(trial);

        // A vanilla GuiScreen can open mid-render. That cannot count
        // as a new action approval; the held old player must be
        // restored by a subsequent source-verified render callback.
        nextFixture();
        trial=arm();
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        frame();
        R474OriginalRendererWeaveSmoke.openGuiDuringFrame=true;
        frame();
        R474OriginalRendererWeaveSmoke.openGuiDuringFrame=false;
        require(trial.await(1L) && trial.aborted &&
            !trial.successful() && !trial.cleanupSafe &&
            field()==NoHurtCamFieldActions.SENTINEL &&
            fixture.gui.get(fixture.game)!=null &&
            OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R482 GuiScreen must abort action without silently dropping MAX");
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=false;
        frame();
        require(trial.cleanupSafe && trial.restored &&
            trial.safeToRestoreSource() && field()==7 &&
            !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R482 GuiScreen source-stop failed old-player restore");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(trial);

        // Original world change DURING a later renderer callback:
        // restore on the OLD player; the new world is never written.
        nextFixture();
        trial=arm();
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        frame();
        R474OriginalRendererWeaveSmoke.swapWorld=true;
        frame();
        R474OriginalRendererWeaveSmoke.swapWorld=false;
        require(trial.await(1L) && trial.aborted &&
            !trial.successful() && trial.cleanupSafe &&
            trial.restored && trial.safeToRestoreSource() &&
            field()==7 && !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R482 multi-frame world swap failed old-player retirement");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(trial);


        // R483: vanilla GUI ownership can change BETWEEN two source frames.
        // The next renderer entry must release the OLD sentinel without
        // applying another action or treating the open GUI as authorization.
        nextFixture();
        trial=arm();
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        frame();
        require(field()==NoHurtCamFieldActions.SENTINEL && !trial.aborted,
            "R483 GUI interframe fixture did not hold first frame");
        fixture.gui.set(fixture.game,fixture.loader.loadClass("axu").newInstance());
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=false;
        frame();
        require(trial.await(1L) && trial.aborted && !trial.successful() &&
            trial.cleanupSafe && trial.restored &&
            trial.transaction.entered()==1 && trial.transaction.paired()==1 &&
            field()==7 && !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R483 GUI between source frames rearmed or stranded old sentinel");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(trial);

        // A competing legitimate nonsentinel field write between frames
        // belongs to the new writer, not to the retired source action.
        nextFixture();
        trial=arm();
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        frame();
        require(field()==NoHurtCamFieldActions.SENTINEL,
            "R483 foreign writer fixture lacked an initial lease");
        fixture.value.setInt(fixture.originalPlayer,37);
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=false;
        frame();
        require(trial.await(1L) && trial.aborted && !trial.successful() &&
            trial.cleanupSafe && !trial.restored &&
            trial.safeToRestoreSource() &&
            trial.transaction.entered()==1 && trial.transaction.paired()==1 &&
            field()==37 && !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R483 old field lease overwrote interframe outside writer");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(trial);

        // World replacement BETWEEN calls is different from the R482
        // mid-body replacement: stop before another sentinel write, retire
        // the OLD player's lease, and leave the new world untouched.
        nextFixture();
        trial=arm();
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        frame();
        require(field()==NoHurtCamFieldActions.SENTINEL,
            "R483 world handoff fixture lacked an initial lease");
        fixture.world.set(fixture.game,new Object());
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=false;
        frame();
        require(trial.await(1L) && trial.aborted && !trial.successful() &&
            trial.cleanupSafe && trial.restored &&
            trial.transaction.entered()==1 && trial.transaction.paired()==1 &&
            fixture.world.get(fixture.game)!=fixture.originalWorld &&
            field()==7 && !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R483 interframe world swap failed old-player release");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(trial);
        System.out.println("R483_INTERFRAME_SOURCE_RETIRE_JAVA8_PASS "+
            "guiBetween=restored foreignWrite=preserved worldBetween=restored "+
            "newFrameWrites=0 syntheticOnly=1");

        // R1230: a long session is a genuine repeated ORIGINAL-NAME
        // bfk renderer field action, not eight synthetic menu toggles.
        // On a separate attach-thread STOP, only the next admitted
        // renderer frame can release the held old player field.
        nextFixture();
        trial=OriginalNoHurtCam189RenderTrial.begin(
            fixture.gameClass,fixture.loader,36000);
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        for(int i=0;i<120;i++)frame();
        require(!trial.await(0L) && !trial.completed && !trial.aborted &&
            trial.transaction.entered()==120 &&
            trial.transaction.paired()==120 &&
            field()==NoHurtCamFieldActions.SENTINEL,
            "R1230 long original renderer session stopped at eight frames");
        final java.util.concurrent.atomic.AtomicBoolean stopAccepted=
            new java.util.concurrent.atomic.AtomicBoolean(false);
        Thread stopSender=new Thread(new Runnable(){
            @Override public void run(){
                InstrumentationProbe.agentmain(
                    "minecraft-render-no-hurt-cam-stop-r1230",null);
                stopAccepted.set(true);
            }
        },"R1230-external-stop-source-only");
        stopSender.start();stopSender.join(3000L);
        require(!stopSender.isAlive() && stopAccepted.get() &&
            trial.aborted && trial.requestedExternalStop &&
            field()==NoHurtCamFieldActions.SENTINEL &&
            OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R1230 stop requester falsely performed field restoration");
        boolean duplicateStopDenied=false;
        try{
            InstrumentationProbe.agentmain(
                "minecraft-render-no-hurt-cam-stop-r1230",null);
        }catch(IllegalStateException right){duplicateStopDenied=true;}
        require(duplicateStopDenied &&
            field()==NoHurtCamFieldActions.SENTINEL,
            "R1231 duplicate external stop fabricated restoration");
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=false;
        frame();
        require(trial.await(1L) && !trial.successful() &&
            trial.safeToRestoreSource() && trial.cleanupSafe &&
            trial.restored && field()==7 &&
            !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R1230 original renderer owner failed cooperative STOP");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(trial);
        require(!OriginalNoHurtCam189RenderTrial.requestExternalStop(),
            "R1230 inactive original STOP was accepted");
        frame();
        require(field()==7 && !OriginalNoHurtCam189RenderTrial.armed(),
            "R1230 long-session stop leaked source field action");
        System.out.println("R1230_LONG_ORIGINAL_RENDER_STOP_JAVA8_PASS "+
            "frames=120 stop=externalRequest restore=ownerOnly "+
            "foreignWrite=0 secondStop=refused postStopFrames=0 "+
            "agentEntry=verified originalMinecraft=UNVERIFIED");

        // R1232: genuine Java8 source-shaped renderer F7 stop.
        // A key held before the long session starts cannot trigger.
        // Only the fresh rising edge AFTER observing release is accepted.
        nextFixture();
        final java.util.concurrent.atomic.AtomicBoolean f7=
            new java.util.concurrent.atomic.AtomicBoolean(true);
        trial=OriginalNoHurtCam189RenderTrial.begin(
            fixture.gameClass,fixture.loader,36000,
            new OriginalNoHurtCam189RenderTrial.StopKey(){
                @Override public boolean down(){return f7.get();}
            });
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        frame();
        frame(); // held F7 on first key scan: never a STOP.
        require(!trial.aborted && field()==NoHurtCamFieldActions.SENTINEL &&
            !trial.sawReleasedF7,
            "R1232 pre-held F7 caused unauthorized source STOP");
        f7.set(false);
        frame();
        require(!trial.aborted && trial.sawReleasedF7 &&
            field()==NoHurtCamFieldActions.SENTINEL,
            "R1232 released F7 not recorded as an arming edge");
        f7.set(true);
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=false;
        frame();
        require(trial.hotkeyStopped && trial.requestedExternalStop &&
            trial.aborted && !trial.successful() &&
            trial.safeToRestoreSource() && trial.cleanupSafe &&
            trial.restored && field()==7 &&
            !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R1232 renderer-owned F7 STOP failed to restore old player");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(trial);
        frame();
        require(field()==7 && !OriginalNoHurtCam189RenderTrial.armed(),
            "R1232 F7 STOP reapplied old original field");
        System.out.println("R1232_F7_ORIGINAL_RENDERER_STOP_JAVA8_PASS "+
            "heldBefore=ignored released=armed risingEdge=stopped "+
            "cleanup=ownerOnly fieldRestored=7 originalMinecraft=UNVERIFIED");

        // A faulty key backend cannot silently leave the long source
        // action running without either the hotkey or explicit stop.
        nextFixture();
        trial=OriginalNoHurtCam189RenderTrial.begin(
            fixture.gameClass,fixture.loader,36000,
            new OriginalNoHurtCam189RenderTrial.StopKey(){
                @Override public boolean down(){
                    throw new IllegalStateException("R1232 source keyboard unavailable");
                }
            });
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=true;
        frame();
        R474OriginalRendererWeaveSmoke.checkOneFrameSentinel=false;
        frame();
        require(trial.hotkeyFaulted && trial.aborted &&
            trial.safeToRestoreSource() && trial.restored &&
            trial.cleanupSafe && field()==7 &&
            !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R1232 hotkey source failure stranded MAX or action lease");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(trial);

        // A stop before the first renderer callback must refuse all
        // pending actions and release without pretending a field was
        // ever modified.
        nextFixture();
        trial=OriginalNoHurtCam189RenderTrial.begin(
            fixture.gameClass,fixture.loader,36000);
        require(OriginalNoHurtCam189RenderTrial.requestExternalStop() &&
                trial.aborted && !trial.actionStarted && field()==7,
                "R1230 pre-action STOP failed closed");
        OriginalNoHurtCam189RenderTrial.finishSyntheticTest(trial);
        frame();
        require(field()==7,"R1230 pre-stop wrote original player");

        require(!OriginalNoHurtCam189RenderTrial.armed(),
            "R482 source trial leaked action ownership");
        System.out.println("R482_EIGHT_FRAME_SOURCE_STOP_AND_WORLD_FENCE_JAVA8_PASS "+
            "earlyStop=restored guiOpened=denied worldSwap=restored "+
            "noClickAuthority=1 syntheticOnly=1");
    }
    private R482OriginalEightFrameSmoke(){}
}
