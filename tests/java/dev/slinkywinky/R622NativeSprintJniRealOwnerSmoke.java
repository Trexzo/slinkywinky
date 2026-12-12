package dev.slinkywinky;

/** Real Java8 JNI-backed C++ Sprint owner; source-shaped values only. */
public final class R622NativeSprintJniRealOwnerSmoke {
    private static void must(boolean yes,String why) {
        if(!yes)throw new AssertionError("R622 "+why);
    }
    public static void main(String[] args)throws Exception {
        must(args.length==0,"user input not accepted");
        SprintObservationProbe nativeOwner=new SprintObservationProbe();
        boolean closed=false;
        try {
            for(String module:SprintObservationProbe.expandedControlledModuleNames())
                nativeOwner.setModuleEnabled(module,false);
            nativeOwner.setModuleEnabled(SprintObservationProbe.MODULE_NAME,true);
            long epoch=1,now=Math.max(1000L,System.nanoTime()/1000000L);
            R620NativeSprintSourceLease lease=
                new R620NativeSprintSourceLease();
            Object world=new Object(),player=new Object(),input=new Object();
            int decisions=0;
            for(int tick=1;tick<=128;tick++) {
                final SprintObservationProbe.ModuleDecision d=
                    nativeOwner.observeModules(
                        new long[]{now+tick,epoch},
                        new int[]{3,0,0,0,0,0,0,0},
                        new double[]{0,64,0,0,64,0},
                        new float[]{0,0},
                        new float[]{0.4f,0f,0.1f},
                        new int[]{1,0,0,0,-1},
                        new float[]{1f,1f,1f});
                final SprintObservationProbe.ControlState state=
                    nativeOwner.moduleState(SprintObservationProbe.MODULE_NAME);
                must(lease.observe(world,player,input,epoch,tick,
                    true,true,true,
                    state.requestedEnabled,state.activeInWorld,
                    state.worldGeneration,d.sprint.admitted,
                    d.sprint.worldReady,false,d.sprint.proposedKeyPressed,true,false),
                    "actual JNI Sprint source proposed without owner ACK tick="+tick);
                must(!d.hasJumpTicks && !d.noSlowEvaluated &&
                     !d.replaceInput,
                    "private Sprint proposal enabled another native action");
                if(d.sprint.proposedKeyPressed)++decisions;
            }
            must(lease.closed() && lease.accepted()==128 &&
                 lease.denied()==0,
                "JNI real-owner bounded lifetime incomplete");
            must(!nativeOwner.moduleState(
                SprintObservationProbe.NO_JUMP_DELAY).requestedEnabled &&
                 !nativeOwner.moduleState(
                SprintObservationProbe.NO_SLOW).requestedEnabled &&
                 !nativeOwner.moduleState(
                SprintObservationProbe.ANTI_DEBUFF).requestedEnabled,
                "read-only Sprint owner cross-enabled other native modules");
            nativeOwner.close();closed=true;
            System.out.println("R622_REAL_CPP_SPRINT_POLICY_READ_ONLY_JNI_PASS "+
                "samples=128 proposed="+decisions+
                " realNativeOwner=1 minecraftWrites=0 sourceShapedTest=1");
        }finally{
            if(!closed)nativeOwner.close();
        }
    }
}
