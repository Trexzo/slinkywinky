package dev.slinkywinky.instrument;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.security.ProtectionDomain;
import java.util.concurrent.TimeUnit;
import org.objectweb.asm.*;

/**
 * R1219-R1226: run the ACTUAL R1205 Java8 two-class source transaction
 * with a disposable Instrumentation API proxy. Original Minecraft is
 * never loaded or modified; SHA admission is an explicitly fake stub.
 *
 * Tests the real production admission/transform/restore orchestration,
 * not simply source strings or ASM bytecode generation.
 */
public final class R1220TwoClassInstrumentationTransactionSmoke
        implements Opcodes {
    private static void must(boolean ok,String message) {
        if(!ok)throw new AssertionError("R1220 "+message);
    }
    private static byte[] source(String name) {
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,name,null,"java/lang/Object",null);
        MethodVisitor visitor=writer.visitMethod(ACC_PUBLIC,
            "ave".equals(name)?"s":"k","()V",null,null);
        visitor.visitCode();
        if("ave".equals(name)) {
            visitor.visitMethodInsn(INVOKESTATIC,"org/lwjgl/input/Mouse",
                "next","()Z",false);
            visitor.visitInsn(POP);
        } else {
            visitor.visitMethodInsn(INVOKESTATIC,"org/lwjgl/input/Mouse",
                "getEventButton","()I",false);
            visitor.visitInsn(POP);
            visitor.visitMethodInsn(INVOKESTATIC,"org/lwjgl/input/Mouse",
                "getEventButtonState","()Z",false);
            visitor.visitInsn(POP);
        }
        visitor.visitInsn(RETURN);
        visitor.visitMaxs(1,1);
        visitor.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
    private static final class FakeJVM implements InvocationHandler {
        ClassFileTransformer transformer;
        int addCalls,removeCalls,retransformCalls;
        int gameSeen,guiSeen,firstGameWeave,firstGuiWeave;
        boolean failSecondClassFirstPass,denyRemove,mutated;
        final byte[] game=source("ave"),gui=source("axu");

        FakeJVM(boolean partialFailure) {
            failSecondClassFirstPass=partialFailure;
        }
        Instrumentation api() {
            return (Instrumentation)Proxy.newProxyInstance(
                Instrumentation.class.getClassLoader(),
                new Class<?>[]{Instrumentation.class},this);
        }
        @Override public Object invoke(Object proxy,Method method,Object[] args)
                throws Throwable {
            final String name=method.getName();
            if("isRetransformClassesSupported".equals(name))return true;
            if("isModifiableClass".equals(name))return true;
            if("addTransformer".equals(name)) {
                must(transformer==null,"multiple active first-party transformers");
                transformer=(ClassFileTransformer)args[0];++addCalls;return null;
            }
            if("removeTransformer".equals(name)) {
                ++removeCalls;
                if(denyRemove)return false;
                must(transformer==args[0],"removing noncurrent transformer");
                transformer=null;return true;
            }
            if("retransformClasses".equals(name)) {
                ++retransformCalls;
                must(transformer!=null,"missing original-class transaction inspector");
                final Class<?>[] types=(Class<?>[])args[0];
                must(types.length==2 && "ave".equals(types[0].getName())
                    && "axu".equals(types[1].getName()),
                    "two-class JVM order changed");
                for(int index=0;index<2;index++) {
                    if(failSecondClassFirstPass && retransformCalls==1 && index==1)
                        throw new IllegalStateException("R1220 simulated partial VM retransform");
                    final Class<?> type=types[index];
                    final byte[] raw=index==0?game:gui;
                    final byte[] changed=transformer.transform(
                        type.getClassLoader(),type.getName().replace('.','/'),
                        type,(ProtectionDomain)null,raw);
                    if(index==0)++gameSeen;else ++guiSeen;
                    if(retransformCalls==1) {
                        must(changed!=null&&changed.length>raw.length,
                            "first retransform omitted original source copy");
                        mutated=true;
                        if(index==0)++firstGameWeave;
                        else ++firstGuiWeave;
                    } else {
                        must(changed==null,"restoration inspector rewrote original game");
                    }
                }
                return null;
            }
            if("toString".equals(name))return "R1220-disposable-instrumentation";
            if("hashCode".equals(name))return System.identityHashCode(proxy);
            if("equals".equals(name))return proxy==args[0];
            throw new IllegalStateException("R1220 unsupported Instrumentation action "+name);
        }
    }

    private static void waitForRestore(FakeJVM jvm) throws Exception {
        final long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(3);
        while(InstrumentationProbe.restoreCalls==0 &&
              System.nanoTime()<until)Thread.sleep(4);
        must(InstrumentationProbe.restoreCalls==1,
             "second-class restore was not reported");
        must(InstrumentationProbe.lastRestored,
             "both-class restore did not verify");
        must(jvm.retransformCalls==2 && jvm.addCalls==2 && jvm.removeCalls==2,
             "weave and independent dual-class restore count wrong");
        must(jvm.gameSeen==2 && jvm.guiSeen==2,
             "both original sources not inspected at weave and restore");
        must(jvm.transformer==null,
             "temporary observer still installed");
    }

    public static void main(String[] args) throws Exception {
        must(args.length==0,"fixture must not attach to an external process");
        must(!OriginalTwoClassMouseTrial.observing(),"stale trial before fixture");

        InstrumentationProbe.restoreCalls=0;
        InstrumentationProbe.lastRestored=false;
        FakeJVM normal=new FakeJVM(false);
        OriginalTwoClassMouseTrial.start(normal.api());
        must(OriginalTwoClassMouseTrial.observing(),"normal live source session not armed");
        for(int tick=0;tick<20;tick++) {
            OriginalTwoClassMouseTrial.tickStart();
            if(tick==1) {
                OriginalTwoClassMouseTrial.next(true);
                OriginalTwoClassMouseTrial.button(0);
                OriginalTwoClassMouseTrial.state(true);
            }
            OriginalTwoClassMouseTrial.tickEnd();
        }
        waitForRestore(normal);
        must(!OriginalTwoClassMouseTrial.observing(),
             "source still active after verified restore");

        InstrumentationProbe.restoreCalls=0;
        InstrumentationProbe.lastRestored=false;
        FakeJVM partiallyChanged=new FakeJVM(true);
        boolean denied=false;
        try {OriginalTwoClassMouseTrial.start(partiallyChanged.api());}
        catch(IllegalStateException expected){denied=true;}
        must(denied,"partially changed original class silently accepted");
        must(partiallyChanged.firstGameWeave==1 &&
             partiallyChanged.firstGuiWeave==0,
             "partial VM-failure scenario not actually simulated");
        must(partiallyChanged.retransformCalls==2 &&
             partiallyChanged.gameSeen==2 &&
             partiallyChanged.guiSeen==1,
             "both original classes not restored after partial application");
        must(InstrumentationProbe.restoreCalls==1 &&
             InstrumentationProbe.lastRestored,
             "partial failure did not independently verify dual restore");
        must(partiallyChanged.transformer==null &&
             !OriginalTwoClassMouseTrial.observing(),
             "partial failure leaked callback or transformer state");

        System.out.println("R1220_ORIGINAL_TWO_CLASS_INSTRUMENTATION_TRANSACTION_JAVA8_PASS "+
            "sessions=2 normalPairRestored=1 partialJvmFailureRestored=1 "+
            "gameClasses=2 tempTransformersRemoved=2 "+
            "originalMinecraft=NOT_LOADED originalHashes=STUBBED "+
            "physicalInput=UNVERIFIED moduleEnabled=0 gameWrites=0");
    }
}
