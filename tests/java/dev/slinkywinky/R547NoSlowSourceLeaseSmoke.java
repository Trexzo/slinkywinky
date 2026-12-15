package dev.slinkywinky;

/** Fail-closed Java8 pre-consumption lease controls, no Minecraft launch. */
public final class R547NoSlowSourceLeaseSmoke {
    private static void ok(boolean yes,String why) {
        if(!yes)throw new AssertionError("R547 "+why);
    }
    private static R547NoSlowSourceLease.Frame sample(
            Object world,Object player,Object movement,
            long epoch,long nativeEpoch,long sequence,
            boolean phase,boolean active,float proposed) {
        return new R547NoSlowSourceLease.Frame(
            world,player,movement,epoch,nativeEpoch,sequence,
            true,true,true,phase,true,active,active,
            true,true,true,true,0.2f,0f,proposed,0f);
    }
    public static void main(String[] args)throws Exception {
        ok(args.length==0,"unexpected user inputs");
        Object w=new Object(),p=new Object(),m=new Object();
        R547NoSlowSourceLease lease=new R547NoSlowSourceLease();
        ok(lease.admit(sample(w,p,m,1,1,100,true,true,1f)),
            "legitimate source refused");
        lease.actualWrite(true);
        ok(!lease.admit(sample(w,p,m,1,1,100,true,true,1f)),
            "replayed receipt accepted");
        ok(!lease.admit(sample(w,p,m,1,0,101,true,true,1f)),
            "forged native epoch accepted");
        ok(!lease.admit(sample(w,p,m,1,1,101,false,true,1f)),
            "late callback phase accepted");
        ok(!lease.admit(sample(w,p,m,1,1,101,true,false,1f)),
            "disabled native owner accepted");
        ok(!lease.admit(sample(w,new Object(),m,1,1,101,true,true,1f)),
            "replaced player reused epoch");
        ok(!lease.admit(sample(w,p,m,1,1,101,true,true,Float.NaN)),
            "nonfinite proposal accepted");
        ok(lease.admit(sample(w,p,m,1,1,102,true,true,1f)),
            "new original source refused");
        lease.retireWorld();
        ok(!lease.admit(sample(w,p,m,1,1,103,true,true,1f)),
            "retired same-epoch session resumed");
        ok(lease.admit(sample(new Object(),new Object(),new Object(),
            2,2,104,true,true,1f)),"new world epoch refused");
        final boolean[] foreign={false};
        Thread wrong=new Thread(() -> {
            try {lease.retireWorld();}
            catch(IllegalStateException expected){foreign[0]=true;}
        });
        wrong.start();wrong.join(2000L);
        ok(!wrong.isAlive() && foreign[0],"foreign owner admitted");
        ok(lease.accepted()==3 && lease.writes()==1 &&
           lease.denied()>=7,"source counters drift");
        lease.close();
        ok(lease.closed() && !lease.admit(sample(
            w,p,m,3,3,105,true,true,1f)),"closed source reused");
        System.out.println("R547_NO_SLOW_SOURCE_LEASE_JAVA8_PASS "+
            "replay=denied staleEpoch=denied newWorld=admitted noGameWrites=1");
    }
}
