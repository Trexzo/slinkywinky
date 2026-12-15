package dev.slinkywinky;

/** R701 real native C++ JNI decisions -> reenabled Java8 effects Port. */
public final class R701NativeEffectsReenableJniSmoke {
    static final class Port implements AntiDebuffFieldActions.Port {
        final Object world=new Object(),player=new Object(),movement=new Object();
        int blind=40,blindWrites,portalWrites;
        float portal=0.5f,prev=0.25f;
        public Object worldIdentity(){return world;}
        public Object playerIdentity(){return player;}
        public boolean blindnessEffectPresent(){return blind>0;}
        public int blindnessDuration(){return blind;}
        public void setBlindnessDuration(int n){must(n==0,"blindness");blind=n;++blindWrites;}
        public float timeInPortal(){return portal;}
        public float prevTimeInPortal(){return prev;}
        public void setTimeInPortal(float n){must(n==0f,"portal");portal=n;}
        public void setPrevTimeInPortal(float n){
            must(n==0f,"prevPortal");prev=n;++portalWrites;
        }
    }
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R701 "+why);
    }
    static SprintObservationProbe.FourModuleDecision observe(
            SprintObservationProbe owner,long time,long generation){
        return owner.observeFourModules(
            new long[]{time,generation},new int[]{3,0,0,0,0,0,0,0},
            new double[]{0,64,0,0,0,0},new float[]{0f,0f},
            new float[]{0f,0f,0.1f},new int[]{1,0,0,0,-1},
            new float[]{1f,1f,1f},new int[]{18,1,1,1,1});
    }
    static R666OwnedAntiDebuffSourceActions.Input frame(
            long tick,SprintObservationProbe.ControlState state,
            SprintObservationProbe.FourModuleDecision decision){
        return new R666OwnedAntiDebuffSourceActions.Input(
            4,tick,state.worldGeneration,true,true,true,true,true,
            state.requestedEnabled,state.activeInWorld,
            decision.existing.sprint.admitted,
            decision.existing.sprint.worldReady,
            decision.clearBlindnessDuration,decision.clearPortalFields);
    }
    public static void main(String[] args){
        must(args.length==0,"external host args");
        SprintObservationProbe nativeOwner=new SprintObservationProbe();
        R666OwnedAntiDebuffSourceActions action=
            new R666OwnedAntiDebuffSourceActions();
        Port port=new Port();
        try{
            for(String module:SprintObservationProbe.expandedControlledModuleNames())
                nativeOwner.setModuleEnabled(module,false);
            nativeOwner.setAntiDebuffSettings(true,true);
            nativeOwner.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,true);
            long now=Math.max(1000L,System.nanoTime()/1000000L);
            SprintObservationProbe.FourModuleDecision first=observe(nativeOwner,now,4);
            SprintObservationProbe.ControlState state=
                nativeOwner.moduleState(SprintObservationProbe.ANTI_DEBUFF);
            must(state.requestedEnabled && state.activeInWorld &&
                first.clearBlindnessDuration && first.clearPortalFields,
                "native C++ effects source not admitted");
            R666OwnedAntiDebuffSourceActions.Input old=frame(1,state,first);
            must(action.apply(old,port,port.movement).admitted &&
                port.blindWrites==1 && port.portalWrites==1,
                "first native effects write denied");
            nativeOwner.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,false);
            must(!nativeOwner.moduleState(
                SprintObservationProbe.ANTI_DEBUFF).requestedEnabled,
                "native disable not acknowledged");
            action.release();
            port.blind=45;port.portal=0.75f;port.prev=0.125f;
            must(!action.apply(old,port,port.movement).admitted &&
                port.blindWrites==1 && port.portalWrites==1,
                "old native receipt replayed across GUI OFF/ON");
            nativeOwner.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,true);
            SprintObservationProbe.FourModuleDecision second=observe(nativeOwner,now+5,4);
            state=nativeOwner.moduleState(SprintObservationProbe.ANTI_DEBUFF);
            must(state.requestedEnabled && state.activeInWorld &&
                second.clearBlindnessDuration && second.clearPortalFields,
                "second real C++ native effects decision denied");
            must(action.apply(frame(2,state,second),port,port.movement).admitted &&
                port.blindWrites==2 && port.portalWrites==2 &&
                action.lastAcceptedSourceTick()==2 &&
                action.leasedWorldGeneration()==4,
                "fresh native receipt failed to reenable effects");
            for(String module:new String[]{SprintObservationProbe.MODULE_NAME,
                    SprintObservationProbe.NO_JUMP_DELAY,SprintObservationProbe.NO_SLOW})
                must(!nativeOwner.moduleState(module).requestedEnabled,
                    "native effects cross-enabled "+module);
            nativeOwner.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,false);
            action.release();
            must(!action.apply(old,port,port.movement).admitted,
                "old source returned after second disable");
            System.out.println("R701_REAL_CPP_JNI_EFFECTS_REENABLE_FENCE_PASS "+
                "nativeDecisions=2 writes=4 crossModule=0 originalEvent18=UNVERIFIED");
        }finally{
            action.close();nativeOwner.close();
        }
    }
}
