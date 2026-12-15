package dev.slinkywinky.attach;

/**
 * R532: tests the EXACT production Java8 AttachMain policy without
 * discovering PIDs, calling VirtualMachine.attach or loading agents.
 */
public final class R532OriginalMouseAttachPolicySmoke {
    private static void require(boolean good,String message) {
        if(!good)throw new AssertionError("R532 "+message);
    }
    private static boolean refusalConsent(String request,String consent,
                                          boolean test) {
        try {
            AttachMain.requireOriginalMouseConsent(request,consent,test);
            return false;
        }catch(IllegalArgumentException right){return true;}
    }
    private static boolean refusalTarget(String descriptor,String command,
                                         String runtime) {
        try {
            AttachMain.requireOriginalMouseTarget(descriptor,command,runtime);
            return false;
        }catch(IllegalArgumentException right){return true;}
    }
    public static void main(String[] args) {
        require(args.length==0,"no host target arguments accepted");
        require("--original-mouse-polling-loaded-r527".equals(
                AttachMain.ORIGINAL_MOUSE_OPTION),
                "production launcher flag changed");
        require("minecraft-original-mouse-polling-loaded-r527".equals(
                AttachMain.ORIGINAL_MOUSE_AGENT_MODE),
                "production agent mode changed");

        AttachMain.requireOriginalMouseConsent(
            AttachMain.ORIGINAL_MOUSE_OPTION,"1",false);
        require(refusalConsent(AttachMain.ORIGINAL_MOUSE_OPTION,
                null,false),"unset consent admitted");
        require(refusalConsent(AttachMain.ORIGINAL_MOUSE_OPTION,
                "0",false),"disabled consent admitted");
        require(refusalConsent(AttachMain.ORIGINAL_MOUSE_OPTION,
                "true",false),"non-exact consent admitted");
        require(refusalConsent(AttachMain.ORIGINAL_MOUSE_OPTION,
                "1",true),"synthetic test-mode bypass admitted");
        require(refusalConsent("--original-gui-gl11=6",
                "1",false),"unrelated GUI mode admitted");
        require(refusalConsent("--original-mouse-polling-loaded-r527 ",
                "1",false),"option whitespace accepted");
        require(refusalConsent("probe",
                "1",false),"unrelated instrumentation mode admitted");

        final String launch="net.minecraft.launchwrapper.Launch";
        final String vanilla="net.minecraft.client.main.Main";
        AttachMain.requireOriginalMouseTarget(
            launch,launch,"1.8.0_442");
        AttachMain.requireOriginalMouseTarget(
            vanilla,vanilla,"1.8.0_342");
        AttachMain.requireOriginalMouseTarget(
            launch+" --username Fixture",
            launch+" --username Fixture","1.8.0_202");

        String[][] denied={
            {"GradleStart","GradleStart","1.8.0_442"},
            {"GradleStartCommon","GradleStartCommon","1.8.0_442"},
            {"net.minecraft.launchwrapper.LaunchBad",launch,"1.8.0_442"},
            {"net.minecraft.client.main.MainHack",vanilla,"1.8.0_442"},
            {"random.wrapper.Custom",launch,"1.8.0_442"},
            {launch,"GradleStart","1.8.0_442"},
            {launch,"other.game.Entry","1.8.0_442"},
            {launch,launch,"17.0.13"},
            {launch,launch,"21.0.5"},
            {launch,launch,"1.7.0_80"},
            {launch,launch,null},
            {launch,null,"1.8.0_442"},
            {null,launch,"1.8.0_442"},
            {"",launch,"1.8.0_442"},
            {vanilla,"", "1.8.0_442"}
        };
        for(int i=0;i<denied.length;i++)
            require(refusalTarget(denied[i][0],denied[i][1],
                    denied[i][2]),
                "foreign or unsupported JVM admitted case="+i);
        // No process is ever listed, attached to or retransformed.
        System.out.println(
            "R532_ORIGINAL_MOUSE_ATTACH_POLICY_JAVA8_PASS "+
            "positiveConsents=1 positiveTargets=3 "+
            "negativeConsents=7 negativeTargets=15 "+
            "nonMinecraft=denied testMode=denied "+
            "java8Required=1 attachCalls=0 gameplayActions=0");
    }
    private R532OriginalMouseAttachPolicySmoke(){}
}
