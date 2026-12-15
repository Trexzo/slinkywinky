package dev.slinkywinky.instrument;

import java.util.concurrent.atomic.AtomicBoolean;

/** R1153 fake-original queued Mouse values; no LWJGL or game process. */
public final class R1153OriginalMousePressCandidateSmoke {
    private static void must(boolean yes,String message) {
        if(!yes)throw new AssertionError("R1153 "+message);
    }
    private static void denied(Runnable action,String reason) {
        boolean stopped=false;
        try{action.run();}
        catch(IllegalStateException expected){stopped=true;}
        must(stopped,reason);
    }
    public static void main(String[] args)throws Exception {
        must(args.length==0,"original executable must never be launched");
        final OriginalVanillaMousePressCandidate189 sample=
            new OriginalVanillaMousePressCandidate189();
        denied(new Runnable() {
            @Override public void run(){sample.next(true);}
        },"unadmitted source poll");
        sample.beginTick(1,true,true);
        sample.next(true);
        sample.button(0);
        sample.state(true);
        sample.next(false);
        must(sample.correlateClick(1),"original primary mouse queued event not correlated");
        must(!sample.correlateClick(1),"same queued press replayed as multiple actions");
        sample.beginTick(2,true,true);
        must(!sample.correlateClick(2),"prior tick mouse event reused");
        sample.next(true);sample.button(1);sample.state(true);
        must(!sample.correlateClick(2),"right button forged primary press");
        sample.next(true);sample.button(0);sample.state(false);
        must(!sample.correlateClick(2),"mouse release forged press");
        sample.next(true);sample.state(true);sample.button(0);
        must(sample.correlateClick(2),"order-independent same-event source lost");
        sample.next(true);sample.button(-1);sample.state(true);
        must(!sample.correlateClick(2),"scroll/wheel forged attack input");
        sample.next(true);sample.button(0);sample.state(true);
        must(sample.correlateClick(2),"independent new press blocked");
        must(sample.polls()==6 && sample.candidates()==3 &&
             sample.correlations()==3,
             "candidate/correlation counters did not distinguish original events");

        final OriginalVanillaMousePressCandidate189 stale=
            new OriginalVanillaMousePressCandidate189();
        stale.beginTick(1,true,true);
        stale.next(true);stale.button(0);stale.state(true);
        stale.beginTick(2,true,true);
        must(!stale.correlateClick(2),"world tick replay reused old click");
        denied(new Runnable() {
            @Override public void run(){stale.beginTick(2,true,true);}
        },"duplicate tick reentry accepted");
        denied(new Runnable() {
            @Override public void run(){stale.next(true);}
        },"retired invalid tick source revived");

        final OriginalVanillaMousePressCandidate189 gui=
            new OriginalVanillaMousePressCandidate189();
        denied(new Runnable() {
            @Override public void run(){gui.beginTick(1,true,false);}
        },"GUI-present source admitted");

        final OriginalVanillaMousePressCandidate189 empty=
            new OriginalVanillaMousePressCandidate189();
        denied(new Runnable() {
            @Override public void run(){empty.beginTick(1,false,true);}
        },"no-world source admitted");

        final OriginalVanillaMousePressCandidate189 malformed=
            new OriginalVanillaMousePressCandidate189();
        malformed.beginTick(1,true,true);
        malformed.next(true);
        denied(new Runnable() {
            @Override public void run(){malformed.button(100);}
        },"out-of-range LWJGL mouse event accepted");

        final OriginalVanillaMousePressCandidate189 foreign=
            new OriginalVanillaMousePressCandidate189();
        foreign.beginTick(1,true,true);
        final AtomicBoolean foreignRejected=new AtomicBoolean();
        Thread wrong=new Thread(new Runnable() {
            @Override public void run() {
                try{foreign.next(true);}
                catch(IllegalStateException expected){foreignRejected.set(true);}
            }
        });
        wrong.start();wrong.join(5000L);
        must(!wrong.isAlive() && foreignRejected.get(),
             "cross-thread original event accepted");
        foreign.next(true);foreign.button(0);foreign.state(true);
        must(foreign.correlateClick(1),
             "alien-thread attempted event consumed owner session");

        final OriginalVanillaMousePressCandidate189 bound=
            new OriginalVanillaMousePressCandidate189();
        bound.beginTick(1,true,true);
        for(int i=0;i<256;i++) {
            bound.next(true);bound.button(1);bound.state(true);
        }
        denied(new Runnable() {
            @Override public void run(){bound.next(true);}
        },"unbounded original input queue admitted");

        final OriginalVanillaMousePressCandidate189 closed=
            new OriginalVanillaMousePressCandidate189();
        closed.beginTick(1,true,true);
        closed.retire();
        denied(new Runnable() {
            @Override public void run(){closed.correlateClick(1);}
        },"retired source produced attack correlation");

        System.out.println(
            "R1153_ORIGINAL_MOUSE_QUEUE_CORRELATION_JAVA8_PASS "+
            "primaryCandidate=3 staleReplayDenied=1 "+
            "guiDenied=1 noWorldDenied=1 wrongButtonDenied=1 "+
            "foreignThreadDenied=1 boundedEvents=256 "+
            "hardwareInput=UNVERIFIED gameWrites=0 moduleEnabled=0");
    }
}
