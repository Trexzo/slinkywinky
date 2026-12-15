package dev.slinkywinky.instrument;

import java.security.MessageDigest;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * R527 Java 8 source/VM execution-shape fixture.
 * No live client, Attach, physical mouse, JNI, or module activation.
 */
public final class R527OriginalMouseLoadedPollingSmoke implements Opcodes {
    private static void check(boolean yes,String message) {
        if(!yes)throw new AssertionError("R527 "+message);
    }
    private static String sha(byte[] data)throws Exception {
        byte[] raw=MessageDigest.getInstance("SHA-256").digest(data);
        StringBuilder text=new StringBuilder(64);
        for(byte b:raw) {
            text.append(Character.forDigit((b>>>4)&15,16));
            text.append(Character.forDigit(b&15,16));
        }
        return text.toString();
    }

    private static byte[] game(boolean next,boolean handler,
                               boolean changedExecution,String name) {
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,name,null,
            "java/lang/Object",null);
        MethodVisitor m=writer.visitMethod(
            ACC_PUBLIC,"s","()V",null,null);
        m.visitCode();
        if(next)
            m.visitMethodInsn(INVOKESTATIC,"org/lwjgl/input/Mouse",
                "next","()Z",false);
        else m.visitInsn(ICONST_1);
        Label done=new Label();
        m.visitJumpInsn(IFEQ,done);
        if(handler) {
            m.visitInsn(ACONST_NULL);
            m.visitMethodInsn(INVOKEVIRTUAL,"axu","k","()V",false);
        }
        if(changedExecution)m.visitInsn(NOP);
        m.visitLabel(done);
        m.visitInsn(RETURN);
        m.visitMaxs(1,1);
        m.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
    private static byte[] gui(boolean button,boolean state,
                              boolean x,boolean y,boolean a,
                              boolean b,boolean changedExecution) {
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,
            "axu",null,"java/lang/Object",null);
        MethodVisitor m=writer.visitMethod(
            ACC_PUBLIC,"k","()V",null,null);
        m.visitCode();
        if(button)read(m,"getEventButton","()I");
        if(state)read(m,"getEventButtonState","()Z");
        if(x)read(m,"getEventX","()I");
        if(y)read(m,"getEventY","()I");
        if(a)callback(m,"a");
        if(b)callback(m,"b");
        if(changedExecution)m.visitInsn(NOP);
        m.visitInsn(RETURN);
        m.visitMaxs(4,1);
        m.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
    private static void read(MethodVisitor m,String name,String desc) {
        m.visitMethodInsn(INVOKESTATIC,"org/lwjgl/input/Mouse",
            name,desc,false);
        m.visitInsn(POP);
    }
    private static void callback(MethodVisitor m,String name) {
        m.visitVarInsn(ALOAD,0);
        m.visitInsn(ICONST_0);
        m.visitInsn(ICONST_0);
        m.visitInsn(ICONST_0);
        m.visitMethodInsn(INVOKEVIRTUAL,"axu",name,"(III)V",false);
    }
    private static boolean rejected(byte[] srcGame,byte[] loadedGame,
            byte[] srcGui,byte[] loadedGui,String gameHash,
            String guiHash) {
        try {
            OriginalMouseLoadedPollingPreflight.validatePair(
                srcGame,loadedGame,srcGui,loadedGui,gameHash,guiHash);
            return false;
        }catch(Exception expected){return true;}
    }

    public static void main(String[] args)throws Exception {
        check(args.length==0,"live client input forbidden");
        final byte[] ave=game(true,true,false,"ave");
        final byte[] axu=gui(true,true,true,true,true,true,false);
        final String aveHash=sha(ave),axuHash=sha(axu);
        OriginalMouseLoadedPollingPreflight.validatePair(
            ave,ave.clone(),axu,axu.clone(),aveHash,axuHash);

        check(rejected(ave,ave,axu,axu,sha(game(false,true,false,"ave")),
            axuHash),"wrong pinned source hash passed");
        check(rejected(game(false,true,false,"ave"),
            game(false,true,false,"ave"),axu,axu,
            sha(game(false,true,false,"ave")),axuHash),
            "missing original Mouse.next() call accepted");
        check(rejected(game(true,false,false,"ave"),
            game(true,false,false,"ave"),axu,axu,
            sha(game(true,false,false,"ave")),axuHash),
            "missing original GuiScreen handler accepted");
        check(rejected(game(true,true,false,"fakeGame"),
            game(true,true,false,"fakeGame"),axu,axu,
            sha(game(true,true,false,"fakeGame")),axuHash),
            "wrong original Minecraft class accepted");
        final byte[][] missing={
            gui(false,true,true,true,true,true,false),
            gui(true,false,true,true,true,true,false),
            gui(true,true,false,true,true,true,false),
            gui(true,true,true,false,true,true,false),
            gui(true,true,true,true,false,true,false),
            gui(true,true,true,true,true,false,false)
        };
        for(int i=0;i<missing.length;i++)
            check(rejected(ave,ave,missing[i],missing[i],
                    aveHash,sha(missing[i])),
                "missing GUI event or callback admitted index="+i);
        check(rejected(ave,game(true,true,true,"ave"),axu,axu,
                    aveHash,axuHash),
              "modified runtime ave code with pinned resource admitted");
        check(rejected(ave,ave,axu,
                    gui(true,true,true,true,true,true,true),
                    aveHash,axuHash),
              "modified runtime axu code with pinned resource admitted");
        check(rejected(ave,ave,axu,axu,aveHash,sha(ave)),
              "wrong pinned GuiScreen hash accepted");
        // R527 has NO genuine JNI or physical mouse input receiver.
        System.out.println("R527_LOADED_POLLING_PAIR_JAVA8_PASS "+
            "negativeCases=13 loadedShape=equivalent originalJar=none "+
            "noAttach=1 hardwareInput=unverified nativeActions=0");
    }
}
