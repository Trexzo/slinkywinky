package dev.slinkywinky;

/** R700 Java8 field-owner reenable and replay regression, no Minecraft launch. */
public final class R700EffectsReenableFenceSmoke {
    static final class Port implements AntiDebuffFieldActions.Port {
        Object world=new Object(),player=new Object(),movement=new Object();
        int blind=20,blindWrites,portalWrites;
        float portal=0.25f,prev=0.125f;
        boolean driftAfterWrite;
        public Object worldIdentity(){return world;}
        public Object playerIdentity(){return player;}
        public boolean blindnessEffectPresent(){return blind>0;}
        public int blindnessDuration(){return blind;}
        public void setBlindnessDuration(int ticks){
            must(ticks==0,"unsourced blindness");blind=ticks;++blindWrites;
            if(driftAfterWrite)world=new Object();
        }
        public float timeInPortal(){return portal;}
        public float prevTimeInPortal(){return prev;}
        public void setTimeInPortal(float v){must(v==0f,"portal");portal=v;}
        public void setPrevTimeInPortal(float v){
            must(v==0f,"prevPortal");prev=v;++portalWrites;
        }
        void reset(){blind=20;portal=0.25f;prev=0.125f;}
    }
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R700 "+why);
    }
    static R666OwnedAntiDebuffSourceActions.Input frame(
            long generation,long tick,boolean propose){
        return new R666OwnedAntiDebuffSourceActions.Input(
            generation,tick,generation,true,true,true,true,true,
            true,true,true,true,propose,propose);
    }
    static R666OwnedAntiDebuffSourceActions.Receipt apply(
            R666OwnedAntiDebuffSourceActions gate,Port port,
            long generation,long tick,boolean propose){
        return gate.apply(frame(generation,tick,propose),port,port.movement);
    }
    static void manyReenables(){
        Port port=new Port();
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        for(int tick=1;tick<=128;tick++){
            port.reset();
            must(apply(gate,port,9,tick,true).admitted,"fresh tick denied");
            gate.release();
            int writes=port.blindWrites;
            must(!apply(gate,port,9,tick,true).admitted,
                "same tick replayed after disable");
            if(tick>1)must(!apply(gate,port,9,tick-1,true).admitted,
                "older tick replayed after reenable");
            must(port.blindWrites==writes && !gate.closed() &&
                gate.leasedWorldGeneration()==9 &&
                gate.lastAcceptedSourceTick()==tick,
                "release erased source high-watermark");
        }
        must(gate.blindnessWrites()==128 && gate.portalWrites()==128 &&
            gate.writeFailures()==0,"wrong original field write counts");
        gate.close();
    }
    static void epochChangeNeedsNewOwner(){
        Port port=new Port();
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        must(apply(gate,port,9,10,true).admitted,"initial owner denied");
        gate.release();port.reset();
        must(!apply(gate,port,10,11,true).admitted &&
            gate.closed() && port.blindWrites==1 && port.blind==20,
            "old field owner rearmed across worlds");
        R666OwnedAntiDebuffSourceActions fresh=
            new R666OwnedAntiDebuffSourceActions();
        must(apply(fresh,port,10,1,true).admitted,
            "fresh world owner denied");
        fresh.close();
    }
    static void identityDriftAfterWriteQuarantines(){
        Port port=new Port();port.driftAfterWrite=true;
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        boolean failed=false;
        try{apply(gate,port,9,1,true);}
        catch(IllegalStateException expected){failed=true;}
        must(failed && gate.closed() && gate.writeFailures()==1 &&
            gate.blindnessWrites()==0 && gate.portalWrites()==0 &&
            port.blindWrites==1 && port.portalWrites==1,
            "field identity drift incorrectly acknowledged");
        failed=false;
        try{apply(gate,port,9,2,true);}
        catch(IllegalStateException expected){failed=true;}
        must(failed && port.blindWrites==1,
            "quarantined game owner could write twice");
    }
    static void noProposalStillConsumesTick(){
        Port port=new Port();
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        must(apply(gate,port,9,1,false).admitted,
            "admitted native no-op tick denied");
        gate.release();
        must(!apply(gate,port,9,1,false).admitted &&
            port.blindWrites==0 && gate.lastAcceptedSourceTick()==1,
            "no-proposal native tick replayed");
        gate.close();
    }
    public static void main(String[] args){
        must(args.length==0,"external host args");
        manyReenables();
        epochChangeNeedsNewOwner();
        identityDriftAfterWriteQuarantines();
        noProposalStillConsumesTick();
        System.out.println("R700_JAVA8_EFFECTS_REENABLE_FENCE_PASS reenable=128 "+
            "world=fresh-owner portDrift=quarantined originalEvent18=UNVERIFIED");
    }
}
