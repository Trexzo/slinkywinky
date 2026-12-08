package dev.slinkywinky;

/**
 * R554: real Java 8 -> two separate first-party C++ JNI owners, with
 * three native module selections active in one VM. Data are explicitly
 * source-shaped: this is NOT a physical input or Minecraft launch test.
 */
public final class R554ThreeNativeOwnersOneJvmSmoke {
    private static void must(boolean yes,String message) {
        if(!yes)throw new AssertionError("R554 "+message);
    }
    private static SprintObservationProbe.ModuleDecision frame(
            SprintObservationProbe nativeMovement,long ms,long epoch,
            boolean useItem) {
        return nativeMovement.observeModules(
            new long[]{ms,epoch},
            new int[]{3,0,0,useItem?1:0,0,0,0,0},
            new double[]{0,64,0,0,64,0},
            new float[]{0,0},
            new float[]{0.2f,0f,0.1f},
            new int[]{1,5,useItem?1:0,useItem?1:0,
                      useItem?261:-1},
            new float[]{1f,1f,1f});
    }
    private static R536NoHitDelayNative.Decision click(
            R536NoHitDelayNative hit,long epoch,long event) {
        return hit.evaluate(epoch,event,new int[]{1,1,6,0,1,1,0});
    }
    private static boolean selected(
            SprintObservationProbe owner,String module) {
        return owner.moduleState(module).requestedEnabled;
    }
    public static void main(String[] args) throws Exception {
        must(args.length==0,"live client inputs are not permitted");
        SprintObservationProbe movement=new SprintObservationProbe();
        R536NoHitDelayNative hit=new R536NoHitDelayNative();
        boolean movementClosed=false,hitClosed=false;
        try {
            for(String module:new String[]{
                    SprintObservationProbe.MODULE_NAME,
                    SprintObservationProbe.NO_SLOW,
                    SprintObservationProbe.NO_JUMP_DELAY,
                    SprintObservationProbe.ANTI_DEBUFF}) {
                movement.setModuleEnabled(module,false);
            }
            movement.setNoSlowSettings(1f,1f,1f);
            must(!selected(movement,SprintObservationProbe.NO_SLOW) &&
                 !selected(movement,SprintObservationProbe.NO_JUMP_DELAY) &&
                 !hit.state().requested,
                 "one of three native modules started selected");
            movement.setModuleEnabled(
                SprintObservationProbe.NO_JUMP_DELAY,true);
            movement.setModuleEnabled(
                SprintObservationProbe.NO_SLOW,true);
            must(hit.request(true).requested,
                "separate native No Hit Delay owner did not select");
            final long t=Math.max(1000L,System.nanoTime()/1000000L);
            SprintObservationProbe.ModuleDecision d=
                frame(movement,t,1,true);
            R536NoHitDelayNative.Decision h=click(hit,1,1);
            must(d.sprint.admitted && d.sprint.worldReady &&
                 d.hasJumpTicks && d.proposedJumpTicks==0 &&
                 d.noSlowEvaluated && d.replaceInput &&
                 Math.abs(d.proposedForward-1.0f)<0.0001f,
                "coexisting native No Jump Delay/No Slow proposals incorrect");
            must(h.admitted && h.requested && h.active &&
                 h.clearClickCounter && h.generation==1,
                "independent No Hit Delay candidate unavailable");
            System.out.println(
                "R554_THREE_NATIVE_MODULE_PROPOSALS_ONE_JAVA8_JVM_PASS "+
                "jump=event17 noSlow=preconsumeSource hit=event14 "+
                "nativeOwners=2 noMinecraftWrites=1");

            movement.setModuleEnabled(SprintObservationProbe.NO_SLOW,false);
            d=frame(movement,t+1,1,true);
            h=click(hit,1,2);
            must(!d.noSlowEvaluated && !d.replaceInput &&
                 d.hasJumpTicks && h.clearClickCounter,
                "No Slow OFF cross-disabled independent native modules");
            movement.setModuleEnabled(SprintObservationProbe.NO_SLOW,true);
            movement.setModuleEnabled(
                SprintObservationProbe.NO_JUMP_DELAY,false);
            d=frame(movement,t+2,1,true);
            must(d.noSlowEvaluated && d.replaceInput &&
                 !d.hasJumpTicks,
                "No Jump Delay OFF affected No Slow or still proposed write");
            must(!hit.request(false).active &&
                 !hit.state().requested,
                 "No Hit Delay native OFF request failed");
            h=click(hit,1,3);
            must(!h.admitted && !h.clearClickCounter,
                "No Hit Delay OFF still proposed game-field action");
            d=frame(movement,t+3,2,true);
            must(d.sprint.admitted &&
                 movement.moduleState(
                     SprintObservationProbe.NO_SLOW).worldGeneration==2 &&
                 hit.state().generation==1,
                "source world transition leaked across C++ owner sessions");
            hit.request(true);
            h=click(hit,2,1);
            must(h.admitted && h.clearClickCounter && h.generation==2,
                "separate native Hit owner did not enter new world");

            final boolean[] denied={false,false};
            Thread foreign=new Thread(() -> {
                try {movement.moduleState(SprintObservationProbe.NO_SLOW);}
                catch(IllegalStateException right){denied[0]=true;}
                try {hit.state();}
                catch(IllegalStateException right){denied[1]=true;}
            },"r554-foreign-native-owner");
            foreign.start();foreign.join(2000L);
            must(!foreign.isAlive() && denied[0] && denied[1],
                "foreign thread accessed source owner");
            movement.close();movementClosed=true;
            must(hit.state().requested && click(hit,2,2).admitted,
                "closing shared movement owner closed unrelated Hit owner");
            hit.close();hitClosed=true;
            System.out.println(
                "R554_THREE_NATIVE_MODULE_INDEPENDENT_RETIREMENT_PASS "+
                "crossToggle=separate worldEpoch=2 foreignThread=denied "+
                "noPhysicalInputAttestation=1 noGameLaunch=1");
        } finally {
            if(!movementClosed)movement.close();
            if(!hitClosed)hit.close();
        }
    }
}
