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

        require(!OriginalNoHurtCam189RenderTrial.armed(),
            "R482 source trial leaked action ownership");
        System.out.println("R482_EIGHT_FRAME_SOURCE_STOP_AND_WORLD_FENCE_JAVA8_PASS "+
            "earlyStop=restored guiOpened=denied worldSwap=restored "+
            "noClickAuthority=1 syntheticOnly=1");
    }
    private R482OriginalEightFrameSmoke(){}
}
