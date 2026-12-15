package dev.slinkywinky.attach;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Tests the actual Java8 AttachMain policy without reading a PID,
 * attaching to any JVM, loading a DLL or touching Minecraft actions.
 */
public final class R1271NativeControllerAttachPolicySmoke {
    private static void require(boolean value,String what) {
        if(!value)throw new AssertionError("R1271 "+what);
    }
    private static boolean denied(String option,String consent,boolean test) {
        try {
            AttachMain.requireOriginalNativeControllerConsent(option,consent,test);
            return false;
        }catch(IllegalArgumentException right){return true;}
    }
    private static boolean deniedGuiZeroMask(String option,
            String optIn,String nativeConsent,String jumpSource,
            boolean synthetic) {
        try {
            AttachMain.requireOriginalGuiNativeZeroMaskConsent(
                option,optIn,nativeConsent,jumpSource,synthetic);
            return false;
        }catch(IllegalArgumentException right){return true;}
    }
    private static boolean deniedSustained(String option,
            String ticks,String zeroMask,String nativeSource,
            String jumpSource,boolean synthetic) {
        try {
            AttachMain.requireOriginalGuiNativeSustainedConsent(
                option,ticks,zeroMask,nativeSource,jumpSource,synthetic);
            return false;
        }catch(IllegalArgumentException right){return true;}
    }
    private static boolean deniedCandidateJoin(
            String option,String requested,String sustained,
            String zeroMask,String nativeSource,String jumpSource,
            boolean synthetic) {
        try {
            AttachMain.requireOriginalGuiCallbackJoinConsent(
                option,requested,sustained,zeroMask,
                nativeSource,jumpSource,synthetic);
            return false;
        }catch(IllegalArgumentException right){return true;}
    }
    private static boolean invalidAgent(File file) throws IOException {
        try {
            AttachMain.originalNativeControllerAgentOption(file);
            return false;
        }catch(IllegalArgumentException right){return true;}
    }
    public static void main(String[] args) throws Exception {
        require(args.length==0,"host process arguments forbidden");
        require("--original-module-hotkeys-native=36000".equals(
            AttachMain.ORIGINAL_NATIVE_OPTION),"exact CLI mode");
        require("minecraft-original-module-hotkeys-native-r1271|".equals(
            AttachMain.ORIGINAL_NATIVE_AGENT_PREFIX),"exact agent mode");
        AttachMain.requireOriginalNativeControllerConsent(
            AttachMain.ORIGINAL_NATIVE_OPTION,"1",false);
        require(denied(AttachMain.ORIGINAL_NATIVE_OPTION,null,false),
                "missing consent allowed");
        require(denied(AttachMain.ORIGINAL_NATIVE_OPTION,"0",false),
                "disabled consent allowed");
        require(denied(AttachMain.ORIGINAL_NATIVE_OPTION,"true",false),
                "non-exact consent allowed");
        require(denied(AttachMain.ORIGINAL_NATIVE_OPTION,"1",true),
                "synthetic JVM allowed");
        require(denied("--original-module-hotkeys=36000","1",false),
                "legacy Java-only mode confused with JNI");
        require(denied("--original-module-hotkeys-native=36000 ","1",false),
                "whitespace in selection allowed");
        require(denied("--hook-probe","1",false),
                "unrelated instrumentation mode allowed");

        // R1294 is read-only and optional, but when explicitly selected
        // it must refuse early, before any target VM attach side effects.
        final String gui="--original-gui-native-source-triple=6";
        AttachMain.requireOriginalGuiNativeZeroMaskConsent(
            gui,"1","1","1",false);
        AttachMain.requireOriginalGuiNativeZeroMaskConsent(
            "--original-gui-gl11=6",null,null,null,true);
        require(deniedGuiZeroMask("--original-gui-gl11=6",
                    "1","1","1",false),
                "other GUI mode bypassed zero-mask review consent");
        require(deniedGuiZeroMask(gui,"1",null,"1",false),
                "missing native source admitted zero-mask review");
        require(deniedGuiZeroMask(gui,"1","1",null,false),
                "missing original jump source admitted");
        require(deniedGuiZeroMask(gui,"1","1","1",true),
                "synthetic target admitted zero-mask review");
        require(deniedGuiZeroMask(gui,"1","true","1",false),
                "non-exact native consent admitted");
        require(deniedGuiZeroMask(gui,"1","1","true",false),
                "non-exact original jump consent admitted");

        AttachMain.requireOriginalGuiNativeSustainedConsent(
            gui,"5","1","1","1",false);
        AttachMain.requireOriginalGuiNativeSustainedConsent(
            "--original-gui-gl11=6",null,null,null,null,true);
        require(deniedSustained(gui,"6","1","1","1",false),
                "six unreviewed original ticks admitted");
        require(deniedSustained(gui,"05","1","1","1",false),
                "non-canonical five-tick input admitted");
        require(deniedSustained(gui,"5",null,"1","1",false),
                "sustained R211 admitted without original R1294 consent");
        require(deniedSustained(gui,"5","1",null,"1",false),
                "sustained R211 admitted without native owner consent");
        require(deniedSustained(gui,"5","1","1",null,false),
                "sustained R211 admitted without original jump source");
        require(deniedSustained(gui,"5","1","1","1",true),
                "synthetic JNI target admitted by launcher");
        require(deniedSustained("--original-module-hotkeys-native=36000",
                    "5","1","1","1",false),
                "second original game-tick hook admitted");
        AttachMain.requireOriginalGuiCallbackJoinConsent(
            gui,"1","5","1","1","1",false);
        AttachMain.requireOriginalGuiCallbackJoinConsent(
            gui,null,null,null,null,null,true);
        require(deniedCandidateJoin(
                gui,"true","5","1","1","1",false),
                "R1296 accepted non-exact callback join");
        require(deniedCandidateJoin(
                gui,"1",null,"1","1","1",false),
                "R1296 accepted missing bounded same-hook session");
        require(deniedCandidateJoin(
                gui,"1","6","1","1","1",false),
                "R1296 accepted an unbounded native source");
        require(deniedCandidateJoin(
                gui,"1","5",null,"1","1",false),
                "R1296 bypassed zero-module review");
        require(deniedCandidateJoin(
                gui,"1","5","1",null,"1",false),
                "R1296 bypassed native owner consent");
        require(deniedCandidateJoin(
                gui,"1","5","1","1",null,false),
                "R1296 bypassed original jump source");
        require(deniedCandidateJoin(
                gui,"1","5","1","1","1",true),
                "R1296 accepted a synthetic target");
        require(deniedCandidateJoin(
                "--original-module-hotkeys-native=36000",
                "1","5","1","1","1",false),
                "R1296 accepted a second game-tick hook");

        Path tmp=Files.createTempDirectory("slinky-r1271-policy-");
        try {
            File agent=tmp.resolve("slinkywinky_agent.dll").toFile();
            File nativeDll=tmp.resolve("slinkywinky_jni.dll").toFile();
            require(invalidAgent(agent),"missing agent allowed");
            Files.createFile(agent.toPath());
            require(invalidAgent(agent),"missing JNI library allowed");
            require(invalidAgent(tmp.resolve("foreign_agent.dll").toFile()),
                    "foreign agent name allowed");
            Files.createFile(nativeDll.toPath());
            String options=AttachMain.originalNativeControllerAgentOption(agent);
            require(options.equals(
                AttachMain.ORIGINAL_NATIVE_AGENT_PREFIX+nativeDll.getCanonicalPath()),
                "library escaped adjacent validated location");
            require(invalidAgent(new File("slinkywinky_agent.dll")),
                    "relative agent path allowed");
        }finally{
            Files.deleteIfExists(tmp.resolve("slinkywinky_jni.dll"));
            Files.deleteIfExists(tmp.resolve("slinkywinky_agent.dll"));
            Files.deleteIfExists(tmp);
        }
        System.out.println("R1296_ORIGINAL_GUI_CALLBACK_ATTACH_POLICY_PASS "+
            "positiveConsents=1 deniedConsents=8 defaultOff=1 "+
            "mouseChain=originalAgentPassiveAudit attachCalls=0");
        System.out.println("R1295_ORIGINAL_GUI_SUSTAINED_ATTACH_POLICY_PASS "+
            "positiveConsents=1 deniedConsents=7 exactFiveTicks=1 "+
            "defaultOff=1 noSecondHook=1 attachCalls=0");
        System.out.println("R1294_ORIGINAL_GUI_ZERO_MASK_ATTACH_POLICY_PASS "+
            "positiveConsents=1 deniedConsents=6 defaultOff=1 "+
            "preAttachChecks=1 targetTouched=0");
        // Target-JVM env consent and the native JNI ACK are separate
        // gates; this policy smoke never asserts gameplay acceptance.
        System.out.println("R1271_NATIVE_ORIGINAL_ATTACH_POLICY_JAVA8_PASS "+
            "positiveConsents=1 negativeConsents=7 "+
            "adjacentDll=validated targetJVMEnv=separatelyRequired "+
            "attachCalls=0 sourceActions=0 originalParity=UNVERIFIED");
    }
    private R1271NativeControllerAttachPolicySmoke(){}
}
