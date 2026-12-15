package dev.slinkywinky;

/**
 * R760: 4096 standalone Chest GUI leases with 64 native-plan renderer
 * attempts each; half stop on world change and never continue drawing.
 */
public final class R760ChestEspGuiLifetimeStressSmoke {
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R760 "+why);
    }
    static void one(int index){
        Object w=new Object(),p=new Object(),screen=new Object();
        R751ChestEspGuiLease gate=new R751ChestEspGuiLease();
        long wt=1000L+index*2L,pt=wt+1;
        long generation=1+index;
        must(gate.arm(screen,screen,w,p,wt,pt,generation,0,
                    true,true,true,true,true),"arm "+index);
        final boolean interrupt=(index&1)==1;
        final int count=interrupt?1+index%63:64;
        for(int i=0;i<count;i++){
            must(gate.begin(w,p,wt,pt,generation,i/4,
                true,true,true),"start "+index+"/"+i);
            must(gate.finish(w,p,wt,pt,generation,i/4,
                true,true,true,true,true),"finish "+index+"/"+i);
        }
        if(interrupt){
            must(!gate.begin(new Object(),p,wt,pt,generation,count/4,
                    true,true,true),"changed world reentered "+index);
            must(gate.closed()&&!gate.completed()&&gate.frames()==count,
                "aborted source kept native render privilege "+index);
        }else{
            must(gate.completed()&&gate.closed()&&gate.frames()==64 &&
                !gate.begin(w,p,wt,pt,generation,100,
                    true,true,true),"finished source not retired "+index);
        }
    }
    public static void main(String[] args){
        must(args.length==0,"host args");
        for(int i=0;i<4096;i++)one(i);
        System.out.println("R760_JAVA8_CHEST_ESP_GUI_4096_SESSION_STRESS_PASS "+
            "completed=2048 interrupted=2048 "+
            "nativeRenderAuthority=bounded originalGui=UNVERIFIED");
    }
}
