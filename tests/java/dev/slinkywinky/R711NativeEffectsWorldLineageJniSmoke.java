package dev.slinkywinky;

/**
 * R711: actual first-party C++ JNI Anti Debuff proposal cannot migrate
 * between Java Ports carrying distinct original game identities.
 * Both Ports are disposable, not real Minecraft player objects.
 */
public final class R711NativeEffectsWorldLineageJniSmoke {
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R711 "+why);
    }
    public static void main(String[] args){
        must(args.length==0,"host arguments");
        SprintObservationProbe nativeOwner=new SprintObservationProbe();
        R666OwnedAntiDebuffSourceActions oldOwner=
            new R666OwnedAntiDebuffSourceActions();
        R701NativeEffectsReenableJniSmoke.Port oldPort=
            new R701NativeEffectsReenableJniSmoke.Port();
        try{
            for(String module:SprintObservationProbe.expandedControlledModuleNames())
                nativeOwner.setModuleEnabled(module,false);
            nativeOwner.setAntiDebuffSettings(true,true);
            nativeOwner.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,true);
            long now=Math.max(1000L,System.nanoTime()/1000000L);
            SprintObservationProbe.FourModuleDecision first=
                R701NativeEffectsReenableJniSmoke.observe(nativeOwner,now,4);
            SprintObservationProbe.ControlState state=
                nativeOwner.moduleState(SprintObservationProbe.ANTI_DEBUFF);
            must(state.activeInWorld && state.requestedEnabled &&
                first.clearBlindnessDuration && first.clearPortalFields,
                "genuine C++ source did not propose both effects");
            must(oldOwner.apply(
                R701NativeEffectsReenableJniSmoke.frame(1,state,first),
                oldPort,oldPort.movement).admitted &&
                oldPort.blindWrites==1,
                "first native effects Port not admitted");
            nativeOwner.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,false);
            oldOwner.release();
            nativeOwner.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,true);
            SprintObservationProbe.FourModuleDecision second=
                R701NativeEffectsReenableJniSmoke.observe(nativeOwner,now+5,4);
            state=nativeOwner.moduleState(SprintObservationProbe.ANTI_DEBUFF);
            must(state.requestedEnabled && state.activeInWorld &&
                second.clearBlindnessDuration && second.clearPortalFields,
                "second real C++ native effects source not admitted");
            R701NativeEffectsReenableJniSmoke.Port foreignPort=
                new R701NativeEffectsReenableJniSmoke.Port();
            must(!oldOwner.apply(
                    R701NativeEffectsReenableJniSmoke.frame(2,state,second),
                    foreignPort,foreignPort.movement).admitted &&
                oldOwner.closed() && oldOwner.lineageRefusals()==1 &&
                foreignPort.blindWrites==0 && foreignPort.portalWrites==0,
                "same-generation foreign player inherited original owner");
            R666OwnedAntiDebuffSourceActions fresh=
                new R666OwnedAntiDebuffSourceActions();
            try{
                must(fresh.apply(
                    R701NativeEffectsReenableJniSmoke.frame(2,state,second),
                    foreignPort,foreignPort.movement).admitted &&
                    foreignPort.blindWrites==1 && foreignPort.portalWrites==1,
                    "fresh isolated source owner rejected valid JNI proposal");
            }finally{fresh.close();}
            for(String other:new String[]{
                    SprintObservationProbe.MODULE_NAME,
                    SprintObservationProbe.NO_JUMP_DELAY,
                    SprintObservationProbe.NO_SLOW})
                must(!nativeOwner.moduleState(other).requestedEnabled,
                    "native effects cross-enabled "+other);
            System.out.println("R711_REAL_CPP_JNI_EFFECTS_LINEAGE_PASS "+
                "oldOwner=quarantined newOwner=independent "+
                "nativeProposals=2 originalEvent18=UNVERIFIED");
        }finally{
            oldOwner.close();
            nativeOwner.close();
        }
    }
}
