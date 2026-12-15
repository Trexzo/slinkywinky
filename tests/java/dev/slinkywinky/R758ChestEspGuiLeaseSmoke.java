package dev.slinkywinky;

/**
 * R758: executable Java8 permission for an actual Forge GUI request
 * followed by first-party native R297 Chest draw-plan GL callbacks.
 * Disposable tokens, NOT proof of original commercial Slinky GUI pixels.
 */
public final class R758ChestEspGuiLeaseSmoke {
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R758 "+why);
    }
    static void pass(){
        Object screen=new Object(),world=new Object(),player=new Object();
        R751ChestEspGuiLease gate=new R751ChestEspGuiLease();
        must(!gate.arm(screen,new Object(),world,player,
                11,12,1,7,true,true,true,true,true),
            "foreign GUI initiated native Chest draw");
        must(!gate.arm(screen,screen,world,player,
                11,12,1,7,true,true,true,false,true),
            "consentless native GUI draw");
        must(!gate.arm(screen,screen,world,player,
                11,12,1,7,true,true,true,true,false),
            "programmatic callback admitted as real button");
        must(gate.arm(screen,screen,world,player,
                11,12,1,7,true,true,true,true,true),
            "genuine source GUI failed admission");
        must(!gate.arm(screen,screen,world,player,
                11,12,1,7,true,true,true,true,true),
            "one source authorized repeated GUI clicks");
        for(int i=1;i<=R751ChestEspGuiLease.MAX_FRAMES;i++){
            // RenderWorldLast may fire several times per Minecraft tick.
            long tick=7+(i/3);
            must(gate.begin(world,player,11,12,1,tick,
                    true,true,true),
                "real Forge callback refused "+i);
            must(gate.finish(world,player,11,12,1,tick,
                    true,true,true,true,true),
                "native draw-plan/GL finish denied "+i);
        }
        must(gate.closed() && gate.completed() && gate.frames()==64 &&
            !gate.armed() && !gate.begin(world,player,11,12,1,40,
                    true,true,true),
            "finite draw finished but still accepts frames");
    }
    static void denyTransition(String kind){
        Object screen=new Object(),world=new Object(),player=new Object();
        R751ChestEspGuiLease gate=new R751ChestEspGuiLease();
        must(gate.arm(screen,screen,world,player,
                11,12,1,5,true,true,true,true,true),"arm");
        must(gate.begin(world,player,11,12,1,5,
                true,true,true),"begin");
        Object nextWorld="world".equals(kind)?new Object():world;
        Object nextPlayer="player".equals(kind)?new Object():player;
        long wt="worldToken".equals(kind)?13:11;
        long pt="playerToken".equals(kind)?13:12;
        long generation="epoch".equals(kind)?2:1;
        long tick="tick".equals(kind)?4:5;
        boolean guiClosed=!"gui".equals(kind);
        boolean local=!"multiplayer".equals(kind);
        boolean plan=!"plan".equals(kind);
        boolean draw=!"draw".equals(kind);
        must(!gate.finish(nextWorld,nextPlayer,wt,pt,generation,tick,
                true,local,guiClosed,plan,draw),
            kind+" generated a false native GL draw receipt");
        must(gate.closed() && !gate.completed() && gate.frames()==0,
            kind+" did not retire native draw owner");
    }
    static void missingFinishMustClose(){
        Object screen=new Object(),w=new Object(),p=new Object();
        R751ChestEspGuiLease gate=new R751ChestEspGuiLease();
        must(gate.arm(screen,screen,w,p,11,12,1,0,
                true,true,true,true,true),"arm");
        must(gate.begin(w,p,11,12,1,0,true,true,true),
            "initial world render");
        must(!gate.begin(w,p,11,12,1,1,true,true,true) &&
            gate.closed() && gate.frames()==0,
            "missing GL finish silently accepted another frame");
    }
    static void foreignThreadCannotRender()throws InterruptedException{
        Object screen=new Object(),w=new Object(),p=new Object();
        final R751ChestEspGuiLease gate=new R751ChestEspGuiLease();
        must(gate.arm(screen,screen,w,p,11,12,1,0,
                true,true,true,true,true),"arm");
        final boolean[] denied={false};
        Thread foreign=new Thread(() ->{
            try{gate.begin(w,p,11,12,1,0,true,true,true);}
            catch(IllegalStateException expected){denied[0]=true;}
        });
        foreign.start();foreign.join(2000L);
        must(!foreign.isAlive() && denied[0] && gate.armed() &&
             gate.frames()==0,
             "foreign world-render thread hijacked native GUI owner");
        gate.abort();
    }
    public static void main(String[] args)throws Exception{
        must(args.length==0,"host args");
        pass();
        for(String kind:new String[]{"world","player","worldToken",
                "playerToken","epoch","tick","gui","multiplayer",
                "plan","draw"})denyTransition(kind);
        missingFinishMustClose();
        foreignThreadCannotRender();
        System.out.println("R758_JAVA8_CHEST_ESP_GUI_NATIVE_GL_LEASE_PASS "+
            "frames=64 refusedTransitions=10 realJniTest=separate "+
            "originalGui=UNVERIFIED");
    }
}
