package dev.slinkywinky.forgegui;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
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
import org.objectweb.asm.tree.VarInsnNode;

/**
 * R435: opt-in, read-only Minecraft 1.8.9 world-update callsite.
 * No game fields, network/input operations or original Slinky binaries.
 */
public final class R435RunTickAgent implements ClassFileTransformer, Opcodes {
    private static final String MC="net/minecraft/client/Minecraft";
    private static final String WORLD="net/minecraft/client/multiplayer/WorldClient";
    private R435RunTickAgent(){}

    // R436 first-party test JNI engine; deliberately separate from the
    // persistent R416 source-owned Anti Debuff module manager.
    private static volatile boolean r436Enabled;
    private static volatile boolean r438Enabled;
    private static Boolean r441NativeSelected;
    private static Boolean r442StagedEnabled;
    private static boolean r436ForwardedOnce;
    private static Thread r436OwnerThread;
    private static Object r436Client,r436World;
    private static long r436Generation,r436Tick,r436Completed;
    // R437: no game field action can reuse a previously consumed E18 token.
    private static long r437ConsumedEvent18Tick;
    private static boolean r436Inside,r436Closed,r436SuppressionLogged;
    private static native long[] nativeBeginWorldUpdate(
        long gen,long tick,boolean initialEnabled,boolean ownerStaged);
    private static native long[] nativeCompleteWorldUpdate(long gen,long tick);
    private static native long[] nativeRetireWorld(long gen,long tick);
    private static native long[] nativeClaimEvent18(long gen,long tick);
    private static native long[] nativeSyncAntiDebuffEnabled(
        long gen,long tick,boolean enabled);

    // R436.4: Forge's LaunchClassLoader may load a second bytecode copy of
    // this probe class. The -javaagent instance is actually owned by the
    // system ClassLoader; forward from the child copy rather than silently
    // running with its default-disabled static fields. Never forge a JNI
    // session in the LaunchClassLoader or use gameplay-mutating callbacks.
    private static void r436ForwardSystem(String method,Object minecraft) {
        if(!"1".equals(System.getenv("SLINKYWINKY_R436_PHASE_TEST")))
            return;
        try {
            Class<?> system=Class.forName(
                "dev.slinkywinky.forgegui.R435RunTickAgent",true,
                ClassLoader.getSystemClassLoader());
            if(system==R435RunTickAgent.class)
                throw new IllegalStateException(
                    "R436 system agent class was never admitted");
            Method callback=system.getMethod(method,Object.class);
            if(!r436ForwardedOnce) {
                r436ForwardedOnce=true;
                System.out.println("R436_SYSTEM_CLASSLOADER_PHASE_BRIDGE_ACTIVE");
            }
            callback.invoke(null,minecraft);
        } catch(ReflectiveOperationException denied) {
            throw new IllegalStateException(
                "R436 system-loaded JNI phase owner unavailable",
                denied.getCause()==null?denied:denied.getCause());
        }
    }

    private static void r436CheckThread(Object minecraft) {
        if(minecraft==null || Thread.currentThread()!=r436OwnerThread ||
           minecraft!=r436Client)
            throw new IllegalStateException("R436 foreign Minecraft tick owner");
        try {
            Method check=minecraft.getClass().getMethod(
                "isCallingFromMinecraftThread");
            if(!Boolean.TRUE.equals(check.invoke(minecraft)))
                throw new IllegalStateException("R436 not on Minecraft thread");
        } catch(ReflectiveOperationException wrong) {
            throw new IllegalStateException("R436 malformed Minecraft owner",wrong);
        }
    }
    private static Object r436CurrentWorld(Object minecraft) {
        try {
            Field field=minecraft.getClass().getField("theWorld");
            Object world=field.get(minecraft);
            if(world==null)
                throw new IllegalStateException("R436 null in-world update target");
            return world;
        }catch(ReflectiveOperationException wrong) {
            throw new IllegalStateException("R436 Minecraft world reflection refused",wrong);
        }
    }

    /**
     * R442: the already acknowledged title-screen GUI native owner
     * registers the initial E18 selection BEFORE world event dispatch.
     * This is still CI-only first-party instrumentation.
     */
    public static synchronized void stageAntiDebuffSelection(
            Object minecraft,boolean selected) {
        if(!r436Enabled) {
            if(!"1".equals(System.getenv("SLINKYWINKY_R438_NATIVE_FIELD_TEST")))
                throw new IllegalStateException("R442 preworld admission not enabled");
            try {
                Class<?> system=Class.forName(
                    "dev.slinkywinky.forgegui.R435RunTickAgent",true,
                    ClassLoader.getSystemClassLoader());
                if(system==R435RunTickAgent.class)
                    throw new IllegalStateException("R442 system agent absent");
                Method accepted=system.getMethod(
                    "stageAntiDebuffSelection",Object.class,Boolean.TYPE);
                accepted.invoke(null,minecraft,Boolean.valueOf(selected));
                return;
            }catch(ReflectiveOperationException rejected) {
                final Throwable cause=rejected.getCause();
                if(cause instanceof IllegalStateException)
                    throw (IllegalStateException)cause;
                throw new IllegalStateException(
                    "R442 preworld GUI owner forwarding denied",
                    cause==null?rejected:cause);
            }
        }
        if(!r438Enabled || minecraft==null || r436Closed || r436Inside ||
           r436World!=null || r442StagedEnabled!=null ||
           (r436OwnerThread!=null &&
               (Thread.currentThread()!=r436OwnerThread ||
                minecraft!=r436Client)))
            throw new IllegalStateException(
                "R442 duplicate or foreign preworld GUI selection");
        try {
            Method check=minecraft.getClass().getMethod(
                "isCallingFromMinecraftThread");
            Field world=minecraft.getClass().getField("theWorld");
            if(!Boolean.TRUE.equals(check.invoke(minecraft)) ||
               world.get(minecraft)!=null)
                throw new IllegalStateException(
                    "R442 source GUI selection was not on the title thread");
        }catch(ReflectiveOperationException rejected) {
            throw new IllegalStateException(
                "R442 unable to authenticate preworld Minecraft owner",
                rejected);
        }
        r436OwnerThread=Thread.currentThread();
        r436Client=minecraft;
        r442StagedEnabled=Boolean.valueOf(selected);
        r441NativeSelected=Boolean.valueOf(selected);
        System.out.println("R442_PREWORLD_GUI_SELECTION_STAGED_PASS enabled="+
            selected+" native_event18_initial="+selected+
            " original_callback=UNVERIFIED");
    }

    /** Called directly from the bytecode before the real invokevirtual. */
    public static synchronized void beforeWorldUpdate(Object minecraft) {
        if(!r436Enabled) {
            r436ForwardSystem("beforeWorldUpdate",minecraft);
            return;
        }
        if(r436Closed) {
            if(!r436SuppressionLogged) {
                r436SuppressionLogged=true;
                System.out.println("R436_AFTER_REVOKE_SUPPRESSED");
            }
            return;
        }
        if(r436OwnerThread==null) {
            r436OwnerThread=Thread.currentThread();
            r436Client=minecraft;
        }
        r436CheckThread(minecraft);
        if(r436Inside)throw new IllegalStateException("R436 nested world update");
        Object world=r436CurrentWorld(minecraft);
        if(r436World==null) {
            r436World=world;
            r436Generation=1L;
        }else if(world!=r436World) {
            // A new world must not inherit the previous JNI lease.
            throw new IllegalStateException("R436 unexpected unretired world transition");
        }
        if(r438Enabled && r442StagedEnabled==null)
            throw new IllegalStateException(
                "R442 missing GUI owner selection before event18");
        ++r436Tick;
        long[] pre=nativeBeginWorldUpdate(r436Generation,r436Tick,
            !r438Enabled || Boolean.TRUE.equals(r442StagedEnabled),
            r438Enabled && r442StagedEnabled!=null);
        if(pre==null || pre.length!=5 || pre[0]!=r436Generation ||
           pre[1]!=r436Tick || pre[2]!=16L || pre[3]!=17L ||
           pre[4]!=2L)
            throw new IllegalStateException("R436 native pre-event dispatch mismatch");
        r436Inside=true;
        System.out.println("R436_NATIVE_WORLD_PRE gen="+r436Generation+
                           " tick="+r436Tick+" events=16,17 callbacks=2");
    }

    /** Called directly after the real invokevirtual returns. */
    public static synchronized void afterWorldUpdate(Object minecraft) {
        if(!r436Enabled) {
            r436ForwardSystem("afterWorldUpdate",minecraft);
            return;
        }
        if(r436Closed)return;
        r436CheckThread(minecraft);
        if(!r436Inside || r436World!=r436CurrentWorld(minecraft))
            throw new IllegalStateException("R436 unpaired native world return");
        long[] post=nativeCompleteWorldUpdate(r436Generation,r436Tick);
        final long callbacks=r438Enabled &&
            Boolean.FALSE.equals(r441NativeSelected)?2L:3L;
        if(post==null || post.length!=8 || post[0]!=r436Generation ||
           post[1]!=r436Tick || post[2]!=1L || post[3]!=1L ||
           post[4]!=1L || post[5]!=0L || post[6]!=1L ||
           post[7]!=callbacks)
            throw new IllegalStateException("R436 native post-event dispatch mismatch");
        r436Inside=false;
        ++r436Completed;
        System.out.println("R436_NATIVE_WORLD_POST gen="+r436Generation+
                           " tick="+r436Tick+" events=18 skip13=1 callbacks="+callbacks);
    }


    /**
     * R437: first-party native EVENT 18 receipt from the real world update.
     * This is an extra source-age and owner gate for the isolated R416 port,
     * NOT a claim of the original Slinky event dispatcher.
     */
    public static synchronized long[] consumeEvent18ForWorld(Object minecraft) {
        if(!"true".equals(System.getenv("GITHUB_ACTIONS")) ||
           !Boolean.getBoolean("slinkywinky.r437Event18FieldGate") ||
           !"1".equals(System.getenv("SLINKYWINKY_R437_EVENT18_FIELD_TEST")))
            throw new IllegalStateException("R437 explicitly gated CI-only event receipt");
        if(!r436Enabled) {
            try {
                Class<?> system=Class.forName(
                    "dev.slinkywinky.forgegui.R435RunTickAgent",true,
                    ClassLoader.getSystemClassLoader());
                if(system==R435RunTickAgent.class)
                    throw new IllegalStateException(
                        "R437 system-native source session unavailable");
                Method accepted=system.getMethod(
                    "consumeEvent18ForWorld",Object.class);
                return (long[])accepted.invoke(null,minecraft);
            }catch(ReflectiveOperationException rejected) {
                final Throwable cause=rejected.getCause();
                // Preserve the actual replay/foreign-world denial across
                // Forge's child -> system Java agent reflection boundary.
                if(cause instanceof IllegalStateException)
                    throw (IllegalStateException)cause;
                throw new IllegalStateException(
                    "R437 cannot route to first-party native owner",
                    cause==null?rejected:cause);
            }
        }
        r436CheckThread(minecraft);
        if(r436Closed || r436Inside || r436Generation!=1 ||
           r436CurrentWorld(minecraft)!=r436World ||
           r436Tick<=0 || r436Completed<=0 ||
           r436Tick!=r436Completed ||
           (!r438Enabled && r437ConsumedEvent18Tick>=r436Tick))
            throw new IllegalStateException(
                "R437 native E18 missing, stale, replayed or foreign");
        long nativeClaimRecipient=-1L;
        if(r438Enabled) {
            final long[] nativeClaim=nativeClaimEvent18(r436Generation,r436Tick);
            if(nativeClaim==null || nativeClaim.length!=5 ||
               nativeClaim[0]!=r436Generation || nativeClaim[1]!=r436Tick ||
               nativeClaim[2]!=18L || nativeClaim[3]!=r436Completed ||
               nativeClaim[4]!=1L)
                throw new IllegalStateException("R439 Anti Debuff subscriber mismatch");
            nativeClaimRecipient=nativeClaim[4];
            System.out.println("R439_NATIVE_ANTI_DEBUFF_EVENT18_SUBSCRIBER_PASS gen="+
                r436Generation+" tick="+r436Tick+
                " recipient="+nativeClaim[4]+
                " original_callback=UNVERIFIED");
            System.out.println("R438_CXX_NATIVE_EVENT18_CLAIMED gen="+
                r436Generation+" tick="+r436Tick+
                " one_shot=true original_hook=UNVERIFIED");
        }
        r437ConsumedEvent18Tick=r436Tick; // consume before game field action
        System.out.println("R437_FIRST_PARTY_NATIVE_EVENT18_CONSUMED gen="+
                           r436Generation+" tick="+r436Tick+
                           " original_hook=UNVERIFIED");
        // R440: preserve the native EventReplay Anti Debuff recipient
        // in the actual field admission token. R437 legacy receipts
        // remain three words and cannot masquerade as R440 claims.
        return r438Enabled
            ? new long[]{r436Generation,r436Tick,18L,nativeClaimRecipient}
            : new long[]{r436Generation,r436Tick,18L};
    }

    /**
     * R441: GUI JNI module owner -> distinct first-party native event
     * dispatcher. The call site must obtain enabled from the acknowledged
     * R390 module state, not from its painted GUI state or a test constant.
     * The owner thread, world and completed native tick must all agree.
     */
    public static synchronized void syncAntiDebuffSelection(
            Object minecraft,boolean selected) {
        if(!r436Enabled) {
            if(!"1".equals(System.getenv("SLINKYWINKY_R438_NATIVE_FIELD_TEST")))
                throw new IllegalStateException("R441 native synchronization not enabled");
            try {
                Class<?> system=Class.forName(
                    "dev.slinkywinky.forgegui.R435RunTickAgent",true,
                    ClassLoader.getSystemClassLoader());
                if(system==R435RunTickAgent.class)
                    throw new IllegalStateException("R441 native owner unavailable");
                Method accepted=system.getMethod(
                    "syncAntiDebuffSelection",Object.class,Boolean.TYPE);
                accepted.invoke(null,minecraft,Boolean.valueOf(selected));
                return;
            }catch(ReflectiveOperationException rejected) {
                final Throwable cause=rejected.getCause();
                if(cause instanceof IllegalStateException)
                    throw (IllegalStateException)cause;
                throw new IllegalStateException(
                    "R441 cannot route GUI selection to native owner",
                    cause==null?rejected:cause);
            }
        }
        if(!r438Enabled)
            throw new IllegalStateException("R441 requires native claim acceptance");
        r436CheckThread(minecraft);
        if(r436Closed || r436Inside || r436Generation!=1 ||
           r436CurrentWorld(minecraft)!=r436World ||
           r436Tick<=0 || r436Completed!=r436Tick)
            throw new IllegalStateException(
                "R441 stale or foreign Minecraft selection owner");
        final long[] ack=nativeSyncAntiDebuffEnabled(
            r436Generation,r436Tick,selected);
        if(ack==null || ack.length!=4 ||
           ack[0]!=r436Generation || ack[1]!=r436Tick ||
           ack[2]!=(selected?1L:0L) ||
           ack[3]!=(selected?1L:0L))
            throw new IllegalStateException(
                "R441 JNI-native Anti Debuff selection mismatch");
        r441NativeSelected=Boolean.valueOf(selected);
        System.out.println("R441_NATIVE_GUI_SELECTION_SYNC_PASS gen="+
            r436Generation+" tick="+r436Tick+" enabled="+selected+
            " subscribers="+ack[3]+" original_owner=UNVERIFIED");
    }

    // Only the isolated R416 same-JNI-owner closing path is admitted here.
    // The test-native phase receiver is retired on the real Minecraft owner.
    public static synchronized void retireForWorld(Object minecraft) {
        if(!r436Enabled) {
            r436ForwardSystem("retireForWorld",minecraft);
            return;
        }
        r436CheckThread(minecraft);
        if(r436Closed || r436Inside || r436Generation!=1 ||
           r436CurrentWorld(minecraft)!=r436World || r436Completed<2)
            throw new IllegalStateException("R436 native world retirement gate");
        long[] result=nativeRetireWorld(r436Generation,r436Tick);
        if(result==null || result.length!=3 ||
           result[0]!=r436Generation || result[1]!=r436Tick ||
           result[2]!=r436Completed)
            throw new IllegalStateException("R436 native teardown receipt mismatch");
        r436Closed=true;
        r436World=null;
        r441NativeSelected=null;
        r442StagedEnabled=null;
        System.out.println("R436_NATIVE_WORLD_PHASE_RETIRED gen="+
                           r436Generation+" ticks="+r436Completed+
                           " native_owner=closed");
    }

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
        r436Enabled="1".equals(System.getenv("SLINKYWINKY_R436_PHASE_TEST")) &&
                    Boolean.getBoolean("slinkywinky.r436NativePhaseTest");
        r438Enabled=r436Enabled &&
                    "1".equals(System.getenv("SLINKYWINKY_R438_NATIVE_FIELD_TEST")) &&
                    Boolean.getBoolean("slinkywinky.r438NativeFieldTest");
        if(r436Enabled) {
            System.loadLibrary("slinkywinky_r436_phase");
            System.out.println("R436_CI_ONLY_NATIVE_PHASE_LIBRARY_LOADED");
        }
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
        final InsnList pre=marker("R435_WORLD_UPDATE_CALLSITE_PRE");
        if(r436Enabled)pre.add(boundary("beforeWorldUpdate"));
        method.instructions.insertBefore(call,pre);
        final InsnList post=new InsnList();
        if(r436Enabled)post.add(boundary("afterWorldUpdate"));
        post.add(marker("R435_WORLD_UPDATE_CALLSITE_POST"));
        method.instructions.insert(call,post);
        ClassWriter writer=new ClassWriter(ClassWriter.COMPUTE_MAXS);
        clazz.accept(writer);
        return writer.toByteArray();
    }
    private static InsnList boundary(String method) {
        final InsnList code=new InsnList();
        code.add(new VarInsnNode(ALOAD,0));
        code.add(new MethodInsnNode(INVOKESTATIC,
            "dev/slinkywinky/forgegui/R435RunTickAgent",
            method,"(Ljava/lang/Object;)V",false));
        return code;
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
