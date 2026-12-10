package dev.slinkywinky.instrument;

import java.util.concurrent.atomic.AtomicInteger;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * R1152: read-only AFTER-CALL value copies from the original ave.s()V
 * LWJGL Mouse queue. Never invokes Mouse.next() a second time and never
 * modifies its result: DUP consumes only the extra copy of each primitive.
 * No game action, hardware attestation or source-event cancellation.
 */
public final class Vanilla189MousePollValueWeaver {
    private static final String MOUSE="org/lwjgl/input/Mouse";
    private static final String TARGET=
        "dev/slinkywinky/instrument/InstrumentationProbe";
    private Vanilla189MousePollValueWeaver(){}

    public static boolean matches(String name,String descriptor,int access) {
        return "s".equals(name) && "()V".equals(descriptor) &&
            (access&(Opcodes.ACC_STATIC|Opcodes.ACC_ABSTRACT|
                     Opcodes.ACC_NATIVE))==0;
    }
    public static MethodVisitor wrap(MethodVisitor downstream,
            final AtomicInteger nextCalls,final AtomicInteger buttonCalls,
            final AtomicInteger stateCalls) {
        if(downstream==null || nextCalls==null ||
           buttonCalls==null || stateCalls==null)
            throw new IllegalArgumentException("R1152 missing original poll weaver sink");
        return new MethodVisitor(Opcodes.ASM5,downstream) {
            @Override public void visitMethodInsn(int opcode,String owner,
                    String method,String descriptor,boolean itf) {
                super.visitMethodInsn(opcode,owner,method,descriptor,itf);
                if(opcode!=Opcodes.INVOKESTATIC || itf || !MOUSE.equals(owner))
                    return;
                String callback=null,signature=null;
                if("next".equals(method) && "()Z".equals(descriptor)) {
                    nextCalls.incrementAndGet();
                    callback="onOriginalMouseNext";signature="(Z)V";
                } else if("getEventButton".equals(method) &&
                          "()I".equals(descriptor)) {
                    buttonCalls.incrementAndGet();
                    callback="onOriginalMouseButton";signature="(I)V";
                } else if("getEventButtonState".equals(method) &&
                          "()Z".equals(descriptor)) {
                    stateCalls.incrementAndGet();
                    callback="onOriginalMouseButtonState";signature="(Z)V";
                }
                if(callback!=null) {
                    // Input primitive remains on original bytecode stack,
                    // while the extra copy goes to a fault-contained probe.
                    super.visitInsn(Opcodes.DUP);
                    super.visitMethodInsn(Opcodes.INVOKESTATIC,TARGET,
                        callback,signature,false);
                }
            }
        };
    }
}
