package dev.slinkywinky.attach;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * R494: independent, read-only exact-source GUI callsite inventory.
 *
 * An invocation edge can ground the obfuscated ABI, but never proves
 * physical input delivery, override ownership or safe module activation.
 * This class is audit-only and never included in the live agent.
 */
public final class R494VanillaGuiInputEdgeAudit implements Opcodes {
    static final class Trace {
        int directMouseStateReads, directKeyboardEventReads;
        int mouseACalls,mouseBCalls,keyACalls,vanillaGuiTickCalls;
        final List<String> mouseSourceMethods=new ArrayList<String>();
        final List<String> keySourceMethods=new ArrayList<String>();
        final List<String> guiTickMethods=new ArrayList<String>();
        boolean candidateMouseLink() {
            return !mouseSourceMethods.isEmpty();
        }
        boolean candidateKeyboardLink() {
            return !keySourceMethods.isEmpty();
        }
    }

    private static void require(boolean value,String what) {
        if(!value)throw new IllegalArgumentException("R494 " + what);
    }

    static Trace inspect(byte[] minecraft,byte[] gui) {
        final ClassReader mcReader=new ClassReader(minecraft);
        final ClassReader guiReader=new ClassReader(gui);
        require("ave".equals(mcReader.getClassName()) &&
                "axu".equals(guiReader.getClassName()),
                "incorrect original GUI owner classes");
        final Trace out=new Trace();
        guiReader.accept(new ClassVisitor(ASM5) {
            @Override public MethodVisitor visitMethod(int access,
                    final String name,final String descriptor,
                    String signature,String[] exceptions) {
                if((access & (ACC_ABSTRACT|ACC_NATIVE))!=0)return null;
                return new MethodVisitor(ASM5) {
                    int mouseState,keyboardState,mouseA,mouseB,keyA;
                    @Override public void visitMethodInsn(int opcode,
                            String owner,String method,String desc,boolean itf) {
                        if(opcode==INVOKESTATIC &&
                           "org/lwjgl/input/Mouse".equals(owner) &&
                           "getEventButtonState".equals(method) &&
                           "()Z".equals(desc))++mouseState;
                        if(opcode==INVOKESTATIC &&
                           "org/lwjgl/input/Keyboard".equals(owner) &&
                           ("getEventKey".equals(method) ||
                            "getEventCharacter".equals(method)))
                            ++keyboardState;
                        if(opcode==INVOKEVIRTUAL && "axu".equals(owner)) {
                            if("a".equals(method) && "(III)V".equals(desc))
                                ++mouseA;
                            if("b".equals(method) && "(III)V".equals(desc))
                                ++mouseB;
                            if("a".equals(method) && "(CI)V".equals(desc))
                                ++keyA;
                        }
                    }
                    @Override public void visitEnd() {
                        out.directMouseStateReads+=mouseState;
                        out.directKeyboardEventReads+=keyboardState;
                        out.mouseACalls+=mouseA;
                        out.mouseBCalls+=mouseB;
                        out.keyACalls+=keyA;
                        if(mouseA+mouseB>0 || mouseState>0) {
                            out.mouseSourceMethods.add(name+descriptor+
                                "|eventState="+mouseState+
                                "|mouseA="+mouseA+"|mouseB="+mouseB);
                        }
                        if(keyA>0 || keyboardState>0) {
                            out.keySourceMethods.add(name+descriptor+
                                "|keyboardEvent="+keyboardState+
                                "|keyA="+keyA);
                        }
                    }
                };
            }
        },ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);

        mcReader.accept(new ClassVisitor(ASM5) {
            @Override public MethodVisitor visitMethod(int flags,
                    String name,String desc,String signature,String[] errors){
                if(!"s".equals(name) || !"()V".equals(desc))return null;
                return new MethodVisitor(ASM5) {
                    @Override public void visitMethodInsn(int opcode,
                            String owner,String method,String descriptor,
                            boolean interfaceMethod) {
                        if("axu".equals(owner)) {
                            ++out.vanillaGuiTickCalls;
                            out.guiTickMethods.add(method+descriptor+
                                "|opcode="+opcode);
                        }
                    }
                };
            }
        },ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        Collections.sort(out.mouseSourceMethods);
        Collections.sort(out.keySourceMethods);
        Collections.sort(out.guiTickMethods);
        return out;
    }

    /**
     * R496: original Mojang 1.8.9 has a specific DIRECT invocation route:
     * ave.s()V -> axu.k()V (Mouse button state -> a/b(III)V) and
     * ave.s()V -> axu.l()V (Keyboard events -> a(CI)V).
     * This gates method layout, not whether an input was physical or which
     * mouse candidate is a press/release. Neither a loose descriptor match
     * nor a callback isolated from the original client tick is sufficient.
     */
    static boolean exactCandidateIngress(Trace source) {
        return source.directMouseStateReads==1 &&
            source.directKeyboardEventReads==2 &&
            source.mouseACalls==1 && source.mouseBCalls==1 &&
            source.keyACalls==1 &&
            source.mouseSourceMethods.equals(Collections.singletonList(
                "k()V|eventState=1|mouseA=1|mouseB=1")) &&
            source.keySourceMethods.equals(Collections.singletonList(
                "l()V|keyboardEvent=2|keyA=1")) &&
            source.guiTickMethods.contains("k()V|opcode=182") &&
            source.guiTickMethods.contains("l()V|opcode=182");
    }

    // Synthetic ASM fixture only; no original class loading or Minecraft.
    private static byte[] testGui(boolean secondMouse,boolean keyboard) {
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"axu",null,
            "java/lang/Object",null);
        MethodVisitor mouse=writer.visitMethod(
            ACC_PUBLIC,"k","()V",null,null);
        mouse.visitCode();
        mouse.visitMethodInsn(INVOKESTATIC,"org/lwjgl/input/Mouse",
            "getEventButtonState","()Z",false);
        mouse.visitInsn(POP);
        mouse.visitVarInsn(ALOAD,0);
        mouse.visitInsn(ICONST_0);
        mouse.visitInsn(ICONST_0);
        mouse.visitInsn(ICONST_0);
        mouse.visitMethodInsn(INVOKEVIRTUAL,"axu","a","(III)V",false);
        if(secondMouse) {
            mouse.visitVarInsn(ALOAD,0);
            mouse.visitInsn(ICONST_0);
            mouse.visitInsn(ICONST_0);
            mouse.visitInsn(ICONST_0);
            mouse.visitMethodInsn(INVOKEVIRTUAL,"axu","b","(III)V",false);
        }
        mouse.visitInsn(RETURN);
        mouse.visitMaxs(4,1);
        mouse.visitEnd();
        if(keyboard) {
            MethodVisitor key=writer.visitMethod(
                ACC_PUBLIC,"l","()V",null,null);
            key.visitCode();
            key.visitMethodInsn(INVOKESTATIC,"org/lwjgl/input/Keyboard",
                "getEventKey","()I",false);
            key.visitInsn(POP);
            key.visitMethodInsn(INVOKESTATIC,"org/lwjgl/input/Keyboard",
                "getEventCharacter","()C",false);
            key.visitInsn(POP);
            key.visitVarInsn(ALOAD,0);
            key.visitInsn(ICONST_0);
            key.visitInsn(ICONST_0);
            key.visitMethodInsn(INVOKEVIRTUAL,"axu","a","(CI)V",false);
            key.visitInsn(RETURN);
            key.visitMaxs(3,1);
            key.visitEnd();
        }
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static byte[] testMinecraft(boolean mouseTick,boolean keyTick) {
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"ave",null,
            "java/lang/Object",null);
        MethodVisitor tick=writer.visitMethod(
            ACC_PUBLIC,"s","()V",null,null);
        tick.visitCode();
        if(mouseTick) {
            tick.visitInsn(ACONST_NULL);
            tick.visitMethodInsn(INVOKEVIRTUAL,"axu","k","()V",false);
        }
        if(keyTick) {
            tick.visitInsn(ACONST_NULL);
            tick.visitMethodInsn(INVOKEVIRTUAL,"axu","l","()V",false);
        }
        tick.visitInsn(RETURN);
        tick.visitMaxs(1,1);
        tick.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    static void syntheticSmoke() {
        final byte[] mc=testMinecraft(true,true);
        Trace good=inspect(mc,testGui(true,true));
        require(good.directMouseStateReads==1 &&
                good.directKeyboardEventReads==2 &&
                good.mouseACalls==1 && good.mouseBCalls==1 &&
                good.keyACalls==1 && good.vanillaGuiTickCalls==2,
                "synthetic callback callsites lost");
        require(good.candidateMouseLink() && good.candidateKeyboardLink() &&
                exactCandidateIngress(good),
                "synthetic verified GUI tick -> input route refused");
        Trace absent=inspect(mc,testGui(false,false));
        require(absent.mouseBCalls==0 && absent.keyACalls==0 &&
                !absent.candidateKeyboardLink() &&
                !exactCandidateIngress(absent),
                "missing secondary mouse/keyboard callback was invented");
        Trace noMouseTick=inspect(testMinecraft(false,true),
            testGui(true,true));
        require(noMouseTick.mouseACalls==1 && noMouseTick.mouseBCalls==1 &&
                !exactCandidateIngress(noMouseTick),
                "orphan mouse callbacks fabricated original tick ownership");
        Trace noKeyboardTick=inspect(testMinecraft(true,false),
            testGui(true,true));
        require(noKeyboardTick.keyACalls==1 &&
                !exactCandidateIngress(noKeyboardTick),
                "orphan keyboard callbacks fabricated original tick ownership");
        boolean wrongOwner=false;
        try{inspect(testGui(true,true),mc);}
        catch(IllegalArgumentException okay){wrongOwner=true;}
        require(wrongOwner,"incorrect vanilla original class identities accepted");
        System.out.println("R494_VANILLA_GUI_DISPATCH_SYNTHETIC_NEGATIVES_PASS");
        System.out.println("R496_GUI_TICK_TO_SOURCE_HANDLER_NEGATIVE_CONTROLS_PASS");
    }

    public static void main(String[] args)throws Exception {
        syntheticSmoke();
        if(args.length==0)return;
        require(args.length==1,"only exact original Mojang JAR is allowed");
        // R171 validates full original Minecraft 1.8.9 size/SHA-1 and
        // scans read-only before we access one of its original classes.
        R171VanillaJarInputSurface.inspectPinnedJar(args[0]);
        Path path=Paths.get(args[0]);
        try(ZipFile jar=new ZipFile(path.toFile())) {
            Trace source=inspect(
                RenderCallsiteAudit.entry(jar,"ave.class"),
                RenderCallsiteAudit.entry(jar,"axu.class"));
            require(exactCandidateIngress(source) &&
                    source.vanillaGuiTickCalls==8,
                "original 1.8.9 tick-to-GuiScreen source chain changed");
            System.out.println(
                "R496_ORIGINAL_MOJANG_189_GUI_INPUT_INGRESS_PASS "+
                "source=ave.s()V mouse=axu.k()V "+
                "mouseCandidates=axu.a/b(III)V keyboard=axu.l()V "+
                "keyCandidate=axu.a(CI)V physicalInput=unverified");
            System.out.println(
                "R494_OFFICIAL_GUI_INPUT_SITE_SCAN_COMPLETE "+
                "mouseEventState="+source.directMouseStateReads+
                " keyboardEvent="+source.directKeyboardEventReads+
                " mouseA="+source.mouseACalls+
                " mouseB="+source.mouseBCalls+
                " keyA="+source.keyACalls+
                " aveTickAxuCalls="+source.vanillaGuiTickCalls+
                " physicalInput=unverified");
            for(String call:source.mouseSourceMethods)
                System.out.println("R494_GUI_MOUSE_SOURCE "+call);
            for(String call:source.keySourceMethods)
                System.out.println("R494_GUI_KEY_SOURCE "+call);
            for(String call:source.guiTickMethods)
                System.out.println("R494_AVE_TICK_GUI_CALL "+call);
            System.out.println("R494_ORIGINAL_JAR_UNMODIFIED_NO_INPUT_HOOK");
        }
    }
}
