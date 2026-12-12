package dev.slinkywinky.instrument;

import java.util.concurrent.atomic.AtomicBoolean;

/** R1260. Actual production original ave.s ASM, authentic source-shaped
 * original player and F7/F9/F8 keyboard state. All three are read ONLY
 * on Minecraft's original game owner. No actual game is launched.
 */
public final class R1260OriginalHotkeyControllerSmoke {
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R1260 "+why);
    }
    static OriginalVanillaNoJumpDelay189Trial.StopKey read(
            final AtomicBoolean key){
        return new OriginalVanillaNoJumpDelay189Trial.StopKey(){
            @Override public boolean down(){return key.get();}
        };
    }
    public static void main(String[] args)throws Exception{
        must(args.length==0,"cannot launch actual original Minecraft");
        R1241OriginalNoJumpDelaySourceSmoke.Fixture f=
            new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        AtomicBoolean stop=new AtomicBoolean(true);
        AtomicBoolean jump=new AtomicBoolean(true);
        AtomicBoolean sprint=new AtomicBoolean(true);
        f.set(8);f.move(1.0F);f.use(false);f.sprinting(false);
        OriginalVanillaNoJumpDelay189Trial.Session s=
            f.armController(read(stop),read(jump),read(sprint));
        must(s.controllerMode && s.withSprint &&
             !s.jumpEnabled && !s.sprintEnabled,
             "controller must start with both game actions OFF");

        f.tick(); // all three keys were already held: no action.
        f.tick();
        must(!s.stopped && s.ticks==2 &&
             f.get()==8 && !f.sprinting() &&
             s.writes==0 && s.sprintWrites==0 &&
             s.jumpToggles==0 && s.sprintToggles==0,
             "pre-held F7/F9/F8 incorrectly enabled or stopped modules");
        jump.set(false);sprint.set(false);stop.set(false);
        f.tick();
        must(s.jumpKeyReleased && s.sprintKeyReleased &&
             s.released && f.get()==8 && !f.sprinting(),
             "source key release arming failed");

        // Fresh F7 enables No Jump Delay but must leave Sprint OFF.
        jump.set(true);f.tick();
        must(s.jumpEnabled && !s.sprintEnabled &&
             s.jumpToggles==1 && s.sprintToggles==0 &&
             s.writes==1 && s.sprintWrites==0 &&
             f.get()==0 && !f.sprinting(),
             "F7 toggle failed to exclusively enable original jump action");
        f.set(6);f.tick(); // held F7 must not retrigger.
        must(s.jumpToggles==1 && s.writes==2 && f.get()==0,
             "F7 level-triggered rather than edge-triggered");

        // F9 can add Sprint without a second original game tick weave.
        sprint.set(true);f.tick();
        must(s.jumpEnabled && s.sprintEnabled &&
             s.sprintToggles==1 && s.sprintWrites==1 &&
             f.sprinting() && s.port!=null && s.sprintPort!=null,
             "F9 did not enable separately controlled Sprint action");
        f.tick(); // held F9 must not retrigger.
        must(s.sprintToggles==1 && s.sprintWrites==1,
             "held Sprint key retriggered module");

        // Disable Jump while Sprint remains independently active.
        jump.set(false);f.tick();
        jump.set(true);f.tick();
        must(!s.jumpEnabled && s.sprintEnabled && s.jumpToggles==2,
             "F7 did not independently turn off only No Jump Delay");
        f.set(7);f.sprinting(false);f.tick();
        must(f.get()==7 && f.sprinting() &&
             s.writes==2 && s.sprintWrites==2,
             "disabled jump wrote player state or active sprint failed");

        // Turn Sprint OFF; neither disabled module may write.
        sprint.set(false);f.tick();
        sprint.set(true);f.tick();
        must(!s.jumpEnabled && !s.sprintEnabled &&
             s.sprintToggles==2 && !s.stopped,
             "F9 did not disable independent Sprint action");
        f.sprinting(false);f.set(9);f.tick();
        must(f.get()==9 && !f.sprinting() &&
             s.writes==2 && s.sprintWrites==2 &&
             s.port!=null && !s.port.closed(),
             "disabled controller still wrote game state");

        // Restore F8 to a fresh STOP edge; no field writes on stop tick.
        stop.set(true);f.tick();
        must(s.stopped && s.hotkeyStop &&
             s.ticks>5 && f.get()==9 && !f.sprinting(),
             "F8 did not stop both controller modules without writing");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);

        // A fresh controller with both actions OFF still checks the
        // original world/player epoch on every real game callback.
        f=new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        stop=new AtomicBoolean(false);
        jump=new AtomicBoolean(false);
        sprint=new AtomicBoolean(false);
        f.set(5);
        s=f.armController(read(stop),read(jump),read(sprint));
        f.tick();
        f.world.set(f.game,Class.forName("bdb",true,f.loader).newInstance());
        f.tick();
        must(s.failed && s.stopped && f.get()==5 &&
             s.writes==0 && s.sprintWrites==0,
             "original world changed while both modules disabled");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);

        // Failing to read an original key must fail closed rather than
        // interpreting unknown as released.
        f=new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        f.set(5);
        s=f.armController(read(new AtomicBoolean(false)),
            new OriginalVanillaNoJumpDelay189Trial.StopKey(){
                @Override public boolean down() {
                    throw new IllegalStateException("R1260 lost LWJGL key");
                }
            },read(new AtomicBoolean(false)));
        f.tick();
        must(s.failed && s.stopped && f.get()==5 &&
             s.writes==0 && s.sprintWrites==0,
             "keyboard observation failure left gameplay module enabled");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);

        // R1261: a fresh F7 edge is NOT permitted to change even the
        // internal module state after the original world has changed.
        f=new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        stop=new AtomicBoolean(false);
        jump=new AtomicBoolean(false);
        sprint=new AtomicBoolean(false);
        f.set(8);
        s=f.armController(read(stop),read(jump),read(sprint));
        f.tick(); // arm release edge
        jump.set(true);
        f.world.set(f.game,Class.forName("bdb",true,f.loader).newInstance());
        f.tick();
        must(s.failed && s.stopped && !s.jumpEnabled &&
             !s.sprintEnabled && s.jumpToggles==0 &&
             s.sprintToggles==0 && f.get()==8,
             "invalid world admitted F7 before epoch preflight");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);

        // R1261: F9 read fails while F7 has a valid new rising edge.
        // Neither action may toggle, and neither field may be written.
        f=new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        stop=new AtomicBoolean(false);
        jump=new AtomicBoolean(false);
        final AtomicBoolean badSprintRead=new AtomicBoolean(false);
        s=f.armController(read(stop),read(jump),
            new OriginalVanillaNoJumpDelay189Trial.StopKey(){
                @Override public boolean down(){
                    if(badSprintRead.get())
                        throw new IllegalStateException("F9 read unavailable");
                    return false;
                }
            });
        f.set(8);f.tick();
        jump.set(true);badSprintRead.set(true);f.tick();
        must(s.failed && s.stopped && !s.jumpEnabled &&
             !s.sprintEnabled && s.jumpToggles==0 &&
             s.sprintToggles==0 && f.get()==8 &&
             "IllegalStateException".equals(s.failureType),
             "partial keyboard read mutated controller state");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);

        // R1262: emergency F8 STOP remains usable even if an F9
        // reader would throw. It must not depend on other key polling.
        f=new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        stop=new AtomicBoolean(false);
        jump=new AtomicBoolean(false);
        final AtomicBoolean failF9=new AtomicBoolean(false);
        s=f.armController(read(stop),read(jump),
            new OriginalVanillaNoJumpDelay189Trial.StopKey(){
                @Override public boolean down(){
                    if(failF9.get())
                        throw new IllegalStateException("F9 unavailable");
                    return false;
                }
            });
        f.set(8);f.tick();
        stop.set(true);failF9.set(true);f.tick();
        must(s.stopped && s.hotkeyStop && !s.failed &&
             s.writes==0 && s.sprintWrites==0 && f.get()==8,
             "F8 emergency stop lost priority to other key failure");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);
        // R1263: a new simultaneous F7/F9 edge must first validate
        // the Sprint action source, BEFORE writing No Jump Delay.
        f=new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        stop=new AtomicBoolean(false);
        jump=new AtomicBoolean(false);
        sprint=new AtomicBoolean(false);
        f.set(8);f.move(Float.NaN);
        s=f.armController(read(stop),read(jump),read(sprint));
        f.tick(); // arm release edge with both modules OFF
        jump.set(true);sprint.set(true);f.tick();
        must(s.failed && s.stopped && s.writes==0 &&
             s.sprintWrites==0 && f.get()==8 &&
             !s.jumpEnabled && !s.sprintEnabled &&
             s.jumpToggles==0 && s.sprintToggles==0,
             "new simultaneous modules wrote Jump before Sprint preflight");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);

        // R1264: an already-enabled Jump must still be withheld if
        // current active Sprint source goes invalid on the next tick.
        f=new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        stop=new AtomicBoolean(false);
        jump=new AtomicBoolean(false);
        sprint=new AtomicBoolean(false);
        f.set(8);f.move(1.0F);
        s=f.armController(read(stop),read(jump),read(sprint));
        f.tick();jump.set(true);sprint.set(true);f.tick();
        must(s.jumpEnabled && s.sprintEnabled &&
             f.get()==0 && f.sprinting(),
             "valid combined source preflight unexpectedly denied");
        f.set(7);f.move(Float.NaN);f.tick();
        must(s.failed && s.stopped && f.get()==7 &&
             s.writes==1 && s.sprintWrites==1 &&
             !s.jumpEnabled && !s.sprintEnabled,
             "active Sprint invalid source allowed partial Jump write");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);

        // R1264: a bad Sprint forward value is not a dependency
        // while only the Jump module is requested; F9 later fails.
        f=new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        stop=new AtomicBoolean(false);
        jump=new AtomicBoolean(false);
        sprint=new AtomicBoolean(false);
        f.set(8);f.move(Float.NaN);
        s=f.armController(read(stop),read(jump),read(sprint));
        f.tick();jump.set(true);f.tick();
        must(s.jumpEnabled && !s.sprintEnabled &&
             !s.failed && s.writes==1 && f.get()==0,
             "disabled Sprint incorrectly blocked independent Jump");
        f.set(9);sprint.set(true);f.tick();
        must(s.stopped && s.failed && f.get()==9 &&
             s.writes==1 && s.sprintWrites==0 &&
             !s.jumpEnabled && !s.sprintEnabled,
             "failed new F9 activation wrote pre-existing Jump action");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);
        must(!OriginalVanillaNoJumpDelay189Trial.observing(),
             "R1260 original source lease leaked");
        System.out.println("R1260_ORIGINAL_HOTKEY_CONTROLLER_JAVA8_PASS "+
            "oneASMGameHook=1 bothInitiallyOff=1 "+
            "preheldKeyIgnored=1 F7JumpEnableDisable=1 "+
            "F9SprintEnableDisable=1 F8Stop=1 "+
            "idleReadOnlyEpoch=1 failedKeyboardClosed=1 "+
            "worldPreflightBeforeToggle=1 atomicInputFailure=1 "+
            "emergencyStopPriority=1 "+
            "sprintPreflightBeforeJumpWrite=1 "+
            "retiredControllerModulesOff=1 "+
            "originalMinecraft=NOT_LAUNCHED nativeGUI=NOT_INTEGRATED");
    }
}
