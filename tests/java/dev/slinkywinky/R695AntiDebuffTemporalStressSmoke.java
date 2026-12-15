package dev.slinkywinky;

/** R695 bounded temporal negative controls for long-running JNI source ticks. */
public final class R695AntiDebuffTemporalStressSmoke {
    static final class Port implements AntiDebuffFieldActions.Port {
        final Object w=new Object(),p=new Object(),m=new Object();
        int blind=100,writes;
        float portal=0.5f,prev=0.25f;
        public Object worldIdentity(){return w;}
        public Object playerIdentity(){return p;}
        public boolean blindnessEffectPresent(){return blind>0;}
        public int blindnessDuration(){return blind;}
        public void setBlindnessDuration(int value){
            if(value!=0)throw new AssertionError("R695 nonzero duration");
            blind=0;++writes;
        }
        public float timeInPortal(){return portal;}
        public float prevTimeInPortal(){return prev;}
        public void setTimeInPortal(float value){portal=value;}
        public void setPrevTimeInPortal(float value){prev=value;}
    }
    static R666OwnedAntiDebuffSourceActions.Input frame(
            long tick,long nativeEpoch,boolean consent,boolean nativeActive) {
        return new R666OwnedAntiDebuffSourceActions.Input(
            19,tick,nativeEpoch,consent,true,true,true,true,
            true,nativeActive,true,true,true,true);
    }
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R695 "+why);
    }
    public static void main(String[] args){
        must(args.length==0,"external args");
        Port port=new Port();
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        final int ticks=4096;
        for(int tick=1;tick<=ticks;tick++){
            must(gate.apply(frame(tick,19,true,true),
                port,port.m).admitted,"valid monotonic native tick denied");
            must(!gate.apply(frame(tick,19,true,true),
                port,port.m).admitted,"replayed native tick admitted");
            must(!gate.apply(frame(tick,18,true,true),
                port,port.m).admitted,"stale JNI epoch admitted");
            must(!gate.apply(frame(tick,19,false,true),
                port,port.m).admitted,"consent revoked yet frame admitted");
            must(!gate.apply(frame(tick,19,true,false),
                port,port.m).admitted,"disabled native state admitted");
        }
        must(gate.blindnessWrites()==1 && gate.portalWrites()==1 &&
            gate.writeFailures()==0 && port.writes==1 &&
            gate.refused()==ticks*4,
            "bounded same-world read-only ticks repeated field writes");
        gate.release();
        must(port.blind==0 && port.portal==0f && port.prev==0f,
            "release restored source-managed fields");
        gate.close();
        must(gate.closed(),"failed final retirement");
        System.out.println("R695_JAVA8_ANTIDEBUFF_TEMPORAL_STRESS_PASS "+
            "frames=4096 denied=16384 writes=2 originalEvent18=UNVERIFIED");
    }
}
