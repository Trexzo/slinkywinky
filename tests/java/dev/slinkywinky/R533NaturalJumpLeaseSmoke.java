package dev.slinkywinky;

import java.util.concurrent.atomic.AtomicBoolean;

/** R533 owner-safe, real-action admission policy fixture. */
public final class R533NaturalJumpLeaseSmoke {
    private static void check(boolean yes,String message) {
        if(!yes)throw new AssertionError("R533 "+message);
    }

    private static R533NaturalJumpLease.Frame frame(
            Object world,Object player,Object input,
            long generation,long nativeGeneration,
            boolean owner,boolean single,boolean screenClosed,
            boolean held,boolean requested,boolean active,
            boolean admitted,boolean worldReady,
            boolean hasJumpTicks,int proposed) {
        return new R533NaturalJumpLease.Frame(
            world,player,input,generation,nativeGeneration,
            owner,single,screenClosed,held,requested,active,
            admitted,worldReady,hasJumpTicks,proposed);
    }
    private static R533NaturalJumpLease.Frame good(
            Object world,Object player,Object input,long generation) {
        return frame(world,player,input,generation,generation,
            true,true,true,true,true,true,true,true,true,0);
    }
    private static void refused(R533NaturalJumpLease lease,
            R533NaturalJumpLease.Frame f,String why) {
        check(!lease.admit(f),why);
    }

    public static void main(String[] args)throws Exception {
        check(args.length==0,"live client input forbidden");
        final Object world=new Object(),player=new Object(),input=new Object();
        final Object newer=new Object(),nextPlayer=new Object();
        R533NaturalJumpLease lease=new R533NaturalJumpLease();
        check(lease.admit(good(world,player,input,1L)),
            "valid native owner frame refused");
        lease.recordWrite(true);
        lease.recordWrite(false);
        check(lease.admittedWrites()==1 && lease.lastGeneration()==1,
            "action receipt should count only actual writes");

        refused(lease,null,"missing source accepted");
        refused(lease,frame(null,player,input,1,1,
            true,true,true,true,true,true,true,true,true,0),
            "absent world accepted");
        refused(lease,frame(world,player,input,1,1,
            true,false,true,true,true,true,true,true,true,0),
            "multiplayer accepted");
        refused(lease,frame(world,player,input,1,1,
            false,true,true,true,true,true,true,true,true,0),
            "wrong client-thread flag accepted");
        refused(lease,frame(world,player,input,1,1,
            true,true,false,true,true,true,true,true,true,0),
            "GUI owner accepted game action");
        // R535: event-17 No Jump Delay clears the cooldown even
        // between two Space presses. A held key is observation data,
        // never the JNI-owner cooldown permission bit.
        check(lease.admit(frame(world,player,input,1,1,
            true,true,true,false,true,true,true,true,true,0)),
            "unheld jump should still receive native No Jump Delay action");
        refused(lease,frame(world,player,input,1,1,
            true,true,true,true,false,true,true,true,true,0),
            "unrequested native module accepted");
        refused(lease,frame(world,player,input,1,1,
            true,true,true,true,true,false,true,true,true,0),
            "unacknowledged native module accepted");
        refused(lease,frame(world,player,input,1,1,
            true,true,true,true,true,true,false,true,true,0),
            "denied native observer accepted");
        refused(lease,frame(world,player,input,1,1,
            true,true,true,true,true,true,true,false,true,0),
            "absent native world accepted");
        refused(lease,frame(world,player,input,1,1,
            true,true,true,true,true,true,true,true,false,0),
            "absent jumpTicks native source accepted");
        refused(lease,frame(world,player,input,1,1,
            true,true,true,true,true,true,true,true,true,1),
            "nonzero native cooldown proposal accepted");
        refused(lease,frame(world,player,input,1,2,
            true,true,true,true,true,true,true,true,true,0),
            "future native generation accepted");
        refused(lease,frame(world,player,input,2,1,
            true,true,true,true,true,true,true,true,true,0),
            "stale native ACK accepted");
        refused(lease,good(newer,player,input,1),
            "world swap without advancing generation accepted");
        refused(lease,good(world,nextPlayer,input,1),
            "player swap without advancing generation accepted");
        refused(lease,good(world,player,new Object(),1),
            "movement object swap without generation accepted");
        check(lease.admit(good(newer,nextPlayer,new Object(),2)),
            "new world and player with advanced source generation denied");
        refused(lease,good(world,player,input,1),
            "old world epoch replay accepted");
        lease.retireWorld();
        refused(lease,good(world,player,input,1),
            "retired old world epoch accepted");
        check(lease.admit(good(world,player,input,3)),
            "fresh generation after retirement refused");

        final AtomicBoolean foreignAdmitted=new AtomicBoolean(true);
        final Thread wrong=new Thread(new Runnable() {
            @Override public void run() {
                try {lease.admit(good(world,player,input,3));}
                catch(IllegalStateException expected) {
                    foreignAdmitted.set(false);
                }
            }
        },"r533-foreign-owner");
        wrong.start();wrong.join(2500L);
        check(!wrong.isAlive() && !foreignAdmitted.get(),
            "foreign thread admitted physical jump action");

        lease.close();
        check(lease.closed() && !lease.admit(good(world,player,input,4)),
            "closed session accepted new game action");
        System.out.println(
            "R533_NATURAL_JUMP_LEASE_JAVA8_PASS "+
            "nativeAcknowledgement=required sourceOwner=required "+
            "worldEpoch=required physicalKey=observationOnly "+
            "sourceEvent17Parity=noKeyHeldAdmitted "+
            "guiDenied=1 multiplayerDenied=1 staleDenied=1 "+
            "foreignThreadDenied=1 closedDenied=1 "+
            "nativeModuleWrites=0 actualMinecraft=unverified");
    }
}
