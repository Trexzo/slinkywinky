package dev.slinkywinky.instrument;

import dev.slinkywinky.R536NoHitDelayNative;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * R1123: REAL first-party C++ JNI R536 event-14 decision joined to the
 * real first-party original ave.ag field transaction, but in a FAKE,
 * self-contained Java8 ave/bdb/bew/axu fixture JVM. No Minecraft attach.
 */
public final class R1123NativeOriginalNoHitDelayRoundTripSmoke {
    private static void must(boolean condition,String message) {
        if(!condition)throw new AssertionError("R1123 "+message);
    }
    private static final class Fixture {
        final Class<?> gameType;
        final Object game;
        final Method set,get;
        Fixture()throws Exception {
            ClassLoader l=R1123NativeOriginalNoHitDelayRoundTripSmoke.class.getClassLoader();
            gameType=Class.forName("ave",true,l);
            game=gameType.newInstance();
            final Object world=Class.forName("bdb",true,l).newInstance();
            final Object player=Class.forName("bew",true,l).newInstance();
            gameType.getField("INSTANCE").set(null,game);
            gameType.getField("f").set(game,world);
            gameType.getField("h").set(game,player);
            set=gameType.getMethod("fixtureSetCounter",Integer.TYPE);
            get=gameType.getMethod("fixtureReadCounter");
            set(3);
        }
        void set(int value)throws Exception {set.invoke(game,value);}
        int current()throws Exception{return (Integer)get.invoke(game);}
        OriginalVanillaNoHitDelay189FieldTrial port()throws Exception {
            return OriginalVanillaNoHitDelay189FieldTrial.bindForIsolatedTrial(
                gameType,gameType.getClassLoader(),true);
        }
    }
    private static int[] context(int click,int cooldown,int mode,int target,int type) {
        return new int[]{1,click,cooldown,mode,target,type,0};
    }
    private static OriginalVanillaNoHitDelay189FieldTrial.NativeDecision
    asOriginalTrial(R536NoHitDelayNative.Decision nativeResult,
            long sourceGeneration,long sourceSequence) {
        // Only the synthetic fixture supplies a supposed primary press and
        // singleplayer bit. Neither is trusted as real Minecraft input.
        return new OriginalVanillaNoHitDelay189FieldTrial.NativeDecision(
            sourceGeneration,nativeResult.generation,sourceSequence,
            true,true,true,nativeResult.requested,nativeResult.active,
            nativeResult.admitted,nativeResult.clearClickCounter,
            nativeResult.swingArmProposal);
    }
    private static void denied(OriginalVanillaNoHitDelay189FieldTrial port,
            OriginalVanillaNoHitDelay189FieldTrial.NativeDecision decision,
            int before)throws Exception {
        boolean threw=false;
        try{port.clearExact(decision,before);}
        catch(IllegalStateException expected){threw=true;}
        must(threw,"native rejected action reached original field");
    }
    public static void main(String[] args)throws Exception {
        must(args.length==0,"no local Minecraft process or game path");
        final Fixture positive=new Fixture();
        final OriginalVanillaNoHitDelay189FieldTrial writer=positive.port();
        final R536NoHitDelayNative owner=new R536NoHitDelayNative();
        try {
            must(!owner.state().requested && !owner.state().active,
                "JNI owner must start disabled");
            must(owner.request(true).requested,
                "first-party C++ native owner did not ACK enabling");
            final R536NoHitDelayNative.Decision granted=
                owner.evaluate(1,1,context(1,3,0,1,1));
            must(granted.generation==1 && granted.requested &&
                granted.active && granted.admitted &&
                granted.clearClickCounter && !granted.swingArmProposal,
                "first-party C++ event14 mode0 result absent");
            final OriginalVanillaNoHitDelay189FieldTrial.Receipt cleared=
                writer.clearExact(asOriginalTrial(granted,1,1),3);
            must(cleared.before==3 && cleared.after==0 &&
                positive.current()==0 && writer.writes()==1,
                "first-party native source did not drive exact fake ave.ag:I write");

            final Fixture noClick=new Fixture();
            final R536NoHitDelayNative.Decision idle=
                owner.evaluate(1,2,context(0,3,0,1,1));
            must(!idle.admitted && !idle.clearClickCounter,
                "C++ idle proposal incorrectly active");
            denied(noClick.port(),asOriginalTrial(idle,1,2),3);
            must(noClick.current()==3,"no-input native decision wrote fake original game");

            final Fixture selective=new Fixture();
            final R536NoHitDelayNative.Decision miss=
                owner.evaluate(1,3,context(1,3,1,0,0));
            must(miss.admitted && miss.swingArmProposal &&
                !miss.clearClickCounter,"C++ mode1 miss classification incorrect");
            denied(selective.port(),asOriginalTrial(miss,1,3),3);
            must(selective.current()==3,
                "swing-only native decision mutated original cooldown");

            owner.request(false);
            final Fixture disabled=new Fixture();
            final R536NoHitDelayNative.Decision deniedNative=
                owner.evaluate(1,4,context(1,3,0,1,1));
            must(!deniedNative.admitted && !deniedNative.clearClickCounter,
                "C++ selection disable not enforced");
            denied(disabled.port(),asOriginalTrial(deniedNative,1,4),3);
            must(disabled.current()==3,
                "disabled first-party JNI proposal mutated fake original");

            owner.request(true);
            final Fixture stale=new Fixture();
            final R536NoHitDelayNative.Decision secondWorld=
                owner.evaluate(2,1,context(1,3,0,1,1));
            must(secondWorld.generation==2 && secondWorld.clearClickCounter,
                "native generation change not observed");
            denied(stale.port(),asOriginalTrial(secondWorld,1,1),3);
            must(stale.current()==3,
                "new JNI world proposal wrote stale original field");
            boolean replayDenied=false;
            try{owner.evaluate(2,1,context(1,3,0,1,1));}
            catch(IllegalStateException expected){replayDenied=true;}
            must(replayDenied,"C++ JNI replay was accepted");

            System.out.println(
                "R1123_REAL_CPP_JNI_TO_FAKE_ORIGINAL_AVE_AG_WRITE_PASS "+
                "nativeR536=REAL nativeRequestAck=1 nativeMode0Clear=1 "+
                "exactReadback=1 staleWorldDenied=1 replayDenied=1 "+
                "disabledDenied=1 noClickDenied=1 selectiveMissDenied=1 "+
                "syntheticMouse=1 liveMinecraft=UNVERIFIED "+
                "originalCommercialParity=UNVERIFIED");
        } finally {owner.close();}
        boolean postCloseRefused=false;
        try{owner.state();}
        catch(IllegalStateException expected){postCloseRefused=true;}
        must(postCloseRefused,"old C++ native handle usable after close");
    }
}
