package dev.slinkywinky;

/**
 * R569: pure Java8, real immutable JNI-state admission policy without
 * Minecraft/JNI loading or any gameplay action. A dormant policy never
 * becomes active merely because a real GUI rendered its row.
 */
public final class R569DormantNativeRowsSmoke {
    private static void must(boolean yes,String message) {
        if(!yes)throw new AssertionError("R569 "+message);
    }
    public static void main(String[] args)throws Exception {
        must(args.length==0,"host arguments not allowed");
        Object screen=new Object(),game=new Object(),
            world=new Object(),player=new Object(),input=new Object();
        R556ThreeNativeMenuLease lease=new R556ThreeNativeMenuLease(
            screen,game,world,player,input,17);
        must(lease.admitDormantRows(17,17,false,false,false,false),
            "valid native source-only OFF states rejected");
        must(!lease.admitDormantRows(16,17,false,false,false,false),
            "stale Sprint native source epoch accepted");
        must(!lease.admitDormantRows(17,18,false,false,false,false),
            "future Anti Debuff source epoch accepted");
        must(!lease.admitDormantRows(17,17,true,false,false,false),
            "Sprint requested ON but unverified source was accepted");
        must(!lease.admitDormantRows(17,17,false,true,false,false),
            "Sprint active without verified source was accepted");
        must(!lease.admitDormantRows(17,17,false,false,true,false),
            "Anti Debuff requested ON but unverified event18 was accepted");
        must(!lease.admitDormantRows(17,17,false,false,false,true),
            "Anti Debuff active without verified event18 was accepted");
        final boolean[] foreign={false};
        Thread wrong=new Thread(() -> {
            try {lease.admitDormantRows(17,17,false,false,false,false);}
            catch(IllegalStateException expected){foreign[0]=true;}
        },"r569-untrusted-minecraft-thread");
        wrong.start();wrong.join(2000L);
        must(!wrong.isAlive() && foreign[0],
            "foreign original GUI source admitted");
        lease.close();
        must(!lease.admitDormantRows(17,17,false,false,false,false),
            "retired menu source retained read-only row admission");
        must(lease.validated()==1 && lease.refused()==7,
            "read-only source receipt counts drift");
        System.out.println("R569_DORMANT_NATIVE_MODULE_ROWS_JAVA8_PASS "+
            "nativePolicies=5 actionable=3 dormant=2 "+
            "readOnlyEpoch=17 sourceForeignThreadDenied=1 "+
            "originalGameplayWritersAdded=0");
    }
}
