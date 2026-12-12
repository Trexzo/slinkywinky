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
        // Target-JVM env consent and the native JNI ACK are separate
        // gates; this policy smoke never asserts gameplay acceptance.
        System.out.println("R1271_NATIVE_ORIGINAL_ATTACH_POLICY_JAVA8_PASS "+
            "positiveConsents=1 negativeConsents=7 "+
            "adjacentDll=validated targetJVMEnv=separatelyRequired "+
            "attachCalls=0 sourceActions=0 originalParity=UNVERIFIED");
    }
    private R1271NativeControllerAttachPolicySmoke(){}
}
