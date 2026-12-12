package dev.slinkywinky;

import java.util.concurrent.atomic.AtomicBoolean;

/** R538 source-shaped vanilla GUI -> independent native owner ACK tests. */
public final class R538NoHitGuiRequestGateSmoke {
    private static void must(boolean yes,String why) {
        if(!yes)throw new AssertionError("R538 "+why);
    }
    private static boolean ask(R538NoHitGuiRequestGate gate,
            Object screen,Object active,Object world,Object player,
            Object game,long gen,boolean thread,boolean local,
            boolean requested,boolean nativeActive,long nativeGen) {
        return gate.begin(screen,active,world,player,game,gen,thread,
            local,requested,nativeActive,nativeGen);
    }
    public static void main(String[] args)throws Exception {
        must(args.length==0,"live client input forbidden");
        final Object screen=new Object(),world=new Object(),
            player=new Object(),game=new Object(),foreign=new Object();
        R538NoHitGuiRequestGate gate=new R538NoHitGuiRequestGate(
            screen,world,player,game,3);
        // Initial native generation=0 before the very first mouse event.
        must(ask(gate,screen,screen,world,player,game,3,true,true,
             false,false,0),
             "initial source vanilla UI selection refused");
        must(!ask(gate,screen,screen,world,player,game,3,true,true,
             false,false,0),
             "duplicate pending vanilla click admitted");
        must(gate.acknowledge(true,false,0),
             "initial JNI requested state did not change");
        must(gate.acknowledgedClicks()==1,
             "initial genuine native GUI ACK missing");
        // Later the native owner has observed exact source generation.
        must(ask(gate,screen,screen,world,player,game,3,true,true,
             true,true,3),
             "valid in-world source GUI disable refused");
        must(gate.acknowledge(false,false,3) &&
             gate.acknowledgedClicks()==2,
             "JNI OFF acknowledgement missing");
        gate.close();
        must(!ask(gate,screen,screen,world,player,game,3,true,true,
             false,false,3),
             "closed GuiScreen continued to mint actions");
        int negatives=1;

        Object[][] malformed={
            {foreign,screen,world,player,game,3L,true,true,false,false,0L},
            {screen,foreign,world,player,game,3L,true,true,false,false,0L},
            {screen,screen,foreign,player,game,3L,true,true,false,false,0L},
            {screen,screen,world,foreign,game,3L,true,true,false,false,0L},
            {screen,screen,world,player,foreign,3L,true,true,false,false,0L},
            {screen,screen,world,player,game,2L,true,true,false,false,0L},
            {screen,screen,world,player,game,3L,false,true,false,false,0L},
            {screen,screen,world,player,game,3L,true,false,false,false,0L},
            {screen,screen,world,player,game,3L,true,true,false,true,0L},
            {screen,screen,world,player,game,3L,true,true,true,true,2L},
            {screen,screen,world,player,game,3L,true,true,true,true,4L}
        };
        for(Object[] test:malformed) {
            R538NoHitGuiRequestGate negative=
                new R538NoHitGuiRequestGate(
                    screen,world,player,game,3);
            must(!ask(negative,test[0],test[1],test[2],
                    test[3],test[4],((Long)test[5]).longValue(),
                    ((Boolean)test[6]).booleanValue(),
                    ((Boolean)test[7]).booleanValue(),
                    ((Boolean)test[8]).booleanValue(),
                    ((Boolean)test[9]).booleanValue(),
                    ((Long)test[10]).longValue()),
                    "foreign or stale JNI GUI source accepted="+negatives);
            must(negative.acknowledgedClicks()==0,
                 "denied source generated fabricated ACK");
            ++negatives;
        }
        R538NoHitGuiRequestGate mismatch=
            new R538NoHitGuiRequestGate(
                screen,world,player,game,3);
        must(ask(mismatch,screen,screen,world,player,game,3,
                 true,true,false,false,0),
            "ACK mismatch setup rejected");
        must(!mismatch.acknowledge(false,false,0) &&
             mismatch.closed(),
             "unchanged native requested state was accepted");
        ++negatives;
        mismatch=new R538NoHitGuiRequestGate(
            screen,world,player,game,3);
        must(ask(mismatch,screen,screen,world,player,game,3,
                 true,true,true,true,3),
             "stale ACK setup rejected");
        must(!mismatch.acknowledge(false,false,0) &&
             mismatch.closed(),
             "stale JNI generation ACK accepted");
        ++negatives;
        mismatch=new R538NoHitGuiRequestGate(
            screen,world,player,game,3);
        must(ask(mismatch,screen,screen,world,player,game,3,
                 true,true,true,true,3),
             "impossible ACK setup refused");
        must(!mismatch.acknowledge(false,true,3) &&
             mismatch.closed(),
             "impossible native active/unrequested state accepted");
        ++negatives;

        final R538NoHitGuiRequestGate foreignThread=
            new R538NoHitGuiRequestGate(
                screen,world,player,game,3);
        final AtomicBoolean admitted=new AtomicBoolean(true);
        Thread wrong=new Thread(new Runnable() {
            @Override public void run() {
                try {ask(foreignThread,screen,screen,world,player,game,
                    3,true,true,false,false,0);}
                catch(IllegalStateException right){admitted.set(false);}
            }
        },"r538-foreign-gui");
        wrong.start();wrong.join(2500L);
        must(!wrong.isAlive() && !admitted.get(),
             "foreign mouse callback issued native module request");
        ++negatives;
        must(negatives==16,"negative count drift");
        System.out.println(
            "R538_ORIGINAL_GUIScreen_NO_HIT_NATIVE_ACK_JAVA8_PASS "+
            "nativeAcknowledgedClicks=2 negativeCases=16 "+
            "preEventGeneration0Supported=1 currentWorldGenerationRequired=1 "+
            "sameOwner=1 noMinecraft=1 noGameActions=1");
    }
}
