package dev.slinkywinky.instrument;

import java.util.concurrent.atomic.AtomicBoolean;

/** R1250: one actually woven original ave.s()V runs TWO distinct positive
 * source field actions, with shared F8, world/player/GUI and thread gate.
 * Disposable Java8 generated original-shape classes only. */
public final class R1250OriginalCombinedMovementActionSmoke {
    private static void must(boolean v,String why){
        if(!v)throw new AssertionError("R1250 "+why);
    }
    private static final OriginalVanillaNoJumpDelay189Trial.StopKey UP=
        new OriginalVanillaNoJumpDelay189Trial.StopKey(){
            @Override public boolean down(){return false;}
        };
    public static void main(String[] args)throws Exception {
        must(args.length==0,"no external Minecraft process permitted");
        R1241OriginalNoJumpDelaySourceSmoke.Fixture f=
            new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        f.set(8);f.move(1.0F);f.use(false);f.sprinting(false);
        OriginalVanillaNoJumpDelay189Trial.Session s=f.armCombined(UP);
        f.tick();
        must(f.get()==0 && f.sprinting() &&
             s.writes==1 && s.sprintWrites==1 &&
             s.sprintPort!=null && s.sprintPort.writes()==1 &&
             s.ticks==1 && s.withSprint,
             "combined game callback failed to apply BOTH real source actions");

        // A second tick must not repeatedly fake a sprint write.
        f.tick();
        must(s.sprintWrites==1 && s.writes==1,
             "duplicate sprint or zero cooldown falsely counted");

        // Using an item disqualifies Sprint but not No Jump Delay.
        f.sprinting(false);f.use(true);f.set(5);
        f.tick();
        must(f.get()==0 && !f.sprinting() &&
             s.writes==2 && s.sprintWrites==1,
             "item-use unexpectedly bypassed Sprint guard");

        // Backward/idle movement cannot cause Sprint.
        f.use(false);f.move(0.0F);f.set(3);
        f.tick();
        must(f.get()==0 && !f.sprinting() &&
             s.sprintWrites==1 && s.writes==3,
             "idle state caused a sprint action");

        // Regained real forward movement may produce a second positive edge.
        f.move(0.9F);f.tick();
        must(f.sprinting() && s.sprintWrites==2,
             "source return to genuine forward movement not applied");

        // GUI epoch loss must retire BOTH actions before an unrelated write.
        f.sprinting(false);f.set(7);
        f.screen.set(f.game,Class.forName("axu",true,f.loader).newInstance());
        f.tick();
        must(s.stopped && s.failed && f.get()==7 && !f.sprinting(),
             "GUI was allowed to retain a combined native field writer");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);

        // A foreign source callback cannot reassign game-thread ownership.
        f=new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        f.set(6);f.move(1);s=f.armCombined(UP);f.tick();
        final OriginalVanillaNoJumpDelay189Trial.Session owned=s;
        final AtomicBoolean returned=new AtomicBoolean();
        Thread foreign=new Thread(new Runnable(){
            @Override public void run(){
                OriginalVanillaNoJumpDelay189Trial.onOriginalTick();
                returned.set(true);
            }
        },"R1250-foreign-source");
        foreign.start();foreign.join(2000L);
        must(returned.get() && owned.stopped && owned.failed,
             "foreign thread took control of original source action");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(owned);

        // Shared stop key releases both modules in the exact same tick.
        f=new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        f.move(1);f.set(8);
        final AtomicBoolean stop=new AtomicBoolean(true);
        s=f.armCombined(new OriginalVanillaNoJumpDelay189Trial.StopKey(){
            @Override public boolean down(){return stop.get();}
        });
        f.tick(); // preheld F8 must NOT stop.
        must(!s.stopped && f.sprinting() && f.get()==0,
             "preheld F8 broke combined action");
        stop.set(false);f.tick();
        f.sprinting(false);f.set(6);stop.set(true);f.tick();
        must(s.hotkeyStop && s.stopped && !f.sprinting() && f.get()==6,
             "fresh F8 rising edge did not atomically stop both actions");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);
        // R1263: bad movement values must be rejected before the
        // earlier No Jump Delay action writes the inherited field.
        f=new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        f.set(8);f.move(Float.NaN);
        s=f.armCombined(UP);f.tick();
        must(s.failed && s.stopped && s.writes==0 &&
             s.sprintWrites==0 && f.get()==8,
             "combined invalid Sprint preflight partially wrote Jump");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);
        must(!OriginalVanillaNoJumpDelay189Trial.observing(),
             "source trial leaked instrumentation ownership");
        System.out.println("R1250_ORIGINAL_JUMP_AND_SPRINT_JAVA8_PASS "+
            "oneASMGameHook=1 twoFieldActions=1 originalPkMethods=2 "+
            "itemUse=denied idle=denied guiEpoch=closed "+
            "foreignThread=denied F8SharedStop=1 "+
            "originalMinecraft=NOT_LAUNCHED originalParity=UNVERIFIED");
    }
}
