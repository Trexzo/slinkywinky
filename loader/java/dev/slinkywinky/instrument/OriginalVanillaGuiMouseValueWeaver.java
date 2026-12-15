package dev.slinkywinky.instrument;

import java.util.concurrent.atomic.AtomicInteger;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * R1196: source-only Java 8 ASM5 adapter for the separate
 * original vanilla 1.8.9 GuiScreen axu.k()V LWJGL event-value reads.
 *
 * The game tick ave.s()V owns Mouse.next()Z; the original GUI callback
 * axu.k()V independently owns getEventButton / getEventButtonState.
 * This adapter preserves the caller stack with a single DUP each,
 * without polling, consuming, cancelling or replacing an input event.
 *
 * R1205 now uses this adapter ONLY in a separately consented, finite,
 * read-only original ave/axu two-class trial. It still requires a
 * source-pinned loaded axu admission, same-owner event fence and exact
 * paired restoration. Regular agent/gameplay modes never install it.
 * It never authorizes gameplay action or physical input identity.
 */
public final class OriginalVanillaGuiMouseValueWeaver {
    private static final String MOUSE="org/lwjgl/input/Mouse";
    private static final String PROBE=
        "dev/slinkywinky/instrument/InstrumentationProbe";
    private OriginalVanillaGuiMouseValueWeaver(){}

    public static boolean matches(String method,String descriptor,int access) {
        return "k".equals(method) && "()V".equals(descriptor) &&
            (access&(Opcodes.ACC_STATIC|Opcodes.ACC_ABSTRACT|
                     Opcodes.ACC_NATIVE))==0;
    }

    public static MethodVisitor wrap(MethodVisitor downstream,
            final AtomicInteger buttonCalls,
            final AtomicInteger stateCalls) {
        if(downstream==null || buttonCalls==null || stateCalls==null)
            throw new IllegalArgumentException("R1196 missing original GUI observer sink");
        return new MethodVisitor(Opcodes.ASM5,downstream) {
            @Override public void visitMethodInsn(int opcode,String owner,
                    String method,String descriptor,boolean itf) {
                super.visitMethodInsn(opcode,owner,method,descriptor,itf);
                if(opcode!=Opcodes.INVOKESTATIC || itf || !MOUSE.equals(owner))
                    return;
                String callback=null,signature=null;
                if("getEventButton".equals(method) && "()I".equals(descriptor)) {
                    buttonCalls.incrementAndGet();
                    callback="onOriginalMouseButton";signature="(I)V";
                } else if("getEventButtonState".equals(method) &&
                          "()Z".equals(descriptor)) {
                    stateCalls.incrementAndGet();
                    callback="onOriginalMouseButtonState";signature="(Z)V";
                }
                if(callback!=null) {
                    // Duplicate the existing value. The original source
                    // instruction and stack result remain unchanged.
                    super.visitInsn(Opcodes.DUP);
                    super.visitMethodInsn(Opcodes.INVOKESTATIC,PROBE,
                        callback,signature,false);
                }
            }
        };
    }
}
