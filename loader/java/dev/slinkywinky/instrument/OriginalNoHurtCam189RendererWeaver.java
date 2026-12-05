package dev.slinkywinky.instrument;

import java.security.MessageDigest;
import java.util.concurrent.atomic.AtomicInteger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * R473: source-pinned, memory-only exception-safe bfk.a(FJ)V wrapper.
 * No normal agent entry point currently installs this transformer.
 */
public final class OriginalNoHurtCam189RendererWeaver {
    private static final String ORIGINAL_SHA =
        "8a4ce93bbf272398ea298d2ed363f75211dd469fcd3b66682a387e4738a419a2";
    private static final String HOOK =
        "dev/slinkywinky/instrument/OriginalNoHurtCam189RenderHooks";

    private static String hash(byte[] source) {
        try {
            byte[] digest=MessageDigest.getInstance("SHA-256").digest(source);
            StringBuilder result=new StringBuilder(64);
            for(byte b:digest)
                result.append(Character.forDigit((b>>>4)&15,16))
                      .append(Character.forDigit(b&15,16));
            return result.toString();
        }catch(Exception failure){throw new IllegalStateException(failure);}
    }

    /** Only the original byte-for-byte Mojang bfk can reach this API. */
    public static byte[] weavePinnedOriginal(byte[] source){
        if(source==null || source.length==0 || source.length>1000000 ||
           !ORIGINAL_SHA.equals(hash(source)))
            throw new IllegalArgumentException("Unpinned original bfk renderer");
        return weaveAdmittedBytes(source);
    }

    /**
     * R476 runtime VM bytes may be reserialized. Verify exact original
     * source SHA and equivalent executable code shape before this weave.
     */
    public static byte[] weavePinnedRuntime(Class<?> renderer,byte[] runtime)
            throws Exception {
        RendererLivePreflight.checkPinnedRuntimeRenderer(renderer,runtime);
        return weaveAdmittedBytes(runtime);
    }

    /** Test-only seam; production entry always checks exact Mojang SHA. */
    static byte[] weaveAdmittedBytes(byte[] source){
        if(source==null || source.length==0 || source.length>1000000)
            throw new IllegalArgumentException("Invalid bfk input");
        final ClassReader reader=new ClassReader(source);
        if(!"bfk".equals(reader.getClassName()))
            throw new IllegalArgumentException("Wrong original renderer class");
        final ClassWriter writer=new ClassWriter(reader,ClassWriter.COMPUTE_MAXS);
        final AtomicInteger matched=new AtomicInteger();
        reader.accept(new ClassVisitor(Opcodes.ASM5,writer){
            @Override public MethodVisitor visitMethod(int access,String name,
                    String descriptor,String signature,String[] exceptions){
                final MethodVisitor next=super.visitMethod(access,name,
                    descriptor,signature,exceptions);
                if(!"a".equals(name) || !"(FJ)V".equals(descriptor))
                    return next;
                if((access&Opcodes.ACC_PUBLIC)==0 ||
                   (access&(Opcodes.ACC_STATIC|Opcodes.ACC_ABSTRACT|
                            Opcodes.ACC_NATIVE))!=0)
                    throw new IllegalArgumentException("Unsupported bfk renderer ABI");
                matched.incrementAndGet();
                return new MethodVisitor(Opcodes.ASM5,next){
                    final Label start=new Label(),end=new Label(),handler=new Label();
                    private void call(String method,String descriptor){
                        super.visitMethodInsn(Opcodes.INVOKESTATIC,HOOK,
                            method,descriptor,false);
                    }
                    @Override public void visitCode(){
                        super.visitCode();
                        super.visitLabel(start);
                        call("onEnter","()V");
                    }
                    @Override public void visitInsn(int opcode){
                        if(opcode==Opcodes.RETURN)call("onExit","()V");
                        super.visitInsn(opcode);
                    }
                    @Override public void visitMaxs(int maxStack,int maxLocals){
                        // Preserve all original instructions and their handler
                        // priority; our final catch-all protects pre/body/post.
                        super.visitLabel(end);
                        super.visitTryCatchBlock(start,end,handler,null);
                        super.visitLabel(handler);
                        super.visitFrame(Opcodes.F_FULL,3,
                            new Object[]{"bfk",Opcodes.FLOAT,Opcodes.LONG},
                            1,new Object[]{"java/lang/Throwable"});
                        super.visitInsn(Opcodes.DUP);
                        call("onThrowable","(Ljava/lang/Throwable;)V");
                        super.visitInsn(Opcodes.ATHROW);
                        super.visitMaxs(Math.max(2,maxStack),maxLocals);
                    }
                };
            }
        },0);
        if(matched.get()!=1)
            throw new IllegalArgumentException("Ambiguous original renderer");
        return writer.toByteArray();
    }
    private OriginalNoHurtCam189RendererWeaver(){}
}
