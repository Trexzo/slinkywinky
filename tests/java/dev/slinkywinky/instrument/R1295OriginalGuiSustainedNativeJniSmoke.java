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
             "foreign".equals(scenario),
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
        OriginalVanillaGuiMountedTrial.fixtureEnableSustainedNativeZeroMaskReview();

        OriginalVanillaGuiMountedTrial.onOriginalTick();
        must(OriginalVanillaGuiMountedTrial.fixtureOpened() &&
             source.screen.get(source.game)!=null &&
             !OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskPostCloseActive(),
             "source GUI did not mount exclusively");
        for(int i=0;i<6;i++)OriginalVanillaGuiMountedTrial.onOriginalTick();
        must(OriginalVanillaGuiMountedTrial.fixtureSameEpochCloseReviews()==1 &&
             OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskPostCloseActive() &&
             OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskConfirmedTicks()==1 &&
             OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskAccepted()==0 &&
             !OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskClosed() &&
             !OriginalVanillaGuiMountedTrial.fixtureClosed() &&
             source.screen.get(source.game)==null &&
             source.get()==8 && !source.sprinting(),
             "first post-close source receipt prematurely closed or wrote state");

        Object successor=null;
        if("world".equals(scenario)) {
            source.world.set(source.game,
                Class.forName("bdb",true,source.loader).newInstance());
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
        if("normal".equals(scenario)) {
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
        final boolean normal="normal".equals(scenario);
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
        System.out.println("R1295_GUI_SUSTAINED_ZERO_MASK_REAL_JNI_PASS "+
            "scenario="+scenario+" sameSourceOwner=1 nativeTicks="+
            OriginalVanillaGuiMountedTrial.fixtureNativeZeroMaskConfirmedTicks()+
            " nativeClosed=1 gameFieldWrites=0 secondHook=0 "+
            "originalMinecraft=NOT_LAUNCHED");
    }
}
