package dev.slinkywinky;

import java.util.concurrent.atomic.AtomicBoolean;

/** R534 Java 8 source-callback native-ACK binding regression. */
public final class R534JumpGuiRequestGateSmoke {
    private static void must(boolean pass,String why) {
        if(!pass)throw new AssertionError("R534 "+why);
    }
    private static boolean gesture(R534JumpGuiRequestGate gate,
            Object screen,Object active,Object world,Object player,
            Object movement,long generation,boolean ready,
            boolean prior,boolean activeNative,long nativeGeneration) {
        return gate.begin(screen,active,world,player,movement,
            generation,ready,prior,activeNative,nativeGeneration);
    }
    public static void main(String[] args)throws Exception {
        must(args.length==0,"live process inputs forbidden");
        final Object screen=new Object(),world=new Object(),
            player=new Object(),movement=new Object();
        R534JumpGuiRequestGate gate=
            new R534JumpGuiRequestGate(screen,world,player,movement,7);
        must(gesture(gate,screen,screen,world,player,movement,7,
             true,false,false,7),
             "first authenticated Minecraft GuiScreen click denied");
        must(!gesture(gate,screen,screen,world,player,movement,7,
             true,false,false,7),
             "duplicate pending callback admitted");
        must(gate.acknowledge(true,false,7),
             "JNI requested-state ON ACK denied");
        must(gate.acknowledgedClicks()==1,
             "ack did not increment native request receipt");
        must(gesture(gate,screen,screen,world,player,movement,7,
             true,true,true,7),
             "second user click to disable refused");
        must(gate.acknowledge(false,false,7),
             "JNI requested-state OFF ACK denied");
        must(gate.acknowledgedClicks()==2,
             "real native request count not two");
        must(!gate.acknowledge(false,false,7),
             "unsolicited duplicate acknowledgement accepted");
        must(gate.isClosed(),"unsolicited acknowledgement must close");
        must(!gesture(gate,screen,screen,world,player,movement,7,
             true,false,false,7),
             "retired GuiScreen produced fresh permission");

        int negative=0;
        Object other=new Object();
        Object[][] wrong={{
            other,screen,world,player,movement,7L,true,false,false,7L},
            {screen,other,world,player,movement,7L,true,false,false,7L},
            {screen,screen,other,player,movement,7L,true,false,false,7L},
            {screen,screen,world,other,movement,7L,true,false,false,7L},
            {screen,screen,world,player,other,7L,true,false,false,7L},
            {screen,screen,world,player,movement,6L,true,false,false,7L},
            {screen,screen,world,player,movement,7L,false,false,false,7L},
            {screen,screen,world,player,movement,7L,true,true,false,6L},
            {screen,screen,world,player,movement,7L,true,false,true,7L}
        };
        for(Object[] test:wrong) {
            R534JumpGuiRequestGate declined=
                new R534JumpGuiRequestGate(screen,world,player,movement,7);
            boolean accepted=gesture(declined,test[0],test[1],
                test[2],test[3],test[4],
                ((Long)test[5]).longValue(),
                ((Boolean)test[6]).booleanValue(),
                ((Boolean)test[7]).booleanValue(),
                ((Boolean)test[8]).booleanValue(),
                ((Long)test[9]).longValue());
            must(!accepted,"source/owner forgery accepted index="+negative);
            must(declined.acknowledgedClicks()==0,
                "denied click still published native state");
            ++negative;
        }
        R534JumpGuiRequestGate wrongAck=
            new R534JumpGuiRequestGate(screen,world,player,movement,7);
        must(gesture(wrongAck,screen,screen,world,player,movement,7,
             true,false,false,7),"invalid-ACK setup rejected");
        must(!wrongAck.acknowledge(false,false,7) &&
             wrongAck.isClosed(),
             "unchanged JNI requested state acknowledged");
        ++negative;
        wrongAck=new R534JumpGuiRequestGate(screen,world,player,movement,7);
        must(gesture(wrongAck,screen,screen,world,player,movement,7,
             true,false,false,7),"stale-ACK setup rejected");
        must(!wrongAck.acknowledge(true,true,6) && wrongAck.isClosed(),
             "stale JNI generation acknowledged");
        ++negative;
        wrongAck=new R534JumpGuiRequestGate(screen,world,player,movement,7);
        must(gesture(wrongAck,screen,screen,world,player,movement,7,
             true,true,true,7),"impossible-ACK setup rejected");
        must(!wrongAck.acknowledge(false,true,7) && wrongAck.isClosed(),
             "active yet unrequested JNI state acknowledged");
        ++negative;
        R534JumpGuiRequestGate closed=
            new R534JumpGuiRequestGate(screen,world,player,movement,7);
        closed.close();
        must(!gesture(closed,screen,screen,world,player,movement,7,
             true,false,false,7),
             "closed GuiScreen retained action authority");
        ++negative;
        final R534JumpGuiRequestGate foreign=
            new R534JumpGuiRequestGate(screen,world,player,movement,7);
        final AtomicBoolean admitted=new AtomicBoolean(true);
        Thread otherThread=new Thread(new Runnable() {
            @Override public void run() {
                try {gesture(foreign,screen,screen,world,player,movement,
                    7,true,false,false,7);}
                catch(IllegalStateException right){admitted.set(false);}
            }
        },"r534-foreign-source-callback");
        otherThread.start();otherThread.join(2000L);
        must(!otherThread.isAlive() && !admitted.get(),
             "foreign mouse callback minted a native request");
        ++negative;
        must(negative==14,"negative receipt count changed");
        System.out.println(
            "R534_GUI_TO_NATIVE_JUMP_ACK_JAVA8_PASS "+
            "nativeAcknowledgedClicks=2 negativeCases=14 "+
            "screenIdentity=exact worldEpoch=exact "+
            "staleAndForeignDenied=1 noNativeActions=1 noMinecraft=1");
    }
}
