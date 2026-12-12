package dev.slinkywinky;

/** Actual Java8 source/native handoff identity gate, no Minecraft launch. */
public final class R620NativeSprintSourceLeaseSmoke {
    private static void must(boolean yes,String why) {
        if(!yes)throw new AssertionError("R620 "+why);
    }
    private static boolean sample(R620NativeSprintSourceLease owner,
            Object w,Object p,Object input,long epoch,long tick,
            boolean nativeRequested,boolean nativeActive,
            boolean sourceAdmitted,boolean observedKey,
            boolean proposedKey) {
        return owner.observe(w,p,input,epoch,tick,true,true,true,
            nativeRequested,nativeActive,epoch,sourceAdmitted,true,
            observedKey,proposedKey,true,false);
    }
    public static void main(String[] args)throws Exception {
        must(args.length==0,"no host args");
        Object w=new Object(),p=new Object(),input=new Object();
        R620NativeSprintSourceLease lease=new R620NativeSprintSourceLease();
        must(sample(lease,w,p,input,1,1,true,true,true,false,true),
            "valid separately selected read-only JNI source denied");
        must(!sample(lease,w,p,input,1,1,true,true,true,false,true),
            "replayed client event was accepted");
        must(!sample(lease,w,p,input,1,2,false,true,true,false,true),
            "disabled native module was allowed to report a proposal");
        must(!sample(lease,w,p,input,1,2,true,false,true,false,true),
            "inactive JNI world was treated as active");
        must(!sample(lease,w,p,input,1,2,true,true,false,false,true),
            "unauthenticated player source accepted");
        must(!sample(lease,w,new Object(),input,1,2,true,true,true,false,true),
            "foreign player source accepted");
        must(!sample(lease,w,p,input,2,2,true,true,true,false,true),
            "foreign world epoch accepted");
        must(sample(lease,w,p,input,1,2,true,true,true,true,true),
            "second real-source-shaped JNI proposal denied");
        must(lease.summary().contains("samples=2 nativeProposed=2 "+
            "sprintKeyMemory=1 proposalsDiffer=1 denied=6"),
            "source and native prediction counters diverged");
        final boolean[] foreign={false};
        Thread wrong=new Thread(() -> {
            try {lease.close();}
            catch(IllegalStateException expected){foreign[0]=true;}
        });
        wrong.start();wrong.join(2000L);
        must(!wrong.isAlive() && foreign[0],
            "foreign thread was allowed to retire source JNI owner");
        lease.close();
        must(!sample(lease,w,p,input,1,3,true,true,true,true,true),
            "retired local world accepted subsequent JNI proposal");
        must(lease.denied()==7 && lease.closed() &&
             lease.sourceMaskTrace().length()==4 &&
             lease.sourceMaskHash().length()>0,
            "JNI source owner retirement or trace mismatch");
        System.out.println("R620_READ_ONLY_NATIVE_SPRINT_SOURCE_JAVA8_PASS "+
            "nativePolicies=1 localGameAction=0 originalModuleParity=0 "+
            "clientOwnerThread=1 staleEpochRejected=1");
    }
}
