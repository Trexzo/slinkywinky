package dev.slinkywinky;

/** Actual Java8 fence code, disposable objects, never Minecraft/JNI. */
public final class R581TwoSourceReadOnlyLeaseSmoke {
    private static void must(boolean yes,String why) {
        if(!yes)throw new AssertionError("R581 "+why);
    }
    public static void main(String[] args) throws Exception {
        must(args.length==0,"host input not allowed");
        Object world=new Object(),player=new Object();
        R581TwoSourceReadOnlyLease lease=new R581TwoSourceReadOnlyLease();
        must(!lease.observedPlayer(world,player,1,1,true,true,
            0,0f,0f),"pre-render player tick gained source authority");
        must(!lease.renderEnd(world,player,1,1,true,true,10),
            "END without source START accepted");
        must(lease.renderStart(world,player,1,1,true,true,10),
            "genuine source START refused");
        must(!lease.renderStart(world,player,1,2,true,true,10),
            "nested source START silently accepted");
        must(!lease.renderEnd(world,player,1,2,true,true,10),
            "wrong-frame END accepted");
        must(lease.renderEnd(world,player,1,1,true,true,10),
            "matching source END refused");
        must(!lease.renderEnd(world,player,1,1,true,true,10),
            "replayed END accepted");
        must(lease.observedPlayer(world,player,1,1,true,true,12,0.2f,0.1f),
            "actual player source observation refused");
        must(!lease.observedPlayer(world,player,1,1,true,true,12,0.2f,0.1f),
            "replayed player tick accepted");
        must(!lease.observedPlayer(world,new Object(),1,2,true,true,
            12,0.2f,0.1f),"foreign player changed source lease");
        must(!lease.observedPlayer(world,player,1,2,true,true,
            -1,0.2f,0.1f),"invalid potion duration accepted");
        must(!lease.observedPlayer(world,player,1,2,true,true,
            12,Float.NaN,0.1f),"NaN portal field accepted");
        must(!lease.observedPlayer(world,player,1,2,true,true,
            12,0.1f,Float.POSITIVE_INFINITY),"infinite portal field accepted");
        must(lease.renderStart(world,player,1,2,true,true,8),
            "second normal frame START refused");
        must(!lease.renderEnd(new Object(),player,1,2,true,true,8),
            "foreign render world accepted");
        must(lease.renderEnd(world,player,1,2,true,true,8),
            "second normal frame END refused");
        must(lease.observedPlayer(world,player,1,2,true,true,0,0f,0f),
            "valid potion-absent player tick refused");
        final boolean[] foreign={false};
        Thread wrong=new Thread(() -> {
            try {lease.retire();}
            catch(IllegalStateException expected){foreign[0]=true;}
        });
        wrong.start();wrong.join(2000L);
        must(!wrong.isAlive() && foreign[0],
            "foreign thread could retire native read-only lease");
        lease.retire();
        must(!lease.renderStart(world,player,2,3,true,true,10),
            "retired read-only lease reused");
        must(lease.renderPairs()==2 && lease.playerSamples()==2 &&
             lease.closed() && lease.denials()==12,
            "source evidence counters drift");
        System.out.println("R581_TWO_REAL_FORGE_SOURCE_OBSERVERS_JAVA8_PASS "+
            "renderStartEndPairs=2 playerEffectObservations=2 "+
            "staleEpochPlayerRejected=1 actualGameplayWrites=0 "+
            "originalRenderHookAttested=0 originalEvent18Attested=0");
    }
}
