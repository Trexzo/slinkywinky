package dev.slinkywinky.instrument;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * R1199: executable Java 8 ASM5 synthetic axu.k()V bytecode test.
 * No game attach, live axu class, hardware input or field mutation.
 */
public final class R1199OriginalGuiMouseValueWeaverSmoke implements Opcodes {
    private static final String MOUSE="org/lwjgl/input/Mouse";
    private static final String PROBE=
        "dev/slinkywinky/instrument/InstrumentationProbe";
    private static void must(boolean yes,String reason) {
        if(!yes)throw new AssertionError("R1199 "+reason);
    }
    private static void read(MethodVisitor m,String method,String desc) {
        m.visitMethodInsn(INVOKESTATIC,MOUSE,method,desc,false);
        m.visitInsn(POP);
    }
    private static byte[] source() {
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"axu",null,
            "java/lang/Object",null);
        MethodVisitor k=writer.visitMethod(ACC_PUBLIC,"k","()V",null,null);
        k.visitCode();
        read(k,"getEventButton","()I");
        read(k,"getEventButtonState","()Z");
        read(k,"getEventX","()I");
        read(k,"getEventY","()I");
        k.visitInsn(RETURN);
        k.visitMaxs(1,1);
        k.visitEnd();
        MethodVisitor other=writer.visitMethod(ACC_PUBLIC,"a","(III)V",null,null);
        other.visitCode();
        read(other,"next","()Z");
        other.visitInsn(RETURN);
        other.visitMaxs(1,4);
        other.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
    private static List<String> mouseCalls(byte[] bytes) {
        final List<String> calls=new ArrayList<String>();
        new ClassReader(bytes).accept(new ClassVisitor(ASM5) {
            @Override public MethodVisitor visitMethod(int access,
                    final String name,String desc,String sig,String[] ex) {
                return new MethodVisitor(ASM5) {
                    @Override public void visitMethodInsn(int opcode,
                            String owner,String method,String descriptor,
                            boolean itf) {
                        if(MOUSE.equals(owner))
                            calls.add(name+":"+opcode+":"+method+descriptor);
                    }
                };
            }
        },0);
        return calls;
    }
    public static void main(String[] args) {
        must(args.length==0,"must never launch a game or accept a JAR");
        final byte[] original=source();
        final AtomicInteger targets=new AtomicInteger();
        final AtomicInteger button=new AtomicInteger();
        final AtomicInteger state=new AtomicInteger();
        final ClassReader reader=new ClassReader(original);
        final ClassWriter writer=new ClassWriter(reader,ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(ASM5,writer) {
            @Override public MethodVisitor visitMethod(int access,String name,
                    String desc,String signature,String[] exceptions) {
                MethodVisitor down=super.visitMethod(access,name,desc,
                    signature,exceptions);
                if(OriginalVanillaGuiMouseValueWeaver.matches(name,desc,access)) {
                    targets.incrementAndGet();
                    return OriginalVanillaGuiMouseValueWeaver.wrap(
                        down,button,state);
                }
                return down;
            }
        },0);
        final byte[] woven=writer.toByteArray();
        must(targets.get()==1 && button.get()==1 && state.get()==1,
             "expected exactly one original handler and two value readers");
        must(mouseCalls(original).equals(mouseCalls(woven)) &&
             mouseCalls(woven).size()==5,
             "original axu.k and unrelated LWJGL reads modified");

        final AtomicInteger copied=new AtomicInteger();
        final List<String> callbacks=new ArrayList<String>();
        final AtomicInteger unrecognized=new AtomicInteger();
        new ClassReader(woven).accept(new ClassVisitor(ASM5) {
            @Override public MethodVisitor visitMethod(int access,
                    final String name,String desc,String sig,String[] ex) {
                return new MethodVisitor(ASM5) {
                    @Override public void visitInsn(int opcode) {
                        if("k".equals(name)&&opcode==DUP)copied.incrementAndGet();
                    }
                    @Override public void visitMethodInsn(int opcode,
                            String owner,String method,String desc,boolean itf) {
                        if(!PROBE.equals(owner))return;
                        if(opcode!=INVOKESTATIC || !"k".equals(name)) {
                            unrecognized.incrementAndGet();return;
                        }
                        callbacks.add(method+desc);
                    }
                };
            }
        },0);
        must(copied.get()==2 && unrecognized.get()==0 &&
             callbacks.size()==2 &&
             "onOriginalMouseButton(I)V".equals(callbacks.get(0)) &&
             "onOriginalMouseButtonState(Z)V".equals(callbacks.get(1)),
             "original GUI value stack or callback order modified");
        must(!OriginalVanillaGuiMouseValueWeaver.matches("s","()V",ACC_PUBLIC) &&
             !OriginalVanillaGuiMouseValueWeaver.matches("a","(III)V",ACC_PUBLIC) &&
             !OriginalVanillaGuiMouseValueWeaver.matches("k","(I)V",ACC_PUBLIC) &&
             !OriginalVanillaGuiMouseValueWeaver.matches("k","()V",
                 ACC_PUBLIC|ACC_STATIC) &&
             !OriginalVanillaGuiMouseValueWeaver.matches("k","()V",
                 ACC_PUBLIC|ACC_NATIVE) &&
             !OriginalVanillaGuiMouseValueWeaver.matches("k","()V",
                 ACC_PUBLIC|ACC_ABSTRACT),
             "wrong original method or nonconcrete target admitted");
        boolean nullDenied=false;
        try {
            OriginalVanillaGuiMouseValueWeaver.wrap(null,button,state);
        } catch(IllegalArgumentException expected) {nullDenied=true;}
        must(nullDenied,"missing original MethodVisitor accepted");

        System.out.println(
            "R1199_ORIGINAL_AXU_GUI_MOUSE_VALUE_ASM5_JAVA8_PASS "+
            "axuK=1 originalMouseCallsPreserved=5 callbacks=2 "+
            "stackCopies=2 originalNextCallsAdded=0 "+
            "originalSource=UNVERIFIED_BY_SYNTHETIC_GAME "+
            "twoClassRuntime=DISABLED physicalInput=UNVERIFIED "+
            "gameWrites=0 moduleEnabled=0");
    }
}
