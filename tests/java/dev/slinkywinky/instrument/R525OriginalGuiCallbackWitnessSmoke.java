package dev.slinkywinky.instrument;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R525 original 1.8.9 first-party GuiScreen callback-origin witness.
 * Java8 fixture only; not a physical mouse or hardware input proof.
 */
public final class R525OriginalGuiCallbackWitnessSmoke {
    private static void check(boolean yes,String why) {
        if(!yes)throw new AssertionError("R525 "+why);
    }
    private static void mouse(Method callback,Object screen,
                              int x,int y,int button)throws Exception {
        callback.invoke(screen,x,y,button);
    }
    private static OriginalVanillaGuiEventBridge.Candidate duplicate(
            OriginalVanillaGuiEventBridge.Candidate c) {
        return new OriginalVanillaGuiEventBridge.Candidate(
            c.id,c.startX,c.startY,c.endX,c.endY,c.button,
            c.pressFrameSequence,c.releaseFrameSequence,
            c.guiWidth,c.guiHeight);
    }
    public static void main(String[] args)throws Exception {
        check(args.length==0,"unexpected arguments");
        final R469OriginalNoHurtCamPortSmoke.Fixture game=
            new R469OriginalNoHurtCamPortSmoke.Fixture(
                false,false,true,true);
        final Class<?> axu=Class.forName("axu",true,game.loader);
        final Class<?> gui=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(axu,game.gameClass);
        OriginalVanillaGuiMountedTrial.fixtureBegin(game.gameClass,gui);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        check(OriginalVanillaGuiMountedTrial.fixtureOpened(),
              "original GUI never mounted");
        final Object screen=game.gui.get(game.game);
        final OriginalVanillaScreenOwnerPort owner=
            OriginalVanillaGuiMountedTrial.fixtureOwner();
        final Method draw=gui.getMethod(
            "a",int.class,int.class,float.class);
        final Method press=gui.getMethod(
            "a",int.class,int.class,int.class);
        final Method release=gui.getMethod(
            "b",int.class,int.class,int.class);

        draw.invoke(screen,20,25,Float.valueOf(0.5f));
        mouse(press,screen,150,80,0);
        // A press alone is not eligible.
        check(OriginalVanillaGuiEventBridge
            .fixtureLastSourceCallbackCandidate(owner,screen)==null,
            "unreleased first-party press has witness");
        mouse(release,screen,151,81,0);
        // Only the admitted original client tick drains the callback pair.
        check(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==0,
              "callback created native request before original tick");
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        final OriginalVanillaGuiEventBridge.Candidate original=
            OriginalVanillaGuiEventBridge
                .fixtureLastSourceCallbackCandidate(owner,screen);
        check(original!=null && original.id==1 &&
              OriginalVanillaGuiEventBridge
                  .currentFrameBoundCallbackCandidateId(owner,screen)==original.id &&
              OriginalVanillaGuiEventBridge.sourceCallbackCandidateOwned(
                    owner,screen,original),
              "original callback-minted source candidate rejected");
        final OriginalVanillaGuiEventBridge.Candidate copied=
            duplicate(original);
        check(!OriginalVanillaGuiEventBridge.sourceCallbackCandidateOwned(
                owner,screen,copied),
              "forged same-value source candidate passed identity proof");
        final Object foreignScreen=gui.newInstance();
        check(!OriginalVanillaGuiEventBridge.sourceCallbackCandidateOwned(
                owner,foreignScreen,original),
              "wrong GuiScreen was admitted");
        final AtomicBoolean foreignPassed=new AtomicBoolean(true);
        final Thread wrong=new Thread(new Runnable() {
            @Override public void run() {
                foreignPassed.set(
                    OriginalVanillaGuiEventBridge
                        .sourceCallbackCandidateOwned(owner,screen,original));
            }
        },"r525-foreign-callback");
        wrong.start();wrong.join(3000L);
        check(!wrong.isAlive() && !foreignPassed.get(),
              "foreign thread inherited original callback ownership");
        // A later original draw must revoke the callback witness, even
        // when no other mouse event occurs. Bad geometry and a subsequent
        // valid redraw can never resurrect a drained candidate.
        draw.invoke(screen,21,26,Float.valueOf(0.5f));
        check(!OriginalVanillaGuiEventBridge.sourceCallbackCandidateOwned(
                    owner,screen,original) &&
              OriginalVanillaGuiEventBridge
                  .currentFrameBoundCallbackCandidateId(owner,screen)==0L &&
              OriginalVanillaGuiEventBridge
                  .fixtureLastSourceCallbackCandidate(owner,screen)==null,
              "repaint retained old source callback witness");
        draw.invoke(screen,-1,26,Float.valueOf(0.5f));
        check(!OriginalVanillaGuiEventBridge.sourceCallbackCandidateOwned(
                    owner,screen,original),
              "invalid draw resurrected stale callback");
        draw.invoke(screen,22,27,Float.valueOf(0.5f));
        check(!OriginalVanillaGuiEventBridge.sourceCallbackCandidateOwned(
                    owner,screen,original),
              "valid redraw revived a previously consumed callback");
        // New source callback revokes the already drained candidate,
        // even before another owner tick consumes a replacement.
        mouse(press,screen,152,82,0);
        check(!OriginalVanillaGuiEventBridge.sourceCallbackCandidateOwned(
                owner,screen,original),
              "next callback retained stale original candidate");
        mouse(release,screen,153,83,0);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        final OriginalVanillaGuiEventBridge.Candidate next=
            OriginalVanillaGuiEventBridge
                .fixtureLastSourceCallbackCandidate(owner,screen);
        check(next!=null && next.id==2 && next!=original &&
              OriginalVanillaGuiEventBridge
                  .currentFrameBoundCallbackCandidateId(owner,screen)==next.id &&
              OriginalVanillaGuiEventBridge.sourceCallbackCandidateOwned(
                    owner,screen,next) &&
              !OriginalVanillaGuiEventBridge.sourceCallbackCandidateOwned(
                    owner,screen,original),
              "new source cycle admitted a stale or copied candidate");
        // The exact world/player source identity must stay unchanged.
        game.world.set(game.game,new Object());
        check(!OriginalVanillaGuiEventBridge.sourceCallbackCandidateOwned(
                owner,screen,next),
              "world change preserved callback admission");
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        check(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
              OriginalVanillaGuiEventBridge.snapshot()==null,
              "old screen and callback lease not retired");
        System.out.println("R525_ORIGINAL_CALLBACK_CANDIDATE_WITNESS_PASS "+
            "exactObject=1 callbackOrdered=1 oneShot=1 "+
            "copiedRejected=1 foreignRejected=1 worldRevoked=1 "+
            "nativeActions=0 hardwareOwnership=unverified noRealMinecraft=1");
    }
}
