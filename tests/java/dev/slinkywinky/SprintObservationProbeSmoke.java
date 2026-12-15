package dev.slinkywinky;

import dev.slinkywinky.forgegui.R213NativeSprintBridge;

/** R204 read-only Java 8 JNI roundtrip: no Minecraft classes required. */
public final class SprintObservationProbeSmoke {
    private static void check(boolean ok, String why) {
        if (!ok) throw new AssertionError("R204: " + why);
    }
    private static long[] clocks(long time, long gen) {
        return new long[]{time, gen};
    }
    private static int[] flags(int f, boolean gui, boolean sprinting) {
        // allow backwards and sideways; do not enable item-use override.
        return new int[]{f, gui ? 1 : 0, sprinting ? 1 : 0, 0,
                         0, 0, 1, 1};
    }
    private static SprintObservationProbe.Decision send(
            SprintObservationProbe probe, long time, long gen,
            int observedFlags, boolean gui, boolean sprinting) {
        return probe.observe(clocks(time, gen), flags(observedFlags, gui, sprinting),
                             new double[6], new float[2],
                             new float[]{-1.0f, 0.0f, 0.1f});
    }
    // R390: disposable Java field Port, never a Minecraft object.
    private static final class R390Fields implements AntiDebuffFieldActions.Port {
        final Object world=new Object(), player=new Object();
        int duration=73, writes;
        float portal=0.625f, previous=0.375f;
        boolean present=true;
        @Override public Object worldIdentity(){return world;}
        @Override public Object playerIdentity(){return player;}
        @Override public boolean blindnessEffectPresent(){return present;}
        @Override public int blindnessDuration(){return duration;}
        @Override public void setBlindnessDuration(int ticks){
            if(ticks!=0)throw new IllegalArgumentException("Only zero is owned");
            duration=ticks;++writes;
        }
        @Override public float timeInPortal(){return portal;}
        @Override public float prevTimeInPortal(){return previous;}
        @Override public void setTimeInPortal(float value){
            if(value!=0f)throw new IllegalArgumentException("Only zero is owned");
            portal=value;++writes;
        }
        @Override public void setPrevTimeInPortal(float value){
            if(value!=0f)throw new IllegalArgumentException("Only zero is owned");
            previous=value;++writes;
        }
    }

    public static void main(String[] ignored) throws Exception {
        try (final SprintObservationProbe probe = new SprintObservationProbe()) {
            SprintObservationProbe.Decision first =
                send(probe, 1000, 1, 3, false, true);
            check(first.admitted && first.worldReady && first.sessionTransition,
                  "new world was not admitted");
            check(first.proposedKeyPressed && first.hasSprinting &&
                  first.proposedSprinting, "sprint-key proposal missing");
            check(first.hasSpeed && first.proposeSetSprinting &&
                  Math.abs(first.proposedSpeed - 0.13f) < 0.00001f,
                  "native directional multiplier wrong");
            SprintObservationProbe.Decision gui =
                send(probe, 1001, 1, 3, true, true);
            check(gui.admitted && !gui.proposedKeyPressed &&
                  gui.hasSprinting && !gui.proposedSprinting,
                  "GUI sprint release proposal wrong");

            check(!send(probe, 1000, 1, 3, false, true).admitted,
                  "rollback clock was accepted");
            SprintObservationProbe.Decision absent =
                send(probe, 1002, 2, 0, false, false);
            check(absent.admitted && !absent.worldReady &&
                  !absent.hasSpeed && absent.sessionTransition,
                  "world teardown failed");
            check(!send(probe, 1003, 2, 3, false, true).admitted,
                  "world returned without generation increment");
            SprintObservationProbe.Decision restored =
                send(probe, 1004, 3, 3, true, true);
            check(restored.admitted && !restored.hasSprinting &&
                  !restored.proposedKeyPressed,
                  "new generation retained old key hold");

            boolean shapeRejected = false;
            try {
                probe.observe(clocks(1005, 3), new int[4],
                              new double[6], new float[2], new float[3]);
            } catch (IllegalArgumentException expected) {
                shapeRejected = true;
            }
            check(shapeRejected, "invalid Java arrays not rejected");

            boolean nativeFlagRejected = false;
            try {
                probe.observe(clocks(1005, 3),
                              new int[]{3, 2, 1, 0, 0, 0, 1, 1},
                              new double[6], new float[2], new float[3]);
            } catch (IllegalArgumentException expected) {
                nativeFlagRejected = true;
            }
            check(nativeFlagRejected, "invalid JNI flag not rejected");

            final boolean[] crossThreadDenied = {false};
            Thread other = new Thread(() -> {
                try {
                    send(probe, 1005, 3, 3, false, true);
                } catch (IllegalStateException expected) {
                    crossThreadDenied[0] = true;
                }
            });
            other.start();
            other.join();
            check(crossThreadDenied[0], "cross-thread Java observation admitted");
            check(send(probe, 1005, 3, 3, false, true).admitted,
                  "owner thread did not recover");
        }
        // R1283: the same actual first-party Java 8 JNI session must
        // retire and rebind all selected source-module owners when a new
        // world resets its clock. This is not a new game hook or writer.
        try (SprintObservationProbe reset = new SprintObservationProbe()) {
            reset.setModuleEnabled(SprintObservationProbe.NO_JUMP_DELAY, true);
            reset.setModuleEnabled(SprintObservationProbe.NO_SLOW, true);
            final int[] inWorld = new int[]{1,4,0,0,-1};
            final int[] noWorld = new int[]{0,0,0,0,-1};
            final float[] noSlow = new float[]{1.0f,1.0f,1.0f};
            final float[] movement = new float[]{-1.0f,0.0f,0.1f};
            SprintObservationProbe.ModuleDecision initial =
                reset.observeModules(clocks(9000,41),flags(3,false,true),
                    new double[6],new float[2],movement,inWorld,noSlow);
            check(initial.sprint.admitted && initial.sprint.worldReady &&
                  initial.sprint.sessionTransition && initial.hasJumpTicks &&
                  reset.moduleState(SprintObservationProbe.NO_JUMP_DELAY)
                       .activeInWorld,
                  "first native three-module epoch was not admitted");
            SprintObservationProbe.ModuleDecision gone =
                reset.observeModules(clocks(0,42),flags(0,false,false),
                    new double[6],new float[2],movement,noWorld,noSlow);
            check(gone.sprint.admitted && gone.sprint.sessionTransition &&
                  !gone.sprint.worldReady &&
                  !reset.moduleState(SprintObservationProbe.NO_JUMP_DELAY)
                        .activeInWorld,
                  "new zero-clock absent world did not retire native owners");
            SprintObservationProbe.ModuleDecision returned =
                reset.observeModules(clocks(0,43),flags(3,false,true),
                    new double[6],new float[2],movement,inWorld,noSlow);
            check(returned.sprint.admitted &&
                  returned.sprint.sessionTransition &&
                  returned.sprint.worldReady && returned.hasJumpTicks &&
                  reset.moduleState(SprintObservationProbe.NO_JUMP_DELAY)
                       .activeInWorld,
                  "new zero-clock world did not rebind native modules");
            SprintObservationProbe.ModuleDecision older =
                reset.observeModules(clocks(999999,42),flags(0,false,false),
                    new double[6],new float[2],movement,noWorld,noSlow);
            check(!older.sprint.admitted,
                  "stale original generation accepted high timestamp");
            check(reset.observeModules(clocks(10,43),flags(3,false,true),
                  new double[6],new float[2],movement,inWorld,noSlow)
                  .sprint.admitted,
                  "new world monotonic forward sample rejected");
            check(!reset.observeModules(clocks(9,43),flags(3,false,true),
                  new double[6],new float[2],movement,inWorld,noSlow)
                  .sprint.admitted,
                  "rewind within the new world was admitted");
        }
        System.out.println("R1283_JAVA8_NATIVE_WORLD_CLOCK_RESET_PASS " +
            "worlds=3 sourceClockRestart=1 nativeThreeModulesRebound=1 " +
            "staleWorldDenied=1 sameWorldRewindDenied=1 gameWrites=0");

        // R210: GUI-facing request -> JNI -> native owner state ->
        // world-admitted callback -> module-state snapshot. This is the
        // integration chain; no simulated GUI demo flag is involved.
        try (final SprintObservationProbe control = new SprintObservationProbe()) {
            SprintObservationProbe.ControlState initial = control.state();
            check(initial.requestedEnabled && !initial.activeInWorld &&
                  initial.worldGeneration == 0 && !initial.settingsOverride,
                  "initial module state contract wrong");

            control.setEnabled(false);
            SprintObservationProbe.ControlState disabled = control.state();
            check(!disabled.requestedEnabled && !disabled.activeInWorld,
                  "disabling before a world was not retained");
            SprintObservationProbe.Decision noOp =
                send(control, 4000, 30, 3, false, true);
            check(noOp.admitted && noOp.worldReady &&
                  !noOp.proposedKeyPressed && !noOp.hasSprinting &&
                  !noOp.hasSpeed, "disabled Sprint produced a gameplay proposal");
            check(!control.state().activeInWorld && control.state().worldGeneration == 30,
                  "disabled world registered an active module");

            control.setEnabled(true);
            check(control.state().activeInWorld,
                  "module was not enabled in already-admitted world");
            control.setSettings(false, false, false, false);
            SprintObservationProbe.Decision noBackward =
                send(control, 4001, 30, 3, false, true);
            check(noBackward.admitted && noBackward.proposedKeyPressed &&
                  !noBackward.hasSpeed && control.state().settingsOverride,
                  "explicit settings did not suppress backward speed");
            control.setSettings(false, false, true, false);
            SprintObservationProbe.Decision yesBackward =
                send(control, 4002, 30, 3, false, true);
            check(yesBackward.admitted && yesBackward.hasSpeed &&
                  Math.abs(yesBackward.proposedSpeed - 0.13f) < 0.00001f,
                  "explicit backwards setting did not reach native policy");

            final boolean[] foreignRejected = {false};
            Thread other = new Thread(() -> {
                try { control.setEnabled(false); }
                catch (IllegalStateException expected) { foreignRejected[0] = true; }
            });
            other.start();
            other.join();
            check(foreignRejected[0] && control.state().requestedEnabled,
                  "cross-thread control changed module state");

            control.setEnabled(false);
            noOp = send(control, 4003, 30, 3, false, true);
            check(noOp.admitted && !noOp.hasSpeed && !noOp.proposedKeyPressed,
                  "module continued dispatching after disable");
            SprintObservationProbe.Decision absent =
                send(control, 4004, 31, 0, false, false);
            check(absent.admitted && !control.state().activeInWorld &&
                  !control.state().requestedEnabled,
                  "disabled choice was lost during disconnect");
            control.setEnabled(true);
            check(control.state().requestedEnabled && !control.state().activeInWorld,
                  "no-world enable incorrectly activated an event subscription");
            SprintObservationProbe.Decision returned =
                send(control, 4005, 32, 3, false, true);
            check(returned.admitted && returned.sessionTransition &&
                  returned.hasSpeed && control.state().activeInWorld &&
                  control.state().worldGeneration == 32,
                  "world re-entry failed to preserve selection and settings");
        }
        System.out.println("R210_JAVA8_MODULE_CONTROL_INTEGRATION_PASS " +
            "toggle=1 settings=1 state=1 world_transition=1 wrong_thread=1 " +
            "gameplay_writes=0");

        // R211: real Java8 -> JNI -> same native owner bridge with three
        // independent toggles and typed event17/21 data-only proposals.
        try (SprintObservationProbe session = new SprintObservationProbe()) {
            String[] exposedNames = SprintObservationProbe.controlledModuleNames();
            exposedNames[0] = "Fake Module";
            check(SprintObservationProbe.NO_JUMP_DELAY.equals(
                      SprintObservationProbe.controlledModuleNames()[0]),
                  "caller mutated canonical module catalogue");
            SprintObservationProbe.ControlState[] initial = session.moduleStates();
            check(initial.length == 3 &&
                  SprintObservationProbe.NO_JUMP_DELAY.equals(initial[0].moduleName) &&
                  SprintObservationProbe.NO_SLOW.equals(initial[1].moduleName) &&
                  SprintObservationProbe.MODULE_NAME.equals(initial[2].moduleName),
                  "canonical module-state snapshot order");
            check(!initial[0].requestedEnabled && !initial[1].requestedEnabled &&
                  initial[2].requestedEnabled && !initial[2].activeInWorld,
                  "initial native selection state incorrect");
            session.setModuleEnabled(SprintObservationProbe.NO_JUMP_DELAY, true);
            session.setModuleEnabled(SprintObservationProbe.NO_SLOW, true);
            session.setNoSlowSettings(0.8f, 0.4f, 0.6f);
            final long[] clock = {6000, 40};
            final int[] inWorldFlags = {3, 0, 1, 1, 0, 0, 1, 1};
            final int[] item = {1, 10, 1, 1, 261};
            final float[] movement = {-0.2f, 0.1f, 0.1f};
            final float[] passive = {1.0f, 1.0f, 1.0f};
            SprintObservationProbe.ModuleDecision active =
                session.observeModules(clock, inWorldFlags, new double[6],
                                       new float[2], movement, item, passive);
            check(active.sprint.admitted && active.sprint.worldReady &&
                  active.hasJumpTicks && active.proposedJumpTicks == 0 &&
                  active.noSlowEvaluated && active.replaceInput &&
                  Math.abs(active.proposedStrafe - 0.4f) < 0.00001f &&
                  Math.abs(active.proposedForward + 0.8f) < 0.00001f,
                  "shared event17/event21 module decisions not routed");
            check(session.moduleState(SprintObservationProbe.NO_JUMP_DELAY).activeInWorld &&
                  session.moduleState(SprintObservationProbe.NO_SLOW).activeInWorld &&
                  session.moduleState("No Slow").settingsOverride,
                  "native module activation/settings acknowledgement missing");

            session.setModuleEnabled(SprintObservationProbe.NO_SLOW, false);
            clock[0] = 6001;
            active = session.observeModules(clock, inWorldFlags, new double[6],
                                            new float[2], movement, item, passive);
            check(active.hasJumpTicks && !active.noSlowEvaluated &&
                  !session.moduleState("No Slow").activeInWorld,
                  "No Slow disable did not preserve independent Jump state");
            session.setModuleEnabled(SprintObservationProbe.MODULE_NAME, false);
            clock[0] = 6002;
            active = session.observeModules(clock, inWorldFlags, new double[6],
                                            new float[2], movement, item, passive);
            check(active.hasJumpTicks && !active.sprint.proposedKeyPressed,
                  "Jump callback was lost or disabled Sprint still proposed");

            session.setModuleEnabled(SprintObservationProbe.NO_SLOW, true);
            session.setNoSlowSettings(0.5f, 0.4f, 0.6f);
            clock[0] = 6003;
            active = session.observeModules(clock, inWorldFlags, new double[6],
                                            new float[2], movement, item, passive);
            check(active.noSlowEvaluated && active.replaceInput &&
                  Math.abs(active.proposedStrafe - 0.25f) < 0.00001f &&
                  Math.abs(active.proposedForward + 0.5f) < 0.00001f,
                  "live No Slow settings update not reflected in native decisions");

            boolean invalidContext = false;
            try {
                session.observeModules(new long[]{6004,40}, inWorldFlags,
                    new double[6], new float[2], movement,
                    new int[]{1,10,0,1,261}, passive);
            } catch (IllegalArgumentException expected) {
                invalidContext = true;
            }
            check(invalidContext, "contradictory item-use flags admitted");
            boolean invalidName = false;
            try { session.setModuleEnabled("Fake Module", true); }
            catch (IllegalArgumentException expected) { invalidName = true; }
            check(invalidName, "invalid module name admitted");
            boolean invalidMultiplier = false;
            try { session.setNoSlowSettings(Float.NaN, 1.0f, 1.0f); }
            catch (IllegalArgumentException expected) { invalidMultiplier = true; }
            check(invalidMultiplier, "nonfinite No Slow multiplier admitted");
            final boolean[] foreignDenied = {false};
            Thread foreign = new Thread(() -> {
                try { session.setModuleEnabled("No Slow", false); }
                catch (IllegalStateException expected) { foreignDenied[0] = true; }
            });
            foreign.start();
            foreign.join();
            check(foreignDenied[0] && session.moduleState("No Slow").activeInWorld,
                  "foreign thread mutated module state");

            active = session.observeModules(
                new long[]{6004,41}, new int[8],
                new double[6], new float[2], new float[3],
                new int[]{0,0,0,0,-1}, passive);
            check(active.sprint.admitted && !active.sprint.worldReady &&
                  !session.moduleState("No Slow").activeInWorld &&
                  session.moduleState("No Slow").requestedEnabled,
                  "world exit lost requested selection or retained active handler");
            active = session.observeModules(
                new long[]{6005,42}, inWorldFlags,
                new double[6], new float[2], movement, item, passive);
            check(active.sprint.admitted && active.sprint.sessionTransition &&
                  active.hasJumpTicks && active.noSlowEvaluated &&
                  session.moduleState("No Slow").activeInWorld &&
                  !session.moduleState("Sprint").activeInWorld,
                  "world reentry did not restore exact three-module selection");
        }
        System.out.println("R211_JAVA8_THREE_MODULE_CONTROL_PASS " +
            "toggles=3 native_callbacks=4 typed_events=17,21 " +
            "settings=1 world_reentry=1 wrong_thread=1 actions=0");

        // R389: actually cross Java 8 -> JNI -> C++ original native module
        // manager for fourth independently selectable Anti Debuff event-18
        // policy. These are value-only proposals, not actual game field writes.
        try (SprintObservationProbe session = new SprintObservationProbe()) {
            check(session.moduleStates().length == 3 &&
                  session.expandedModuleStates().length == 4 &&
                  SprintObservationProbe.ANTI_DEBUFF.equals(
                      session.expandedModuleStates()[3].moduleName),
                  "R389 legacy ABI or four-module owner catalogue drift");
            // R450: the full four-row owner and its Effects settings
            // arrive in one atomic C++ JNI publication even before the
            // first observed world tick. No original settings are guessed.
            final SprintObservationProbe.ExpandedOwnerEffectsSnapshot initialAtomic=
                session.expandedOwnerEffectsSnapshot();
            check(initialAtomic.generation==0L &&
                  initialAtomic.requestedMask==4 &&
                  initialAtomic.activeMask==0 &&
                  initialAtomic.settingsOverrideMask==0 &&
                  !initialAtomic.antiDebuffOverridden &&
                  !initialAtomic.blindness && !initialAtomic.nausea &&
                  initialAtomic.moduleStates().length==4 &&
                  initialAtomic.moduleStates()[3].moduleName.equals(
                      SprintObservationProbe.ANTI_DEBUFF),
                  "R450 initial native atomic owner/effects readback drift");
            session.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,true);
            SprintObservationProbe.AntiDebuffSettingsSnapshot original=
                session.antiDebuffSettings();
            check(!original.overridden && !original.blindness &&
                  !original.nausea && original.generation==0,
                  "R443 initial native settings snapshot not default OFF");
            session.setAntiDebuffSettings(true,false);
            final SprintObservationProbe.AntiDebuffSettingsSnapshot blind=
                session.antiDebuffSettings();
            check(blind.overridden && blind.blindness && !blind.nausea &&
                  blind.generation==0,
                  "R443 initial blindness settings native readback invalid");
            final SprintObservationProbe.ExpandedOwnerEffectsSnapshot selectedAtomic=
                session.expandedOwnerEffectsSnapshot();
            check(selectedAtomic.generation==0L &&
                  selectedAtomic.requestedMask==12 &&
                  selectedAtomic.activeMask==0 &&
                  (selectedAtomic.settingsOverrideMask&8)!=0 &&
                  selectedAtomic.antiDebuffOverridden &&
                  selectedAtomic.blindness && !selectedAtomic.nausea &&
                  selectedAtomic.antiDebuffSettings().blindness,
                  "R450 initial native settings override not in atomic snapshot");
            final int[] inWorld = {3,0,0,0,0,0,0,0};
            final int[] extra = {1,0,0,0,-1};
            final float[] slow = {1.0f,1.0f,1.0f};
            SprintObservationProbe.FourModuleDecision decision =
                session.observeFourModules(new long[]{9000,60},inWorld,
                    new double[6],new float[2],new float[3],extra,slow,
                    new int[]{18,1,0,0,1});
            check(decision.existing.sprint.admitted &&
                  decision.clearBlindnessDuration && !decision.clearPortalFields &&
                  session.moduleState(SprintObservationProbe.ANTI_DEBUFF).activeInWorld &&
                  session.moduleState(SprintObservationProbe.ANTI_DEBUFF).settingsOverride,
                  "native Anti Debuff field proposal/owner acknowledgement missing");

            boolean wrongSourceRefused=false;
            try {
                session.observeFourModules(new long[]{9001,60},inWorld,
                    new double[6],new float[2],new float[3],extra,slow,
                    new int[]{17,1,1,1,1});
            } catch(IllegalArgumentException expected) {wrongSourceRefused=true;}
            check(wrongSourceRefused,"invented source event was admitted");
            decision=session.observeFourModules(new long[]{9001,60},inWorld,
                new double[6],new float[2],new float[3],extra,slow,
                new int[]{18,1,1,1,1});
            check(decision.existing.sprint.admitted &&
                  decision.clearBlindnessDuration && !decision.clearPortalFields,
                  "invalid event poisoned owner clock or settings");

            session.setAntiDebuffSettings(false,true);
            final SprintObservationProbe.AntiDebuffSettingsSnapshot nausea=
                session.antiDebuffSettings();
            check(nausea.overridden && !nausea.blindness && nausea.nausea &&
                  nausea.generation==60,
                  "R443 nausea-only JNI readback differs");
            final SprintObservationProbe.ExpandedOwnerEffectsSnapshot worldAtomic=
                session.expandedOwnerEffectsSnapshot();
            check(worldAtomic.generation==60L &&
                  (worldAtomic.requestedMask&8)!=0 &&
                  (worldAtomic.activeMask&8)!=0 &&
                  (worldAtomic.settingsOverrideMask&8)!=0 &&
                  worldAtomic.antiDebuffOverridden &&
                  !worldAtomic.blindness && worldAtomic.nausea &&
                  worldAtomic.moduleStates()[3].activeInWorld,
                  "R450 world Anti Debuff native owner/effects atom mismatch");
            decision=session.observeFourModules(new long[]{9002,60},inWorld,
                new double[6],new float[2],new float[3],extra,slow,
                new int[]{18,1,1,1,0});
            check(decision.existing.sprint.admitted &&
                  !decision.clearBlindnessDuration && decision.clearPortalFields,
                  "independent native nausea setting not applied");
            session.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,false);
            decision=session.observeFourModules(new long[]{9003,60},inWorld,
                new double[6],new float[2],new float[3],extra,slow,
                new int[]{18,1,1,1,1});
            check(decision.existing.sprint.admitted &&
                  !decision.clearBlindnessDuration && !decision.clearPortalFields &&
                  !session.moduleState(SprintObservationProbe.ANTI_DEBUFF).activeInWorld,
                  "disabled module still emitted native callback proposal");

            session.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,true);
            decision=session.observeFourModules(new long[]{9004,61},new int[8],
                new double[6],new float[2],new float[3],
                new int[]{0,0,0,0,-1},slow,new int[5]);
            check(decision.existing.sprint.admitted &&
                  !decision.existing.sprint.worldReady &&
                  !session.moduleState(SprintObservationProbe.ANTI_DEBUFF).activeInWorld &&
                  session.moduleState(SprintObservationProbe.ANTI_DEBUFF).requestedEnabled,
                  "world retirement lost selection or retained active callback");
            decision=session.observeFourModules(new long[]{9005,62},inWorld,
                new double[6],new float[2],new float[3],extra,slow,
                new int[]{18,1,1,1,1});
            check(decision.existing.sprint.admitted &&
                  decision.clearPortalFields &&
                  !decision.clearBlindnessDuration &&
                  session.moduleState(SprintObservationProbe.ANTI_DEBUFF).worldGeneration==62,
                  "world re-entry did not restore native module selection");
            final SprintObservationProbe.AntiDebuffSettingsSnapshot retained=
                session.antiDebuffSettings();
            check(retained.overridden && !retained.blindness &&
                  retained.nausea && retained.generation==62,
                  "R443 native GUI options did not survive world transition");
            final SprintObservationProbe.ExpandedOwnerEffectsSnapshot reenteredAtomic=
                session.expandedOwnerEffectsSnapshot();
            check(reenteredAtomic.generation==62L &&
                  reenteredAtomic.antiDebuffOverridden &&
                  reenteredAtomic.nausea && !reenteredAtomic.blindness &&
                  (reenteredAtomic.requestedMask&8)!=0 &&
                  (reenteredAtomic.activeMask&8)!=0,
                  "R450 native owner/effects generation torn on world reentry");

            final boolean[] foreignDenied={false,false,false};
            Thread outsider=new Thread(() -> {
                try {session.setAntiDebuffSettings(true,true);}
                catch(IllegalStateException expected){foreignDenied[0]=true;}
                try {session.antiDebuffSettings();}
                catch(IllegalStateException expected){foreignDenied[1]=true;}
                try {session.expandedOwnerEffectsSnapshot();}
                catch(IllegalStateException expected){foreignDenied[2]=true;}
            });
            outsider.start(); outsider.join();
            check(foreignDenied[0] && foreignDenied[1] && foreignDenied[2],
                  "foreign thread observed or changed Anti Debuff settings");
        }
        System.out.println("R450_JAVA8_ATOMIC_FOUR_NATIVE_EFFECTS_OWNER_PASS "+
            "native_generation=COHERENT settings=SAME_JNI_LOCK "+
            "world_reentry=1 foreign_readback=DENIED");
        System.out.println("R443_JAVA8_NATIVE_ANTI_DEBUFF_SETTINGS_SNAPSHOT_PASS "+
            "default=OFF transition=1 foreign_readback=DENIED");
        System.out.println("R389_JAVA8_FOUR_MODULE_NATIVE_OWNER_PASS " +
            "native_event18=POLICY_ONLY original_hook=UNVERIFIED " +
            "toggle=1 settings=1 world_reentry=1 foreign_owner_refused=1");

        // R393: native source event18 policy receipt -> fourth native
        // module owner ACK -> R382 field Port. No naked verified boolean.
        try (SourceRuntimePreview source = new SourceRuntimePreview();
             SprintObservationProbe session = new SprintObservationProbe()) {
            session.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,true);
            session.setAntiDebuffSettings(true,true);
            final R390Fields fields=new R390Fields();
            final int[] inWorld={3,0,0,0,0,0,0,0};
            final int[] extra={1,0,0,0,-1};
            final float[] passive={1,1,1};
            final int[] event={18,1,1,1,1};
            final int[] sourceBits={1,0,0,0,0,0,0,0,0,0,0,0};
            final double[] sourceVals={0,10,0,0,0,150};
            final NativeAntiDebuffFieldBridge handoff =
                new NativeAntiDebuffFieldBridge(session);
            SourceRuntimePreview.Receipt sourceTick=source.observe(
                901,902,70,1,SourceRuntimePreview.LAG_RANGE_TICK,
                sourceBits,sourceVals);
            check(sourceTick.sourceEvent==18 && sourceTick.at(2)==1 &&
                  sourceTick.ownedByCurrentThread(),
                  "first-party JNI source event18 receipt invalid");

            boolean gated=false;
            try {
                handoff.applyNativeSourceReceipt(null,new long[]{11000,70},
                    inWorld,new double[6],new float[2],new float[3],
                    extra,passive,event,fields,true);
            } catch(IllegalStateException expected){gated=true;}
            check(gated && fields.writes==0,
                  "missing native source receipt performed field writes");
            gated=false;
            try {
                handoff.applyNativeSourceReceipt(sourceTick,new long[]{11000,70},
                    inWorld,new double[6],new float[2],new float[3],
                    extra,passive,event,fields,false);
            } catch(IllegalStateException expected){gated=true;}
            check(gated && fields.writes==0,
                  "non-permitted local context mutated fields");

            AntiDebuffFieldActions.Result applied =
                handoff.applyNativeSourceReceipt(sourceTick,
                    new long[]{11000,70},inWorld,
                    new double[6],new float[2],new float[3],
                    extra,passive,event,fields,true);
            check(applied.admitted && applied.blindnessDurationCleared &&
                  applied.portalFieldsCleared && fields.duration==0 &&
                  fields.portal==0f && fields.previous==0f &&
                  fields.writes==3 && applied.generation==70,
                  "source receipt + native ACK did not perform verified field writes");
            gated=false;
            try {
                handoff.applyNativeSourceReceipt(sourceTick,new long[]{11001,70},
                    inWorld,new double[6],new float[2],new float[3],
                    extra,passive,event,fields,true);
            } catch(IllegalStateException expected){gated=true;}
            check(gated && fields.writes==3,
                  "replayed original source receipt authorized a second mutation");

            session.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,false);
            sourceTick=source.observe(901,902,70,2,
                SourceRuntimePreview.LAG_RANGE_TICK,sourceBits,sourceVals);
            final int before=fields.writes;
            gated=false;
            try {
                handoff.applyNativeSourceReceipt(sourceTick,new long[]{11002,70},
                    inWorld,new double[6],new float[2],new float[3],
                    extra,passive,event,fields,true);
            } catch(IllegalStateException expected){gated=true;}
            check(gated && before==fields.writes,
                  "native-disabled module still wrote game fields");

            final boolean[] foreign={false};
            final SourceRuntimePreview.Receipt issued=source.observe(
                901,902,70,3,SourceRuntimePreview.LAG_RANGE_TICK,
                sourceBits,sourceVals);
            Thread outsider=new Thread(() -> {
                try {
                    handoff.applyNativeSourceReceipt(issued,new long[]{11003,70},
                        inWorld,new double[6],new float[2],new float[3],
                        extra,passive,event,fields,true);
                } catch(IllegalStateException expected){foreign[0]=true;}
            });
            outsider.start();outsider.join();
            check(foreign[0] && fields.writes==before,
                  "foreign action thread modified native-owned game fields");

            handoff.close();
            gated=false;
            try {
                handoff.applyNativeSourceReceipt(issued,new long[]{11004,70},
                    inWorld,new double[6],new float[2],new float[3],
                    extra,passive,event,fields,true);
            } catch(IllegalStateException expected){gated=true;}
            check(gated && fields.writes==before,
                  "retired source-bound action lease remained enabled");
        }
        System.out.println("R393_JAVA8_NATIVE_SOURCE_RECEIPT_TO_FIELDS_PASS " +
            "native_source_event18=1 replay_denied=1 owner=1 " +
            "disabled=1 same_thread=1 local_gate=1 original_hook=UNVERIFIED");

        // R397: same real first-party JNI, through the actual Forge GUI
        // Java owner adapter. The title-screen fixture has no game world.
        System.setProperty("slinkywinky.r213NativeSprintBridge","true");
        final R213NativeSprintBridge gui=new R213NativeSprintBridge();
        R213NativeSprintBridge.Ack[] initial=gui.expandedSnapshot();
        String[] controlled=R213NativeSprintBridge.controlledNames();
        check(initial.length==4 && controlled.length==4,
              "R397 expanded native GUI roster missing owner");
        for(int i=0;i<initial.length;i++)
            check(controlled[i].equals(initial[i].module) &&
                  !initial[i].requested && !initial[i].active &&
                  initial[i].id==0 && initial[i].generation==0,
                  "R397 native startup falsely acknowledged a module");

        R213NativeSprintBridge.Ack ack=
            gui.request(1,"Anti Debuff",true);
        check(ack.id==1 && "Anti Debuff".equals(ack.module) &&
              ack.requested && !ack.active &&
              gui.snapshot("Anti Debuff").requested &&
              !gui.snapshot().requested,
              "R397 Anti Debuff GUI request was not acknowledged by JNI");
        boolean refused=false;
        try{gui.request(1,"Anti Debuff",false);}
        catch(IllegalArgumentException expected){refused=true;}
        check(refused && gui.snapshot("Anti Debuff").requested,
              "R397 replayed GUI request altered native state");
        refused=false;
        try{gui.request(2,"Ghost Hand",true);}
        catch(IllegalArgumentException expected){refused=true;}
        check(refused && gui.snapshot("Anti Debuff").requested,
              "R397 preview-only GUI control became native action");

        ack=gui.request(2,"No Jump Delay",true);
        check(ack.id==2 && ack.requested && !ack.active,
              "R397 No Jump Delay JNI request denied");
        ack=gui.request(3,"No Slow",true);
        check(ack.id==3 && ack.requested && !ack.active,
              "R397 No Slow JNI request denied");
        ack=gui.request(4,"Sprint",true);
        check(ack.id==4 && ack.requested && !ack.active &&
              gui.snapshot().id==4,
              "R397 legacy Sprint GL11 acknowledgement ABI regressed");
        ack=gui.request(5,"Sprint",false);
        check(!ack.requested && gui.snapshot().id==5,
              "R397 native Sprint disable acknowledgement regressed");
        ack=gui.request(6,"Anti Debuff",false);
        check(!ack.requested && !gui.snapshot("Anti Debuff").requested,
              "R397 Anti Debuff native disable acknowledgement denied");
        ack=gui.request(7,"No Slow",false);
        check(!ack.requested,"R397 No Slow disable denied");
        ack=gui.request(8,"No Jump Delay",false);
        check(!ack.requested,"R397 No Jump Delay disable denied");
        for(R213NativeSprintBridge.Ack current:gui.expandedSnapshot())
            check(!current.requested && !current.active,
                  "R397 native disabled state drift");

        final boolean[] foreignDenied={false};
        Thread foreignGui=new Thread(() -> {
            try{gui.snapshot("Anti Debuff");}
            catch(IllegalStateException expected){foreignDenied[0]=true;}
        });
        foreignGui.start();foreignGui.join();
        check(foreignDenied[0],"R397 foreign owner read admitted");
        gui.close();
        refused=false;
        try{gui.snapshot();}
        catch(IllegalStateException expected){refused=true;}
        check(refused,"R397 closed GUI owner returned native state");
        System.out.println("R397_JAVA8_FOUR_NATIVE_GUI_OWNER_ACK_PASS " +
            "registered=4 genuine_jni=1 request_replay_denied=1 " +
            "preview_denied=1 disable=1 owner_thread=1 gameplay_writes=0");

        // R224: same owner, same native session and admitted world
        // generation. This is a pure Strafe decision, never a game action.
        try (SprintObservationProbe source = new SprintObservationProbe()) {
            check(send(source,7000,50,3,false,false).admitted,
                "R224 initial native world not admitted");
            SprintObservationProbe.StrafeDecision motion=
                source.observeStrafe(50,1,true,true,false,
                    1,0,0,true,false,0.3,0.4,0);
            check(motion.admitted && motion.hasProposal &&
                Math.abs(motion.proposedX)<1e-9 &&
                Math.abs(motion.proposedZ-0.3)<1e-9 &&
                Math.abs(motion.proposedY-0.4)<1e-9,
                "R224 actual C++ Strafe policy proposal wrong");

            boolean staleDenied=false;
            try {source.observeStrafe(50,1,true,true,false,
                1,0,0,true,false,0.3,0.4,0);}
            catch(IllegalStateException expected){staleDenied=true;}
            check(staleDenied,"R224 replayed player-tick accepted");

            final boolean[] wrongOwner={false};
            Thread foreign=new Thread(() -> {
                try {source.observeStrafe(50,2,true,true,false,
                    1,0,0,true,false,0.3,0.4,0);}
                catch(IllegalStateException expected){wrongOwner[0]=true;}
            });
            foreign.start();foreign.join();
            check(wrongOwner[0],"R224 cross-thread Strafe accepted");

            check(send(source,7001,51,0,false,false).admitted,
                "R224 world absence not admitted");
            motion=source.observeStrafe(51,2,false,false,false,
                0,0,0,false,false,0,0,0);
            check(!motion.admitted && !motion.hasProposal,
                "R224 no-world Strafe produced a proposal");
            check(send(source,7002,52,3,false,false).admitted,
                "R224 world reentry not admitted");
            motion=source.observeStrafe(52,3,true,true,false,
                1,0,90,true,false,0.3,0.4,0);
            check(motion.admitted && motion.hasProposal &&
                Math.abs(motion.proposedX+0.3)<1e-9,
                "R224 new world generation lost Strafe proposal");
            boolean wrongGeneration=false;
            try {source.observeStrafe(51,4,true,true,false,
                1,0,0,true,false,0.3,0.4,0);}
            catch(IllegalStateException expected){wrongGeneration=true;}
            check(wrongGeneration,"R224 stale world generation allowed");
        }
        System.out.println("R224_JAVA8_IN_WORLD_STRAFE_READONLY_JNI_SMOKE_PASS " +
            "snapshot=1 proposal=1 world_reset=1 replay_denied=1 " +
            "foreign_owner_denied=1 gameplay_writes=0");

        System.out.println("R204_JAVA8_NATIVE_SPRINT_OBSERVATION_ROUNDTRIP_PASS " +
            "session=1 clock=1 wrong_thread=1 zero_game_actions=1");
    }
}
