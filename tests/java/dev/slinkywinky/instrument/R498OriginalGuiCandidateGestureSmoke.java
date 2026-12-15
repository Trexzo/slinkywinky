package dev.slinkywinky.instrument;

import java.lang.reflect.Method;

/**
 * R498: bounded passive A/B candidate pairing, never native module actions.
 * All callbacks dispatch through a generated Java 8 original-name GuiScreen.
 */
public final class R498OriginalGuiCandidateGestureSmoke {
    private static void require(boolean valid,String what){
        if(!valid)throw new AssertionError("R498 "+what);
    }
    private static void invoke(Method method,Object screen,
            int x,int y,int button)throws Exception {
        method.invoke(screen,x,y,button);
    }
    public static void main(String[] args)throws Exception {
        require(args.length==0,"No live Minecraft/JAR input allowed");
        R469OriginalNoHurtCamPortSmoke.Fixture f=
            new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true);
        Class<?> type=f.loader.loadClass("r493");
        Object own=type.newInstance();
        Method a=type.getMethod("a",int.class,int.class,int.class);
        Method b=type.getMethod("b",int.class,int.class,int.class);
        OriginalVanillaScreenOwnerPort owner=
            OriginalVanillaScreenOwnerPort.bind(f.gameClass,f.loader,type);
        require(owner.open(own) &&
            OriginalVanillaGuiEventBridge.begin(owner),"original screen owner");

        // Exactly one candidate pair. Neither an A-only nor a B-only
        // method call is allowed to self-acknowledge a click.
        invoke(b,own,10,20,0);
        require(OriginalVanillaGuiEventBridge.snapshot().candidateCycles==0,
            "Unmatched candidate B completed a click");
        invoke(a,own,10,20,0);
        require(OriginalVanillaGuiEventBridge.snapshot().candidateCycles==0,
            "Unreleased candidate A completed a click");
        invoke(b,own,12,23,0);
        OriginalVanillaGuiEventBridge.Receipt receipt=
            OriginalVanillaGuiEventBridge.snapshot();
        require(receipt.candidateCycles==1 && receipt.canceledCycles==0 &&
            receipt.lastButton==0 && receipt.lastStartX==10 &&
            receipt.lastStartY==20 && receipt.lastEndX==12 &&
            receipt.lastEndY==23,
            "Candidate A/B pairing or coordinate receipt mismatch");

        invoke(a,own,3,4,1);
        invoke(b,own,4,5,2);
        receipt=OriginalVanillaGuiEventBridge.snapshot();
        require(receipt.candidateCycles==1 && receipt.canceledCycles==1,
            "Unmatched released button produced a candidate click");

        invoke(a,own,6,7,0);
        invoke(a,own,8,9,1);
        invoke(b,own,10,11,1);
        receipt=OriginalVanillaGuiEventBridge.snapshot();
        require(receipt.candidateCycles==2 && receipt.canceledCycles==2 &&
                receipt.lastButton==1 && receipt.lastStartX==8,
                "Overlapping candidate presses double-applied a click");

        invoke(a,own,12,13,0);
        OriginalVanillaGuiEventBridge.cancelHeld(owner);
        invoke(b,own,12,13,0);
        receipt=OriginalVanillaGuiEventBridge.snapshot();
        require(receipt.candidateCycles==2 && receipt.canceledCycles==3,
            "Focus-loss candidate cancellation created an action");

        invoke(a,own,-1,2,0);
        invoke(b,own,2,3,0);
        receipt=OriginalVanillaGuiEventBridge.snapshot();
        require(receipt.candidateCycles==2,
            "Out-of-bounds source coordinates created a candidate click");

        invoke(a,own,17,18,0);
        f.world.set(f.game,new Object());
        invoke(b,own,17,18,0);
        require(OriginalVanillaGuiEventBridge.snapshot()==null &&
            !owner.actionSourceValid() &&
            owner.closeOwned() && owner.retired(),
            "World replacement preserved candidate gesture authority");
        require(OriginalVanillaGuiEventBridge.end()==null,
            "Revoked world lease was not fully released");
        System.out.println("R498_ORIGINAL_GUI_CANDIDATE_CYCLE_JAVA8_PASS "+
            "pairs=2 mismatch=refused overlap=cancelled focus=cancelled "+
            "worldSwap=revoked nativeRequests=0 physicalInput=unverified");
    }
}
