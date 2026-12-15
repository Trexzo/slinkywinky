package dev.slinkywinky;

/**
 * R561: five first-party native module selections on two genuine C++ JNI
 * sessions in one Java8 VM. The native source data are explicitly synthetic:
 * no Minecraft, physical input, packet, gameplay or original-client proof.
 */
public final class R561FiveNativeModulesOneJvmSmoke {
    private static void must(boolean yes,String why) {
        if(!yes)throw new AssertionError("R561 "+why);
    }
    private static SprintObservationProbe.FourModuleDecision frame(
            SprintObservationProbe nativeOwner,long millis,long epoch,
            boolean useItem,boolean antiSource) {
        return nativeOwner.observeFourModules(
            new long[]{millis,epoch},
            new int[]{3,0,0,useItem?1:0,0,0,0,0},
            new double[]{0,64,0,0,64,0},
            new float[]{0,0},
            new float[]{0.2f,0f,0.1f},
            new int[]{1,5,useItem?1:0,useItem?1:0,
                      useItem?261:-1},
            new float[]{1f,1f,1f},
            antiSource?new int[]{18,1,1,1,1}:new int[5]);
    }
    private static R536NoHitDelayNative.Decision click(
            R536NoHitDelayNative source,long epoch,long event) {
        return source.evaluate(epoch,event,new int[]{1,1,7,0,1,1,0});
    }
    public static void main(String[] args) throws Exception {
        must(args.length==0,"no host/game inputs accepted");
        SprintObservationProbe modules=new SprintObservationProbe();
        R536NoHitDelayNative hit=new R536NoHitDelayNative();
        boolean closedModules=false,closedHit=false;
        try {
            for(String name:SprintObservationProbe.expandedControlledModuleNames())
                modules.setModuleEnabled(name,false);
            must(!hit.state().requested,
                "fifth module must initialize independently disabled");
            modules.setNoSlowSettings(1f,1f,1f);
            modules.setAntiDebuffSettings(true,true);
            for(String name:SprintObservationProbe.expandedControlledModuleNames())
                modules.setModuleEnabled(name,true);
            must(hit.request(true).requested,
                "No Hit Delay selection refused");
            final long clock=Math.max(1000L,System.nanoTime()/1000000L);
            SprintObservationProbe.FourModuleDecision result=
                frame(modules,clock,1,true,true);
            R536NoHitDelayNative.Decision h=click(hit,1,1);
            final SprintObservationProbe.ExpandedOwnerEffectsSnapshot state=
                modules.expandedOwnerEffectsSnapshot();
            must(result.existing.sprint.admitted &&
                 result.existing.sprint.worldReady &&
                 result.existing.hasJumpTicks &&
                 result.existing.proposedJumpTicks==0 &&
                 result.existing.noSlowEvaluated &&
                 result.existing.replaceInput &&
                 result.clearBlindnessDuration &&
                 result.clearPortalFields &&
                 state.requestedMask==15 && state.activeMask==15 &&
                 state.antiDebuffOverridden &&
                 state.blindness && state.nausea,
                "four C++ movement/effects modules failed simultaneous JNI state");
            must(h.admitted && h.clearClickCounter &&
                 h.requested && h.active && h.generation==1,
                "fifth C++ attack module was cross-disabled");
            System.out.println(
                "R561_FIVE_MODULE_SAME_JAVA8_JVM_JNI_PROPOSALS_PASS "+
                "sprint=1 jump=1 slow=1 antiDebuff=1 hit=1 "+
                "nativeSessions=2 noGameActions=1");

            modules.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,false);
            result=frame(modules,clock+1,1,true,true);
            must(!result.clearBlindnessDuration &&
                 !result.clearPortalFields &&
                 result.existing.hasJumpTicks &&
                 result.existing.noSlowEvaluated &&
                 click(hit,1,2).clearClickCounter,
                "Anti Debuff toggle leaked into movement/attack owners");
            modules.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,true);
            modules.setModuleEnabled(SprintObservationProbe.NO_SLOW,false);
            result=frame(modules,clock+2,1,true,true);
            must(!result.existing.noSlowEvaluated &&
                 !result.existing.replaceInput &&
                 result.existing.hasJumpTicks &&
                 result.clearPortalFields,
                "No Slow OFF cross-disabled native event18 or Jump");
            modules.setModuleEnabled(SprintObservationProbe.NO_SLOW,true);
            modules.setModuleEnabled(SprintObservationProbe.NO_JUMP_DELAY,false);
            result=frame(modules,clock+3,1,true,true);
            must(!result.existing.hasJumpTicks &&
                 result.existing.noSlowEvaluated &&
                 result.clearBlindnessDuration,
                "No Jump Delay OFF affected other module policies");
            modules.setModuleEnabled(SprintObservationProbe.MODULE_NAME,false);
            result=frame(modules,clock+4,1,true,true);
            must(!result.existing.sprint.proposedKeyPressed &&
                 result.existing.noSlowEvaluated &&
                 result.clearPortalFields,
                "Sprint OFF still proposed key or disabled other modules");
            must(!hit.request(false).active && !hit.state().requested,
                "independent Hit OFF JNI ACK missing");
            must(!click(hit,1,3).admitted,
                "No Hit Delay disabled but source event still admitted");

            result=frame(modules,clock+5,2,true,true);
            must(result.existing.sprint.admitted &&
                 modules.moduleState(SprintObservationProbe.NO_SLOW)
                     .worldGeneration==2 &&
                 hit.state().generation==1,
                "four-module source epoch leaked into Hit owner");
            must(hit.request(true).requested &&
                 click(hit,2,1).admitted,
                "independent Hit session did not advance to new world");
            final boolean[] foreign={false,false};
            Thread outsider=new Thread(() -> {
                try {modules.expandedOwnerEffectsSnapshot();}
                catch(IllegalStateException right){foreign[0]=true;}
                try {hit.state();}
                catch(IllegalStateException right){foreign[1]=true;}
            },"r561-foreign-native-owner");
            outsider.start();outsider.join(2000L);
            must(!outsider.isAlive() && foreign[0] && foreign[1],
                "foreign JNI state leaked");
            modules.close();closedModules=true;
            must(hit.state().requested && click(hit,2,2).admitted,
                "independent attack owner died with movement/effects owner");
            hit.close();closedHit=true;
            System.out.println(
                "R561_FIVE_MODULE_INDEPENDENT_RETIREMENT_PASS "+
                "worldEpoch=2 independentToggle=5 foreignThreadDenied=1 "+
                "physicalInputAttested=0 originalRuntimeParity=0");
        } finally {
            if(!closedModules)modules.close();
            if(!closedHit)hit.close();
        }
    }
}
