package dev.slinkywinky.instrument;

import dev.slinkywinky.NoHurtCamFieldActions;

/**
 * R470: generated vanilla-name ave.av() -> bfk.a(FJ)V callsite.
 * No game or user process is attached; original field action is real.
 */
public final class R470OriginalNoHurtCamRenderTransactionSmoke {
    private static R469OriginalNoHurtCamPortSmoke.Fixture fixture;
    private static OriginalNoHurtCam189RenderTransaction transaction;
    private static boolean authorize,selected,swapAfterEntry;
    private static int accepted,paired,refused,observedSentinels;
    private static boolean currentAccepted;
    private static boolean throwDuringFrame,throwAfterEntry,throwBeforeExit;
    private static boolean poisonBeforeFailure;
    private static int exceptions,restoredExceptions;
    private static final long GENERATION=41L;

    private static void require(boolean valid,String message){
        if(!valid)throw new AssertionError(message);
    }

    /** Called only by the generated source-shape renderer. */
    public static void onEntry(){
        currentAccepted=transaction.preFrame(GENERATION,authorize,selected);
        if(currentAccepted){
            ++accepted;
            try {
                require(fixture.value.getInt(fixture.originalPlayer)==
                    NoHurtCamFieldActions.SENTINEL,
                    "No Hurt Cam pre-render did not write original int");
            }catch(IllegalAccessException unexpected){
                throw new AssertionError(unexpected);
            }
            ++observedSentinels;
            if(swapAfterEntry){
                try {fixture.world.set(fixture.game,new Object());}
                catch(IllegalAccessException unexpected){
                    throw new AssertionError(unexpected);
                }
            }
            if(poisonBeforeFailure){
                // Simulate a second writer corrupting the SAME old
                // maxHurtTime field. The cleanup must fail closed rather
                // than claim restoration, preserving the original cause.
                try {fixture.value.setInt(fixture.originalPlayer,-1);}
                catch(IllegalAccessException unexpected){
                    throw new AssertionError(unexpected);
                }
            }
            if(throwAfterEntry)
                throw new IllegalStateException(
                    "R472_ENTRY_CALLBACK_THROW");
        }else ++refused;
    }

    /** Synthetic renderer operation; throw from inside the bfk body. */
    public static void onDuringFrame(){
        if(throwDuringFrame)
            throw new IllegalArgumentException("R471_SYNTHETIC_RENDERER_THROW");
    }
    /** Synthetic Java8 bfk catch-all: restore before original rethrow. */
    public static void onExceptional(Throwable original){
        ++exceptions;
        if(currentAccepted &&
           transaction.exceptionalExit(GENERATION,original))
            ++restoredExceptions;
        currentAccepted=false;
    }

    /** Called only by the same generated source-shape renderer. */
    public static void onExit(){
        if(currentAccepted && throwBeforeExit)
            throw new IllegalStateException("R472_EXIT_CALLBACK_THROW");
        if(currentAccepted && transaction.postFrame(GENERATION))++paired;
        currentAccepted=false;
    }

    private static void frame()throws Exception{
        fixture.gameClass.getMethod("av").invoke(fixture.game);
    }

    public static void main(String[] args)throws Exception{
        require(args.length==0,"No external source allowed");
        fixture=new R469OriginalNoHurtCamPortSmoke.Fixture(false,false);
        OriginalNoHurtCam189Port port=OriginalNoHurtCam189Port.bind(
            fixture.gameClass,fixture.loader);
        transaction=new OriginalNoHurtCam189RenderTransaction(port,3);
        authorize=false;selected=true;
        require(!transaction.preFrame(GENERATION,true,true),
            "Direct unverified callback frame admitted");
        frame();
        require(refused==1 && accepted==0 && paired==0 &&
            fixture.value.getInt(fixture.originalPlayer)==7,
            "Unpermitted source frame mutated No Hurt Cam");
        authorize=true;selected=true;
        for(int i=0;i<3;i++)frame();
        require(accepted==3 && paired==3 && observedSentinels==3 &&
            transaction.entered()==3 && transaction.paired()==3 &&
            transaction.isClosed() && !transaction.hasPendingRestore() &&
            fixture.value.getInt(fixture.originalPlayer)==7,
            "Three exact callback pairs failed to restore original field");
        frame();
        require(refused==2 && accepted==3 &&
            fixture.value.getInt(fixture.originalPlayer)==7,
            "Closed finite trial was reactivated");

        // Change the active game world inside an accepted renderer callback.
        fixture=new R469OriginalNoHurtCamPortSmoke.Fixture(false,false);
        port=OriginalNoHurtCam189Port.bind(fixture.gameClass,fixture.loader);
        transaction=new OriginalNoHurtCam189RenderTransaction(port,6);
        swapAfterEntry=true;authorize=true;selected=true;
        frame();
        require(transaction.isClosed() && !transaction.hasPendingRestore() &&
            fixture.value.getInt(fixture.originalPlayer)==7,
            "Old original entity sentinel was stranded after world change");

        // A genuine disable on a later renderer callback releases MAX.
        fixture=new R469OriginalNoHurtCamPortSmoke.Fixture(false,false);
        port=OriginalNoHurtCam189Port.bind(fixture.gameClass,fixture.loader);
        transaction=new OriginalNoHurtCam189RenderTransaction(port,6);
        swapAfterEntry=false;selected=true;authorize=true;
        frame();
        require(transaction.hasPendingRestore() &&
            fixture.value.getInt(fixture.originalPlayer)==
                NoHurtCamFieldActions.SENTINEL,
            "Source-enabled state missing between render frames");
        selected=false;
        frame();
        require(transaction.isClosed() && !transaction.hasPendingRestore() &&
            fixture.value.getInt(fixture.originalPlayer)==7,
            "Unselected original module did not restore sentinel");
        System.out.println("R470_ORIGINAL_RENDER_PAIR_NO_HURT_CAM_PASS "+
            "pairs=3 restored=exact worldSwap=restored disable=restored "+
            "unverified=denied autoActivation=0");

        // R471: the genuine JVM throw path bypasses all RETURN opcodes.
        // The generated bfk catch-all must release MAX on the SAME owner
        // and rethrow the original cause, including after player/world swap.
        for(int variant=0;variant<2;variant++){
            fixture=new R469OriginalNoHurtCamPortSmoke.Fixture(false,false);
            port=OriginalNoHurtCam189Port.bind(fixture.gameClass,fixture.loader);
            transaction=new OriginalNoHurtCam189RenderTransaction(port,6);
            selected=authorize=throwDuringFrame=true;
            swapAfterEntry=variant==1;
            final int wasExceptions=exceptions;
            final int wasRestored=restoredExceptions;
            Throwable actual=null;
            try {frame();}
            catch(java.lang.reflect.InvocationTargetException wrapped){
                actual=wrapped.getCause();
            }
            require(actual instanceof IllegalArgumentException &&
                "R471_SYNTHETIC_RENDERER_THROW".equals(actual.getMessage()) &&
                actual.getSuppressed().length==0,
                "R471 must preserve exact renderer failure cause");
            require(exceptions==wasExceptions+1 &&
                restoredExceptions==wasRestored+1 &&
                transaction.isClosed() && !transaction.hasPendingRestore() &&
                fixture.value.getInt(fixture.originalPlayer)==7,
                "R471 implicit renderer exception stranded MAX sentinel");
            throwDuringFrame=false;swapAfterEntry=false;
        }

        // Exception without admitted authorization cannot modify fields.
        fixture=new R469OriginalNoHurtCamPortSmoke.Fixture(false,false);
        port=OriginalNoHurtCam189Port.bind(fixture.gameClass,fixture.loader);
        transaction=new OriginalNoHurtCam189RenderTransaction(port,6);
        authorize=false;selected=true;throwDuringFrame=true;
        Throwable denied=null;
        try {frame();}
        catch(java.lang.reflect.InvocationTargetException wrapped){
            denied=wrapped.getCause();
        }
        require(denied instanceof IllegalArgumentException &&
            fixture.value.getInt(fixture.originalPlayer)==7 &&
            !transaction.hasPendingRestore(),
            "R471 refused exception changed unowned original field");
        System.out.println("R471_RENDERER_EXCEPTION_RESTORE_PASS "+
            "normal=exact worldSwap=exact denied=unchanged originalThrowable=preserved");

        // R472: non-vanilla callbacks are also in the protected region.
        // Both normal and world-changed frames must restore the sentinel
        // even if the entry callback throws AFTER the field write.
        for(int variant=0;variant<4;variant++){
            fixture=new R469OriginalNoHurtCamPortSmoke.Fixture(false,false);
            port=OriginalNoHurtCam189Port.bind(fixture.gameClass,fixture.loader);
            transaction=new OriginalNoHurtCam189RenderTransaction(port,6);
            selected=authorize=true;
            throwDuringFrame=false;
            throwAfterEntry=(variant&1)==0;
            throwBeforeExit=!throwAfterEntry;
            swapAfterEntry=(variant&2)!=0;
            final int earlier=exceptions, earlierRestored=restoredExceptions;
            Throwable actual=null;
            try {frame();}
            catch(java.lang.reflect.InvocationTargetException wrapped){
                actual=wrapped.getCause();
            }
            require(actual instanceof IllegalStateException &&
                (throwAfterEntry?"R472_ENTRY_CALLBACK_THROW":
                    "R472_EXIT_CALLBACK_THROW").equals(actual.getMessage()) &&
                actual.getSuppressed().length==0,
                "R472 original callback throwable was masked");
            require(exceptions==earlier+1 &&
                restoredExceptions==earlierRestored+1 &&
                transaction.isClosed() && !transaction.hasPendingRestore() &&
                fixture.value.getInt(fixture.originalPlayer)==7,
                "R472 callback exception stranded old player field");
            throwAfterEntry=false;throwBeforeExit=false;swapAfterEntry=false;
        }

        // Failed restoration must leave a pending obligation, append the
        // exact cleanup failure as suppressed and NOT replace the renderer
        // exception. A later owner-thread repair may explicitly retire it.
        fixture=new R469OriginalNoHurtCamPortSmoke.Fixture(false,false);
        port=OriginalNoHurtCam189Port.bind(fixture.gameClass,fixture.loader);
        transaction=new OriginalNoHurtCam189RenderTransaction(port,6);
        authorize=selected=throwAfterEntry=poisonBeforeFailure=true;
        final int beforeFailedRestore=restoredExceptions;
        Throwable original=null;
        try {frame();}
        catch(java.lang.reflect.InvocationTargetException wrapped){
            original=wrapped.getCause();
        }
        require(original instanceof IllegalStateException &&
            "R472_ENTRY_CALLBACK_THROW".equals(original.getMessage()) &&
            original.getSuppressed().length==1 &&
            transaction.hasPendingRestore() && !transaction.isClosed() &&
            restoredExceptions==beforeFailedRestore,
            "R472 failed restore was masked or falsely acknowledged");
        fixture.value.setInt(fixture.originalPlayer,
            NoHurtCamFieldActions.SENTINEL);
        transaction.close();
        require(!transaction.hasPendingRestore() && transaction.isClosed() &&
            fixture.value.getInt(fixture.originalPlayer)==7,
            "R472 later exact owner recovery failed");
        throwAfterEntry=false;poisonBeforeFailure=false;
        System.out.println("R472_RENDER_CALLBACK_EXCEPTION_FENCE_PASS "+
            "entry=2 exit=2 worldSwap=2 restoreFailure=suppressed "+
            "pendingLease=preserved finalRestore=exact");
    }
}
