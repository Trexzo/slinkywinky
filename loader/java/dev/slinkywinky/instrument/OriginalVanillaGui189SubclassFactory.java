package dev.slinkywinky.instrument;

import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * R492: DORMANT first-party original GuiScreen subclass bytecode emitter.
 *
 * The three obfuscated method names MUST originate from the exact pinned
 * Mojang 1.8.9 source and a separate dispatch/override proof. Matching a
 * descriptor (R490) does not authenticate that mapping. No production code
 * calls emit(), defines a class, changes the original screen or owns input.
 * The current use is solely a disposable Java 8 source-shaped fixture.
 */
public final class OriginalVanillaGui189SubclassFactory implements Opcodes {
    private static final String PARENT="axu";
    private static final String BRIDGE=
        "dev/slinkywinky/instrument/OriginalVanillaGuiEventBridge";

    static byte[] emit(String owner,String draw,String mouse,String keyboard) {
        if(!"r492".equals(owner) ||
           !simpleName(draw) || !simpleName(mouse) || !simpleName(keyboard))
            throw new IllegalArgumentException("Unadmitted original GUI mapping");
        // R492 deliberately only admits the fixture class identity. A
        // production emitter requires exact original class/callsite proof.
        return build(owner,draw,mouse,null,keyboard);
    }

    /**
     * R493: EXACT R490 names measured from SHA-pinned Mojang 1.8.9:
     * draw a(IIF)V, two mouse candidates a(III)V / b(III)V,
     * key a(CI)V. Names do NOT prove press/release semantic order.
     * This is still only an isolated source-shaped fixture.
     */
    static byte[] emitPinnedCandidateFixture() {
        return build("r493","a","a","b","a");
    }

    /**
     * R503: fixed, source-named original client subclass, gated ONLY
     * after the loaded original axu SHA+callback ABI and classloader
     * bridge have been authenticated by R502. No auto-open behavior.
     */
    static byte[] emitPinnedOriginalOwnedSubclass() {
        return build("r503","a","a","b","a");
    }

    private static byte[] build(String owner,String draw,String mouse,
            String secondMouse,String keyboard) {
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,owner,null,PARENT,null);
        MethodVisitor ctor=writer.visitMethod(
            ACC_PUBLIC,"<init>","()V",null,null);
        ctor.visitCode();
        ctor.visitVarInsn(ALOAD,0);
        ctor.visitMethodInsn(INVOKESPECIAL,PARENT,"<init>","()V",false);
        ctor.visitInsn(RETURN);
        ctor.visitMaxs(1,1);
        ctor.visitEnd();
        addPassthrough(writer,owner,draw,"(IIF)V",0,3,4);
        addPassthrough(writer,owner,mouse,"(III)V",1,3,4);
        if(secondMouse!=null)
            addPassthrough(writer,owner,secondMouse,"(III)V",3,3,4);
        addPassthrough(writer,owner,keyboard,"(CI)V",2,2,3);
        writer.visitEnd();
        return writer.toByteArray();
    }
    private static boolean simpleName(String name) {
        if(name==null || name.isEmpty() || name.length()>24 ||
           !Character.isJavaIdentifierStart(name.charAt(0)) ||
           name.charAt(0)=='<')return false;
        for(int i=1;i<name.length();++i)
            if(!Character.isJavaIdentifierPart(name.charAt(i)))return false;
        return true;
    }
    private static void addPassthrough(ClassWriter writer,String owner,
        String method,String descriptor,int kind,int args,int maxLocal) {
        MethodVisitor v=writer.visitMethod(
            ACC_PUBLIC,method,descriptor,null,null);
        v.visitCode();
        v.visitVarInsn(ALOAD,0);
        if(kind==2) {
            v.visitVarInsn(ILOAD,1); // Java char uses int-compatible local
            v.visitVarInsn(ILOAD,2);
        } else {
            v.visitVarInsn(ILOAD,1);
            v.visitVarInsn(ILOAD,2);
            v.visitVarInsn(kind==0?FLOAD:ILOAD,3);
        }
        // Physical input remains original Minecraft-owned; never return
        // without invoking the original method first.
        v.visitMethodInsn(INVOKESPECIAL,PARENT,method,descriptor,false);
        v.visitVarInsn(ALOAD,0);
        v.visitIntInsn(BIPUSH,kind);
        if(kind==0) {
            v.visitVarInsn(ILOAD,1);
            v.visitVarInsn(ILOAD,2);
            v.visitVarInsn(FLOAD,3);
            v.visitMethodInsn(INVOKESTATIC,BRIDGE,"observedDraw",
                "(Ljava/lang/Object;IIIF)V",false);
        } else if(kind==1 || kind==3) {
            v.visitVarInsn(ILOAD,1);
            v.visitVarInsn(ILOAD,2);
            v.visitVarInsn(ILOAD,3);
            v.visitMethodInsn(INVOKESTATIC,BRIDGE,"observedMouse",
                "(Ljava/lang/Object;IIII)V",false);
        } else if(kind==2) {
            v.visitVarInsn(ILOAD,1);
            v.visitVarInsn(ILOAD,2);
            v.visitMethodInsn(INVOKESTATIC,BRIDGE,"observedKey",
                "(Ljava/lang/Object;ICI)V",false);
        } else {
            v.visitMethodInsn(INVOKESTATIC,BRIDGE,"observed",
                "(Ljava/lang/Object;I)V",false);
        }
        v.visitInsn(RETURN);
        v.visitMaxs(Math.max(args+2,2),maxLocal);
        v.visitEnd();
    }
    private OriginalVanillaGui189SubclassFactory(){}
}
