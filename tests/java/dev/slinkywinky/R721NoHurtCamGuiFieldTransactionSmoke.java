package dev.slinkywinky;

/**
 * R721 real NoHurtCamFieldActions + NoHurtCamRenderLease bounded by R717
 * GUI admission. Disposable Java8 Port, not a live Minecraft renderer.
 */
public final class R721NoHurtCamGuiFieldTransactionSmoke {
    static final class Port implements NoHurtCamFieldActions.Port {
        final Object world,player;
        int max=7,writes;
        Port(Object w,Object p){world=w;player=p;}
        public Object worldIdentity(){return world;}
        public Object playerIdentity(){return player;}
        public int readMaxHurtTime(){return max;}
        public void writeMaxHurtTime(int value) {
            must(value>=0,"negative maxHurtTime");
            max=value;++writes;
        }
    }
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R721 "+why);
    }
    static void eightActualFieldTransactions(){
        Object screen=new Object(),world=new Object(),
            player=new Object(),input=new Object();
        R717NoHurtCamGuiAdmission gate=new R717NoHurtCamGuiAdmission();
        NoHurtCamRenderLease field=new NoHurtCamRenderLease(8);
        Port port=new Port(world,player);
        must(gate.arm(screen,screen,world,player,input,4,true,true,true),
            "real click did not arm bounded field");
        must(port.max==7 && port.writes==0,
            "opening GUI wrote field without renderer");
        for(int i=1;i<=8;i++){
            must(gate.start(world,player,input,4,true,true,true),
                "pre-camera render gate failed");
            must(field.start(port,port,4,true,true) &&
                port.max==Integer.MAX_VALUE,
                "MAX field absent BEFORE render");
            must(field.end(true),"vanilla post-render pair missing");
            must(gate.end(world,player,input,4,true,true,true,true),
                "post-render admission ACK absent");
            if(i<8)must(port.max==Integer.MAX_VALUE &&
                !field.closed(),"premature source field restore");
        }
        must(gate.completed() && field.closed() &&
            !field.hasPendingRestore() && field.starts()==8 &&
            field.ends()==8 && port.max==7 &&
            port.writes==9,
            "eight-frame field action did not restore old value");
    }
    static void worldLossRestoresOldPlayer(){
        Object screen=new Object(),world=new Object(),
            player=new Object(),input=new Object();
        R717NoHurtCamGuiAdmission gate=new R717NoHurtCamGuiAdmission();
        NoHurtCamRenderLease lease=new NoHurtCamRenderLease(8);
        Port old=new Port(world,player);
        must(gate.arm(screen,screen,world,player,input,6,true,true,true),
            "old player arm");
        must(gate.start(world,player,input,6,true,true,true),
            "old player START");
        must(lease.start(old,old,6,true,true),"MAX write");
        must(!gate.end(new Object(),player,input,6,true,true,true,true),
            "changed world passed old frame END");
        lease.close();
        must(lease.closed() && !lease.hasPendingRestore() &&
            old.max==7 && !gate.completed(),
            "old player field stranded after world loss");
    }
    static void foreignWriterValueNeverOverwritten(){
        Object screen=new Object(),world=new Object(),
            player=new Object(),input=new Object();
        R717NoHurtCamGuiAdmission gate=new R717NoHurtCamGuiAdmission();
        NoHurtCamRenderLease lease=new NoHurtCamRenderLease(8);
        Port old=new Port(world,player);
        must(gate.arm(screen,screen,world,player,input,8,true,true,true),
            "first button click");
        must(gate.start(world,player,input,8,true,true,true),"START");
        must(lease.start(old,old,8,true,true),"MAX");
        old.max=18; // an unrelated game field writer wins.
        must(!gate.end(world,player,input,8,true,true,true,false),
            "modified sentinel was incorrectly acknowledged");
        lease.close();
        must(lease.closed() && !lease.hasPendingRestore() &&
            old.max==18,"No Hurt Cam stomped foreign field write");
    }
    public static void main(String[] args){
        must(args.length==0,"host args");
        eightActualFieldTransactions();
        worldLossRestoresOldPlayer();
        foreignWriterValueNeverOverwritten();
        System.out.println("R721_JAVA8_GUI_NO_HURT_CAM_FIELD_ACTION_PASS "+
            "frames=8 realFieldWrites=9 worldLoss=restored "+
            "foreignWriter=preserved originalRenderer=UNVERIFIED");
    }
}
