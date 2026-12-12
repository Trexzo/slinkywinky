package dev.slinkywinky;

/**
 * R744: 1024 independent actual Java8 NoHurtCamRenderLease lives with
 * deterministic GUI source ingress and old-field restoration.
 * The Port is disposable; this is not original Minecraft runtime evidence.
 */
public final class R744NoHurtCamGuiReentryStressSmoke {
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R744 "+why);
    }
    static void complete(int seed){
        Object w=new Object(),p=new Object(),in=new Object(),menu=new Object();
        R717NoHurtCamGuiAdmission gate=new R717NoHurtCamGuiAdmission();
        R721NoHurtCamGuiFieldTransactionSmoke.Port port=
            new R721NoHurtCamGuiFieldTransactionSmoke.Port(w,p);
        NoHurtCamRenderLease lease=new NoHurtCamRenderLease(8);
        port.max=7+seed%17;
        final int original=port.max;
        must(gate.arm(menu,menu,w,p,in,seed+1,true,true,true),
            "fresh GUI source denied "+seed);
        for(int frame=1;frame<=8;frame++){
            must(gate.start(w,p,in,seed+1,true,true,true),
                "Forge original START denied "+seed);
            must(lease.start(port,port,seed+1,true,true) &&
                port.max==Integer.MAX_VALUE,
                "original camera sentinel missing "+seed);
            must(lease.end(true) &&
                gate.end(w,p,in,seed+1,true,true,true,true),
                "original Forge END denied "+seed);
        }
        must(gate.completed() && lease.closed() &&
            !lease.hasPendingRestore() && port.max==original &&
            port.writes==9,"old player restore missing "+seed);
    }
    static void interrupt(int seed){
        Object w=new Object(),p=new Object(),in=new Object(),menu=new Object();
        R717NoHurtCamGuiAdmission gate=new R717NoHurtCamGuiAdmission();
        R721NoHurtCamGuiFieldTransactionSmoke.Port port=
            new R721NoHurtCamGuiFieldTransactionSmoke.Port(w,p);
        NoHurtCamRenderLease lease=new NoHurtCamRenderLease(8);
        port.max=12+seed%13;
        final int original=port.max;
        must(gate.arm(menu,menu,w,p,in,seed+1,true,true,true),
            "interrupt fixture arm refused");
        int frames=1+seed%7;
        for(int frame=0;frame<frames;frame++){
            must(gate.start(w,p,in,seed+1,true,true,true),"start");
            must(lease.start(port,port,seed+1,true,true),"sentinel");
            if(frame+1!=frames){
                must(lease.end(true) &&
                    gate.end(w,p,in,seed+1,true,true,true,true),
                    "unfinished render pair");
            }
        }
        must(!gate.end(w,new Object(),in,seed+1,true,true,true,true) &&
            gate.closed() && !gate.completed(),
            "old player accepted a new player identity");
        lease.close();
        must(port.max==original && lease.closed() &&
            !lease.hasPendingRestore(),
            "interrupt stranded original maxHurtTime");
    }
    public static void main(String[] args){
        must(args.length==0,"host args");
        for(int i=0;i<1024;i++){
            complete(i);
            interrupt(i);
        }
        System.out.println("R744_JAVA8_NO_HURT_GUI_REENTRY_STRESS_PASS "+
            "completed=1024 interrupted=1024 restored=2048 "+
            "originalRenderer=UNVERIFIED");
    }
}
