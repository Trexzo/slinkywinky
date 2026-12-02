package dev.slinkywinky.forgegui;

import java.io.File;
import java.io.IOException;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * R435: opt-in, read-only Minecraft 1.8.9 world-update callsite.
 * No game fields, network/input operations or original Slinky binaries.
 */
public final class R435RunTickAgent implements ClassFileTransformer, Opcodes {
    private static final String MC="net/minecraft/client/Minecraft";
    private static final String WORLD="net/minecraft/client/multiplayer/WorldClient";
    private R435RunTickAgent(){}

    public static void premain(String unused,Instrumentation instrumentation) {
        if(!"true".equals(System.getenv("GITHUB_ACTIONS")) ||
           !Boolean.getBoolean("slinkywinky.r435WorldCallsiteProbe") ||
           instrumentation==null)
            throw new IllegalStateException("R435 requires isolated CI admission");
        String path=System.getenv("SLINKYWINKY_R212_GUI_GAME_DIR");
        if(path==null)throw new IllegalStateException("R435 missing TEMP directory");
        try {
            File game=new File(path).getCanonicalFile();
            File temp=new File(System.getProperty("java.io.tmpdir")).getCanonicalFile();
            if(!temp.equals(game.getParentFile()) ||
               !game.getName().matches("slinkywinky-r212-gui-[A-Za-z0-9._-]{8,}"))
                throw new IllegalStateException("R435 non-TEMP game rejected");
        }catch(IOException e){throw new IllegalStateException("R435 invalid path",e);}
        instrumentation.addTransformer(new R435RunTickAgent(),false);
        System.out.println("R435_ISOLATED_JAVA8_AGENT_ADMITTED");
    }

    @Override public byte[] transform(ClassLoader loader,String className,
            Class<?> type,ProtectionDomain domain,byte[] input) {
        if(input==null || className==null ||
           !MC.equals(className.replace('.','/')))return null;
        try {
            byte[] patched=instrument(input);
            System.out.println("R435_EXACT_RUN_TICK_WORLD_UPDATE_CALLSITE_WOVEN");
            return patched;
        }catch(RuntimeException refused) {
            System.err.println("R435_RUN_TICK_CALLSITE_REFUSED "+refused);
            return null;
        }
    }

    public static byte[] instrument(byte[] bytes) {
        if(bytes==null)throw new IllegalArgumentException("null Minecraft bytes");
        ClassNode clazz=new ClassNode(ASM5);
        new ClassReader(bytes).accept(clazz,0);
        if(!MC.equals(clazz.name))
            throw new IllegalArgumentException("foreign class");
        MethodNode method=null;
        MethodInsnNode call=null;
        int methods=0,calls=0;
        for(Object m:clazz.methods) {
            MethodNode candidate=(MethodNode)m;
            if((candidate.name.equals("runTick") ||
                candidate.name.equals("func_71407_l")) &&
                candidate.desc.equals("()V")) {
                ++methods;
                method=candidate;
                for(AbstractInsnNode insn=candidate.instructions.getFirst();
                    insn!=null;insn=insn.getNext()) {
                    if(!(insn instanceof MethodInsnNode) ||
                       insn.getOpcode()!=INVOKEVIRTUAL)continue;
                    MethodInsnNode invoked=(MethodInsnNode)insn;
                    if(WORLD.equals(invoked.owner) && invoked.desc.equals("()V") &&
                       (invoked.name.equals("updateEntities") ||
                        invoked.name.equals("func_72939_s"))) {
                        ++calls;
                        call=invoked;
                    }
                }
            }
        }
        if(methods!=1 || calls!=1 || method==null || call==null)
            throw new IllegalStateException("runTick world call methods="+
                                             methods+" calls="+calls);
        method.instructions.insertBefore(call,
            marker("R435_WORLD_UPDATE_CALLSITE_PRE"));
        method.instructions.insert(call,
            marker("R435_WORLD_UPDATE_CALLSITE_POST"));
        ClassWriter writer=new ClassWriter(ClassWriter.COMPUTE_MAXS);
        clazz.accept(writer);
        return writer.toByteArray();
    }
    private static InsnList marker(String message) {
        InsnList list=new InsnList();
        list.add(new FieldInsnNode(GETSTATIC,"java/lang/System",
                    "out","Ljava/io/PrintStream;"));
        list.add(new LdcInsnNode(message));
        list.add(new MethodInsnNode(INVOKEVIRTUAL,"java/io/PrintStream",
                    "println","(Ljava/lang/String;)V",false));
        return list;
    }
}
