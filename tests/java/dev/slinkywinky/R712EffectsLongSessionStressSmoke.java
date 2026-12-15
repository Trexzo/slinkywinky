package dev.slinkywinky;

/** R712 repeated exact-owner effects decisions and 3 adversarial refusals. */
public final class R712EffectsLongSessionStressSmoke {
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R712 "+why);
    }
    static R666OwnedAntiDebuffSourceActions.Input invalid(
            long tick,int kind){
        return new R666OwnedAntiDebuffSourceActions.Input(
            9,tick,kind==0?8:9,
            kind!=1,true,true,true,true,true,
            kind!=2,true,true,true,true);
    }
    static long session(){
        R700EffectsReenableFenceSmoke.Port port=
            new R700EffectsReenableFenceSmoke.Port();
        R666OwnedAntiDebuffSourceActions owner=
            new R666OwnedAntiDebuffSourceActions();
        long checksum=0xcbf29ce484222325L;
        final int samples=8192;
        for(int i=1;i<=samples;i++){
            if(i%17==0)owner.release();
            port.reset();
            must(R700EffectsReenableFenceSmoke.apply(
                owner,port,9,i,true).admitted,
                "genuine monotonic source refused "+i);
            must(!R700EffectsReenableFenceSmoke.apply(
                owner,port,9,i,true).admitted,"replayed source tick "+i);
            for(int kind=0;kind<3;kind++){
                must(!owner.apply(invalid(i,kind),port,port.movement).admitted,
                    "invalid policy admitted "+kind+" "+i);
            }
            checksum=(checksum ^ i)*0x100000001b3L;
        }
        must(owner.blindnessWrites()==samples &&
            owner.portalWrites()==samples &&
            port.blindWrites==samples && port.portalWrites==samples &&
            owner.refused()==samples*4 &&
            owner.lastAcceptedSourceTick()==samples &&
            owner.lineageRefusals()==0 && owner.writeFailures()==0,
            "bounded 8192-frame field/lineage counters diverged");
        owner.close();
        return checksum;
    }
    public static void main(String[] args){
        must(args.length==0,"host arguments");
        long a=session(),b=session();
        must(a==b,"same-input bounded source replay not deterministic");
        System.out.println("R712_EFFECTS_LONG_SESSION_STRESS_JAVA8_PASS "+
            "sessions=2 frames=16384 refused=65536 "+
            "source=Forge_surrogate originalEvent18=UNVERIFIED");
    }
}
