package dev.slinkywinky.instrument;

import dev.slinkywinky.NoHurtCamFieldActions;
import java.lang.reflect.InvocationTargetException;

/**
 * R474: execute the SAME ASM5 try/finally bytecode weave that R473 applies
 * to pinned Mojang bfk, but against disposable generated vanilla-name classes.
 * The JVM verifier actually loads the transformed class and runs its method.
 */
public final class R474OriginalRendererWeaveSmoke {
    private static R469OriginalNoHurtCamPortSmoke.Fixture fixture;
    private static boolean throwBody,swapWorld;
    private static int originalBodies;
    private static final long GENERATION=91L;

    private static void require(boolean good,String message){
        if(!good)throw new AssertionError(message);
    }

    /** Called by woven bfk.a's original, unmodified fixture body. */
    public static void duringFrame(){
        ++originalBodies;
        if(swapWorld){
            try {fixture.world.set(fixture.game,new Object());}
            catch(IllegalAccessException error){throw new AssertionError(error);}
        }
        if(throwBody)
            throw new IllegalStateException("R474_ORIGINAL_RENDERER_BODY_THROW");
    }

    private static void frame()throws Exception{
        fixture.gameClass.getMethod("av").invoke(fixture.game);
    }

    private static OriginalNoHurtCam189RenderTransaction newTransaction()
            throws Exception {
        fixture=new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true);
        OriginalNoHurtCam189Port port=OriginalNoHurtCam189Port.bind(
            fixture.gameClass,fixture.loader);
        return new OriginalNoHurtCam189RenderTransaction(port,3);
    }

    public static void main(String[] args)throws Exception{
        require(args.length==0,"No external source allowed");
        OriginalNoHurtCam189RenderTransaction tx=newTransaction();

        // The production API cannot be called on fixture bytes: it accepts
        // ONLY the immutable Mojang SHA-256, never an arbitrary caller hash.
        boolean refused=false;
        try {
            byte[] generated=fixture.loader.classes.get("bfk");
            OriginalNoHurtCam189RendererWeaver.weavePinnedOriginal(generated);
        }catch(IllegalArgumentException expected){refused=true;}
        require(refused,"Synthetic bytecode admitted as Mojang original");

        // A syntactically valid fake module request is insufficient.
        require(!OriginalNoHurtCam189RenderHooks.admit(
            tx,GENERATION,false,true,true) &&
            !OriginalNoHurtCam189RenderHooks.admit(
            tx,GENERATION,true,false,true) &&
            !OriginalNoHurtCam189RenderHooks.admit(
            tx,GENERATION,true,true,false),
            "Forged source, permission or selection activated gameplay");
        frame();
        require(originalBodies==1 &&
            fixture.value.getInt(fixture.originalPlayer)==7 &&
            !tx.hasPendingRestore(),
            "Default inactive woven bfk mutated original field");

        require(OriginalNoHurtCam189RenderHooks.admit(
            tx,GENERATION,true,true,true),
            "Explicit owner/source admission refused");
        require(!OriginalNoHurtCam189RenderHooks.admit(
            tx,GENERATION,true,true,true),
            "Overlapping renderer action lease was admitted");
        for(int i=0;i<3;i++){
            frame();
            require(tx.entered()==i+1 && tx.paired()==i+1,
                "Original-name callback not paired in transformed JVM class");
            require(fixture.value.getInt(fixture.originalPlayer)==
                (i==2?7:NoHurtCamFieldActions.SENTINEL),
                "Original transformed renderer field baseline diverged");
        }
        require(tx.isClosed() && !tx.hasPendingRestore(),
            "Third frame did not retire original renderer action");
        frame();
        require(fixture.value.getInt(fixture.originalPlayer)==7,
            "Inactive post-retirement renderer changed entity field");

        // The actual JVM ATHROW path (not a synthetic callback directly)
        // must trigger the catch-all injected by the source weaver.
        tx=newTransaction();
        require(OriginalNoHurtCam189RenderHooks.admit(
            tx,GENERATION,true,true,true),
            "Throw-path lease admission refused");
        throwBody=true;
        Throwable original=null;
        try {frame();}
        catch(InvocationTargetException wrapped){original=wrapped.getCause();}
        require(original instanceof IllegalStateException &&
            "R474_ORIGINAL_RENDERER_BODY_THROW".equals(original.getMessage()) &&
            original.getSuppressed().length==0 &&
            tx.isClosed() && !tx.hasPendingRestore() &&
            fixture.value.getInt(fixture.originalPlayer)==7,
            "Woven source renderer ATHROW failed exact restoration");
        throwBody=false;

        tx=newTransaction();
        require(OriginalNoHurtCam189RenderHooks.admit(
            tx,GENERATION,true,true,true),
            "Changed-world exception lease admission refused");
        throwBody=swapWorld=true;
        original=null;
        try {frame();}
        catch(InvocationTargetException wrapped){original=wrapped.getCause();}
        require(original instanceof IllegalStateException &&
            "R474_ORIGINAL_RENDERER_BODY_THROW".equals(original.getMessage()) &&
            original.getSuppressed().length==0 &&
            tx.isClosed() && !tx.hasPendingRestore() &&
            fixture.value.getInt(fixture.originalPlayer)==7,
            "Woven renderer failed old-player restore on world replacement");
        throwBody=swapWorld=false;

        System.out.println("R474_EXECUTED_SOURCE_WEAVER_JAVA8_PASS "+
            "sha=fakeRejected callbacks=paired3 implicitATHROW=restored "+
            "worldSwap=restored disabled=unchanged");
    }
}
