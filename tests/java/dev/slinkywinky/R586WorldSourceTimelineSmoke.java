package dev.slinkywinky;

/** Real Java8 read-only module-family evidence gate; no game/JNI. */
public final class R586WorldSourceTimelineSmoke {
    private static void must(boolean yes,String why) {
        if(!yes)throw new AssertionError("R586 "+why);
    }
    private static R586WorldSourceTimeline.Frame frame(
            Object world,Object player,Object input,long epoch,long tick,
            int kind,double distance,boolean using,float forward,
            int itemId,int cooldown,int blind) {
        return new R586WorldSourceTimeline.Frame(
            world,player,input,epoch,tick,true,true,true,true,
            using,itemId!=-1,forward,kind==2?0.4f:0f,20f,0f,0f,
            1.0,65.0,2.0,distance,cooldown,itemId,blind,kind);
    }
    public static void main(String[] args)throws Exception {
        must(args.length==0,"host args");
        Object w=new Object(),p=new Object(),i=new Object();
        R586WorldSourceTimeline lease=new R586WorldSourceTimeline();
        must(lease.accept(frame(w,p,i,1,1,0,0,false,0,-1,0,0)),
            "zero-input tick denied");
        must(!lease.accept(frame(w,p,i,1,1,0,0,false,0,-1,0,0)),
            "duplicate source tick admitted");
        must(!lease.accept(frame(w,new Object(),i,1,2,0,0,
                false,0,-1,0,0)),"different player admitted");
        must(!lease.accept(frame(w,p,i,2,2,0,0,false,0,-1,0,0)),
            "unverified world generation accepted");
        must(!lease.accept(frame(w,p,i,1,2,2,-1,false,0,-1,0,0)),
            "negative target distance accepted");
        must(!lease.accept(frame(w,p,i,1,2,0,1,false,0,-1,0,0)),
            "no-target distance not zero accepted");
        must(!lease.accept(frame(w,p,i,1,2,0,0,true,0,-1,0,0)),
            "item-use without item accepted");
        must(!lease.accept(frame(w,p,i,1,2,0,0,false,Float.NaN,-1,0,0)),
            "nonfinite source movement accepted");
        must(!lease.accept(frame(w,p,i,1,2,0,0,false,2f,-1,0,0)),
            "unbounded source movement accepted");
        must(!lease.accept(frame(w,p,i,1,2,0,0,false,0,-1,-1,0)),
            "negative cooldown accepted");
        must(!lease.accept(frame(w,p,i,1,2,0,0,false,0,-1,0,-1)),
            "negative blindness accepted");
        must(lease.accept(frame(w,p,i,1,2,1,3.0,true,1f,261,5,12)),
            "actual block/item source refused");
        must(lease.accept(frame(w,p,i,1,3,2,2.5,false,0,276,0,0)),
            "actual entity/weapon source refused");
        must(lease.frames()==3 && lease.denials()==10 &&
             lease.motionSamples()==2 && lease.itemUseSamples()==1 &&
             lease.entityTargets()==1 && lease.blockTargets()==1 &&
             lease.blindnessSamples()==1 && lease.jumpCooldownSamples()==1,
             "source family ledger counters inconsistent");
        final boolean[] foreign={false};
        Thread wrong=new Thread(() -> {
            try {lease.close();}
            catch(IllegalStateException expected){foreign[0]=true;}
        });
        wrong.start();wrong.join(2000L);
        must(!wrong.isAlive() && foreign[0],
            "foreign owner retired source timeline");
        lease.close();
        must(!lease.accept(frame(w,p,i,2,4,0,0,false,0,-1,0,0)),
            "retired source admitted new game");
        must(lease.denials()==11 && lease.closed(),
            "retirement invariants violated");
        System.out.println("R586_WORLD_INPUT_NATIVE_FAMILY_JAVA8_PASS "+
            "admitted=3 denied=11 modulesObserved=9 "+
            "physicalInputAttested=0 originalGameplayParity=0");
    }
}
