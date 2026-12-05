package dev.slinkywinky.instrument;

import dev.slinkywinky.NoHurtCamFieldActions;
import java.lang.reflect.InvocationTargetException;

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

        require(!OriginalNoHurtCam189RenderTrial.armed() &&
            !OriginalNoHurtCam189RenderCanary.observing(),
            "R478 original field trial left a live action session");
        System.out.println("R478_ORIGINAL_FIELD_TRIAL_NEGATIVE_CONTROLS_PASS "+
            "overlap=denied foreignMax=unchanged exception=restored "+
            "testOnly=1 liveRuntime=unverified");
    }
    private R478OriginalRenderTrialSmoke(){}
}
