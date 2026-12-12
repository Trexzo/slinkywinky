package dev.slinkywinky.instrument;

/**
 * R1181: Java 8 source-only cancellation of a pending primary press
 * by an authentic-shaped later queued primary release in the same tick.
 * No game JVM, LWJGL polling, field action or physical input claim.
 */
public final class R1181OriginalMouseReleaseOrderSmoke {
    private static void must(boolean yes,String reason) {
        if(!yes)throw new AssertionError("R1181 "+reason);
    }
    private static OriginalVanillaMousePressCandidate189 start() {
        OriginalVanillaMousePressCandidate189 s=
            new OriginalVanillaMousePressCandidate189();
        s.beginTick(1,true,true);
        return s;
    }
    private static void queued(OriginalVanillaMousePressCandidate189 s,
                               int button,boolean down,boolean reverse) {
        s.next(true);
        if(reverse){s.state(down);s.button(button);}
        else{s.button(button);s.state(down);}
    }
    public static void main(String[] args) {
        must(args.length==0,"no game launcher or file input permitted");
        for(int i=0;i<1024;i++) {
            OriginalVanillaMousePressCandidate189 s=start();
            boolean reverse=(i&1)!=0;
            queued(s,0,true,reverse);
            must(s.candidates()==1,"missing initial primary-down candidate");
            queued(s,0,false,!reverse);
            must(s.releasedPendingPresses()==1,"release not recorded");
            must(!s.correlateClick(1),
                 "primary release failed to cancel pending click source");
            queued(s,0,false,reverse);
            must(s.releasedPendingPresses()==1,
                 "repeated release inflated cancellation count");
            queued(s,0,true,!reverse);
            must(s.correlateClick(1),
                 "new primary press after release not correlated");
            must(!s.correlateClick(1),"new primary event replay");
            queued(s,0,false,reverse);
            must(s.releasedPendingPresses()==1,
                 "already consumed primary event cancelled twice");
            must(s.candidates()==2 && s.correlations()==1,
                 "source candidate/release accounting drift");
            s.beginTick(2,true,true);
            must(!s.correlateClick(2),
                 "prior-tick press reused despite source reset");
            s.retire();
        }
        OriginalVanillaMousePressCandidate189 other=start();
        queued(other,0,true,false);
        queued(other,1,false,true);
        queued(other,-1,false,false);
        must(other.releasedPendingPresses()==0,
             "non-primary event cancelled primary press");
        must(other.correlateClick(1),"non-primary event erased genuine candidate");
        must(!other.correlateClick(1),"source press replayed");

        OriginalVanillaMousePressCandidate189 releaseFirst=start();
        queued(releaseFirst,0,false,true);
        must(releaseFirst.releasedPendingPresses()==0,
             "release without prior press cancelled a phantom candidate");
        must(!releaseFirst.correlateClick(1),
             "release without prior press accepted as click");
        queued(releaseFirst,0,true,false);
        must(releaseFirst.correlateClick(1),
             "fresh press after release-only event denied");

        OriginalVanillaMousePressCandidate189 queueEnd=start();
        queued(queueEnd,0,true,false);
        queueEnd.next(false);
        must(queueEnd.correlateClick(1),
             "Mouse.next(false) was incorrectly treated as primary release");
        queueEnd.retire();
        System.out.println("R1181_ORIGINAL_MOUSE_PRIMARY_RELEASE_FENCE_JAVA8_PASS "+
            "sessions=1024 getterOrders=2 releaseBeforeClickDenied=1024 "+
            "newPressAllowed=1024 otherButtonPreserved=1 "+
            "queueEndNotRelease=1 gameWrites=0 moduleEnabled=0 "+
            "physicalInput=UNVERIFIED");
    }
}
