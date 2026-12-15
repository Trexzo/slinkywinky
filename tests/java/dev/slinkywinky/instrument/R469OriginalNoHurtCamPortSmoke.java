package dev.slinkywinky.instrument;

import dev.slinkywinky.NoHurtCamFieldActions;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Disposable, Java 8 bytecode-generated original-name fixture. NO Minecraft. */
public final class R469OriginalNoHurtCamPortSmoke implements Opcodes {
    private static void require(boolean valid,String message){
        if(!valid)throw new AssertionError(message);
    }

    static final class IsolatedSource extends ClassLoader {
        final Map<String,byte[]> classes;
        IsolatedSource(Map<String,byte[]> classes){
            super(R469OriginalNoHurtCamPortSmoke.class.getClassLoader());
            this.classes=classes;
        }
        @Override protected synchronized Class<?> loadClass(
                String name,boolean resolve)throws ClassNotFoundException{
            if(classes.containsKey(name)){
                Class<?> c=findLoadedClass(name);
                if(c==null){
                    byte[] bytes=classes.get(name);
                    c=defineClass(name,bytes,0,bytes.length);
                }
                if(resolve)resolveClass(c);
                return c;
            }
            return super.loadClass(name,resolve);
        }
    }

    private static void constructor(ClassWriter writer,String parent){
        MethodVisitor v=writer.visitMethod(ACC_PUBLIC,"<init>","()V",null,null);
        v.visitCode();
        v.visitVarInsn(ALOAD,0);
        v.visitMethodInsn(INVOKESPECIAL,parent,"<init>","()V",false);
        v.visitInsn(RETURN);
        v.visitMaxs(1,1);
        v.visitEnd();
    }
    private static byte[] simple(String name,String parent){
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,name,null,parent,null);
        constructor(writer,parent);
        writer.visitEnd();
        return writer.toByteArray();
    }
    // R520: SHA-mapped original EntityPlayer wn.bS()Z returns
    // whether its original itemInUse field wn.g:Lzx; is non-null.
    // These synthetic test bytes are NEVER bundled as Minecraft.
    private static byte[] originalEntityPlayer(){
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"wn",null,"pr",null);
        writer.visitField(ACC_PRIVATE,"g","Lzx;",null,null).visitEnd();
        constructor(writer,"pr");
        MethodVisitor method=writer.visitMethod(
            ACC_PUBLIC,"bS","()Z",null,null);
        method.visitCode();
        method.visitVarInsn(ALOAD,0);
        method.visitFieldInsn(GETFIELD,"wn","g","Lzx;");
        org.objectweb.asm.Label notUsing=new org.objectweb.asm.Label();
        method.visitJumpInsn(IFNULL,notUsing);
        method.visitInsn(ICONST_1);
        method.visitInsn(IRETURN);
        method.visitLabel(notUsing);
        method.visitFrame(F_SAME,0,null,0,null);
        method.visitInsn(ICONST_0);
        method.visitInsn(IRETURN);
        method.visitMaxs(1,1);
        method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
    // R519: fake settings/key binding only; no physical key presses.
    private static byte[] keyBinding(){
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"avb",null,
            "java/lang/Object",null);
        writer.visitField(ACC_PRIVATE,"h","Z",null,null).visitEnd();
        writer.visitField(ACC_PRIVATE,"d","Ljava/lang/String;",null,null).visitEnd();
        constructor(writer,"java/lang/Object");
        writer.visitEnd();
        return writer.toByteArray();
    }
    private static byte[] gameSettings(){
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"avh",null,
            "java/lang/Object",null);
        writer.visitField(ACC_PUBLIC,"ae","Lavb;",null,null).visitEnd();
        constructor(writer,"java/lang/Object");
        writer.visitEnd();
        return writer.toByteArray();
    }
    // R518: disposable original-name input fields. This is NOT a
    // Mojang class file; actual source ABI is checked independently.
    private static byte[] movementInput(){
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"beu",null,
            "java/lang/Object",null);
        writer.visitField(ACC_PUBLIC,"a","F",null,null).visitEnd();
        writer.visitField(ACC_PUBLIC,"b","F",null,null).visitEnd();
        constructor(writer,"java/lang/Object");
        writer.visitEnd();
        return writer.toByteArray();
    }
    private static byte[] playerWithMovement(){
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"bew",null,"bet",null);
        writer.visitField(ACC_PUBLIC,"b","Lbeu;",null,null).visitEnd();
        MethodVisitor init=writer.visitMethod(
            ACC_PUBLIC,"<init>","()V",null,null);
        init.visitCode();
        init.visitVarInsn(ALOAD,0);
        init.visitMethodInsn(INVOKESPECIAL,"bet","<init>","()V",false);
        init.visitVarInsn(ALOAD,0);
        init.visitTypeInsn(NEW,"beu");
        init.visitInsn(DUP);
        init.visitMethodInsn(INVOKESPECIAL,"beu","<init>","()V",false);
        init.visitFieldInsn(PUTFIELD,"bew","b","Lbeu;");
        init.visitInsn(RETURN);
        init.visitMaxs(3,1);
        init.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
    private static byte[] living(boolean wrongType,boolean omit){
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"pr",null,"pk",null);
        if(!omit)writer.visitField(ACC_PUBLIC,"av",wrongType?"J":"I",null,null).visitEnd();
        constructor(writer,"pk");
        writer.visitEnd();
        return writer.toByteArray();
    }
    // R470 disposable bfk.a and ave.av call chain, never shipped in agent.
    private static byte[] renderer(){
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"bfk",null,"java/lang/Object",null);
        constructor(writer,"java/lang/Object");
        MethodVisitor frame=writer.visitMethod(ACC_PUBLIC,"a","(FJ)V",null,null);
        frame.visitCode();
        // R472: catch-all MUST include onEntry: its callback could write
        // the sentinel successfully and then throw before vanilla executes.
        org.objectweb.asm.Label begin=new org.objectweb.asm.Label();
        org.objectweb.asm.Label finish=new org.objectweb.asm.Label();
        org.objectweb.asm.Label handler=new org.objectweb.asm.Label();
        frame.visitLabel(begin);
        frame.visitMethodInsn(INVOKESTATIC,
            "dev/slinkywinky/instrument/R470OriginalNoHurtCamRenderTransactionSmoke",
            "onEntry","()V",false);
        // R471/R472: both entry, body and onExit are inside one JVM
        // exception region; preserve the SAME original Throwable.
        // Production renderer weaving is separately SHA-pinned.
        frame.visitMethodInsn(INVOKESTATIC,
            "dev/slinkywinky/instrument/R470OriginalNoHurtCamRenderTransactionSmoke",
            "onDuringFrame","()V",false);
        frame.visitMethodInsn(INVOKESTATIC,
            "dev/slinkywinky/instrument/R470OriginalNoHurtCamRenderTransactionSmoke",
            "onExit","()V",false);
        frame.visitInsn(RETURN);
        frame.visitLabel(finish);
        frame.visitTryCatchBlock(begin,finish,handler,null);
        frame.visitLabel(handler);
        frame.visitFrame(F_FULL,3,
            new Object[]{"bfk",FLOAT,LONG},1,
            new Object[]{"java/lang/Throwable"});
        frame.visitInsn(DUP);
        frame.visitMethodInsn(INVOKESTATIC,
            "dev/slinkywinky/instrument/R470OriginalNoHurtCamRenderTransactionSmoke",
            "onExceptional","(Ljava/lang/Throwable;)V",false);
        frame.visitInsn(ATHROW);
        frame.visitMaxs(3,4);
        frame.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
    // R474: executable test surface BEFORE installing the new source weaver.
    // The injected bfk callbacks are added by the SAME ASM implementation
    // audited against the pinned original Mojang bfk.class in R473.
    private static byte[] plainRenderer(){
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"bfk",null,"java/lang/Object",null);
        constructor(writer,"java/lang/Object");
        MethodVisitor frame=writer.visitMethod(ACC_PUBLIC,"a","(FJ)V",null,null);
        frame.visitCode();
        frame.visitMethodInsn(INVOKESTATIC,
            "dev/slinkywinky/instrument/R474OriginalRendererWeaveSmoke",
            "duringFrame","()V",false);
        frame.visitInsn(RETURN);
        frame.visitMaxs(0,4);
        frame.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
    // R492: disposable original-name GuiScreen with three real virtual
    // callbacks. Each increments a field so the subclass must invoke the
    // original super method for our test to pass.
    private static byte[] guiScreen(boolean originalAbstractBase) {
        ClassWriter writer=new ClassWriter(0);
        // R504.5: Mojang 1.8.9 axu is public ABSTRACT (0x0421),
        // with zero abstract methods. Retain the old concrete shape for
        // earlier R469-R499 fixtures that instantiate vanilla axu.
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER|
            (originalAbstractBase?ACC_ABSTRACT:0),"axu",null,
            "java/lang/Object",null);
        writer.visitField(ACC_PUBLIC,"r492OriginalCalls","I",null,null).visitEnd();
        // R508: exact original-name GuiScreen scaled width/height fields.
        // Fixture-only initialization stands in for vanilla GUI layout.
        writer.visitField(ACC_PUBLIC,"l","I",null,null).visitEnd();
        writer.visitField(ACC_PUBLIC,"m","I",null,null).visitEnd();
        MethodVisitor init=writer.visitMethod(
            ACC_PUBLIC,"<init>","()V",null,null);
        init.visitCode();
        init.visitVarInsn(ALOAD,0);
        init.visitMethodInsn(INVOKESPECIAL,"java/lang/Object",
            "<init>","()V",false);
        init.visitVarInsn(ALOAD,0);
        init.visitIntInsn(SIPUSH,854);
        init.visitFieldInsn(PUTFIELD,"axu","l","I");
        init.visitVarInsn(ALOAD,0);
        init.visitIntInsn(SIPUSH,480);
        init.visitFieldInsn(PUTFIELD,"axu","m","I");
        init.visitInsn(RETURN);
        init.visitMaxs(2,1);
        init.visitEnd();
        for(String[] entry:new String[][]{
            {"a","(IIF)V"},{"b","(III)V"},{"c","(CI)V"},
            {"a","(III)V"},{"a","(CI)V"}}) {
            MethodVisitor method=writer.visitMethod(
                ACC_PUBLIC,entry[0],entry[1],null,null);
            method.visitCode();
            method.visitVarInsn(ALOAD,0);
            method.visitInsn(DUP);
            method.visitFieldInsn(GETFIELD,"axu","r492OriginalCalls","I");
            method.visitInsn(ICONST_1);
            method.visitInsn(IADD);
            method.visitFieldInsn(PUTFIELD,"axu","r492OriginalCalls","I");
            method.visitInsn(RETURN);
            method.visitMaxs(3,"(IIF)V".equals(entry[1])?4:
                "(III)V".equals(entry[1])?4:3);
            method.visitEnd();
        }
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static byte[] minecraft(){
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"ave",null,"java/lang/Object",null);
        writer.visitField(ACC_PUBLIC|ACC_STATIC,"INSTANCE","Lave;",null,null).visitEnd();
        writer.visitField(ACC_PUBLIC,"f","Ljava/lang/Object;",null,null).visitEnd();
        writer.visitField(ACC_PUBLIC,"h","Lbew;",null,null).visitEnd();
        writer.visitField(ACC_PUBLIC,"t","Lavh;",null,null).visitEnd();
        // Exact vanilla 1.8.9 GuiScreen presence source, used only
        // in an isolated generated JVM fixture during R481 tests.
        writer.visitField(ACC_PUBLIC,"m","Laxu;",null,null).visitEnd();
        // Disposable-only failure injection to check close retry. This
        // is not a real vanilla field or a production client capability.
        writer.visitField(ACC_PUBLIC,"r489BlockClose","Z",null,null).visitEnd();
        constructor(writer,"java/lang/Object");
        // R489: executable, source-shaped a(Laxu;)V, including a simulated
        // disconnected-main-menu fallback. Generated fixture ONLY.
        MethodVisitor screen=writer.visitMethod(ACC_PUBLIC,"a","(Laxu;)V",null,null);
        screen.visitCode();
        org.objectweb.asm.Label assign=new org.objectweb.asm.Label();
        org.objectweb.asm.Label checkWorld=new org.objectweb.asm.Label();
        // A non-null requested screen always becomes the current one.
        screen.visitVarInsn(ALOAD,1);
        screen.visitJumpInsn(IFNONNULL,assign);
        // Testing an original method that did not release our screen.
        screen.visitVarInsn(ALOAD,0);
        screen.visitFieldInsn(GETFIELD,"ave","r489BlockClose","Z");
        screen.visitJumpInsn(IFEQ,checkWorld);
        screen.visitInsn(RETURN);
        screen.visitLabel(checkWorld);
        // Java 8 classfile v52 requires StackMapTable entries for the
        // new conditional fixture branches (no COMPUTE_FRAMES classpath).
        screen.visitFrame(F_SAME,0,null,0,null);
        // The modeled a(null) may show main menu while world is absent.
        screen.visitVarInsn(ALOAD,0);
        screen.visitFieldInsn(GETFIELD,"ave","f","Ljava/lang/Object;");
        screen.visitJumpInsn(IFNONNULL,assign);
        screen.visitVarInsn(ALOAD,0);
        screen.visitTypeInsn(NEW,"axu");
        screen.visitInsn(DUP);
        screen.visitMethodInsn(INVOKESPECIAL,"axu","<init>","()V",false);
        screen.visitFieldInsn(PUTFIELD,"ave","m","Laxu;");
        screen.visitInsn(RETURN);
        screen.visitLabel(assign);
        screen.visitFrame(F_SAME,0,null,0,null);
        screen.visitVarInsn(ALOAD,0);
        screen.visitVarInsn(ALOAD,1);
        screen.visitFieldInsn(PUTFIELD,"ave","m","Laxu;");
        screen.visitInsn(RETURN);
        screen.visitMaxs(3,2);
        screen.visitEnd();
        MethodVisitor getter=writer.visitMethod(
            ACC_PUBLIC|ACC_STATIC,"A","()Lave;",null,null);
        getter.visitCode();
        getter.visitFieldInsn(GETSTATIC,"ave","INSTANCE","Lave;");
        getter.visitInsn(ARETURN);
        getter.visitMaxs(1,0);
        getter.visitEnd();
        MethodVisitor draw=writer.visitMethod(ACC_PUBLIC,"av","()V",null,null);
        draw.visitCode();
        draw.visitTypeInsn(NEW,"bfk");
        draw.visitInsn(DUP);
        draw.visitMethodInsn(INVOKESPECIAL,"bfk","<init>","()V",false);
        draw.visitInsn(FCONST_0);
        draw.visitInsn(LCONST_0);
        draw.visitMethodInsn(INVOKEVIRTUAL,"bfk","a","(FJ)V",false);
        draw.visitInsn(RETURN);
        draw.visitMaxs(4,1);
        draw.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
    private static IsolatedSource source(boolean wrongType,boolean omit,
                                         boolean r474Weave) {
        return source(wrongType,omit,r474Weave,false);
    }
    private static IsolatedSource source(boolean wrongType,boolean omit,
                                         boolean r474Weave,
                                         boolean originalAbstractBase){
        Map<String,byte[]> bytes=new HashMap<String,byte[]>();
        bytes.put("pk",simple("pk","java/lang/Object"));
        bytes.put("pr",living(wrongType,omit));
        bytes.put("wn",originalEntityPlayer());
        bytes.put("bet",simple("bet","wn"));
        bytes.put("zx",simple("zx","java/lang/Object"));
        bytes.put("avb",keyBinding());
        bytes.put("avh",gameSettings());
        bytes.put("beu",movementInput());
        bytes.put("bew",playerWithMovement());
        bytes.put("axu",guiScreen(originalAbstractBase));
        bytes.put("r492",OriginalVanillaGui189SubclassFactory.emit(
            "r492","a","b","c"));
        bytes.put("r493",OriginalVanillaGui189SubclassFactory.emitPinnedCandidateFixture());
        bytes.put("r486",simple("r486","axu"));
        bytes.put("r491",simple("r491","axu"));
        bytes.put("ave",minecraft());
        bytes.put("bfk",r474Weave?
            OriginalNoHurtCam189RendererWeaver.weaveAdmittedBytes(
                plainRenderer()):renderer());
        return new IsolatedSource(bytes);
    }
    static final class Fixture {
        final IsolatedSource loader;
        final Class<?> gameClass;
        final Object game,originalPlayer,originalWorld;
        final Field world,player,value,gui;
        Fixture(boolean wrongType,boolean omit)throws Exception{
            this(wrongType,omit,false);
        }
        Fixture(boolean wrongType,boolean omit,boolean r474Weave)throws Exception{
            this(wrongType,omit,r474Weave,false);
        }
        // R504.5 only: source-shaped ACTUAL Mojang public abstract axu.
        // Old tests intentionally retain their concrete fallback axu.
        Fixture(boolean wrongType,boolean omit,boolean r474Weave,
                boolean originalAbstractBase)throws Exception{
            loader=source(wrongType,omit,r474Weave,originalAbstractBase);
            gameClass=Class.forName("ave",true,loader);
            Class<?> playerType=Class.forName("bew",true,loader);
            game=gameClass.newInstance();
            originalWorld=new Object();
            originalPlayer=playerType.newInstance();
            Field singleton=gameClass.getField("INSTANCE");
            singleton.set(null,game);
            world=gameClass.getField("f");
            player=gameClass.getField("h");
            gui=gameClass.getField("m");
            world.set(game,originalWorld);
            player.set(game,originalPlayer);
            value=Class.forName("pr",true,loader).getDeclaredField("av");
            if(!wrongType && !omit)value.setInt(originalPlayer,7);
        }
    }
    public static void main(String[] args)throws Exception{
        require(args.length==0,"No external source allowed");
        Fixture fixture=new Fixture(false,false);
        OriginalNoHurtCam189Port port=OriginalNoHurtCam189Port.bind(
            fixture.gameClass,fixture.loader);
        NoHurtCamFieldActions actions=new NoHurtCamFieldActions();
        require(!actions.preRender(port,1,false,true,true).admitted,
            "No permission cannot mutate original");
        require(!actions.preRender(port,1,true,false,true).admitted,
            "Unverified renderer phase cannot mutate original");
        require(fixture.value.getInt(fixture.originalPlayer)==7,
            "Denied action changed source value");
        require(actions.preRender(port,1,true,true,true).wroteSentinel,
            "Authorized reversible original field write was denied");
        require(port.readMaxHurtTime()==Integer.MAX_VALUE &&
            actions.hasPendingRestore(),
            "Native original-name maxHurtTime not written/restoration unowned");
        AtomicBoolean foreignDenied=new AtomicBoolean(false);
        Thread foreign=new Thread(new Runnable(){
            @Override public void run(){
                try {port.readMaxHurtTime();}
                catch(IllegalStateException expected){foreignDenied.set(true);}
            }
        });
        foreign.start();foreign.join(5000L);
        require(!foreign.isAlive() && foreignDenied.get(),
            "Foreign renderer callback could inspect original source");
        fixture.world.set(fixture.game,new Object());
        boolean staleDenied=false;
        try{actions.release(port,1,true);}
        catch(IllegalStateException expected){staleDenied=true;}
        require(staleDenied && actions.hasPendingRestore() &&
            fixture.value.getInt(fixture.originalPlayer)==Integer.MAX_VALUE,
            "World replacement was allowed to discard old field restoration");
        fixture.world.set(fixture.game,fixture.originalWorld);
        require(actions.release(port,1,true).restoredOriginal &&
            fixture.value.getInt(fixture.originalPlayer)==7,
            "Old original field value not restored exactly");
        actions.close(port,1,true);
        require(actions.isClosed() && !actions.hasPendingRestore(),
            "Original No Hurt Cam field owner did not retire");

        boolean wrongSource=false;
        try{OriginalNoHurtCam189Port.bind(
            fixture.gameClass,new ClassLoader(fixture.loader){});}
        catch(IllegalArgumentException expected){wrongSource=true;}
        require(wrongSource,"Changed class loader admitted");

        for(boolean wrongType:new boolean[]{true,false}){
            IsolatedSource invalid=source(wrongType,!wrongType,false);
            Class<?> game=Class.forName("ave",true,invalid);
            Class<?> player=Class.forName("bew",true,invalid);
            game.getField("INSTANCE").set(null,game.newInstance());
            Object live=game.getMethod("A").invoke(null);
            game.getField("f").set(live,new Object());
            game.getField("h").set(live,player.newInstance());
            boolean rejected=false;
            try{OriginalNoHurtCam189Port.bind(game,invalid);}
            catch(ReflectiveOperationException expected){rejected=true;}
            catch(IllegalArgumentException expected){rejected=true;}
            require(rejected,"Wrong or missing original maxHurtTime descriptor admitted");
        }
        System.out.println("R469_ORIGINAL_NO_HURT_CAM_JAVA8_PORT_PASS "+
            "world_epoch=verified foreign_thread=denied restore=exact default_auto_activation=0");
    }
}
