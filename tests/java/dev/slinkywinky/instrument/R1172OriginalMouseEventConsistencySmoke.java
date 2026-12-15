package dev.slinkywinky.instrument;

/**
 * R1172: executable Java 8 original-source mouse callback consistency.
 * Disposable source-shaped data only; no Minecraft process, LWJGL,
 * physical mouse, JNI gameplay writer or enabled module.
 */
public final class R1172OriginalMouseEventConsistencySmoke {
    private static void must(boolean condition,String reason) {
        if(!condition)throw new AssertionError("R1172 "+reason);
    }
    private static OriginalVanillaMousePressCandidate189 start() {
        OriginalVanillaMousePressCandidate189 s=
            new OriginalVanillaMousePressCandidate189();
        s.beginTick(1,true,true);
        s.next(true);
        return s;
    }
    private static void closed(OriginalVanillaMousePressCandidate189 s,
                               String reason) {
        boolean denied=false;
        try{s.correlateClick(1);}
        catch(IllegalStateException expected){denied=true;}
        must(denied,reason);
    }
    public static void main(String[] args) {
        must(args.length==0,"must not accept a game process or input file");
        for(int i=0;i<512;i++) {
            OriginalVanillaMousePressCandidate189 s=start();
            if((i&1)==0) {
                s.button(0);s.button(0);
                s.state(true);s.state(true);
            } else {
                s.state(true);s.state(true);
                s.button(0);s.button(0);
            }
            must(s.candidates()==1,"repeated getter counted a second press");
            must(s.correlateClick(1),"primary candidate denied");
            must(!s.correlateClick(1),"duplicate click return reused source");
            // This is a new queued event, not a second read of event one.
            s.next(true);s.button(0);s.state(false);
            must(!s.correlateClick(1),"release authorized a new click");
            s.next(true);s.button(1);s.state(true);
            must(!s.correlateClick(1),"non-primary button accepted");
            s.next(true);s.state(true);s.button(0);
            must(s.correlateClick(1),"second independent source press lost");
            must(!s.correlateClick(1),"second source press replay");
            must(s.candidates()==2 && s.correlations()==2 &&
                 s.polls()==4,"wrong source queue accounting");
            s.beginTick(2,true,true);
            must(!s.correlateClick(2),"previous tick candidate reused");
            s.retire();
        }

        OriginalVanillaMousePressCandidate189 buttonFlip=start();
        buttonFlip.button(0);buttonFlip.state(true);
        boolean denied=false;
        try{buttonFlip.button(1);}
        catch(IllegalStateException expected){denied=true;}
        must(denied,"contradictory button value accepted");
        closed(buttonFlip,"conflicting button revived prior press");

        OriginalVanillaMousePressCandidate189 stateFlip=start();
        stateFlip.state(true);stateFlip.button(0);
        denied=false;
        try{stateFlip.state(false);}
        catch(IllegalStateException expected){denied=true;}
        must(denied,"contradictory press state accepted");
        closed(stateFlip,"conflicting state revived prior press");

        OriginalVanillaMousePressCandidate189 beforeCandidate=start();
        beforeCandidate.button(1);
        denied=false;
        try{beforeCandidate.button(0);}
        catch(IllegalStateException expected){denied=true;}
        must(denied,"changed button before candidate admitted");
        closed(beforeCandidate,"changed button session remained active");

        OriginalVanillaMousePressCandidate189 reverseState=start();
        reverseState.state(false);
        denied=false;
        try{reverseState.state(true);}
        catch(IllegalStateException expected){denied=true;}
        must(denied,"changed state before candidate admitted");
        closed(reverseState,"changed state session remained active");

        OriginalVanillaMousePressCandidate189 nextEvent=start();
        nextEvent.button(1);nextEvent.state(false);
        nextEvent.next(true);nextEvent.button(0);nextEvent.state(true);
        must(nextEvent.correlateClick(1),"new event after different prior data lost");
        nextEvent.next(false);
        must(!nextEvent.correlateClick(1),"queue end created fake press");
        nextEvent.retire();

        System.out.println("R1172_ORIGINAL_MOUSE_EVENT_CONSISTENCY_JAVA8_PASS "+
            "sessions=512 contradictoryButtonDenied=2 "+
            "contradictoryStateDenied=2 sameValueRepeatAccepted=1 "+
            "independentEvents=1 staleReplayDenied=1 "+
            "originalHardwareInput=UNVERIFIED gameWrites=0 moduleEnabled=0");
    }
}
