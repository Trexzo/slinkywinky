package dev.slinkywinky;

import java.util.concurrent.atomic.AtomicBoolean;

/** R537 source/JNI/game-field action owner acceptance without Minecraft. */
public final class R537ClickCooldownLeaseSmoke {
    private static void must(boolean yes,String why) {
        if(!yes)throw new AssertionError("R537 "+why);
    }
    private static R537ClickCooldownLease.Frame f(
            Object world,Object player,Object game,
            long generation,long nativeGeneration,long sequence,
            boolean owner,boolean single,boolean screenClosed,
            boolean pressed,boolean requested,boolean active,
            boolean admitted,boolean clear,int counter) {
        return new R537ClickCooldownLease.Frame(
            world,player,game,generation,nativeGeneration,sequence,
            owner,single,screenClosed,pressed,requested,active,
            admitted,clear,counter);
    }
    private static R537ClickCooldownLease.Frame valid(
            Object world,Object player,Object game,long gen,long seq) {
        return f(world,player,game,gen,gen,seq,
            true,true,true,true,true,true,true,true,6);
    }
    private static void deny(R537ClickCooldownLease lease,
            R537ClickCooldownLease.Frame frame,String reason) {
        must(!lease.admit(frame),reason);
    }

    public static void main(String[] args)throws Exception {
        must(args.length==0,"live client context not allowed");
        final Object game=new Object(),world=new Object(),
            player=new Object(),other=new Object();
        final R537ClickCooldownLease lease=new R537ClickCooldownLease();
        must(lease.admit(valid(world,player,game,1,1)),
            "valid native-owned physical attack click denied");
        lease.actualWrite(6,0);
        must(lease.actualWrites()==1 && lease.lastGeneration()==1,
            "exact game field write not acknowledged");
        deny(lease,valid(world,player,game,1,1),
            "replayed original source click admitted");
        deny(lease,f(world,player,game,1,1,2,
            false,true,true,true,true,true,true,true,6),
            "foreign client thread flag accepted");
        deny(lease,f(world,player,game,1,1,2,
            true,false,true,true,true,true,true,true,6),
            "multiplayer allowed original game cooldown action");
        deny(lease,f(world,player,game,1,1,2,
            true,true,false,true,true,true,true,true,6),
            "GuiScreen open still allowed combat field write");
        deny(lease,f(world,player,game,1,1,2,
            true,true,true,false,true,true,true,true,6),
            "unpressed physical input admitted");
        deny(lease,f(world,player,game,1,1,2,
            true,true,true,true,false,true,true,true,6),
            "unrequested native No Hit Delay allowed attack");
        deny(lease,f(world,player,game,1,1,2,
            true,true,true,true,true,false,true,true,6),
            "inactive JNI module allowed action");
        deny(lease,f(world,player,game,1,1,2,
            true,true,true,true,true,true,false,true,6),
            "denied native source event allowed cooldown clear");
        deny(lease,f(world,player,game,1,1,2,
            true,true,true,true,true,true,true,false,6),
            "native Swing-only proposal incorrectly cleared cooldown");
        deny(lease,f(world,player,game,1,1,2,
            true,true,true,true,true,true,true,true,0),
            "zero original cooldown accepted redundant write");
        deny(lease,f(world,player,game,1,3,2,
            true,true,true,true,true,true,true,true,6),
            "stale/foreign native generation allowed cooldown write");
        deny(lease,valid(other,player,game,1,2),
            "world switched without generation denied");
        deny(lease,valid(world,other,game,1,2),
            "player switched without generation denied");
        deny(lease,valid(world,player,other,1,2),
            "game owner switched without generation denied");

        must(lease.admit(valid(world,player,game,1,2)),
            "legitimate independent next source attack denied");
        lease.actualWrite(4,0);
        must(lease.actualWrites()==2,"second game field zero failed");

        boolean broken=false;
        try{lease.actualWrite(2,2);}
        catch(IllegalStateException right){broken=true;}
        must(broken,"unverified cooldown mutation accepted");

        must(lease.admit(valid(other,player,game,2,1)),
            "new world/source generation with fresh clock refused");
        lease.actualWrite(2,0);
        deny(lease,valid(world,player,game,1,3),
            "retired old source generation replay accepted");
        lease.retireWorld();
        deny(lease,valid(other,player,game,2,2),
            "retired source world reentered without new generation");
        must(lease.admit(valid(other,player,game,3,1)),
            "new world after retirement with greater generation denied");

        final AtomicBoolean foreignAdmitted=new AtomicBoolean(true);
        final Thread wrong=new Thread(new Runnable() {
            @Override public void run() {
                try{lease.admit(valid(other,player,game,3,2));}
                catch(IllegalStateException refused){
                    foreignAdmitted.set(false);
                }
            }
        },"r537-foreign-mouse-callback");
        wrong.start();wrong.join(2500L);
        must(!wrong.isAlive() && !foreignAdmitted.get(),
            "foreign Java thread minted click action");
        lease.close();
        deny(lease,valid(other,player,game,4,1),
            "closed physical source session admitted a new click");
        System.out.println(
            "R537_REAL_CLICK_NATIVE_FIELD_LEASE_JAVA8_PASS "+
            "nativeAck=required originalMouseEvent=required "+
            "actualCooldownWrite=exact zeroClear=1 "+
            "sourceReplayDenied=1 noGuiOrMultiplayer=1 "+
            "staleWorldDenied=1 ownerThread=required "+
            "realMinecraft=unverified JNIactions=0");
    }
}
