package dev.slinkywinky;

/**
 * R611: deterministic Java8 bounded runtime fixture for the same
 * Java source timeline used by the real 1.8.9 Forge observer. Never
 * touches Minecraft or performs a native module game action.
 */
public final class R611WorldSourceCapacityStressSmoke {
    private static void must(boolean yes,String why) {
        if(!yes)throw new AssertionError("R611 "+why);
    }
    private static R586WorldSourceTimeline.Frame sample(
            Object world,Object player,Object input,int tick) {
        int kind=tick%6==0 ? R586WorldSourceTimeline.ENTITY_TARGET :
            tick%4==0 ? R586WorldSourceTimeline.BLOCK_TARGET :
            R586WorldSourceTimeline.NO_TARGET;
        final double distance=kind==0?0:2.5;
        return new R586WorldSourceTimeline.Frame(
            world,player,input,7,tick,true,true,true,
            tick%7!=0,tick%11==0,true,
            tick%5==0?0.4f:0f,
            tick%3==0?0.7f:0f,
            20f,0.2f,0.1f,
            100+tick,65,-100-tick,distance,
            tick%12,261,tick%9==0?50:0,kind);
    }
    private static String fill(R586WorldSourceTimeline timeline) {
        final Object world=new Object(),player=new Object(),input=new Object();
        for(int tick=1;tick<=R586WorldSourceTimeline.CAPACITY;++tick) {
            must(timeline.accept(sample(world,player,input,tick)),
                "valid real-source-shaped sequence rejected tick="+tick);
            if(tick<R586WorldSourceTimeline.CAPACITY)
                must(!timeline.closed(),"auto-retired early at "+tick);
        }
        must(timeline.frames()==128 && timeline.closed(),
            "128-frame source did not automatically retire");
        must(timeline.motionSamples()>0 &&
             timeline.blockTargets()>0 &&
             timeline.entityTargets()>0 &&
             timeline.itemUseSamples()>0 &&
             timeline.jumpCooldownSamples()>0 &&
             timeline.blindnessSamples()>0,
            "source family evidence lost");
        final String report=timeline.summary();
        must(report.contains("generation=7 frames=128") &&
             report.contains("denied=0"),
            "source retirement missing canonical summary");
        must(!timeline.accept(sample(world,player,input,129)),
            "closed session accepted a 129th game frame");
        must(timeline.denials()==1,"replay counter not incremented");
        return report;
    }
    public static void main(String[] args)throws Exception {
        must(args.length==0,"host arguments not allowed");
        R586WorldSourceTimeline first=new R586WorldSourceTimeline();
        final String a=fill(first);
        R586WorldSourceTimeline second=new R586WorldSourceTimeline();
        final String b=fill(second);
        must(a.equals(b),
            "deterministic source counter digest depended on object identity");
        must(first.compactTrace().length()==256 &&
             first.compactTrace().equals(second.compactTrace()) &&
             first.compactHash().equals(second.compactHash()),
            "R612 bounded per-tick masked source evidence drift");
        final boolean[] foreign={false};
        Thread wrong=new Thread(() -> {
            try {first.summary();}
            catch(IllegalStateException expected){foreign[0]=true;}
        },"r611-untrusted-original-source-reader");
        wrong.start();wrong.join(2000L);
        must(!wrong.isAlive() && foreign[0],
            "foreign read-only source thread could inspect original source");
        System.out.println("R611_WORLD_SOURCE_CAPACITY_STRESS_JAVA8_PASS "+
            "frames=128 repeats=2 digestDeterministic=1 "+
            "afterRetirementDenied=1 foreignOwnerDenied=1 "+
            "nativeActions=0 originalGameParity=0");
    }
}
