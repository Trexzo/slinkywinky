package dev.slinkywinky.instrument;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R506 original-name Java 8 fixture: the generated GuiScreen virtual
 * mouse callbacks produce a one-shot value drained by the admitted
 * client tick, not an off-thread or native module consumer.
 * Deliberately never launches Minecraft or JNI.
 */
public final class R506OriginalGuiOwnerTickCandidateSmoke {
    private static void require(boolean good,String message) {
        if(!good)throw new AssertionError("R506 "+message);
    }

    private static void send(Method callback,Object gui,
                             int x,int y,int button)throws Exception {
        callback.invoke(gui,Integer.valueOf(x),Integer.valueOf(y),
                        Integer.valueOf(button));
    }

    public static void main(String[] args)throws Exception {
        final boolean changeWorld=args.length==1 &&
            "worldchange".equals(args[0]);
        require(args.length==0 || changeWorld,
                "unexpected input; live client is not admitted");
        R469OriginalNoHurtCamPortSmoke.Fixture f=
            new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true,true);
        Class<?> axu=Class.forName("axu",true,f.loader);
        Class<?> gui=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(axu,f.gameClass);
        OriginalVanillaGuiMountedTrial.fixtureBegin(f.gameClass,gui);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureOpened(),
                "owner tick failed to mount exact GuiScreen");
        final Object screen=f.gui.get(f.game);
        require(screen!=null && screen.getClass()==gui,
                "exact first-party screen identity not preserved");

        final Method press=gui.getMethod(
            "a",int.class,int.class,int.class);
        final Method release=gui.getMethod(
            "b",int.class,int.class,int.class);
        // R507: a source-owned first-party original draw is required
        // before any pointer candidate may enter the mounted tick.
        gui.getMethod("a",int.class,int.class,float.class)
            .invoke(screen,20,25,Float.valueOf(0.5f));

        if(changeWorld) {
            send(press,screen,11,12,0);
            send(release,screen,13,14,0);
            f.player.set(f.game,f.loader.loadClass("bew").newInstance());
            OriginalVanillaGuiMountedTrial.onOriginalTick();
            require(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                    OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==0 &&
                    OriginalVanillaGuiMountedTrial.fixtureSameEpochCloseReviews()==0 &&
                    f.gui.get(f.game)!=screen &&
                    OriginalVanillaGuiEventBridge.snapshot()==null,
                "world/player epoch change admitted stale owner-tick click");
            System.out.println("R506_ORIGINAL_GUI_WORLD_REVOKE_JAVA8_PASS "+
                "epochChanged=1 ownerClick=denied oldGui=closed noJNI=1");
            return;
        }

        // Two gestures before one owner tick: latest survives, not both.
        send(press,screen,10,20,0);
        send(release,screen,11,21,0);
        send(press,screen,12,22,1);
        send(release,screen,13,23,1);
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==0,
                "callback itself incorrectly acted as game owner tick");
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==1 &&
                OriginalVanillaGuiMountedTrial.fixtureLastTickCandidateId()==2 &&
                OriginalVanillaGuiMountedTrial.fixtureLastTickButton()==1 &&
                OriginalVanillaGuiEventBridge.takeCandidate(
                    OriginalVanillaGuiMountedTrial.fixtureOwner(),screen)==null,
                "tick did not consume latest source click exactly once");

        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==1,
                "empty tick replayed a previously consumed click");

        send(press,screen,30,31,0);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==1,
                "unreleased mouse press was treated as click");
        send(release,screen,32,33,0);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==2 &&
                OriginalVanillaGuiMountedTrial.fixtureLastTickCandidateId()==3,
                "released next input failed one-shot owner-tick admission");

        // Foreign thread can run vanilla callback, but not bridge receipt.
        final AtomicBoolean foreignSuccess=new AtomicBoolean();
        Thread foreign=new Thread(new Runnable() {
            @Override public void run() {
                try {
                    send(press,screen,40,41,0);
                    send(release,screen,42,43,0);
                    foreignSuccess.set(true);
                }catch(Exception ignored){foreignSuccess.set(false);}
            }
        },"r506-foreign-mouse");
        foreign.start();
        foreign.join(3000L);
        require(!foreign.isAlive() && foreignSuccess.get(),
                "foreign callback did not execute");
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==2,
                "foreign input changed owner-tick intake count");

        // ESC revokes a pending released candidate, then closes on tick.
        send(press,screen,50,51,0);
        send(release,screen,52,53,0);
        gui.getMethod("a",char.class,int.class).invoke(
            screen,Character.valueOf((char)27),Integer.valueOf(1));
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                OriginalVanillaGuiMountedTrial.fixtureEscapeClosures()==1 &&
                OriginalVanillaGuiMountedTrial.fixtureSameEpochCloseReviews()==1 &&
                OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==2 &&
                f.gui.get(f.game)!=screen &&
                OriginalVanillaGuiEventBridge.snapshot()==null,
                "ESC allowed click or leaked old GuiScreen receipt");
        System.out.println("R506_ORIGINAL_GUI_TICK_CANDIDATE_JAVA8_PASS "+
            "newestOnly=1 oneShot=1 heldDenied=1 foreignDenied=1 "+
            "escapeRevoked=1 ownerTickClicks=2 "+
            "sameTickPostCloseEpoch=1 nativeRequests=0 "+
            "hardwareInput=unverified");
    }
}
