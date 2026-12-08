package dev.slinkywinky;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R540: TWO genuine independent first-party native C++ module owners
 * loaded by ONE real Java8 JVM with one slinkywinky_jni library.
 *
 * Tests No Jump Delay event-17 and No Hit Delay event-14 simultaneous
 * selection, source generation, independent disable, teardown, and
 * foreign-thread denial. No Minecraft, packet, key or game memory write.
 */
public final class R540TwoNativeOwnersOneJvmSmoke {
    private static void must(boolean yes,String why) {
        if(!yes)throw new AssertionError("R540 "+why);
    }
    private static SprintObservationProbe.ModuleDecision jump(
            SprintObservationProbe source,long time,long generation,
            boolean game,int cooldown) {
        return source.observeModules(
            new long[]{time,generation},
            new int[]{game?3:0,0,0,0,0,0,0,0},
            new double[]{0,0,0,0,0,0},
            new float[]{0,0},
            new float[]{0,0,0.1f},
            new int[]{game?1:0,cooldown,0,0,-1},
            new float[]{1f,1f,1f});
    }
    private static R536NoHitDelayNative.Decision hit(
            R536NoHitDelayNative nativeHit,long generation,long event,
            boolean game,boolean attack,int cooldown) {
        return nativeHit.evaluate(generation,event,
            new int[]{game?1:0,attack?1:0,cooldown,0,1,1,0});
    }
    private static void noOtherModules(SprintObservationProbe probe) {
        for(String module:new String[]{SprintObservationProbe.MODULE_NAME,
                SprintObservationProbe.NO_SLOW,
                SprintObservationProbe.ANTI_DEBUFF}) {
            SprintObservationProbe.ControlState current=
                probe.moduleState(module);
            must(!current.requestedEnabled && !current.activeInWorld,
                "unexpected independent source module enabled "+module);
        }
    }

    public static void main(String[] args)throws Exception {
        must(args.length==0,"actual game input not permitted");
        final SprintObservationProbe nativeJump=new SprintObservationProbe();
        final R536NoHitDelayNative nativeHit=new R536NoHitDelayNative();
        boolean jumpClosed=false,hitClosed=false;
        try {
            // R540.1: the source Sprint controller initializes with Sprint
            // selected. The isolated R533 gameplay owner explicitly
            // de-selects every unrelated native module before admitting a
            // gameplay source. This test must mirror that real initialization
            // rather than invent a default-OFF ABI.
            for(String module:new String[]{
                    SprintObservationProbe.MODULE_NAME,
                    SprintObservationProbe.NO_SLOW,
                    SprintObservationProbe.NO_JUMP_DELAY,
                    SprintObservationProbe.ANTI_DEBUFF}) {
                nativeJump.setModuleEnabled(module,false);
            }
            must(!nativeJump.moduleState(
                    SprintObservationProbe.NO_JUMP_DELAY).requestedEnabled &&
                 !nativeHit.state().requested,
                 "explicit native owner baseline not OFF");
            noOtherModules(nativeJump);

            // BOTH module selections are independently owned by native C++.
            nativeJump.setModuleEnabled(
                SprintObservationProbe.NO_JUMP_DELAY,true);
            must(nativeJump.moduleState(
                SprintObservationProbe.NO_JUMP_DELAY).requestedEnabled,
                "native event17 owner failed selection ACK");
            must(nativeHit.request(true).requested,
                "native event14 owner failed independent selection ACK");

            final long time=Math.max(1000L,System.nanoTime()/1000000L);
            SprintObservationProbe.ModuleDecision j=
                jump(nativeJump,time,1,true,5);
            R536NoHitDelayNative.Decision h=
                hit(nativeHit,1,1,true,true,6);
            must(j.sprint.admitted && j.sprint.worldReady &&
                 j.hasJumpTicks && j.proposedJumpTicks==0 &&
                 nativeJump.moduleState(
                    SprintObservationProbe.NO_JUMP_DELAY).activeInWorld,
                "real native event17 did not propose jump cooldown clear");
            must(h.admitted && h.clearClickCounter &&
                 h.requested && h.active && h.generation==1,
                "real native event14 failed simultaneous click proposal");
            noOtherModules(nativeJump);
            System.out.println(
                "R540_ONE_JAVA8_JVM_TWO_NATIVE_MODULE_PROPOSALS_PASS "+
                "jump=event17 hit=event14 sourceGeneration=1 "+
                "realJNIowners=2 gameWrites=0");

            // Disable Jump while No Hit Delay remains independently ON.
            nativeJump.setModuleEnabled(
                SprintObservationProbe.NO_JUMP_DELAY,false);
            must(!nativeJump.moduleState(
                    SprintObservationProbe.NO_JUMP_DELAY).requestedEnabled,
                "native No Jump Delay did not acknowledge OFF");
            h=hit(nativeHit,1,2,true,true,4);
            must(h.admitted && h.clearClickCounter && h.active,
                "disabling Jump cross-disabled No Hit Delay");

            // Restore Jump and disable No Hit Delay.
            nativeJump.setModuleEnabled(
                SprintObservationProbe.NO_JUMP_DELAY,true);
            must(!nativeHit.request(false).active &&
                 !nativeHit.state().requested,
                "native No Hit Delay disable not acknowledged");
            j=jump(nativeJump,time+1,1,true,4);
            h=hit(nativeHit,1,3,true,true,4);
            must(j.hasJumpTicks && j.proposedJumpTicks==0 &&
                 !h.admitted && !h.clearClickCounter,
                "disabling Hit corrupted Jump or allowed stale Hit action");
            System.out.println(
                "R540_NATIVE_MODULE_INDEPENDENT_ENABLE_DISABLE_PASS "+
                "noSharedActivationBit=1 jumpStillWorks=1 hitDisabled=1");

            // Cross-generation source transitions must remain scoped.
            j=jump(nativeJump,time+2,2,true,3);
            must(j.sprint.admitted && j.sprint.worldReady &&
                 nativeJump.moduleState(
                    SprintObservationProbe.NO_JUMP_DELAY).worldGeneration==2,
                "jump owner failed separate source-world transition");
            must(nativeHit.state().generation==1,
                "jump source transition changed hit owner generation");

            nativeHit.request(true);
            h=hit(nativeHit,2,1,true,true,7);
            must(h.admitted && h.clearClickCounter && h.generation==2,
                "independent hit owner could not advance its world source");
            noOtherModules(nativeJump);

            final AtomicBoolean foreignPassed=new AtomicBoolean(true);
            Thread wrong=new Thread(new Runnable() {
                @Override public void run() {
                    boolean jumpDenied=false,hitDenied=false;
                    try {nativeJump.moduleState(
                        SprintObservationProbe.NO_JUMP_DELAY);}
                    catch(IllegalStateException correct){jumpDenied=true;}
                    try {nativeHit.state();}
                    catch(IllegalStateException correct){hitDenied=true;}
                    if(jumpDenied && hitDenied)
                        foreignPassed.set(false);
                }
            },"r540-foreign-module-owner");
            wrong.start();wrong.join(2500L);
            must(!wrong.isAlive() && !foreignPassed.get(),
                "foreign Java thread queried native module owners");

            // Closing the first JNI owner cannot retire the second.
            nativeJump.close();jumpClosed=true;
            must(nativeHit.state().requested,
                "closing Jump retired unrelated native Hit owner");
            h=hit(nativeHit,2,2,true,true,8);
            must(h.admitted && h.clearClickCounter,
                "Hit source action vanished after Jump owner closure");
            nativeHit.close();hitClosed=true;
            boolean jumpRefused=false,hitRefused=false;
            try {nativeJump.moduleState(
                SprintObservationProbe.NO_JUMP_DELAY);}
            catch(IllegalStateException expected){jumpRefused=true;}
            try {nativeHit.state();}
            catch(IllegalStateException expected){hitRefused=true;}
            must(jumpRefused && hitRefused,
                "closed native owners still allowed source access");

            System.out.println(
                "R540_TWO_NATIVE_GAMEPLAY_OWNERS_INDEPENDENT_TEARDOWN_PASS "+
                "nativeSessions=2 sharedJvm=1 nextWorld=2 "+
                "foreignThreadDenied=1 independentClose=1 "+
                "noMinecraft=1 noGameActions=1");
        } finally {
            if(!jumpClosed)nativeJump.close();
            if(!hitClosed)nativeHit.close();
        }
    }
}
