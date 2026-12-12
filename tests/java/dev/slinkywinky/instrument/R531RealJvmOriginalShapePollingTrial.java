package dev.slinkywinky.instrument;

import java.lang.instrument.Instrumentation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;
import java.security.CodeSource;
import java.security.MessageDigest;
import java.security.ProtectionDomain;
import java.security.cert.Certificate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * R531: real disposable Java 8 VM executes source-shaped
 * ave.s() -> Mouse.next() -> axu.k() -> axu.a/b(III)V.
 *
 * Every class below is generated locally by ASM for this test.
 * It does not load Mojang's client or hook any hardware event.
 */
public final class R531RealJvmOriginalShapePollingTrial implements Opcodes {
    private static void require(boolean valid,String why) {
        if(!valid)throw new AssertionError("R531 "+why);
    }

    private static String hash(byte[] bytes)throws Exception {
        byte[] digest=MessageDigest.getInstance("SHA-256").digest(bytes);
        StringBuilder text=new StringBuilder(64);
        for(byte b:digest) {
            text.append(Character.forDigit((b>>>4)&15,16));
            text.append(Character.forDigit(b&15,16));
        }
        return text.toString();
    }

    /** Test-only source location. No such game JAR is opened or created. */
    private static final class FixtureLoader extends ClassLoader {
        final Map<String,byte[]> sources;
        final ProtectionDomain domain;

        FixtureLoader(Map<String,byte[]> sources)throws Exception {
            super(R531RealJvmOriginalShapePollingTrial.class.getClassLoader());
            this.sources=sources;
            domain=new ProtectionDomain(new CodeSource(
                new URL("file:/R531-disposable-generated-not-minecraft.jar"),
                (Certificate[])null),null,this,null);
        }
        @Override protected Class<?> loadClass(String name,boolean resolve)
                throws ClassNotFoundException {
            if(!sources.containsKey(name))return super.loadClass(name,resolve);
            synchronized(getClassLoadingLock(name)) {
                Class<?> type=findLoadedClass(name);
                if(type==null) {
                    byte[] data=sources.get(name);
                    type=defineClass(name,data,0,data.length,domain);
                }
                if(resolve)resolveClass(type);
                return type;
            }
        }
    }

    private static void constructor(ClassWriter writer,String owner) {
        MethodVisitor method=writer.visitMethod(
            ACC_PUBLIC,"<init>","()V",null,null);
        method.visitCode();
        method.visitVarInsn(ALOAD,0);
        method.visitMethodInsn(INVOKESPECIAL,"java/lang/Object",
            "<init>","()V",false);
        method.visitInsn(RETURN);
        method.visitMaxs(1,1);
        method.visitEnd();
    }

    private static byte[] mouse() {
        ClassWriter writer=new ClassWriter(0);
        String owner="org/lwjgl/input/Mouse";
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,owner,null,
            "java/lang/Object",null);
        for(String field:new String[]{"event","down"}) {
            writer.visitField(ACC_PUBLIC|ACC_STATIC,
                field,"Z",null,null).visitEnd();
        }
        writer.visitField(ACC_PUBLIC|ACC_STATIC,
            "polls","I",null,null).visitEnd();

        MethodVisitor method=writer.visitMethod(
            ACC_PUBLIC|ACC_STATIC,"next","()Z",null,null);
        method.visitCode();
        method.visitFieldInsn(GETSTATIC,owner,"polls","I");
        method.visitInsn(ICONST_1);
        method.visitInsn(IADD);
        method.visitFieldInsn(PUTSTATIC,owner,"polls","I");
        method.visitFieldInsn(GETSTATIC,owner,"event","Z");
        method.visitInsn(IRETURN);
        method.visitMaxs(2,0);
        method.visitEnd();

        for(String name:new String[]{
                "getEventButton","getEventX","getEventY",
                "getEventButtonState"}) {
            String desc="getEventButtonState".equals(name)?"()Z":"()I";
            method=writer.visitMethod(
                ACC_PUBLIC|ACC_STATIC,name,desc,null,null);
            method.visitCode();
            if("getEventButtonState".equals(name)) {
                method.visitFieldInsn(GETSTATIC,owner,"down","Z");
            } else {
                int value="getEventButton".equals(name)?1:
                    "getEventX".equals(name)?7:9;
                method.visitIntInsn(BIPUSH,value);
            }
            method.visitInsn(IRETURN);
            method.visitMaxs(1,0);
            method.visitEnd();
        }
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static byte[] screen(boolean changed) {
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"axu",null,
            "java/lang/Object",null);
        constructor(writer,"axu");
        for(String field:new String[]{"presses","releases"}) {
            writer.visitField(ACC_PUBLIC|ACC_STATIC,
                field,"I",null,null).visitEnd();
        }
        for(String name:new String[]{"a","b"}) {
            MethodVisitor method=writer.visitMethod(
                ACC_PUBLIC,name,"(III)V",null,null);
            method.visitCode();
            String field="a".equals(name)?"presses":"releases";
            method.visitFieldInsn(GETSTATIC,"axu",field,"I");
            method.visitInsn(ICONST_1);
            method.visitInsn(IADD);
            method.visitFieldInsn(PUTSTATIC,"axu",field,"I");
            method.visitInsn(RETURN);
            method.visitMaxs(2,4);
            method.visitEnd();
        }

        // Real source-shaped handler: read event button, position,
        // state and perform one vanilla-style press/release callback.
        MethodVisitor method=writer.visitMethod(
            ACC_PUBLIC,"k","()V",null,null);
        method.visitCode();
        String mouseOwner="org/lwjgl/input/Mouse";
        String[] names={"getEventButton","getEventX","getEventY"};
        for(int i=0;i<names.length;i++) {
            method.visitMethodInsn(INVOKESTATIC,mouseOwner,
                names[i],"()I",false);
            method.visitVarInsn(ISTORE,i+1);
        }
        method.visitMethodInsn(INVOKESTATIC,mouseOwner,
            "getEventButtonState","()Z",false);
        Label release=new Label(),done=new Label();
        method.visitJumpInsn(IFEQ,release);
        callback(method,"a");
        method.visitJumpInsn(GOTO,done);
        method.visitLabel(release);
        method.visitFrame(F_APPEND,3,
            new Object[]{INTEGER,INTEGER,INTEGER},0,null);
        callback(method,"b");
        method.visitLabel(done);
        method.visitFrame(F_SAME,0,null,0,null);
        if(changed)method.visitInsn(NOP);
        method.visitInsn(RETURN);
        method.visitMaxs(4,4);
        method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static void callback(MethodVisitor method,String name) {
        method.visitVarInsn(ALOAD,0);
        method.visitVarInsn(ILOAD,2); // event X
        method.visitVarInsn(ILOAD,3); // event Y
        method.visitVarInsn(ILOAD,1); // event button
        method.visitMethodInsn(INVOKEVIRTUAL,"axu",name,
            "(III)V",false);
    }

    private static byte[] game(boolean changed) {
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"ave",null,
            "java/lang/Object",null);
        writer.visitField(ACC_PUBLIC,"m","Laxu;",null,null).visitEnd();

        MethodVisitor method=writer.visitMethod(
            ACC_PUBLIC,"<init>","()V",null,null);
        method.visitCode();
        method.visitVarInsn(ALOAD,0);
        method.visitMethodInsn(INVOKESPECIAL,"java/lang/Object",
            "<init>","()V",false);
        method.visitVarInsn(ALOAD,0);
        method.visitTypeInsn(NEW,"axu");
        method.visitInsn(DUP);
        method.visitMethodInsn(INVOKESPECIAL,"axu","<init>","()V",false);
        method.visitFieldInsn(PUTFIELD,"ave","m","Laxu;");
        method.visitInsn(RETURN);
        method.visitMaxs(3,1);
        method.visitEnd();

        method=writer.visitMethod(ACC_PUBLIC,"s","()V",null,null);
        method.visitCode();
        method.visitMethodInsn(INVOKESTATIC,
            "org/lwjgl/input/Mouse","next","()Z",false);
        Label done=new Label();
        method.visitJumpInsn(IFEQ,done);
        method.visitVarInsn(ALOAD,0);
        method.visitFieldInsn(GETFIELD,"ave","m","Laxu;");
        method.visitMethodInsn(INVOKEVIRTUAL,"axu","k","()V",false);
        method.visitLabel(done);
        method.visitFrame(F_SAME,0,null,0,null);
        if(changed)method.visitInsn(NOP);
        method.visitInsn(RETURN);
        method.visitMaxs(1,1);
        method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static void expectMismatch(byte[] gameSource,
            byte[] vmGame,byte[] guiSource,byte[] vmGui)
            throws Exception {
        boolean refused=false;
        try {
            OriginalMouseLoadedPollingPreflight.validatePair(
                gameSource,vmGame,guiSource,vmGui,
                hash(gameSource),hash(guiSource));
        }catch(IllegalStateException right){refused=true;}
        require(refused,
            "modified VM bytecode was accepted with pristine resource");
    }

    public static void main(String[] args)throws Exception {
        require(args.length==0 &&
            "1".equals(System.getenv("SLINKYWINKY_R530_DISPOSABLE_FIXTURE")) &&
            "1".equals(System.getenv("SLINKYWINKY_R531_DISPOSABLE_FIXTURE")) &&
            R531RealJvmOriginalShapePollingTrial.class.getName().equals(
                System.getProperty("sun.java.command")),
            "standalone source-shaped Java8 fixture opt-in absent");

        // Source-shaped bytecode is generated entirely in this process.
        final Map<String,byte[]> raw=new LinkedHashMap<String,byte[]>();
        raw.put("org.lwjgl.input.Mouse",mouse());
        raw.put("axu",screen(false));
        raw.put("ave",game(false));
        final FixtureLoader loader=new FixtureLoader(raw);
        final Class<?> game=loader.loadClass("ave");
        final Class<?> gui=loader.loadClass("axu");
        final Class<?> mouse=loader.loadClass("org.lwjgl.input.Mouse");
        require(game.getClassLoader()==gui.getClassLoader() &&
                mouse.getClassLoader()==gui.getClassLoader(),
                "disposable source owners do not share isolated loader");
        final Instrumentation inst=
            R530ActualJvmPremainAgent.instrumentation();
        require(inst.isRetransformClassesSupported() &&
                inst.isModifiableClass(game) &&
                inst.isModifiableClass(gui),
                "real Java8 instrumentation cannot read generated owners");

        final OriginalMouseAdmissionSessionFence.Session session=
            OriginalMouseAdmissionSessionFence.begin(inst,game,gui);
        final byte[][] vm=OriginalMousePassiveCapture.capture(inst,game,gui);
        session.afterCapture(inst);
        OriginalMouseLoadedPollingPreflight.validatePair(
            raw.get("ave"),vm[0],raw.get("axu"),vm[1],
            hash(raw.get("ave")),hash(raw.get("axu")));
        session.afterValidation(inst);
        require(session.verifiedReadOnly(),
                "real-JVM source-shaped polling owner session refused");
        System.out.println(
            "R531_REAL_JAVA8_ORIGINAL_SHAPED_MOUSE_SOURCE_VM_PASS "+
            "owner=ave.s()V poll=Mouse.next()Z handler=axu.k()V "+
            "shape=equivalent observerRemoved=1");
        System.out.flush();

        // Execute actual bytecode in the real JVM. This is purely a
        // synthetic Mouse stub, NOT a hardware event or live game.
        final Field queued=mouse.getField("event");
        final Field down=mouse.getField("down");
        final Field polls=mouse.getField("polls");
        final Field presses=gui.getField("presses");
        final Field releases=gui.getField("releases");
        final Object gameInstance=game.newInstance();
        final Method tick=game.getMethod("s");
        queued.setBoolean(null,true);
        down.setBoolean(null,true);
        tick.invoke(gameInstance);
        require(presses.getInt(null)==1 &&
                releases.getInt(null)==0 && polls.getInt(null)==1,
                "original-shaped synthetic press did not dispatch");
        queued.setBoolean(null,false);
        tick.invoke(gameInstance);
        require(presses.getInt(null)==1 &&
                releases.getInt(null)==0 && polls.getInt(null)==2,
                "Mouse.next=false incorrectly reached axu.k()");
        queued.setBoolean(null,true);
        down.setBoolean(null,false);
        tick.invoke(gameInstance);
        require(presses.getInt(null)==1 &&
                releases.getInt(null)==1 && polls.getInt(null)==3,
                "original-shaped synthetic release not dispatched");
        System.out.println(
            "R531_REAL_JAVA8_ORIGINAL_SHAPED_MOUSE_BRANCH_PASS "+
            "syntheticPress=1 noEventIgnored=1 syntheticRelease=1");
        System.out.flush();

        // Synthetic changed execution bytecode cannot be admitted
        // against the identical source bytes. No JVM class is changed.
        expectMismatch(raw.get("ave"),game(true),
            raw.get("axu"),vm[1]);
        expectMismatch(raw.get("ave"),vm[0],
            raw.get("axu"),screen(true));
        require(presses.getInt(null)==1 && releases.getInt(null)==1,
                "negative source proof unexpectedly executed original GUI");
        System.out.println(
            "R531_REAL_JAVA8_SOURCE_SHAPE_TAMPER_DENIED_PASS "+
            "game=denied gui=denied classMutations=0");
        System.out.println(
            "R531_DISPOSABLE_JVM_NO_MOJANG_NO_HARDWARE_NO_SPRINT_PASS");
        System.out.flush();
    }
    private R531RealJvmOriginalShapePollingTrial(){}
}
