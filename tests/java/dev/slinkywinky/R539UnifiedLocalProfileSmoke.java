package dev.slinkywinky;

import java.io.File;

/**
 * R539 Java8 strict two-module shared profile admission negative controls.
 * No game files are modified, no JVM is attached and no JNI is loaded.
 */
public final class R539UnifiedLocalProfileSmoke {
    private static void must(boolean yes,String message) {
        if(!yes)throw new AssertionError("R539 "+message);
    }
    private static boolean accepted(boolean enabled,boolean jump,
            boolean hit,String consent,String user,File path) {
        return R539UnifiedLocalProfile.approved(
            enabled,jump,hit,consent,user,path);
    }
    public static void main(String[] args)throws Exception {
        must(args.length==0,"live profile inputs not accepted");
        File temp=new File(System.getProperty("java.io.tmpdir"))
            .getCanonicalFile();
        File good=new File(temp,
            "slinkywinky-r539-independent-forge-acceptance2026");
        must(accepted(true,true,true,"1","R539Offline",good),
            "correct two-module disposable profile refused");
        File alias=new File(temp,
            "./slinkywinky-r539-independent-forge-acceptance2026");
        must(accepted(true,true,true,"1","R539Offline",alias),
            "canonical path alias must resolve to same disposable profile");

        int negative=0;
        must(!accepted(false,true,true,"1","R539Offline",good),
            "unrequested shared profile accepted");++negative;
        must(!accepted(true,false,true,"1","R539Offline",good),
            "shared profile without No Jump Delay accepted");++negative;
        must(!accepted(true,true,false,"1","R539Offline",good),
            "shared profile without No Hit Delay accepted");++negative;
        must(!accepted(true,true,true,"0","R539Offline",good),
            "missing explicit unified consent accepted");++negative;
        must(!accepted(true,true,true,null,"R539Offline",good),
            "unset unified consent accepted");++negative;
        must(!accepted(true,true,true,"true","R539Offline",good),
            "non-exact consent accepted");++negative;
        must(!accepted(true,true,true,"1","R533Offline",good),
            "legacy Jump-only profile accepted");++negative;
        must(!accepted(true,true,true,"1","R537Offline",good),
            "legacy Hit-only profile accepted");++negative;
        must(!accepted(true,true,true,"1","Player",good),
            "normal user profile accepted");++negative;
        must(!accepted(true,true,true,"1","R539Offline",null),
            "missing game directory accepted");++negative;
        must(!accepted(true,true,true,"1","R539Offline",
            new File(temp,"slinkywinky-r533-independent-forge-other")),
            "legacy Jump temp profile accepted");++negative;
        must(!accepted(true,true,true,"1","R539Offline",
            new File(temp,"slinkywinky-r537-independent-forge-other")),
            "legacy Hit temp profile accepted");++negative;
        must(!accepted(true,true,true,"1","R539Offline",
            new File(temp,"slinkywinky-r539-independent-forge-short")),
            "insufficient unique suffix accepted");++negative;
        must(!accepted(true,true,true,"1","R539Offline",
            new File(temp,"slinkywinky-r539-independent-forge-bad name")),
            "whitespace in profile identity accepted");++negative;
        must(!accepted(true,true,true,"1","R539Offline",
            new File(temp,"slinkywinky-r539-independent-forge-bad.name")),
            "dot in profile identity accepted");++negative;
        must(!accepted(true,true,true,"1","R539Offline",
            new File(good,"nested")),
            "nested directory below accepted profile admitted");++negative;
        must(!accepted(true,true,true,"1","R539Offline",
            new File(temp,"slinkywinky-r539-independent-forge-../other")),
            "traversal segment accepted");++negative;

        must(negative==17,"negative count drift");
        System.out.println(
            "R539_TWO_MODULE_ISOLATED_GAME_PROFILE_JAVA8_PASS "+
            "modules=NoJumpDelay,NoHitDelay positiveCases=2 "+
            "negativeCases=17 exactIdentity=1 sameTempParent=1 "+
            "normalUserDenied=1 noJniNoMinecraftNoWrites=1");
    }
}
