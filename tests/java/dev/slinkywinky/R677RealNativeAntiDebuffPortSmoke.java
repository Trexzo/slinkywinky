package dev.slinkywinky;

/**
 * Real C++ JNI four-module Anti Debuff decision -> original R382
 * Java8 field port. The game fields are MOCKS; actual Minecraft field
 * writes require a user-authorized isolated Forge source trial.
 */
public final class R677RealNativeAntiDebuffPortSmoke {
    static final class Fake implements AntiDebuffFieldActions.Port {
        final Object w=new Object(),p=new Object(),m=new Object();
        int blind=20,blindWrites,portalWrites;
        float portal=0.25f,prev=0.125f;
        public Object worldIdentity(){return w;}
        public Object playerIdentity(){return p;}
        public boolean blindnessEffectPresent(){return blind>0;}
        public int blindnessDuration(){return blind;}
        public void setBlindnessDuration(int ticks){
            if(ticks!=0)throw new AssertionError("R677 unapproved blindness");
            blind=0;++blindWrites;
        }
        public float timeInPortal(){return portal;}
        public float prevTimeInPortal(){return prev;}
        public void setTimeInPortal(float value){
            if(value!=0f)throw new AssertionError("R677 unapproved portal");
            portal=value;
        }
        public void setPrevTimeInPortal(float value){
            if(value!=0f)throw new AssertionError("R677 unapproved portal");
            prev=value;++portalWrites;
        }
    }
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R677 "+why);
    }
    public static void main(String[] args)throws Exception {
        must(args.length==0,"external host arguments");
        SprintObservationProbe nativeOwner=new SprintObservationProbe();
        R666OwnedAntiDebuffSourceActions action=
            new R666OwnedAntiDebuffSourceActions();
        Fake fake=new Fake();
        try {
            for(String module:SprintObservationProbe.expandedControlledModuleNames())
                nativeOwner.setModuleEnabled(module,false);
            nativeOwner.setAntiDebuffSettings(true,true);
            nativeOwner.setModuleEnabled(
                SprintObservationProbe.ANTI_DEBUFF,true);
            final long now=Math.max(1000L,System.nanoTime()/1000000L);
            final SprintObservationProbe.FourModuleDecision d=
                nativeOwner.observeFourModules(
                    new long[]{now,4},
                    new int[]{3,0,0,0,0,0,0,0},
                    new double[]{0,64,0,0,0,0},
                    new float[]{0f,0f},new float[]{0f,0f,0.1f},
                    new int[]{1,0,0,0,-1},new float[]{1f,1f,1f},
                    new int[]{18,1,1,1,1});
            final SprintObservationProbe.ControlState state=
                nativeOwner.moduleState(SprintObservationProbe.ANTI_DEBUFF);
            must(state.requestedEnabled && state.activeInWorld &&
                state.worldGeneration==4 &&
                d.existing.sprint.admitted && d.existing.sprint.worldReady &&
                d.clearBlindnessDuration && d.clearPortalFields,
                "genuine C++ native Anti Debuff decision not acknowledged");
            must(!action.apply(
                new R666OwnedAntiDebuffSourceActions.Input(
                    4,1,state.worldGeneration,false,true,true,true,true,
                    true,true,d.existing.sprint.admitted,
                    d.existing.sprint.worldReady,d.clearBlindnessDuration,
                    d.clearPortalFields),fake,fake.m).admitted &&
                fake.blindWrites==0 && fake.portalWrites==0,
                "unconsented native effects proposal mutated game Port");
            final R666OwnedAntiDebuffSourceActions.Receipt accepted=
                action.apply(new R666OwnedAntiDebuffSourceActions.Input(
                    4,1,state.worldGeneration,true,true,true,true,true,
                    true,true,d.existing.sprint.admitted,
                    d.existing.sprint.worldReady,d.clearBlindnessDuration,
                    d.clearPortalFields),fake,fake.m);
            must(accepted.admitted && accepted.blindnessWritten &&
                accepted.portalWritten && fake.blindWrites==1 &&
                fake.portalWrites==1 &&
                fake.blind==0 && fake.portal==0f && fake.prev==0f,
                "genuine C++ effects JNI decision failed to write both port fields");
            for(String name:new String[]{
                    SprintObservationProbe.MODULE_NAME,
                    SprintObservationProbe.NO_JUMP_DELAY,
                    SprintObservationProbe.NO_SLOW}) {
                must(!nativeOwner.moduleState(name).requestedEnabled,
                    "fifth module accidentally selected "+name);
            }
            nativeOwner.setModuleEnabled(
                SprintObservationProbe.ANTI_DEBUFF,false);
            action.release();
            must(fake.blind==0 && fake.portal==0f &&
                 !nativeOwner.moduleState(
                    SprintObservationProbe.ANTI_DEBUFF).requestedEnabled,
                "effects disable invented a field restoration");
            System.out.println("R677_REAL_CPP_JNI_ANTIDEBUFF_PORT_JAVA8_PASS "+
                "nativeEffects=2 portWrites=2 simulatedEvent18=1 "+
                "originalEvent18=UNVERIFIED");
        }finally{
            action.close();nativeOwner.close();
        }
    }
}
