package dev.slinkywinky.instrument;

import java.io.File;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R1272: real Java 8 -> slinkywinky_jni.dll -> first-party R211 native owner
 * under the SAME production ASM-woven ave.s()V and original-shaped player
 * source as R1241/R1260. No external JVM, Attach API or Minecraft launched.
 * The native tick receipts are real; original-game parity remains unverified.
 */
public final class R1272OriginalNativeControllerJniSmoke {
    private static void must(boolean yes,String why) {
        if(!yes)throw new AssertionError("R1272 "+why);
    }
    private static OriginalVanillaNoJumpDelay189Trial.StopKey read(
            final AtomicBoolean key) {
        return new OriginalVanillaNoJumpDelay189Trial.StopKey() {
            @Override public boolean down() {return key.get();}
        };
    }
    private static OriginalVanillaNoJumpDelay189Trial.Session arm(
            R1241OriginalNoJumpDelaySourceSmoke.Fixture fixture,
            AtomicBoolean stop,AtomicBoolean jump,AtomicBoolean sprint) {
        OriginalVanillaNoJumpDelay189Trial.Session session=
            OriginalVanillaNoJumpDelay189Trial.testNativeControllerSession(
                fixture.gameType,fixture.loader,
                read(stop),read(jump),read(sprint));
        OriginalVanillaNoJumpDelay189Trial.beginSyntheticTest(session);
        return session;
    }
    private static void finish(OriginalVanillaNoJumpDelay189Trial.Session s) {
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);
        must(!OriginalVanillaNoJumpDelay189Trial.observing(),
             "source lease leaked");
        must(s.nativeClosed && s.nativeHandle==0L,
             "R211 native owner context leaked");
    }
    public static void main(String[] args) throws Exception {
        must(args.length==1,"one independently built JNI library required");
        File dll=new File(args[0]).getCanonicalFile();
        must(dll.isFile() && "slinkywinky_jni.dll".equalsIgnoreCase(
                dll.getName()),"actual adjacent JNI binary required");
        System.load(dll.getAbsolutePath());

        // Test the production JNI registry itself, not a fake C++ gate:
        // two independent same-owner handles are allowed; a third is
        // refused, a foreign thread cannot close one, and neither a
        // destroyed handle nor its source tick can be reused.
        final long first=InstrumentationProbe.r1270OriginalOwnerOpen();
        final long second=InstrumentationProbe.r1270OriginalOwnerOpen();
        final long exhausted=InstrumentationProbe.r1270OriginalOwnerOpen();
        must(first>0L && second>first && exhausted==0L,
             "R211 native JNI admission/capacity was not enforced");
        long[] firstAck=InstrumentationProbe.r1270OriginalOwnerTick(
            first,1L,0,8,0.0F,false,false);
        long[] secondAck=InstrumentationProbe.r1270OriginalOwnerTick(
            second,1L,0,8,0.0F,false,false);
        must(firstAck!=null && secondAck!=null &&
             firstAck.length==5 && secondAck.length==5 &&
             firstAck[0]==1L && secondAck[0]==1L,
             "two JNI owners shared or lost their source tick");
        must(InstrumentationProbe.r1270OriginalOwnerPostEffect(
                 first,1L,0,8,false,false,false,false) &&
             InstrumentationProbe.r1270OriginalOwnerPostEffect(
                 second,1L,0,8,false,false,false,false),
             "two JNI owners lacked independent post-effect witnesses");
        final AtomicBoolean foreignCloseDenied=new AtomicBoolean(false);
        Thread foreignCloser=new Thread(new Runnable() {
            @Override public void run(){
                foreignCloseDenied.set(
                    !InstrumentationProbe.r1270OriginalOwnerClose(first));
            }
        },"R1272-foreign-registry-close");
        foreignCloser.start();
        foreignCloser.join(3000L);
        must(!foreignCloser.isAlive() && foreignCloseDenied.get(),
             "foreign close erased an owner-thread JNI session");
        // Even a malformed foreign JNI request is never allowed to
        // quarantine the actual source owner or consume its next tick.
        final AtomicBoolean foreignInvalidDenied=new AtomicBoolean(false);
        Thread foreignInvalid=new Thread(new Runnable() {
            @Override public void run(){
                foreignInvalidDenied.set(
                    InstrumentationProbe.r1270OriginalOwnerTick(
                        first,2L,-1,8,0.0F,false,false)==null);
            }
        },"R1272-foreign-invalid-source");
        foreignInvalid.start();
        foreignInvalid.join(3000L);
        must(!foreignInvalid.isAlive() && foreignInvalidDenied.get() &&
             InstrumentationProbe.r1270OriginalOwnerTick(
                 first,2L,0,8,0.0F,false,false)!=null,
             "foreign malformed JNI caller poisoned owner session");
        must(InstrumentationProbe.r1270OriginalOwnerPostEffect(
                 first,2L,0,8,false,false,false,false),
             "second valid source tick lacked post-effect witness");
        must(InstrumentationProbe.r1270OriginalOwnerClose(first) &&
             !InstrumentationProbe.r1270OriginalOwnerClose(first) &&
             InstrumentationProbe.r1270OriginalOwnerTick(
                 first,3L,0,8,0.0F,false,false)==null,
             "closed JNI handle remained active or was recycled");
        final long replacement=InstrumentationProbe.r1270OriginalOwnerOpen();
        must(replacement>second &&
             InstrumentationProbe.r1270OriginalOwnerClose(replacement) &&
             InstrumentationProbe.r1270OriginalOwnerClose(second) &&
             !InstrumentationProbe.r1270OriginalOwnerClose(second),
             "JNI handle slot was not recoverable or close was replayed");

        // Wrong owner-thread effect observations cannot be used to
        // authenticate a future native proposal; JNI enforces replay
        // and post-action value checks against the real C++ owner.
        final long falseEffect=InstrumentationProbe.r1270OriginalOwnerOpen();
        must(falseEffect>0L &&
             InstrumentationProbe.r1270OriginalOwnerTick(
                 falseEffect,1L,1,7,0.0F,false,false)!=null &&
             !InstrumentationProbe.r1270OriginalOwnerPostEffect(
                 falseEffect,1L,1,7,true,false,false,false) &&
             InstrumentationProbe.r1270OriginalOwnerTick(
                 falseEffect,2L,0,8,0.0F,false,false)==null &&
             InstrumentationProbe.r1270OriginalOwnerClose(falseEffect),
             "false post-action field readback was promoted to owner ACK");

        // Real JNI must reject omitted active Sprint observation and
        // fabricated disabled-Sprint readback.
        final long missingSprint=InstrumentationProbe.r1270OriginalOwnerOpen();
        must(missingSprint>0L &&
             InstrumentationProbe.r1270OriginalOwnerTick(
                 missingSprint,1L,2,8,1.0F,false,false)!=null &&
             !InstrumentationProbe.r1270OriginalOwnerPostEffect(
                 missingSprint,1L,2,8,false,true,false,false) &&
             InstrumentationProbe.r1270OriginalOwnerClose(missingSprint),
             "missing Sprint readback accepted as an observed false");
        final long fabricatedSprint=InstrumentationProbe.r1270OriginalOwnerOpen();
        must(fabricatedSprint>0L &&
             InstrumentationProbe.r1270OriginalOwnerTick(
                 fabricatedSprint,1L,0,8,0.0F,false,false)!=null &&
             !InstrumentationProbe.r1270OriginalOwnerPostEffect(
                 fabricatedSprint,1L,0,8,false,false,true,false) &&
             InstrumentationProbe.r1270OriginalOwnerClose(fabricatedSprint),
             "unread Sprint state fabricated a source witness");

        // A malformed OWNER-thread JNI source is terminal even when the
        // argument would previously have been rejected before manager
        // lookup. Verify this with the actual JNI DLL, not a mock gate.
        final long negativeMask=InstrumentationProbe.r1270OriginalOwnerOpen();
        must(negativeMask>replacement &&
             InstrumentationProbe.r1270OriginalOwnerTick(
                 negativeMask,1L,-1,8,0.0F,false,false)==null &&
             InstrumentationProbe.r1270OriginalOwnerTick(
                 negativeMask,1L,0,8,0.0F,false,false)==null &&
             InstrumentationProbe.r1270OriginalOwnerClose(negativeMask),
             "negative module mask did not terminally quarantine native owner");
        final long zeroTick=InstrumentationProbe.r1270OriginalOwnerOpen();
        must(zeroTick>negativeMask &&
             InstrumentationProbe.r1270OriginalOwnerTick(
                 zeroTick,0L,0,8,0.0F,false,false)==null &&
             InstrumentationProbe.r1270OriginalOwnerTick(
                 zeroTick,1L,0,8,0.0F,false,false)==null &&
             InstrumentationProbe.r1270OriginalOwnerClose(zeroTick),
             "zero source time did not retire native owner");
        final long negativeTick=InstrumentationProbe.r1270OriginalOwnerOpen();
        must(negativeTick>zeroTick &&
             InstrumentationProbe.r1270OriginalOwnerTick(
                 negativeTick,-1L,0,8,0.0F,false,false)==null &&
             InstrumentationProbe.r1270OriginalOwnerTick(
                 negativeTick,1L,0,8,0.0F,false,false)==null &&
             InstrumentationProbe.r1270OriginalOwnerClose(negativeTick),
             "negative source time did not retire native owner");
        final long invalidCooldown=InstrumentationProbe.r1270OriginalOwnerOpen();
        must(invalidCooldown>negativeTick &&
             InstrumentationProbe.r1270OriginalOwnerTick(
                 invalidCooldown,1L,1,-1,0.0F,false,false)==null &&
             InstrumentationProbe.r1270OriginalOwnerTick(
                 invalidCooldown,1L,0,8,0.0F,false,false)==null &&
             InstrumentationProbe.r1270OriginalOwnerClose(invalidCooldown),
             "invalid source cooldown did not retire native owner");
        final long validAgain=InstrumentationProbe.r1270OriginalOwnerOpen();
        must(validAgain>invalidCooldown &&
             InstrumentationProbe.r1270OriginalOwnerTick(
                 validAgain,1L,0,8,0.0F,false,false)!=null &&
             InstrumentationProbe.r1270OriginalOwnerClose(validAgain),
             "terminal source denial blocked a new independent owner");


        R1241OriginalNoJumpDelaySourceSmoke.Fixture f=
            new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        AtomicBoolean stop=new AtomicBoolean(true);
        AtomicBoolean jump=new AtomicBoolean(true);
        AtomicBoolean sprint=new AtomicBoolean(true);
        f.set(8);f.move(1.0F);f.use(false);f.sprinting(false);
        OriginalVanillaNoJumpDelay189Trial.Session s=arm(f,stop,jump,sprint);
        must(!s.jumpEnabled && !s.sprintEnabled && s.nativeOwnerMode,
             "native controller did not start with both actions OFF");
        f.tick(); // pre-held F8/F7/F9 never enable or stop modules
        must(s.ticks==1 && s.nativeAcceptedTicks==1 &&
             s.nativeEffectsAccepted==1 && s.snapshot()[16]==1 &&
             s.nativeHandle>0 && !s.nativeClosed && !s.failed &&
             s.writes==0 && s.sprintWrites==0 && f.get()==8 &&
             !f.sprinting(),"first original-shaped tick lacked real R211 ACK");

        // A foreign Java thread may not take this actual JNI owner or
        // consume the next native source tick. Main source must still win.
        final long handle=s.nativeHandle;
        final AtomicBoolean foreignRejected=new AtomicBoolean(false);
        Thread foreign=new Thread(new Runnable() {
            @Override public void run() {
                try {
                    foreignRejected.set(
                        InstrumentationProbe.r1270OriginalOwnerTick(
                            handle,2L,0,8,0.0F,false,false)==null);
                }catch(Throwable failed){foreignRejected.set(false);}
            }
        },"R1272-foreign-native-source");
        foreign.start();
        foreign.join(3000L);
        must(!foreign.isAlive() && foreignRejected.get(),
             "foreign JNI caller stole game source ownership");
        f.tick();
        must(s.ticks==2 && s.nativeAcceptedTicks==2 &&
             s.nativeEffectsAccepted==2 &&
             !s.stopped && s.nativeHandle==handle,
             "wrong-thread JNI probe poisoned source owner");

        stop.set(false);jump.set(false);sprint.set(false);
        f.tick(); // arm all fresh key edges
        must(s.nativeAcceptedTicks==3 && s.released &&
             s.jumpKeyReleased && s.sprintKeyReleased,
             "native controller release-arm epoch missed");

        jump.set(true);f.tick(); // F7 enables Jump only
        must(s.nativeAcceptedTicks==4 && s.jumpEnabled &&
             !s.sprintEnabled && s.jumpToggles==1 &&
             s.writes==1 && f.get()==0 && !f.sprinting(),
             "R211 ACK did not precede first real Jump field action");
        f.set(6);jump.set(false);f.tick();
        must(s.nativeAcceptedTicks==5 && s.writes==2 &&
             f.get()==0,"held Jump module lost native owner or tick");

        sprint.set(true);f.tick(); // F9 enables Sprint as second module
        must(s.nativeAcceptedTicks==6 && s.sprintEnabled &&
             s.jumpEnabled && s.sprintToggles==1 &&
             s.sprintWrites==1 && f.sprinting() && f.get()==0,
             "R211 both-enabled ACK failed before Sprint field action");
        sprint.set(false);f.set(7);f.tick();
        must(s.nativeAcceptedTicks==7 && f.get()==0,
             "both modules did not survive second real JNI source tick");

        jump.set(true);f.tick(); // F7 disables Jump only
        must(s.nativeAcceptedTicks==8 && !s.jumpEnabled &&
             s.sprintEnabled && s.jumpToggles==2,
             "native owner did not independently disable Jump");
        jump.set(false);f.set(9);f.sprinting(false);f.tick();
        must(s.nativeAcceptedTicks==9 && f.get()==9 &&
             f.sprinting(),"disabled Jump wrote field or Sprint stopped");
        sprint.set(true);f.tick(); // F9 disables Sprint too
        must(s.nativeAcceptedTicks==10 && !s.jumpEnabled &&
             !s.sprintEnabled && s.sprintToggles==2,
             "native owner did not independently disable Sprint");
        f.set(8);f.sprinting(false);f.tick();
        must(s.nativeAcceptedTicks==11 && f.get()==8 &&
             !f.sprinting(),"disabled native controller wrote game state");

        stop.set(true);f.tick(); // F8 stops; no further native tick
        must(s.stopped && s.hotkeyStop && !s.failed &&
             s.nativeEffectsAccepted==s.nativeAcceptedTicks &&
             s.snapshot()[16]==s.nativeAcceptedTicks &&
             s.nativeClosed && s.nativeHandle==0L &&
             s.nativeAcceptedTicks==s.ticks &&
             f.get()==8 && !f.sprinting(),
             "F8 did not close the same JNI owner on source thread");
        finish(s);

        // A real native handle already exists when a game-world epoch
        // changes. Its failure path must still close on the original owner.
        f=new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        stop=new AtomicBoolean(false);
        jump=new AtomicBoolean(false);
        sprint=new AtomicBoolean(false);
        f.set(6);s=arm(f,stop,jump,sprint);f.tick();
        must(s.nativeAcceptedTicks==1 && s.nativeHandle>0,
             "world-fault fixture lacked native handle");
        f.world.set(f.game,Class.forName("bdb",true,f.loader).newInstance());
        f.tick();
        must(s.failed && s.stopped && s.nativeClosed &&
             s.nativeAcceptedTicks==1 && f.get()==6 &&
             s.writes==0 && s.sprintWrites==0,
             "world drift wrote field or leaked native R211 owner");
        finish(s);

        // A new F9 activation with invalid movement must fail BEFORE
        // any native state transition or Java field action this tick.
        f=new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        stop=new AtomicBoolean(false);
        jump=new AtomicBoolean(false);
        sprint=new AtomicBoolean(false);
        f.set(8);f.move(1.0F);
        s=arm(f,stop,jump,sprint);f.tick();
        must(s.nativeAcceptedTicks==1 && s.nativeHandle>0,
             "invalid source fixture lacked real native owner");
        f.move(Float.NaN);jump.set(true);sprint.set(true);f.tick();
        must(s.failed && s.stopped && s.nativeClosed &&
             s.nativeAcceptedTicks==1 &&
             s.writes==0 && s.sprintWrites==0 && f.get()==8 &&
             !s.jumpEnabled && !s.sprintEnabled,
             "bad Sprint source partially enabled native/Java module");
        finish(s);
        // A supervisor stop request is not a native-owner close receipt.
        // The next original game tick must close BEFORE polling F7/F9
        // or writing either gameplay field.
        f=new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        stop=new AtomicBoolean(false);
        jump=new AtomicBoolean(false);
        sprint=new AtomicBoolean(false);
        f.set(8);f.move(1.0F);
        s=arm(f,stop,jump,sprint);f.tick();
        must(s.nativeHandle>0L && s.nativeAcceptedTicks==1 && !s.stopped,
             "cooperative-stop fixture did not open a real JNI owner");
        final OriginalVanillaNoJumpDelay189Trial.Session requested=s;
        Thread stopRequester=new Thread(new Runnable() {
            @Override public void run(){requested.requestStop();}
        },"R1272-supervisor-stop-request");
        stopRequester.start();stopRequester.join(3000L);
        must(!stopRequester.isAlive() && !s.stopped &&
             s.done.getCount()==1L && !s.nativeClosed &&
             s.nativeHandle>0L,
             "foreign stop request masqueraded as native close");
        f.set(7);jump.set(true);sprint.set(true);f.tick();
        must(s.stopped && !s.failed && s.nativeClosed &&
             s.nativeHandle==0L && s.nativeAcceptedTicks==1 &&
             s.ticks==1 && s.writes==0 && s.sprintWrites==0 &&
             s.done.getCount()==0L && f.get()==7 && !f.sprinting(),
             "source-owner stop did not precede module actions");
        finish(s);

        // A legacy foreign stop() after native admission must likewise
        // defer final JNI release to the game thread, rather than poison
        // the one-shot source callback with an uncloseable native handle.
        f=new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        stop=new AtomicBoolean(false);
        jump=new AtomicBoolean(false);
        sprint=new AtomicBoolean(false);
        f.set(6);f.move(1.0F);
        s=arm(f,stop,jump,sprint);f.tick();
        final OriginalVanillaNoJumpDelay189Trial.Session foreignStop=s;
        Thread foreignStopper=new Thread(new Runnable() {
            @Override public void run(){foreignStop.stop();}
        },"R1272-foreign-stop");
        foreignStopper.start();foreignStopper.join(3000L);
        must(!foreignStopper.isAlive() && s.failed &&
             !s.stopped && !s.nativeClosed && s.nativeHandle>0L &&
             s.done.getCount()==1L,
             "foreign stop falsely completed native teardown");
        f.tick();
        must(s.stopped && s.failed && s.nativeClosed &&
             s.nativeHandle==0L && s.nativeAcceptedTicks==1 &&
             s.ticks==1 && f.get()==6 && s.done.getCount()==0L,
             "foreign stop did not recover owner-thread close");
        finish(s);

        // R1294: the existing R504 source game-tick GUI owner, NOT
        // a second original ave.s()V hook, closes a first-party GUI;
        // the REAL JNI R211 manager then accepts an exact source
        // post-close ZERO-module-mask policy proposal and post-effect.
        // No physical input, Sprint or Jump gameplay action is possible.
        final R1241OriginalNoJumpDelaySourceSmoke.Fixture guiFixture=
            new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        guiFixture.set(8);
        final Class<?> fakeGui=Class.forName(
            "r486",true,guiFixture.loader);
        OriginalVanillaGuiMountedTrial.fixtureBegin(
            guiFixture.gameType,fakeGui);
        OriginalVanillaGuiMountedTrial.fixtureEnableNativeZeroMaskCloseReview();
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        must(OriginalVanillaGuiMountedTrial.fixtureOpened() &&
             guiFixture.screen.get(guiFixture.game)!=null &&
             OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskAccepted()==0,
             "R1294 GUI source failed to open before JNI review");
        for(int i=0;i<6;i++)
            OriginalVanillaGuiMountedTrial.onOriginalTick();
        must(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
             !OriginalVanillaGuiMountedTrial.fixtureRefused() &&
             OriginalVanillaGuiMountedTrial.fixtureSameEpochCloseReviews()==1 &&
             OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskAccepted()==1 &&
             OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskRefusals()==0 &&
             OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskClosed() &&
             guiFixture.screen.get(guiFixture.game)==null &&
             guiFixture.get()==8,
             "R1294 same-original-tick zero-mask actual JNI handoff denied");
        final long afterGui=InstrumentationProbe.r1270OriginalOwnerOpen();
        must(afterGui>0L &&
             InstrumentationProbe.r1270OriginalOwnerClose(afterGui) &&
             !InstrumentationProbe.r1270OriginalOwnerClose(afterGui),
             "R1294 GUI-close JNI owner slot leaked or replayed");
        System.out.println("R1294_ORIGINAL_GUI_ZERO_MASK_REAL_JNI_PASS "+
            "oneOriginalGuiTickOwner=1 nativeR211OpenTickPostClose=1 "+
            "requestedModules=0 gameFieldWrites=0 "+
            "sameEpochReadback=1 postEffectWitness=1 "+
            "jniOwnerClosed=1 originalMinecraft=NOT_LAUNCHED");

        System.out.println("R1272_JAVA8_ORIGINAL_SHAPED_NATIVE_R211_JNI_PASS "+
            "nativeLibraryLoaded=1 wovenGameTick=1 realJNIACK=11 "+
            "independentF7F9=1 F8NativeClose=1 "+
            "foreignNativeSourceDenied=1 jniCapacity=2 "+
            "ownerInvalidSourceQuarantined=1 foreignInvalidNonmutating=1 "+
            "staleHandleDenied=1 foreignCloseDenied=1 "+
            "worldDriftClosed=1 "+
            "invalidSprintClosed=1 fieldReadback=1 "+
            "supervisorStopDeferred=1 foreignStopOwnerClosed=1 "+
            "attachCalls=0 originalMinecraft=NOT_LAUNCHED "+
            "historicalParity=UNVERIFIED");
    }
    private R1272OriginalNativeControllerJniSmoke(){}
}
