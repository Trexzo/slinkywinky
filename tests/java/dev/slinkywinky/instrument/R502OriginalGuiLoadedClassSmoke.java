package dev.slinkywinky.instrument;

import java.security.MessageDigest;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** R502: synthetic ClassFile ABI admission; no game classloading/attach. */
public final class R502OriginalGuiLoadedClassSmoke implements Opcodes {
    private static void check(boolean yes,String message) {
        if(!yes)throw new AssertionError("R502 "+message);
    }
    private static String sha(byte[] bytes)throws Exception{
        byte[] hash=MessageDigest.getInstance("SHA-256").digest(bytes);
        StringBuilder sb=new StringBuilder(64);
        for(byte b:hash){
            sb.append(Character.forDigit((b>>>4)&15,16));
            sb.append(Character.forDigit(b&15,16));
        }
        return sb.toString();
    }
    private static byte[] screen(boolean correctOwner,boolean constructor,
                                 boolean extraAbstract,boolean finalCallback,
                                 boolean finalClass) {
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,finalClass?0x0431:0x0421,
            correctOwner?"axu":"fakeGui",null,"java/lang/Object",null);
        if(constructor){
            MethodVisitor m=writer.visitMethod(ACC_PUBLIC,
                "<init>","()V",null,null);
            m.visitCode();
            m.visitVarInsn(ALOAD,0);
            m.visitMethodInsn(INVOKESPECIAL,"java/lang/Object",
                "<init>","()V",false);
            m.visitInsn(RETURN);
            m.visitMaxs(1,1);
            m.visitEnd();
        }
        String[] names={"a","a","b","a"};
        String[] desc={"(IIF)V","(III)V","(III)V","(CI)V"};
        for(int i=0;i<names.length;i++){
            MethodVisitor m=writer.visitMethod(
                i==2 && finalCallback?ACC_PUBLIC|ACC_FINAL:ACC_PUBLIC,
                names[i],desc[i],null,null);
            m.visitCode();m.visitInsn(RETURN);
            m.visitMaxs(0,i==0?4:i==3?3:4);
            m.visitEnd();
        }
        if(extraAbstract)
            writer.visitMethod(ACC_PUBLIC|ACC_ABSTRACT,
                "newMandatory","()V",null,null).visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
    private static boolean rejected(byte[] bytes,String expected) {
        try{
            OriginalGuiLoadedClassPreflight.validateSourceClass(bytes,expected);
            return false;
        }catch(Exception correct){return true;}
    }
    public static void main(String[] args)throws Exception{
        check(args.length==0,"external client input prohibited");
        byte[] good=screen(true,true,false,false,false);
        OriginalGuiLoadedClassPreflight.validateSourceClass(good,sha(good));
        check(rejected(good,sha(screen(true,false,false,false,false))),
            "wrong exact source fingerprint admitted");
        byte[] wrong=screen(false,true,false,false,false);
        check(rejected(wrong,sha(wrong)),"wrong GuiScreen owner");
        byte[] missing=screen(true,false,false,false,false);
        check(rejected(missing,sha(missing)),"missing public default constructor");
        byte[] extra=screen(true,true,true,false,false);
        check(rejected(extra,sha(extra)),"unimplemented abstract method");
        byte[] finalMethod=screen(true,true,false,true,false);
        check(rejected(finalMethod,sha(finalMethod)),
              "final original callback accepted as overridable");
        byte[] finalClass=screen(true,true,false,false,true);
        check(rejected(finalClass,sha(finalClass)),
              "final original class accepted as direct subclass owner");
        System.out.println("R502_ORIGINAL_GUISCREEN_LOADED_SOURCE_SHAPE_JAVA8_PASS "+
            "sourceHash=pinned wrongSource=denied badCtor=denied "+
            "unimplementedAbstract=denied nonOverridable=denied "+
            "gameNotLoaded=1 inputHooks=0");
    }
}
