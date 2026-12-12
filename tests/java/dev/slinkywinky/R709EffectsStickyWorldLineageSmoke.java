package dev.slinkywinky;

/**
 * R709: the fifth native effects owner must stay attached to the original
 * world, player and input even after GUI OFF has released active fields.
 * Disposable Java8 Port: not evidence of the original event-18 callback.
 */
public final class R709EffectsStickyWorldLineageSmoke {
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R709 "+why);
    }
    static void changedIdentity(String which){
        R700EffectsReenableFenceSmoke.Port port=
            new R700EffectsReenableFenceSmoke.Port();
        R666OwnedAntiDebuffSourceActions owner=
            new R666OwnedAntiDebuffSourceActions();
        must(R700EffectsReenableFenceSmoke.apply(owner,port,9,1,true).admitted,
            "original source not admitted");
        owner.release();
        int oldWrites=port.blindWrites;
        if("world".equals(which))port.world=new Object();
        else if("player".equals(which))port.player=new Object();
        else if("input".equals(which))port.movement=new Object();
        else throw new AssertionError("unknown fixture");
        port.reset();
        must(!R700EffectsReenableFenceSmoke.apply(
                owner,port,9,2,true).admitted &&
            owner.closed() && owner.lineageRefusals()==1 &&
            owner.lastAcceptedSourceTick()==1 &&
            port.blindWrites==oldWrites && port.blind==20,
            "foreign "+which+" regained old native effects owner");
        boolean closedThrown=false;
        try{R700EffectsReenableFenceSmoke.apply(owner,port,9,3,true);}
        catch(IllegalStateException expected){closedThrown=true;}
        must(closedThrown && port.blindWrites==oldWrites,
            "retired source wrote again after "+which+" change");
    }
    static void stableIdentityAllowsNewTick(){
        R700EffectsReenableFenceSmoke.Port port=
            new R700EffectsReenableFenceSmoke.Port();
        R666OwnedAntiDebuffSourceActions owner=
            new R666OwnedAntiDebuffSourceActions();
        must(R700EffectsReenableFenceSmoke.apply(
                owner,port,9,1,true).admitted,"initial tick");
        owner.release();port.reset();
        must(!R700EffectsReenableFenceSmoke.apply(
                owner,port,9,1,true).admitted,"stale tick replayed");
        must(R700EffectsReenableFenceSmoke.apply(
                owner,port,9,2,true).admitted &&
            owner.lineageRefusals()==0 && owner.blindnessWrites()==2,
            "same exact source failed genuine reenable");
        owner.close();
    }
    static void noProposalStillPinsIdentity(){
        R700EffectsReenableFenceSmoke.Port port=
            new R700EffectsReenableFenceSmoke.Port();
        R666OwnedAntiDebuffSourceActions owner=
            new R666OwnedAntiDebuffSourceActions();
        must(R700EffectsReenableFenceSmoke.apply(
                owner,port,9,1,false).admitted &&
            port.blindWrites==0,"no-op tick must be admitted");
        owner.release();
        port.player=new Object();
        must(!R700EffectsReenableFenceSmoke.apply(
                owner,port,9,2,true).admitted &&
            owner.closed() && port.blindWrites==0,
            "no-op source lost player lineage after release");
    }
    public static void main(String[] args){
        must(args.length==0,"host arguments");
        changedIdentity("world");
        changedIdentity("player");
        changedIdentity("input");
        stableIdentityAllowsNewTick();
        noProposalStillPinsIdentity();
        System.out.println("R709_EFFECTS_STICKY_WORLD_LINEAGE_JAVA8_PASS "+
            "world=denied player=denied input=denied noop=pinned "+
            "originalEvent18=UNVERIFIED");
    }
}
