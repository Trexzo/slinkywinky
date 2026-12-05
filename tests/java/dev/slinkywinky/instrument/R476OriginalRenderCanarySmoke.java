package dev.slinkywinky.instrument;

import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.atomic.AtomicReference;

/**
 * R476: Java 8 execution of the READ-ONLY, source-callsite-attested
 * canary built around the exact same ASM class as R474 / Mojang R473.
 * No game files, player field writes, JNI, renderer windows or uploads.
 */
public final class R476OriginalRenderCanarySmoke {
    private static R469OriginalNoHurtCamPortSmoke.Fixture fixture;

    private static void require(boolean valid,String description){
        if(!valid)throw new AssertionError(description);
    }
    private static void frame()throws Exception{
        fixture.gameClass.getMethod("av").invoke(fixture.game);
    }
    private static void nextFixture()throws Exception{
        fixture=new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true);
        // Generated bfk.a calls the R474 shared callback body, not this
        // class. R477.1 accidentally left the callback's fixture null.
        R474OriginalRendererWeaveSmoke.bindSyntheticRendererFixture(fixture);
    }
    private static int original()throws Exception{
        return fixture.value.getInt(fixture.originalPlayer);
    }

    public static void main(String[] args)throws Exception{
        require(args.length==0,"No external source allowed");
        nextFixture();
        OriginalNoHurtCam189RenderCanary.FrameAudit audit=
            OriginalNoHurtCam189RenderCanary.begin(
                3,fixture.gameClass,fixture.loader);

        // A read-only canary must NEVER authorize a game-field lease.
        OriginalNoHurtCam189RenderTransaction transaction=
            new OriginalNoHurtCam189RenderTransaction(
                OriginalNoHurtCam189Port.bind(fixture.gameClass,fixture.loader),3);
        require(!OriginalNoHurtCam189RenderHooks.admit(
            transaction,17L,true,true,true),
            "Read-only canary illegally admitted gameplay actions");
        for(int i=0;i<3;i++){
            frame();
            require(original()==7 && !transaction.hasPendingRestore() &&
                    transaction.entered()==0,
                "Passive original renderer modified a live field");
        }
        require(audit.await(1L) && audit.stable() &&
            audit.entries()==3 && audit.exits()==3 &&
            audit.playerEntries()==3 && audit.playerExits()==3 &&
            !audit.failed(),
            "Valid source renderer pairs were not admitted exactly");
        OriginalNoHurtCam189RenderCanary.end(audit);
        frame();
        require(audit.entries()==3 && audit.exits()==3 && original()==7,
            "Late renderer callback counted after close");

        // A cross-thread callback is unsafe: refuse the entire trial
        // without modifying the previously loaded game player.
        nextFixture();
        audit=OriginalNoHurtCam189RenderCanary.begin(
            2,fixture.gameClass,fixture.loader);
        frame();
        final AtomicReference<Throwable> unexpected=new AtomicReference<Throwable>();
        Thread foreign=new Thread(new Runnable(){
            @Override public void run(){
                try {frame();}
                catch(Throwable error){unexpected.set(error);}
            }
        },"R476-untrusted-foreign-render-callback");
        foreign.start();
        foreign.join(3000L);
        require(!foreign.isAlive() && unexpected.get()==null &&
            audit.await(1L) && audit.failed() && !audit.stable() &&
            audit.entries()==1 && audit.exits()==1 &&
            audit.playerEntries()==1 && audit.playerExits()==1 &&
            original()==7,
            "Foreign renderer callback escaped or activated a field");
        OriginalNoHurtCam189RenderCanary.end(audit);

        // A true JVM throwable from original bfk body is rethrown
        // unchanged, while the read-only trial fails closed.
        nextFixture();
        audit=OriginalNoHurtCam189RenderCanary.begin(
            2,fixture.gameClass,fixture.loader);
        R474OriginalRendererWeaveSmoke.throwBody=true;
        Throwable original=null;
        try {frame();}
        catch(InvocationTargetException wrapped){original=wrapped.getCause();}
        finally{R474OriginalRendererWeaveSmoke.throwBody=false;}
        require(original instanceof IllegalStateException &&
            "R474_ORIGINAL_RENDERER_BODY_THROW".equals(original.getMessage()) &&
            original.getSuppressed().length==0 &&
            audit.await(1L) && audit.failed() &&
            original()==7 && !transaction.hasPendingRestore(),
            "Read-only original renderer exception masked or wrote game state");
        OriginalNoHurtCam189RenderCanary.end(audit);

        // A world replacement inside a real JVM-rendered body must
        // invalidate the source-proven original player, without writing
        // to the old or the newly installed world.
        nextFixture();
        audit=OriginalNoHurtCam189RenderCanary.begin(
            2,fixture.gameClass,fixture.loader);
        R474OriginalRendererWeaveSmoke.swapWorld=true;
        try {frame();}
        finally{R474OriginalRendererWeaveSmoke.swapWorld=false;}
        require(audit.await(1L) && audit.failed() && !audit.stable() &&
            audit.playerEntries()==1 && audit.playerExits()==0 &&
            original()==7,
            "World replacement was not rejected by old-player source check");
        OriginalNoHurtCam189RenderCanary.end(audit);

        // Never attribute another module's pre-existing MAX sentinel to
        // this read-only source audit or silently overwrite its value.
        nextFixture();
        fixture.value.setInt(fixture.originalPlayer,Integer.MAX_VALUE);
        audit=OriginalNoHurtCam189RenderCanary.begin(
            2,fixture.gameClass,fixture.loader);
        frame();
        require(audit.await(1L) && audit.failed() &&
            audit.playerEntries()==0 && audit.playerExits()==0 &&
            original()==Integer.MAX_VALUE,
            "Existing foreign sentinel incorrectly admitted or modified");
        OriginalNoHurtCam189RenderCanary.end(audit);
        fixture.value.setInt(fixture.originalPlayer,7);

        require(!OriginalNoHurtCam189RenderCanary.observing() &&
            !OriginalNoHurtCam189RenderHooks.hasActionLease(),
            "R476 left an active callback/action session");
        System.out.println("R476_EXECUTED_READONLY_ORIGINAL_RENDER_CANARY_JAVA8_PASS "+
            "pairs=3 foreign=denied bodyThrowable=preserved "+
            "gameWrites=0 actionAdmissions=0");
        System.out.println("R477_ORIGINAL_PLAYER_FIELD_SOURCE_READONLY_JAVA8_PASS "+
            "enter=3 exit=3 worldSwap=denied priorSentinel=unchanged "+
            "fieldWrites=0");
    }
    private R476OriginalRenderCanarySmoke(){}
}
