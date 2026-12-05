package dev.slinkywinky.instrument;

import dev.slinkywinky.NoHurtCamFieldActions;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * R474: execute the SAME ASM5 try/finally bytecode weave that R473 applies
 * to pinned Mojang bfk, but against disposable generated vanilla-name classes.
 * The JVM verifier actually loads the transformed class and runs its method.
 */
public final class R474OriginalRendererWeaveSmoke {
    private static R469OriginalNoHurtCamPortSmoke.Fixture fixture;
    static boolean throwBody;
    static boolean swapWorld;
    private static boolean requestStopInBody;
    static boolean checkOneFrameSentinel;
    static int foreignFieldValue=-1;
    static boolean poisonOldRestore;
    static boolean openGuiDuringFrame;
    static int witnessedSentinelBodies;
    private static OriginalNoHurtCam189RenderHooks.StopReceipt bodyStop;
    private static int originalBodies;
    private static final long GENERATION=91L;

    private static void require(boolean good,String message){
        if(!good)throw new AssertionError(message);
    }

    /**
     * R477.2: executable ASM tests share this original-name callback body.
     * Each disposable test JVM must bind the identical in-memory fixture
     * used to invoke ave.av(), not the fixture from a different test main.
     * Production code never calls this test-only entry point.
     */
    static void bindSyntheticRendererFixture(
            R469OriginalNoHurtCamPortSmoke.Fixture candidate) {
        if(candidate==null || candidate.game==null ||
           candidate.gameClass==null || candidate.loader==null)
            throw new IllegalArgumentException("Invalid disposable renderer fixture");
        fixture=candidate;
        throwBody=false;
        swapWorld=false;
        requestStopInBody=false;
        checkOneFrameSentinel=false;
        foreignFieldValue=-1;
        poisonOldRestore=false;
        openGuiDuringFrame=false;
        witnessedSentinelBodies=0;
        bodyStop=null;
    }

    /** Called by woven bfk.a's original, unmodified fixture body. */
    public static void duringFrame(){
        ++originalBodies;
        if(checkOneFrameSentinel){
            try {
                require(fixture!=null &&
                    fixture.value.getInt(fixture.originalPlayer)==
                        NoHurtCamFieldActions.SENTINEL,
                    "R478 original renderer body did not observe MAX action");
                ++witnessedSentinelBodies;
            }catch(IllegalAccessException unexpected){
                throw new AssertionError(unexpected);
            }
        }
        if(requestStopInBody){
            final AtomicReference<OriginalNoHurtCam189RenderHooks.StopReceipt> item=
                new AtomicReference<OriginalNoHurtCam189RenderHooks.StopReceipt>();
            Thread producer=new Thread(new Runnable(){
                @Override public void run(){
                    item.set(OriginalNoHurtCam189RenderHooks.requestStop());
                }
            },"R475-off-owner-request-during-original-body");
            producer.start();
            try {producer.join(3000L);}
            catch(InterruptedException stopped){
                Thread.currentThread().interrupt();
                throw new IllegalStateException(stopped);
            }
            require(!producer.isAlive() && item.get()!=null &&
                    !item.get().acknowledged(),
                "Owner stop was acknowledged before renderer completion");
            bodyStop=item.get();
        }
        if(swapWorld){
            try {fixture.world.set(fixture.game,new Object());}
            catch(IllegalAccessException error){throw new AssertionError(error);}
        }
        if(openGuiDuringFrame){
            try {
                fixture.gui.set(fixture.game,
                    fixture.loader.loadClass("axu").newInstance());
            }catch(ReflectiveOperationException error){
                throw new AssertionError(error);
            }
        }
        if(foreignFieldValue>=0){
            try {fixture.value.setInt(fixture.originalPlayer,foreignFieldValue);}
            catch(IllegalAccessException error){throw new AssertionError(error);}
        }
        // R480 disposable test only: force an initially un-restorable
        // old-player int AFTER an actual MAX write, to exercise the
        // owner-stop recovery barrier without modifying Minecraft.
        if(poisonOldRestore){
            try {fixture.value.setInt(fixture.originalPlayer,-1);}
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

        // R475: an external producer requests stop; it CANNOT restore MAX.
        // The next authenticated original render callback restores and ACKs.
        tx=newTransaction();
        require(OriginalNoHurtCam189RenderHooks.admit(
            tx,GENERATION,true,true,true),
            "R475 controlled original renderer admission refused");
        frame();
        require(tx.entered()==1 && tx.paired()==1 &&
            tx.hasPendingRestore() &&
            fixture.value.getInt(fixture.originalPlayer)==
                NoHurtCamFieldActions.SENTINEL,
            "R475 pre-stop field baseline not held");
        final AtomicReference<OriginalNoHurtCam189RenderHooks.StopReceipt> request=
            new AtomicReference<OriginalNoHurtCam189RenderHooks.StopReceipt>();
        final AtomicBoolean foreignRetireDenied=new AtomicBoolean();
        Thread external=new Thread(new Runnable(){
            @Override public void run(){
                request.set(OriginalNoHurtCam189RenderHooks.requestStop());
                try {OriginalNoHurtCam189RenderHooks.retire();}
                catch(IllegalStateException expected){
                    foreignRetireDenied.set(true);
                }
            }
        },"R475-foreign-no-hurt-cam-stop-request");
        external.start();
        external.join(3000L);
        require(!external.isAlive() && request.get()!=null &&
            !request.get().acknowledged() && foreignRetireDenied.get() &&
            tx.hasPendingRestore() &&
            fixture.value.getInt(fixture.originalPlayer)==
                NoHurtCamFieldActions.SENTINEL,
            "Foreign renderer producer falsely acknowledged or restored MAX");
        require(!OriginalNoHurtCam189RenderHooks.admit(
            tx,GENERATION,true,true,true),
            "Pending stop let another renderer action lease start");
        frame();
        require(request.get().acknowledged() && tx.isClosed() &&
            !tx.hasPendingRestore() && tx.entered()==1 && tx.paired()==1 &&
            fixture.value.getInt(fixture.originalPlayer)==7 &&
            OriginalNoHurtCam189RenderHooks.requestStop()==null,
            "R475 render-owner stop did not restore and acknowledge once");
        frame();
        require(fixture.value.getInt(fixture.originalPlayer)==7,
            "R475 stopped renderer restarted field writes");

        // Stop requested while bfk's original code is executing, followed
        // by a real exception: only its catch-all may acknowledge release.
        tx=newTransaction();
        require(OriginalNoHurtCam189RenderHooks.admit(
            tx,GENERATION,true,true,true),
            "R475 mid-frame stop lease was not admitted");
        requestStopInBody=throwBody=true;
        original=null;
        try {frame();}
        catch(InvocationTargetException wrapped){original=wrapped.getCause();}
        require(original instanceof IllegalStateException &&
            "R474_ORIGINAL_RENDERER_BODY_THROW".equals(original.getMessage()) &&
            original.getSuppressed().length==0 && bodyStop!=null &&
            bodyStop.acknowledged() && tx.isClosed() &&
            !tx.hasPendingRestore() &&
            fixture.value.getInt(fixture.originalPlayer)==7,
            "R475 mid-frame stop failed original exception cleanup");
        requestStopInBody=throwBody=false;bodyStop=null;
        System.out.println("R475_OWNER_STOP_ACK_AFTER_RESTORE_PASS "+
            "foreign=unacknowledged untilRender=restored "+
            "midframeThrowable=preserved noStaleWrite=true");
    }
}
