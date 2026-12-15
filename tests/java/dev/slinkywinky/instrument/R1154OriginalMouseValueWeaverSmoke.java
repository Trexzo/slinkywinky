package dev.slinkywinky.instrument;

import java.util.concurrent.atomic.AtomicInteger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** R1154 actual ASM5 Java8 transformation of a synthetic original ave.s()V. */
public final class R1154OriginalMouseValueWeaverSmoke implements Opcodes {
    private static void must(boolean yes,String message) {
        if(!yes)throw new AssertionError("R1154 "+message);
    }
    private static byte[] fakeOriginalInput() {
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC,"ave",null,"java/lang/Object",null);
        MethodVisitor method=writer.visitMethod(ACC_PUBLIC,"s","()V",null,null);
        method.visitCode();
        method.visitMethodInsn(INVOKESTATIC,"org/lwjgl/input/Mouse","next","()Z",false);
        method.visitInsn(POP);
        method.visitMethodInsn(INVOKESTATIC,
            "org/lwjgl/input/Mouse","getEventButton","()I",false);
        method.visitInsn(POP);
        method.visitMethodInsn(INVOKESTATIC,
            "org/lwjgl/input/Mouse","getEventButtonState","()Z",false);
        method.visitInsn(POP);
        method.visitMethodInsn(INVOKESTATIC,
            "org/lwjgl/input/Mouse","getDWheel","()I",false);
        method.visitInsn(POP);
        method.visitInsn(RETURN);
        method.visitMaxs(1,1);
        method.visitEnd();
        MethodVisitor other=writer.visitMethod(ACC_PUBLIC,"aw","()V",null,null);
        other.visitCode();other.visitInsn(RETURN);other.visitMaxs(0,1);other.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
    public static void main(String[] args) {
        must(args.length==0,"no source game JAR allowed");
        final byte[] original=fakeOriginalInput();
        final AtomicInteger matched=new AtomicInteger();
        final AtomicInteger next=new AtomicInteger(),button=new AtomicInteger(),
                            state=new AtomicInteger();
        ClassReader reader=new ClassReader(original);
        ClassWriter writer=new ClassWriter(reader,ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(ASM5,writer) {
            @Override public MethodVisitor visitMethod(int access,String name,
                    String descriptor,String signature,String[] exceptions) {
                MethodVisitor down=super.visitMethod(access,name,descriptor,
                    signature,exceptions);
                if(Vanilla189MousePollValueWeaver.matches(name,descriptor,access)) {
                    matched.incrementAndGet();
                    return Vanilla189MousePollValueWeaver.wrap(
                        down,next,button,state);
                }
                return down;
            }
        },0);
        must(matched.get()==1 && next.get()==1 &&
             button.get()==1 && state.get()==1,
             "wrong original mouse callsite counts");
        final AtomicInteger originalCalls=new AtomicInteger(),
            injected=new AtomicInteger(),other=new AtomicInteger(),
            copiedStackValues=new AtomicInteger();
        new ClassReader(writer.toByteArray()).accept(new ClassVisitor(ASM5) {
            @Override public MethodVisitor visitMethod(int access,
                    final String name,String desc,String sig,String[] ex) {
                return new MethodVisitor(ASM5) {
                    @Override public void visitInsn(int opcode) {
                        if("s".equals(name) && opcode==DUP)
                            copiedStackValues.incrementAndGet();
                    }
                    @Override public void visitMethodInsn(int op,String owner,
                            String method,String descriptor,boolean itf) {
                        if("org/lwjgl/input/Mouse".equals(owner)) {
                            originalCalls.incrementAndGet();
                            return;
                        }
                        if("dev/slinkywinky/instrument/InstrumentationProbe".equals(owner) &&
                           op==INVOKESTATIC && "s".equals(name)) {
                            if(("onOriginalMouseNext".equals(method) && "(Z)V".equals(descriptor)) ||
                               ("onOriginalMouseButton".equals(method) && "(I)V".equals(descriptor)) ||
                               ("onOriginalMouseButtonState".equals(method) && "(Z)V".equals(descriptor))) {
                                injected.incrementAndGet();
                                return;
                            }
                        }
                        other.incrementAndGet();
                    }
                };
            }
        },0);
        must(originalCalls.get()==4 && injected.get()==3 &&
             copiedStackValues.get()==3 && other.get()==0,
             "original Mouse operations modified/duplicated or callback leaked");
        must(!Vanilla189MousePollValueWeaver.matches("aw","()V",ACC_PUBLIC),
             "click return must NOT become mouse poll");
        must(!Vanilla189MousePollValueWeaver.matches("s","(I)V",ACC_PUBLIC),
             "wrong original polling descriptor");
        must(!Vanilla189MousePollValueWeaver.matches("s","()V",
             ACC_PUBLIC|ACC_STATIC),"static fake game tick admitted");
        must(!Vanilla189MousePollValueWeaver.matches("s","()V",
             ACC_PUBLIC|ACC_NATIVE),"native fake game tick admitted");
        System.out.println(
            "R1154_ORIGINAL_MOUSE_VALUE_WEAVER_JAVA8_ASM5_PASS "+
            "sourceCallsPreserved=4 callbacks=3 "+
            "normalStackDUP=3 noMouseConsume=1 "+
            "gameActions=0 hardwareInput=UNVERIFIED");
    }
}
