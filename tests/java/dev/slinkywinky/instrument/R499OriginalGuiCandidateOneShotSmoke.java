package dev.slinkywinky.instrument;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/** R499: no replay/foreign claims from a source-shaped GUI candidate. */
public final class R499OriginalGuiCandidateOneShotSmoke {
    private static void require(boolean valid,String why){
        if(!valid)throw new AssertionError("R499 "+why);
    }
    private static void mouse(Method callback,Object screen,
            int x,int y,int button)throws Exception {
        callback.invoke(screen,x,y,button);
    }
    public static void main(String[] args)throws Exception {
        require(args.length==0,"No live Minecraft/JNI game");
        R469OriginalNoHurtCamPortSmoke.Fixture f=
            new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true);
        Class<?> screenType=f.loader.loadClass("r493");
        Object own=screenType.newInstance();
        Method a=screenType.getMethod("a",int.class,int.class,int.class);
        Method b=screenType.getMethod("b",int.class,int.class,int.class);
        final OriginalVanillaScreenOwnerPort owner=
            OriginalVanillaScreenOwnerPort.bind(f.gameClass,f.loader,screenType);
        require(owner.open(own)&&OriginalVanillaGuiEventBridge.begin(owner),
                "failed to admit first-party source");

        mouse(a,own,2,3,0);
        require(OriginalVanillaGuiEventBridge.takeCandidate(owner,own)==null,
                "Unreleased press created a native-looking input receipt");
        mouse(b,own,4,5,0);
        OriginalVanillaGuiEventBridge.Candidate one=
            OriginalVanillaGuiEventBridge.takeCandidate(owner,own);
        require(one!=null && one.id==1 && one.button==0 &&
                one.startX==2 && one.startY==3 &&
                one.endX==4 && one.endY==5 &&
                OriginalVanillaGuiEventBridge.takeCandidate(owner,own)==null,
                "First candidate not one-shot or value-preserving");

        // A separate GUI caller may not use this owner ThreadLocal:
        // the read must neither steal nor consume the legitimate record.
        mouse(a,own,6,7,1);
        mouse(b,own,6,7,1);
        AtomicBoolean foreignDenied=new AtomicBoolean();
        Thread stranger=new Thread(new Runnable() {
            @Override public void run(){
                foreignDenied.set(
                    OriginalVanillaGuiEventBridge.takeCandidate(owner,own)==null);
            }
        },"r499-foreign-claim");
        stranger.start();stranger.join(3000L);
        require(!stranger.isAlive() && foreignDenied.get(),
                "Foreign Java thread claimed another owner's candidate");
        OriginalVanillaGuiEventBridge.Candidate two=
            OriginalVanillaGuiEventBridge.takeCandidate(owner,own);
        require(two!=null && two.id==2 && two.button==1 &&
                OriginalVanillaGuiEventBridge.takeCandidate(owner,own)==null,
                "Foreign access consumed the original owner's candidate");

        // A new A press makes earlier completed candidates stale.
        mouse(a,own,10,11,0);
        mouse(b,own,10,11,0);
        mouse(a,own,12,13,0);
        require(OriginalVanillaGuiEventBridge.takeCandidate(owner,own)==null,
                "Stale completed candidate survived another press");
        mouse(b,own,12,13,0);
        OriginalVanillaGuiEventBridge.Candidate third=
            OriginalVanillaGuiEventBridge.takeCandidate(owner,own);
        require(third!=null && third.id==4,
                "Current input was not issued an independent monotonic ID");

        // Explicit ESC/focus cancellation discards even already released
        // candidates which have not been consumed by a painted hit.
        mouse(a,own,20,21,0);
        mouse(b,own,20,21,0);
        OriginalVanillaGuiEventBridge.cancelHeld(owner);
        require(OriginalVanillaGuiEventBridge.takeCandidate(owner,own)==null,
                "Focus loss preserved candidate handoff authority");

        mouse(a,own,22,23,0);
        mouse(b,own,22,23,0);
        f.player.set(f.game,f.loader.loadClass("bew").newInstance());
        require(OriginalVanillaGuiEventBridge.takeCandidate(owner,own)==null &&
                OriginalVanillaGuiEventBridge.snapshot()==null &&
                owner.closeOwned() && owner.retired(),
                "Player replacement allowed stale release replay");

        require(OriginalVanillaGuiEventBridge.end()==null,
            "Stale input lease remained after original screen retirement");
        System.out.println("R499_ORIGINAL_GUI_CANDIDATE_ONE_SHOT_JAVA8_PASS "+
            "ids=1,2,4 replay=denied foreign=denied newerPress=invalidates "+
            "focus=invalidates playerChange=revoked paintedHit=unverified JNI=off");
    }
}
