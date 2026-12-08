package dev.slinkywinky.instrument;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.MessageDigest;
import java.security.ProtectionDomain;
import java.util.concurrent.atomic.AtomicInteger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * R527: opt-in PASSIVE runtime-bound original Minecraft 1.8.9
 * LWJGL Mouse polling / first-party GuiScreen class admission.
 *
 * The exact source hashes were independently accepted by R526's
 * pinned-original-JAR static CFG test. A passive retransformation
 * checks that the classes currently executing in the JVM are
 * semantically equivalent to those source classfiles.
 *
 * DOES NOT attest hardware input, poll an event, install an input
 * hook, change any original classes, or authorize native gameplay.
 */
public final class OriginalMouseLoadedPollingPreflight implements Opcodes {
    private static final String AVE_HASH=
        "430a17aa1911bcd0251aa4dcecb013b6c5b251bb5d0122c7305de0e36dc33e82";
    private static final String AXU_HASH=RendererLivePreflight.AXU_SHA;
    private static final int CAP=1000000;

    private static void require(boolean good,String message) {
        if(!good)throw new IllegalStateException("R527 "+message);
    }

    private static String sha256(byte[] input)throws Exception {
        byte[] digest=MessageDigest.getInstance("SHA-256").digest(input);
        StringBuilder text=new StringBuilder(64);
        for(byte b:digest) {
            text.append(Character.forDigit((b>>>4)&15,16));
            text.append(Character.forDigit(b&15,16));
        }
        return text.toString();
    }

    private static byte[] readSource(Class<?> owner)throws Exception {
        final String name="/"+owner.getName().replace('.','/')+".class";
        try(InputStream stream=owner.getResourceAsStream(name)) {
            require(stream!=null,"missing loaded-original source resource");
            ByteArrayOutputStream copy=new ByteArrayOutputStream();
            byte[] buffer=new byte[8192];
            int count;
            while((count=stream.read(buffer))!=-1) {
                require(copy.size()+count<=CAP,"oversized original resource");
                copy.write(buffer,0,count);
            }
            return copy.toByteArray();
        }
    }

    /**
     * Pure proof of exact R526 source-shaped invocation sites and R90
     * source-to-execution bytecode equivalence. Fixture tests may supply
     * synthetic expected hashes; the LIVE entrypoint passes only fixed
     * production Mojang hashes.
     *
     * The branch semantics are already independently checked by R526
     * against these exact pinned source hashes; this check does NOT
     * infer physical input from the JVM callback shape.
     */
    static void validatePair(byte[] sourceAve,byte[] loadedAve,
            byte[] sourceAxu,byte[] loadedAxu,
            String expectedAveSha,String expectedAxuSha)throws Exception {
        require(sourceAve!=null && sourceAxu!=null &&
                loadedAve!=null && loadedAxu!=null &&
                sourceAve.length>=32 && sourceAxu.length>=32 &&
                sourceAve.length<=CAP && sourceAxu.length<=CAP,
                "original source classes absent");
        require(expectedAveSha!=null && expectedAxuSha!=null &&
                expectedAveSha.equals(sha256(sourceAve)) &&
                expectedAxuSha.equals(sha256(sourceAxu)),
                "original class source fingerprint mismatch");

        final int[] tick={0,0,0};
        final ClassReader game=new ClassReader(sourceAve);
        require("ave".equals(game.getClassName()),
                "original input owner is not ave");
        game.accept(new ClassVisitor(ASM5) {
            @Override public MethodVisitor visitMethod(int flags,
                    String name,String desc,String sig,String[] ex) {
                if(!"s".equals(name)||!"()V".equals(desc))return null;
                require((flags&(ACC_STATIC|ACC_ABSTRACT|ACC_NATIVE))==0,
                    "original input tick not concrete instance method");
                ++tick[0];
                return new MethodVisitor(ASM5) {
                    @Override public void visitMethodInsn(int op,
                            String owner,String method,String desc,
                            boolean itf) {
                        if(op==INVOKESTATIC && !itf &&
                           "org/lwjgl/input/Mouse".equals(owner) &&
                           "next".equals(method) && "()Z".equals(desc))
                            ++tick[1];
                        if(op==INVOKEVIRTUAL && !itf &&
                           "axu".equals(owner) &&
                           "k".equals(method) && "()V".equals(desc))
                            ++tick[2];
                    }
                };
            }
        },ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        require(tick[0]==1 && tick[1]==1 && tick[2]==1,
                "original game polling and GUI callsite changed");

        final int[] handler={0,0,0,0,0,0,0};
        final ClassReader gui=new ClassReader(sourceAxu);
        require("axu".equals(gui.getClassName()),
                "loaded GUI owner is not original axu");
        gui.accept(new ClassVisitor(ASM5) {
            @Override public MethodVisitor visitMethod(int flags,
                    String name,String desc,String sig,String[] ex) {
                if(!"k".equals(name)||!"()V".equals(desc))return null;
                require((flags&(ACC_STATIC|ACC_ABSTRACT|ACC_NATIVE))==0,
                    "original mouse handler not concrete instance method");
                ++handler[0];
                return new MethodVisitor(ASM5) {
                    @Override public void visitMethodInsn(int op,
                            String owner,String method,String desc,
                            boolean itf) {
                        if(op==INVOKESTATIC && !itf &&
                           "org/lwjgl/input/Mouse".equals(owner)) {
                            if("getEventButton".equals(method) &&
                               "()I".equals(desc))++handler[1];
                            if("getEventButtonState".equals(method) &&
                               "()Z".equals(desc))++handler[2];
                            if("getEventX".equals(method) &&
                               "()I".equals(desc))++handler[3];
                            if("getEventY".equals(method) &&
                               "()I".equals(desc))++handler[4];
                        }
                        if(op==INVOKEVIRTUAL && !itf &&
                           "axu".equals(owner) && "(III)V".equals(desc)) {
                            if("a".equals(method))++handler[5];
                            if("b".equals(method))++handler[6];
                        }
                    }
                };
            }
        },ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        for(int count:handler)require(count==1,
            "original mouse event fields or callbacks changed");

        // A modified runtime method may preserve the original resource
        // hash. R90 compares NORMALIZED executed bytecode as well.
        RendererLivePreflight.checkEquivalentClassBytes(
            sourceAve,loadedAve,expectedAveSha);
        RendererLivePreflight.checkEquivalentClassBytes(
            sourceAxu,loadedAxu,expectedAxuSha);
    }

    /**
     * No GUI is opened, no event is read, and no bytecode is returned
     * by the passive transformer. This mode is separate from R504.
     */
    public static void run(Instrumentation instrumentation)throws Exception {
        require(instrumentation!=null &&
                instrumentation.isRetransformClassesSupported(),
                "passive original JVM retransformation unsupported");
        // R502 first admits pinned ave, bfk and axu; this R527 mode
        // never relaxes the existing source, loader or bridge gates.
        final Class<?> gui=
            OriginalGuiLoadedClassPreflight.admitGui(instrumentation);
        final ClassLoader loader=gui.getClassLoader();
        require(loader!=null,"original classloader missing");
        final Class<?> game=Class.forName("ave",false,loader);
        require(game.getClassLoader()==loader &&
                instrumentation.isModifiableClass(game) &&
                instrumentation.isModifiableClass(gui),
                "mouse input owners not loaded/modifiable together");
        int foundAve=0,foundAxu=0;
        for(Class<?> type:instrumentation.getAllLoadedClasses()) {
            if("ave".equals(type.getName())) {
                require(type==game,"another original ave class loaded");
                ++foundAve;
            }
            if("axu".equals(type.getName())) {
                require(type==gui,"another original axu class loaded");
                ++foundAxu;
            }
        }
        require(foundAve==1 && foundAxu==1,
                "original input class identity not unique");
        final byte[] sourceAve=readSource(game),sourceAxu=readSource(gui);
        final String jarAve=sourceAve==null?"":sha256(sourceAve);
        final String jarAxu=sourceAxu==null?"":sha256(sourceAxu);
        require(AVE_HASH.equals(jarAve) && AXU_HASH.equals(jarAxu),
                "loaded-source JAR is not exact pinned Mojang input");
        final byte[][] execution=new byte[2][];
        final AtomicInteger gameSeen=new AtomicInteger();
        final AtomicInteger guiSeen=new AtomicInteger();
        final ClassFileTransformer observer=new ClassFileTransformer() {
            @Override public byte[] transform(ClassLoader owner,String name,
                    Class<?> type,ProtectionDomain domain,byte[] raw) {
                if(owner!=loader || raw==null)return null;
                if(type==game) {
                    execution[0]=raw.clone();
                    gameSeen.incrementAndGet();
                } else if(type==gui) {
                    execution[1]=raw.clone();
                    guiSeen.incrementAndGet();
                }
                return null;
            }
        };
        try {
            instrumentation.addTransformer(observer,true);
        } catch(Throwable failure) {
            throw new RendererLivePreflight.InspectorRemovalUncertain(
                "R527 passive observer registration uncertain",failure);
        }
        try {
            instrumentation.retransformClasses(game,gui);
        } finally {
            final boolean removed;
            try {removed=instrumentation.removeTransformer(observer);}
            catch(Throwable failure) {
                throw new RendererLivePreflight.InspectorRemovalUncertain(
                    "R527 passive observer removal unconfirmed",failure);
            }
            if(!removed)
                throw new RendererLivePreflight.InspectorRemovalUncertain(
                    "R527 passive observer may remain registered");
        }
        require(gameSeen.get()==1 && guiSeen.get()==1,
                "runtime mouse input owners not captured once each");
        RendererLivePreflight.checkPinnedRuntimeInput(game,execution[0]);
        RendererLivePreflight.checkPinnedRuntimeGuiScreen(gui,execution[1]);
        validatePair(sourceAve,execution[0],sourceAxu,execution[1],
                     AVE_HASH,AXU_HASH);
        System.out.println(
            "R527_LOADED_ORIGINAL_189_MOUSE_POLL_CHAIN_PASS "+
            "owner=ave.s()V poll=Mouse.next()Z handler=axu.k()V "+
            "loader=exact originalCodeShape=equivalent classes=2 "+
            "observerRemoved=1 physicalInput=unverified gameActions=0");
        System.out.flush();
    }
    private OriginalMouseLoadedPollingPreflight(){}
}
