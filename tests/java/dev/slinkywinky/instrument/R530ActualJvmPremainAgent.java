package dev.slinkywinky.instrument;

import java.lang.instrument.Instrumentation;

/**
 * R530 disposable Java 8 -javaagent fixture, not the production agent.
 * No dynamic attach, native DLL, Minecraft JVM or gameplay actions.
 */
public final class R530ActualJvmPremainAgent {
    private static volatile Instrumentation observer;
    public static void premain(String options,Instrumentation inst) {
        if(!"R530_DISPOSABLE_PASSIVE_ONLY".equals(options) ||
           !"1".equals(System.getenv("SLINKYWINKY_R530_DISPOSABLE_FIXTURE")) ||
           inst==null || !inst.isRetransformClassesSupported())
            throw new IllegalStateException(
                "R530 exact disposable Java8 premain admission refused");
        if(observer!=null)throw new IllegalStateException(
            "R530 repeated test agent registration");
        observer=inst;
        System.out.println("R530_DISPOSABLE_REAL_JVM_PREMAIN_ADMITTED");
        System.out.flush();
    }
    static Instrumentation instrumentation() {
        Instrumentation result=observer;
        if(result==null)throw new IllegalStateException(
            "R530 test instrumentation not initialized");
        return result;
    }
    private R530ActualJvmPremainAgent(){}
}
