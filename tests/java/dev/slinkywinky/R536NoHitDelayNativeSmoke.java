package dev.slinkywinky;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R536 Java8 -> actual C++ JNI No Hit Delay owner tests.
 * No Minecraft process, mouse hooks, game memory writes or packets.
 */
public final class R536NoHitDelayNativeSmoke {
    private static void must(boolean yes,String message) {
        if(!yes)throw new AssertionError("R536 "+message);
    }
    private static int[] event(int world,int click,int counter,
            int mode,int target,int type,int using) {
        return new int[]{world,click,counter,mode,target,type,using};
    }
    private static void refuse(R536NoHitDelayNative owner,long gen,
            long sequence,int[] values,String why) {
        boolean denied=false;
        try {owner.evaluate(gen,sequence,values);}
        catch(IllegalArgumentException right){denied=true;}
        catch(IllegalStateException right){denied=true;}
        must(denied,why);
    }

    public static void main(String[] args)throws Exception {
        must(args.length==0,"live client input forbidden");
        final R536NoHitDelayNative owner=new R536NoHitDelayNative();
        try {
            R536NoHitDelayNative.State initial=owner.state();
            must(!initial.requested && !initial.active &&
                 initial.generation==0,
                 "native session must start No Hit Delay OFF");
            R536NoHitDelayNative.State enabled=owner.request(true);
            must(enabled.requested && !enabled.active,
                 "new native selection has no forged world activation");

            R536NoHitDelayNative.Decision always=owner.evaluate(
                1,1,event(1,1,5,0,1,1,0));
            must(always.admitted && always.active &&
                 always.requested && always.clearClickCounter &&
                 !always.swingArmProposal && always.generation==1,
                 "native mode0 did not clear observed cooldown");
            R536NoHitDelayNative.Decision selectiveMiss=owner.evaluate(
                1,2,event(1,1,5,1,0,0,0));
            must(selectiveMiss.admitted &&
                 !selectiveMiss.clearClickCounter &&
                 selectiveMiss.swingArmProposal,
                 "native mode1 miss classification incorrect");
            R536NoHitDelayNative.Decision usingItem=owner.evaluate(
                1,3,event(1,1,5,1,0,0,1));
            must(usingItem.admitted && !usingItem.clearClickCounter &&
                 !usingItem.swingArmProposal,
                 "using-item selective miss must not swing");
            R536NoHitDelayNative.Decision hit=owner.evaluate(
                1,4,event(1,1,5,1,1,1,0));
            must(hit.clearClickCounter && !hit.swingArmProposal,
                 "native target hit must clear cooldown");
            R536NoHitDelayNative.Decision idle=owner.evaluate(
                1,5,event(1,0,5,0,0,0,0));
            must(!idle.admitted && idle.active &&
                 !idle.clearClickCounter && !idle.swingArmProposal,
                 "no click event unexpectedly generated cooldown action");

            owner.request(false);
            must(!owner.state().requested && !owner.state().active,
                 "native disable did not clear active state");
            R536NoHitDelayNative.Decision disabled=owner.evaluate(
                1,6,event(1,1,5,0,1,1,0));
            must(!disabled.admitted && !disabled.clearClickCounter,
                 "disabled module proposed a click action");

            owner.request(true);
            R536NoHitDelayNative.Decision nextWorld=owner.evaluate(
                2,1,event(1,1,4,0,1,1,0));
            must(nextWorld.admitted && nextWorld.clearClickCounter &&
                 nextWorld.generation==2,"new JVM source epoch not supported");
            R536NoHitDelayNative.Decision noDelay=owner.evaluate(
                2,2,event(1,1,0,0,1,1,0));
            must(noDelay.admitted && !noDelay.clearClickCounter,
                 "native zero cooldown still generated redundant write");
            refuse(owner,2,2,event(1,1,5,0,1,1,0),
                "same source event was replayed");
            refuse(owner,1,8,event(1,1,5,0,1,1,0),
                "prior world generation replay accepted");
            refuse(owner,2,3,event(1,1,5,2,1,1,0),
                "unknown candidate mode accepted");
            refuse(owner,2,3,event(0,1,5,0,1,1,0),
                "attack click without world admitted");
            refuse(owner,2,3,event(1,1,-1,0,1,1,0),
                "negative source cooldown accepted");
            refuse(owner,2,3,event(1,1,5,1,0,1,0),
                "foreign target ordinal accepted on miss");

            final AtomicBoolean foreignAdmitted=new AtomicBoolean(true);
            Thread wrong=new Thread(new Runnable() {
                @Override public void run() {
                    try {owner.state();}
                    catch(IllegalStateException right) {
                        foreignAdmitted.set(false);
                    }
                }
            },"r536-foreign-native-owner");
            wrong.start();wrong.join(2500L);
            must(!wrong.isAlive() && !foreignAdmitted.get(),
                 "foreign Java thread accessed native owner");

            R536NoHitDelayNative.Decision absent=owner.evaluate(
                2,3,event(0,0,0,0,0,0,0));
            must(!absent.active && !absent.clearClickCounter,
                 "absent world retained native game action");
            System.out.println(
                "R536_REAL_JAVA8_NATIVE_NO_HIT_DELAY_PASS "+
                "nativeCxxController=1 mode0Clear=1 "+
                "mode1Miss=1 usingItemDenied=1 disabledDenied=1 "+
                "worldEpoch=exact replayDenied=1 foreignThreadDenied=1 "+
                "nativeGameWrites=0 actualMinecraft=unverified");
        } finally {owner.close();}
        boolean closedDenied=false;
        try {owner.state();}
        catch(IllegalStateException right){closedDenied=true;}
        must(closedDenied,"closed native owner admitted re-use");
    }
}
