package dev.slinkywinky.instrument;

import java.lang.reflect.Method;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** R504 same compiled game-owner lifecycle callback, disposable JVM only. */
public final class R504OriginalGuiMountedTrialSmoke implements Opcodes {
    private static void require(boolean value,String what){
        if(!value)throw new AssertionError("R504 "+what);
    }
    private static byte[] ownedTickFixture(){
        ClassWriter w=new ClassWriter(0);
        w.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"r504Game",null,
                "java/lang/Object",null);
        MethodVisitor ctor=w.visitMethod(
            ACC_PUBLIC,"<init>","()V",null,null);
        ctor.visitCode();
        ctor.visitVarInsn(ALOAD,0);
        ctor.visitMethodInsn(INVOKESPECIAL,"java/lang/Object",
            "<init>","()V",false);
        ctor.visitInsn(RETURN);
        ctor.visitMaxs(1,1);
        ctor.visitEnd();
        MethodVisitor tick=w.visitMethod(
            ACC_PUBLIC,"tick","()V",null,null);
        tick.visitCode();
        tick.visitInsn(RETURN);
        tick.visitMaxs(0,1);
        tick.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }
    private static final class DisposableTickLoader extends ClassLoader {
        DisposableTickLoader(){super(R504OriginalGuiMountedTrialSmoke.class
            .getClassLoader());}
        Class<?> define(byte[] bytes) {
            return defineClass("r504Game",bytes,0,bytes.length);
        }
    }
    public static void main(String[] args)throws Exception {
        require(args.length==0,"No live Minecraft/JAR/native context");
        byte[] base=ownedTickFixture();
        byte[] weaved=OriginalVanillaGuiMountedTrial.fixtureWeave(base);
        require(weaved.length>base.length,
                "Owner tick callback weave not inserted");
        boolean duplicateDenied=false;
        try {OriginalVanillaGuiMountedTrial.fixtureWeave(weaved);}
        catch(IllegalArgumentException alreadyInstrumented){
            duplicateDenied=true;
        }
        require(duplicateDenied,
                "Already-woven source could be hooked a second time");
        Class<?> realTickType=new DisposableTickLoader().define(weaved);
        Object realTick=realTickType.newInstance();
        Method executeTick=realTickType.getMethod("tick");

        R469OriginalNoHurtCamPortSmoke.Fixture f=
            new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true,true);
        Class<?> gui=Class.forName("axu",true,f.loader);
        Class<?> type=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(gui,f.gameClass);
        OriginalVanillaGuiMountedTrial.fixtureBegin(f.gameClass,type);
        // Execute the ACTUAL ASM-injected method, not the Java callback
        // directly, to prove the test crosses the virtual game-tick ABI.
        executeTick.invoke(realTick);
        require(OriginalVanillaGuiMountedTrial.fixtureOpened() &&
                f.gui.get(f.game)!=null &&
                f.gui.get(f.game).getClass()==type,
                "Game owner first-party screen not opened");

        Object opened=f.gui.get(f.game);
        Method press=type.getMethod(
            "a",int.class,int.class,int.class);
        Method release=type.getMethod(
            "b",int.class,int.class,int.class);
        press.invoke(opened,8,10,0);
        release.invoke(opened,8,10,0);
        for(int i=0;i<6;i++)
            executeTick.invoke(realTick);
        require(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                f.gui.get(f.game)!=opened &&
                OriginalVanillaGuiMountedTrial.fixtureInputEvents()==2 &&
                OriginalVanillaGuiEventBridge.snapshot()==null,
                "Game owner failed to close screen and retire callbacks");
        System.out.println("R504_ORIGINAL_GUI_OWNER_FINITE_TRIAL_JAVA8_PASS "+
            "firstPartyOpened=1 ownerTicks=6 restoredScreen=1 "+
            "sourceInputCallbacks=2 actualWovenTick=1 duplicateWeave=denied "+
            "nativeRequests=0 attach=notPerformed");
    }
}
