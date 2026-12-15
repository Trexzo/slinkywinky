package dev.slinkywinky;

/**
 * R714 exhaustive nine-flag Boolean admission: all 511 non-authorized
 * combinations refuse writes. The valid combination is separately tested.
 */
public final class R714NativeEffectsAdmissionMatrixSmoke {
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R714 "+why);
    }
    static boolean bit(int mask,int shift){return (mask&(1<<shift))!=0;}
    static R666OwnedAntiDebuffSourceActions.Input frame(int mask,long tick){
        return new R666OwnedAntiDebuffSourceActions.Input(
            21,tick,21,bit(mask,0),bit(mask,1),bit(mask,2),
            bit(mask,3),bit(mask,4),bit(mask,5),bit(mask,6),
            bit(mask,7),bit(mask,8),true,true);
    }
    public static void main(String[] args){
        must(args.length==0,"host args");
        R700EffectsReenableFenceSmoke.Port port=
            new R700EffectsReenableFenceSmoke.Port();
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        for(int mask=0;mask<511;mask++){
            must(!gate.apply(frame(mask,1),port,port.movement).admitted,
                "invalid native admission mask "+mask+" wrote field");
        }
        must(gate.refused()==511 && gate.blindnessWrites()==0 &&
            gate.portalWrites()==0 && port.blindWrites==0 &&
            !gate.closed(),"refused native policy altered game fields");
        R666OwnedAntiDebuffSourceActions.Receipt accepted=
            gate.apply(frame(511,1),port,port.movement);
        must(accepted.admitted && accepted.blindnessWritten &&
            accepted.portalWritten && gate.refused()==511 &&
            port.blindWrites==1 && port.portalWrites==1,
            "fully consented source failed exact field write");
        gate.release();
        must(!gate.apply(frame(511,1),port,port.movement).admitted &&
            gate.lastAcceptedSourceTick()==1 &&
            port.blindWrites==1,"valid old receipt replayed after disable");
        gate.close();
        System.out.println("R714_NATIVE_EFFECTS_ADMISSION_MATRIX_JAVA8_PASS "+
            "refusedCombinations=511 authorized=1 oldReplay=refused "+
            "originalEvent18=UNVERIFIED");
    }
}
