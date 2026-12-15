package dev.slinkywinky;

/**
 * R694: genuine first-party C++ JNI proposal + a disposable Port that
 * fails mid-write. This does NOT claim an original event-18 dispatcher.
 */
public final class R694NativeAntiDebuffFaultQuarantineSmoke {
    static final class Port implements AntiDebuffFieldActions.Port {
        final Object world=new Object(),player=new Object(),movement=new Object();
        int blind=30,blindWrites,prevWrites;
        float portal=0.25f,prev=0.5f;
        public Object worldIdentity(){return world;}
        public Object playerIdentity(){return player;}
        public boolean blindnessEffectPresent(){return blind>0;}
        public int blindnessDuration(){return blind;}
        public void setBlindnessDuration(int ticks) {
            if(ticks!=0)throw new AssertionError("R694 bad blindness proposal");
            blind=0;++blindWrites;
        }
        public float timeInPortal(){return portal;}
        public float prevTimeInPortal(){return prev;}
        public void setTimeInPortal(float value) {
            if(value!=0f)throw new AssertionError("R694 bad portal proposal");
            portal=0f;
        }
        public void setPrevTimeInPortal(float value) {
            if(value!=0f)throw new AssertionError("R694 bad prev portal");
            throw new IllegalStateException("R694 injected final portal failure");
        }
    }
    static void require(boolean yes,String message) {
        if(!yes)throw new AssertionError("R694 "+message);
    }
    public static void main(String[] args) {
        require(args.length==0,"host arguments");
        SprintObservationProbe nativeOwner=new SprintObservationProbe();
        R666OwnedAntiDebuffSourceActions action=
            new R666OwnedAntiDebuffSourceActions();
        Port fake=new Port();
        try {
            for(String module:SprintObservationProbe.expandedControlledModuleNames())
                nativeOwner.setModuleEnabled(module,false);
            nativeOwner.setAntiDebuffSettings(true,true);
            nativeOwner.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,true);
            final long now=Math.max(1000L,System.nanoTime()/1000000L);
            final SprintObservationProbe.FourModuleDecision decision=
                nativeOwner.observeFourModules(
                    new long[]{now,4},new int[]{3,0,0,0,0,0,0,0},
                    new double[]{0,64,0,0,0,0},new float[]{0f,0f},
                    new float[]{0f,0f,0.1f},new int[]{1,0,0,0,-1},
                    new float[]{1f,1f,1f},new int[]{18,1,1,1,1});
            final SprintObservationProbe.ControlState state=
                nativeOwner.moduleState(SprintObservationProbe.ANTI_DEBUFF);
            require(state.requestedEnabled && state.activeInWorld &&
                state.worldGeneration==4 &&
                decision.existing.sprint.admitted &&
                decision.existing.sprint.worldReady &&
                decision.clearBlindnessDuration &&
                decision.clearPortalFields,
                "native C++ Anti Debuff policy was not admitted");
            final R666OwnedAntiDebuffSourceActions.Input frame=
                new R666OwnedAntiDebuffSourceActions.Input(
                    4,1,state.worldGeneration,true,true,true,true,true,
                    true,true,decision.existing.sprint.admitted,
                    decision.existing.sprint.worldReady,
                    decision.clearBlindnessDuration,decision.clearPortalFields);
            boolean fault=false;
            try {action.apply(frame,fake,fake.movement);}
            catch(IllegalStateException expected){fault=true;}
            require(fault && action.closed() && action.writeFailures()==1 &&
                fake.blind==0 && fake.blindWrites==1 &&
                fake.portal==0f && fake.prev==0.5f,
                "native proposal partial field failure did not quarantine");
            fault=false;
            try {action.apply(frame,fake,fake.movement);}
            catch(IllegalStateException expected){fault=true;}
            require(fault && fake.blindWrites==1,
                "failed source was allowed to replay real native decision");
            nativeOwner.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,false);
            require(!nativeOwner.moduleState(
                SprintObservationProbe.ANTI_DEBUFF).requestedEnabled,
                "native C++ module could not retire");
            for(String other:new String[]{
                    SprintObservationProbe.MODULE_NAME,
                    SprintObservationProbe.NO_JUMP_DELAY,
                    SprintObservationProbe.NO_SLOW}) {
                require(!nativeOwner.moduleState(other).requestedEnabled,
                    "quarantine cross-enabled unrelated module "+other);
            }
            System.out.println("R694_REAL_CPP_JNI_PARTIAL_EFFECT_QUARANTINE_PASS "+
                "source=Forge_surrogate originalEvent18=UNVERIFIED "+
                "blindnessWrites=1 portalCompletion=0");
        }finally {
            action.close();nativeOwner.close();
        }
    }
}
