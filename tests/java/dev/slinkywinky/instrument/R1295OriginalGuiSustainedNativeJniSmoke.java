package dev.slinkywinky.instrument;

import java.io.File;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R1295 source-shaped Java 8 test with the actual R211 JNI DLL.
 * No Minecraft launched, no original client assets, no gameplay writes.
 * One existing R504 source owner continues the same zero-mask session
 * for five source callbacks after its first-party GUI has closed.
 */
public final class R1295OriginalGuiSustainedNativeJniSmoke {
    private static void must(boolean yes,String why) {
        if(!yes)throw new AssertionError("R1295 "+why);
    }

    public static void main(String[] args) throws Exception {
        must(args.length==2,"exact native DLL and scenario required");
        final String scenario=args[1];
        must("normal".equals(scenario) || "world".equals(scenario) ||
             "gui".equals(scenario) || "stop".equals(scenario) ||
             "foreign".equals(scenario) ||
             "candidate".equals(scenario) ||
             "staleCandidate".equals(scenario) ||
             "missingCandidate".equals(scenario) ||
             "foreignMouse".equals(scenario) ||
             "capExact".equals(scenario) ||
             "capOverflow".equals(scenario),
             "unknown bounded original GUI session scenario");
        final File dll=new File(args[0]).getCanonicalFile();
        must(dll.isFile() &&
             "slinkywinky_jni.dll".equalsIgnoreCase(dll.getName()),
             "actual Windows JNI library required");
        System.load(dll.getAbsolutePath());

        final R1241OriginalNoJumpDelaySourceSmoke.Fixture source=
            new R1241OriginalNoJumpDelaySourceSmoke.Fixture(false);
        source.set(8);
        source.move(1.0F);
        final Class<?> firstParty=Class.forName(
            "r486",true,source.loader);
        OriginalVanillaGuiMountedTrial.fixtureBegin(source.gameType,firstParty);
        final boolean candidateAdmitted="candidate".equals(scenario) ||
            "capExact".equals(scenario);
        final boolean candidateJoin=candidateAdmitted ||
            "staleCandidate".equals(scenario) ||
            "missingCandidate".equals(scenario) ||
            "foreignMouse".equals(scenario) ||
            "capOverflow".equals(scenario);
        if(candidateJoin)
            OriginalVanillaGuiMountedTrial.fixtureEnableSourceGuiCandidateJoin();
        else
            OriginalVanillaGuiMountedTrial.fixtureEnableSustainedNativeZeroMaskReview();

        OriginalVanillaGuiMountedTrial.onOriginalTick();
        must(OriginalVanillaGuiMountedTrial.fixtureOpened() &&
             source.screen.get(source.game)!=null &&
             !OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskPostCloseActive(),
             "source GUI did not mount exclusively");
        // R1299: test-only copy of original pre-close source identities.
        final Object[] originalEpoch=
            OriginalVanillaGuiMountedTrial.fixtureOwner()
                .sourceEpochForNativeReview(
                    source.screen.get(source.game));
        must(originalEpoch!=null && originalEpoch.length==3 &&
             originalEpoch[0]==source.game &&
             originalEpoch[2]==source.player,
             "pre-close original game/player identity unavailable");
        int sourceTicksBeforeClose=0;
        if(candidateJoin && !"missingCandidate".equals(scenario)) {
            final Object exactScreen=source.screen.get(source.game);
            OriginalVanillaGuiEventBridge.observedDraw(
                exactScreen,0,20,25,0.5F);
            if("foreignMouse".equals(scenario)) {
                final AtomicBoolean returned=new AtomicBoolean(false);
                Thread intruder=new Thread(new Runnable() {
                    @Override public void run() {
                        OriginalVanillaGuiEventBridge.observedMouse(
                            exactScreen,1,150,80,0);
                        OriginalVanillaGuiEventBridge.observedMouse(
                            exactScreen,3,151,81,0);
                        returned.set(true);
                    }
                },"R1296-foreign-original-gui-mouse");
                intruder.start();intruder.join(3000L);
                must(!intruder.isAlive() && returned.get(),
                     "foreign original-GUI callback did not return");
            } else {
                // Source-shaped first-party callbacks in a disposable
                // Java8 fixture; this is NOT physical input proof.
                OriginalVanillaGuiEventBridge.observedMouse(
                    exactScreen,1,150,80,0);
                OriginalVanillaGuiEventBridge.observedMouse(
                    exactScreen,3,151,81,0);
            }
            OriginalVanillaGuiMountedTrial.onOriginalTick();
            ++sourceTicksBeforeClose;
            must(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==
                     ("foreignMouse".equals(scenario)?0:1),
                 "first-party source candidate was forged or lost");
            if("staleCandidate".equals(scenario)) {
                // A later original draw revokes the already drained
                // callback object. An old primitive id is not enough.
                OriginalVanillaGuiEventBridge.observedDraw(
                    exactScreen,0,21,26,0.5F);
            }
            if("capExact".equals(scenario) ||
               "capOverflow".equals(scenario)) {
                // Three original callbacks (draw, press, release) are
                // already accounted for. Non-Escape keyboard callbacks
                // do not themselves cancel the drained candidate.
                // Event 32 is admissible; event 33 MUST retire the
                // entire source witness rather than silently disappear.
                final int keys="capExact".equals(scenario)?29:30;
                for(int i=0;i<keys;i++)
                    OriginalVanillaGuiEventBridge.observedKey(
                        exactScreen,2,'a',30);
                must((OriginalVanillaGuiEventBridge.snapshot()!=null)==
                         "capExact".equals(scenario),
                     "bounded callback recorder failed to retire at overflow");
            }
        }
        for(int i=sourceTicksBeforeClose;i<6;i++)
            OriginalVanillaGuiMountedTrial.onOriginalTick();
        if(candidateJoin && !candidateAdmitted) {
            must(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                 OriginalVanillaGuiMountedTrial.fixtureRefused() &&
                 OriginalVanillaGuiMountedTrial.fixtureSameEpochCloseReviews()==1 &&
                 OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskConfirmedTicks()==0 &&
                 OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskAccepted()==0 &&
                 OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskClosed() &&
                 OriginalVanillaGuiMountedTrial.fixtureSourceGuiJoinedCandidateId()==0L &&
                 OriginalVanillaGuiMountedTrial.fixtureSourceGuiCandidateJoinRefusals()==1 &&
                 OriginalVanillaGuiEventBridge.snapshot()==null &&
                 source.screen.get(source.game)==null &&
                 source.get()==8 && !source.sprinting(),
                 "R1296 absent/invalid original callback promoted to JNI owner");
            System.out.println("R1296_GUI_CALLBACK_NATIVE_ZERO_MASK_REFUSAL_PASS "+
                "scenario="+scenario+" callbackNotHardware=1 "+
                "jniNotOpened=1 nativeActions=0 sourceLeaseRetired=1");
            return;
        }
        must(OriginalVanillaGuiMountedTrial.fixtureSameEpochCloseReviews()==1 &&
             OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskPostCloseActive() &&
             OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskConfirmedTicks()==1 &&
             OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskAccepted()==0 &&
             !OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskClosed() &&
             !OriginalVanillaGuiMountedTrial.fixtureClosed() &&
             source.screen.get(source.game)==null &&
             source.get()==8 && !source.sprinting(),
             "first post-close source receipt prematurely closed or wrote state");

        // Newly bound zero-mask reader must reject any substituted
        // original game, world or player identity after GUI retirement.
        final OriginalVanillaJumpTicks189Port postCloseSource=
            OriginalVanillaJumpTicks189Port.bind(
                source.gameType,source.loader);
        must(postCloseSource.matchesPreCloseEpoch(originalEpoch) &&
             !postCloseSource.matchesPreCloseEpoch(null) &&
             !postCloseSource.matchesPreCloseEpoch(new Object[2]) &&
             !postCloseSource.matchesPreCloseEpoch(
                 new Object[]{source.game,new Object(),source.player}) &&
             !postCloseSource.matchesPreCloseEpoch(
                 new Object[]{new Object(),originalEpoch[1],source.player}) &&
             !postCloseSource.matchesPreCloseEpoch(
                 new Object[]{source.game,originalEpoch[1],new Object()}),
             "post-close native reader admitted a different GUI epoch");

        if(candidateJoin)
            must(OriginalVanillaGuiMountedTrial
                     .fixtureSourceGuiJoinedCandidateId()==1L &&
                 OriginalVanillaGuiMountedTrial
                     .fixtureSourceGuiCandidateJoinRefusals()==0 &&
                 OriginalVanillaGuiEventBridge.snapshot()==null,
                 "R1296 first-party source callback not joined/revoked on close");

        Object successor=null;
        if("world".equals(scenario)) {
            source.world.set(source.game,
                Class.forName("bdb",true,source.loader).newInstance());
            final OriginalVanillaJumpTicks189Port rebound=
                OriginalVanillaJumpTicks189Port.bind(
                    source.gameType,source.loader);
            must(!rebound.matchesPreCloseEpoch(originalEpoch),
                 "replacement world inherited earlier GUI epoch");
        } else if("gui".equals(scenario)) {
            successor=Class.forName("axu",true,source.loader).newInstance();
            source.screen.set(source.game,successor);
        } else if("stop".equals(scenario)) {
            OriginalVanillaGuiMountedTrial.requestOwnerStop();
        } else if("foreign".equals(scenario)) {
            final AtomicBoolean returned=new AtomicBoolean(false);
            Thread intruder=new Thread(new Runnable() {
                @Override public void run() {
                    OriginalVanillaGuiMountedTrial.onOriginalTick();
                    returned.set(true);
                }
            },"R1295-foreign-source-owner");
            intruder.start();intruder.join(3000L);
            must(!intruder.isAlive() && returned.get() &&
                 OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskConfirmedTicks()==1 &&
                 !OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskClosed(),
                 "foreign callback stole the same JNI owner");
        }
        if("normal".equals(scenario) || candidateAdmitted) {
            for(int i=0;i<4;i++) {
                OriginalVanillaGuiMountedTrial.onOriginalTick();
                must(OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskConfirmedTicks()==2+i,
                     "native source sequence missing or duplicated");
            }
        } else {
            OriginalVanillaGuiMountedTrial.onOriginalTick();
            must(OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskConfirmedTicks()==1,
                 "revoked original source admitted another native tick");
        }
        final boolean normal="normal".equals(scenario) ||
                             candidateAdmitted;
        final boolean stop="stop".equals(scenario);
        must(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
             !OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskPostCloseActive() &&
             OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskClosed() &&
             OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskAccepted()==(normal?1:0) &&
             OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskConfirmedTicks()==
                (normal?5:1) &&
             OriginalVanillaGuiMountedTrial.fixtureRefused()==(!normal && !stop) &&
             OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskRefusals()==
                (("world".equals(scenario) ||
                  "gui".equals(scenario))?1:0) &&
             source.get()==8 && !source.sprinting() &&
             (successor==null || source.screen.get(source.game)==successor),
             "post-close sustained owner did not retire safely");

        // A new independent R211 registry owner must be available after
        // close; the retired handle must not be used by this test fixture.
        final long fresh=InstrumentationProbe.r1270OriginalOwnerOpen();
        must(fresh>0L &&
             InstrumentationProbe.r1270OriginalOwnerClose(fresh) &&
             !InstrumentationProbe.r1270OriginalOwnerClose(fresh),
             "post-close R211 native owner leaked or replayed");
        if(candidateJoin)
            System.out.println("R1296_GUI_CALLBACK_NATIVE_ZERO_MASK_REAL_JNI_PASS "+
                "sourceCallbackIdentity=1 sourceDraw=1 originalGuiRetired=1 "+
                "nativeFiveZeroMaskTicks=1 physicalInput=UNVERIFIED "+
                "moduleActions=0");
        System.out.println("R1295_GUI_SUSTAINED_ZERO_MASK_REAL_JNI_PASS "+
            "scenario="+scenario+" sameSourceOwner=1 nativeTicks="+
            OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskConfirmedTicks()+
            " nativeClosed=1 gameFieldWrites=0 secondHook=0 "+
            "originalMinecraft=NOT_LAUNCHED");
    }
}
