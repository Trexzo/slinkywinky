package dev.slinkywinky;

/** Real Java8 source/session rules, no Minecraft launch or JNI dependency. */
public final class R556ThreeNativeMenuLeaseSmoke {
    private static void must(boolean yes,String message) {
        if(!yes)throw new AssertionError("R556 "+message);
    }
    private static boolean admit(R556ThreeNativeMenuLease gate,
            Object s,Object active,Object g,Object w,Object p,Object input,
            long generation,boolean owner,long j,long slow,long hit,
            boolean slowRequested,boolean slowActive) {
        return gate.admit(s,active,g,w,p,input,generation,owner,true,
            j,slow,hit,true,true,slowRequested,slowActive,true,true);
    }
    public static void main(String[] args) throws Exception {
        must(args.length==0,"no host arguments expected");
        final Object screen=new Object(),game=new Object(),
            world=new Object(),player=new Object(),input=new Object();
        R556ThreeNativeMenuLease lease=new R556ThreeNativeMenuLease(
            screen,game,world,player,input,8);
        must(admit(lease,screen,screen,game,world,player,input,
            8,true,8,8,0,true,true),
            "valid native GUI before first Hit click denied");
        must(admit(lease,screen,screen,game,world,player,input,
            8,true,8,8,8,false,false),
            "native Hit source epoch after click denied");
        int negatives=0;
        must(!admit(lease,new Object(),screen,game,world,player,input,
            8,true,8,8,8,true,true),"foreign GuiScreen admitted");++negatives;
        must(!admit(lease,screen,new Object(),game,world,player,input,
            8,true,8,8,8,true,true),"inactive GuiScreen admitted");++negatives;
        must(!admit(lease,screen,screen,game,new Object(),player,input,
            8,true,8,8,8,true,true),"foreign world admitted");++negatives;
        must(!admit(lease,screen,screen,game,world,new Object(),input,
            8,true,8,8,8,true,true),"foreign player admitted");++negatives;
        must(!admit(lease,screen,screen,game,world,player,new Object(),
            8,true,8,8,8,true,true),"foreign movement admitted");++negatives;
        must(!admit(lease,screen,screen,game,world,player,input,
            9,true,8,8,8,true,true),"new epoch without rebind");++negatives;
        must(!admit(lease,screen,screen,game,world,player,input,
            8,false,8,8,8,true,true),"foreign client thread flag");++negatives;
        must(!admit(lease,screen,screen,game,world,player,input,
            8,true,7,8,8,true,true),"stale native Jump epoch");++negatives;
        must(!admit(lease,screen,screen,game,world,player,input,
            8,true,8,7,8,true,true),"stale native No Slow epoch");++negatives;
        must(!admit(lease,screen,screen,game,world,player,input,
            8,true,8,8,9,true,true),"foreign native Hit epoch");++negatives;
        must(!admit(lease,screen,screen,game,world,player,input,
            8,true,8,8,8,false,true),"active but unselected No Slow");++negatives;
        final boolean[] foreign={false};
        Thread wrong=new Thread(() -> {
            try {lease.close();}
            catch(IllegalStateException expected){foreign[0]=true;}
        });
        wrong.start();wrong.join(2000L);
        must(!wrong.isAlive() && foreign[0],"foreign close admitted");
        lease.close();
        must(!admit(lease,screen,screen,game,world,player,input,
            8,true,8,8,8,true,true),"closed GUI retained native authority");
        ++negatives;
        must(negatives==12 && lease.validated()==2 && lease.refused()==12,
            "source admission counter mismatch");
        System.out.println("R556_THREE_NATIVE_SOURCE_GUI_JAVA8_PASS "+
            "positive=2 negatives=12 firstHitEpoch0=accepted "+
            "staleThreadWorldPlayerDenied=1 noMinecraftWrites=1");
    }
}
