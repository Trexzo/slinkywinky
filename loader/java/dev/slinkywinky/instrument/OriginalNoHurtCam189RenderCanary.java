package dev.slinkywinky.instrument;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import dev.slinkywinky.NoHurtCamFieldActions;

/**
 * R476: explicit, bounded, READ-ONLY live admission of the R473
 * exception-safe original 1.8.9 renderer weave.
 *
 * The instrumented method invokes OriginalNoHurtCam189RenderHooks,
 * but no action lease is created and there are no field writes.
 * A CI fixture exercises the same observer without launching Minecraft.
 */
public final class OriginalNoHurtCam189RenderCanary {
    static final class FrameAudit {
        private final int limit;
        private final CountDownLatch completed=new CountDownLatch(1);
        private final Class<?> gameSource;
        private final ClassLoader sourceLoader;
        private Thread owner;
        private OriginalNoHurtCam189Port inFramePlayer;
        private int entries,exits,playerEntries,playerExits;
        private boolean between,failed,closed;

        FrameAudit(int maxFrames,Class<?> admittedGame,ClassLoader admittedLoader){
            if(maxFrames<1 || maxFrames>60)
                throw new IllegalArgumentException("Invalid bounded renderer canary");
            if((admittedGame==null)!=(admittedLoader==null) ||
               (admittedGame!=null &&
                (!"ave".equals(admittedGame.getName()) ||
                 admittedGame.getClassLoader()!=admittedLoader)))
                throw new IllegalArgumentException("R477 wrong original player source");
            limit=maxFrames;
            gameSource=admittedGame;
            sourceLoader=admittedLoader;
        }
        private void fail(){
            failed=true;
            completed.countDown();
        }
        private boolean sourceCallsite(){
            return RenderFrameGate.hasOriginalCallsite(
                Thread.currentThread().getStackTrace());
        }
        synchronized void enter(){
            if(closed || failed || exits==limit)return;
            try {
                Thread thread=Thread.currentThread();
                if((owner!=null && owner!=thread) ||
                   !sourceCallsite() || between || entries>=limit) {
                    fail();
                    return;
                }
                if(owner==null)owner=thread;
                if(gameSource!=null){
                    // R477: original 1.8.9 source class was SHA and
                    // classloader admitted BEFORE the live weave. Bind
                    // on this exact renderer thread, never the Attach thread.
                    final OriginalNoHurtCam189Port player=
                        OriginalNoHurtCam189Port.bind(gameSource,sourceLoader);
                    final int observed=player.readMaxHurtTime();
                    if(observed==NoHurtCamFieldActions.SENTINEL){
                        fail(); // Another writer may already own the field.
                        return;
                    }
                    inFramePlayer=player;
                    ++playerEntries;
                }
                ++entries;
                between=true;
            }catch(Throwable failure){fail();}
        }
        synchronized void exit(){
            if(closed || failed || exits==limit)return;
            try {
                if(Thread.currentThread()!=owner || !between ||
                   !sourceCallsite()){
                    fail();
                    return;
                }
                if(gameSource!=null){
                    // Port refuses a swapped world, replaced player or
                    // foreign owner. Do NOT compare the changing integer
                    // value itself: gameplay may legitimately update it.
                    if(inFramePlayer==null ||
                       inFramePlayer.readMaxHurtTime()==
                           NoHurtCamFieldActions.SENTINEL){
                        fail();
                        return;
                    }
                    ++playerExits;
                    inFramePlayer=null;
                }
                between=false;
                ++exits;
                if(exits==limit)completed.countDown();
            }catch(Throwable failure){fail();}
        }
        synchronized void exceptional(){
            if(closed || failed)return;
            fail(); // Observed a real renderer throw: no success receipt.
        }
        synchronized void close(){
            closed=true;
            inFramePlayer=null; // Drop the exact old game entity reference.
            completed.countDown();
        }
        synchronized boolean stable(){
            return !failed && !between && entries==limit && exits==limit &&
                   (gameSource==null ||
                    (playerEntries==limit && playerExits==limit)) &&
                   owner!=null;
        }
        synchronized int entries(){return entries;}
        synchronized int exits(){return exits;}
        synchronized int playerEntries(){return playerEntries;}
        synchronized int playerExits(){return playerExits;}
        synchronized boolean failed(){return failed;}
        boolean await(long seconds) throws InterruptedException {
            return completed.await(seconds,TimeUnit.SECONDS);
        }
    }

    private static volatile FrameAudit active;

    /** Only the R476 preflight path or a passive test can begin sampling. */
    static synchronized FrameAudit begin(int maxFrames){
        return begin(maxFrames,null,null);
    }

    /** Original in-world player read-only proof; no writes or JNI. */
    static synchronized FrameAudit begin(int maxFrames,
            Class<?> admittedGame,ClassLoader admittedLoader){
        // Coordinate atomic admission with synchronized Hooks.admit.
        // Lock order Canary -> Hooks. Hooks reads only a volatile flag.
        synchronized(OriginalNoHurtCam189RenderHooks.class){
            if(active!=null)
                throw new IllegalStateException("R476 already observing");
            // R478 operator-only finite game-field trial and R476 passive
            // source canary must never overlap, even between request time
            // and the first actual original renderer callback.
            if(OriginalNoHurtCam189RenderTrial.armed())
                throw new IllegalStateException(
                    "R476 field-action trial already armed");
            if(OriginalNoHurtCam189RenderHooks.hasActionLease())
                throw new IllegalStateException(
                    "No read-only canary during a gameplay lease");
            final FrameAudit trial=new FrameAudit(
                maxFrames,admittedGame,admittedLoader);
            active=trial;
            return trial;
        }
    }
    // Test-only retirement: no live class was retransformed by begin().
    static synchronized void end(FrameAudit trial){
        if(active==trial)active=null;
        trial.close();
    }
    private static synchronized void finishAfterRestoration(
            FrameAudit trial,boolean restored){
        trial.close();
        // Keep the passive action-denial gate forever when restoration
        // is uncertain. An external test request is never an unlock.
        if(restored && active==trial)active=null;
    }
    static boolean observing(){return active!=null;}

    // All three callbacks are deliberately exception-suppressing, so a
    // diagnostic can never change the normal Mojang renderer semantics.
    static void onEntry(){
        FrameAudit trial=active;
        if(trial!=null)trial.enter();
    }
    static void onExit(){
        FrameAudit trial=active;
        if(trial!=null)trial.exit();
    }
    static void onThrowable(Throwable original){
        FrameAudit trial=active;
        if(trial!=null)trial.exceptional();
    }

    /**
     * Called with the process-wide instrumentation gate already acquired.
     * The SHA-verified original ave/bfk loader is checked BEFORE any
     * bytecode transformer registration or canary session begins.
     */
    public static void start(final Instrumentation instrumentation)
            throws Exception {
        final Class<?> target;
        try {
            target=RendererLivePreflight.admit(instrumentation);
            InstrumentationProbe.verifyCallbackVisibility(target);
            final ClassLoader loader=target.getClassLoader();
            if(Class.forName(OriginalNoHurtCam189RenderHooks.class.getName(),
                             false,loader)!=OriginalNoHurtCam189RenderHooks.class ||
               Class.forName(OriginalNoHurtCam189RenderCanary.class.getName(),
                             false,loader)!=OriginalNoHurtCam189RenderCanary.class)
                throw new IllegalStateException("R476 wrong callback classloader");
        }catch(RendererLivePreflight.InspectorRemovalUncertain uncertain){
            // A potentially leaked preflight transformer means NO reattach.
            throw uncertain;
        }catch(Exception admissionFailure){
            InstrumentationProbe.finishUnmodifiedRenderAdmission();
            throw admissionFailure;
        }

        // A preexisting action lease can NEVER coexist with this canary.
        // No R476 path grants an action lease, native click, or module state.
        final FrameAudit trial;
        try {
            Class<?> originalPlayerOwner=Class.forName(
                "ave",false,target.getClassLoader());
            trial=begin(8,originalPlayerOwner,target.getClassLoader());
        }
        catch(RuntimeException denied){
            // Begin failed BEFORE transformer registration, so the shared
            // instrumentation gate can be released without retransformation.
            InstrumentationProbe.finishUnmodifiedRenderAdmission();
            throw denied;
        }
        final AtomicInteger changed=new AtomicInteger();
        final ClassFileTransformer weave=new ClassFileTransformer(){
            @Override public byte[] transform(ClassLoader owner,String name,
                    Class<?> type,ProtectionDomain domain,byte[] raw){
                if(type!=target)return null;
                changed.incrementAndGet();
                try {
                    // Runtime VM serialization may differ from original JAR
                    // bytes; admission validates exact pinned source AND
                    // bytecode execution-shape equivalence before weaving.
                    return OriginalNoHurtCam189RendererWeaver.weavePinnedRuntime(
                        target,raw);
                }catch(Exception rejected){
                    throw new IllegalStateException(
                        "R476 altered original renderer source refused",rejected);
                }
            }
        };
        boolean registered=false,removed=false;
        Throwable failure=null;
        try {
            instrumentation.addTransformer(weave,true);
            registered=true;
            instrumentation.retransformClasses(target);
        }catch(Throwable fault){failure=fault;}
        finally{
            if(registered){
                try {removed=instrumentation.removeTransformer(weave);}
                catch(Throwable leak){failure=leak;}
            }
        }
        if(failure!=null || changed.get()!=1 || !removed){
            trial.close();
            // Never retransform while the changing weaver could be leaked.
            boolean restored=removed &&
                RendererFrameDiagnostic.restore(instrumentation,target);
            finishAfterRestoration(trial,restored);
            InstrumentationProbe.finishRenderDiagnostic(restored);
            throw new IllegalStateException(
                "R476 renderer installation/transformer removal unverified",
                failure);
        }

        Thread cleanup=new Thread(new Runnable(){
            @Override public void run(){
                boolean complete=false;
                try {complete=trial.await(12L);}
                catch(InterruptedException interrupted){
                    Thread.currentThread().interrupt();
                }
                final boolean stable=complete && trial.stable();
                trial.close(); // Late callback observations safely inert.
                final boolean restored=RendererFrameDiagnostic.restore(
                    instrumentation,target);
                finishAfterRestoration(trial,restored);
                if(restored)
                    System.out.println("R476_ORIGINAL_RENDERER_RESTORE_PASS");
                else
                    System.err.println("R476_ORIGINAL_RENDERER_RESTORE_UNCERTAIN");
                if(stable && restored)
                    System.out.println(
                        "R477_ORIGINAL_PLAYER_FIELD_READONLY_PASS "+
                        "enter=8 exit=8 source=ave.h:bew.pr.av fieldWrites=0");
                if(stable && restored)
                    System.out.println(
                        "R476_ORIGINAL_RENDER_CANARY_READONLY_PASS "+
                        "entered=8 paired=8 fieldWrites=0 moduleActions=0");
                else
                    System.err.println(
                        "R476_ORIGINAL_RENDER_CANARY_UNVERIFIED "+
                        "entered="+trial.entries()+" paired="+trial.exits()+
                        " failed="+trial.failed()+" complete="+complete);
                InstrumentationProbe.finishRenderDiagnostic(restored);
                // Only a verified restoration may release the shared
                // process-wide gate. A restoration marker alone is NOT
                // permission to begin another Java 8 Attach session.
                if(restored)
                    System.out.println(
                        "R81_ORIGINAL_RENDER_ADMISSION_RELEASED_PASS");
                System.out.flush();
            }
        },"SlinkyWinky-R476-Source-Restore");
        cleanup.setDaemon(true);
        cleanup.start();
    }

    private OriginalNoHurtCam189RenderCanary(){}
}
