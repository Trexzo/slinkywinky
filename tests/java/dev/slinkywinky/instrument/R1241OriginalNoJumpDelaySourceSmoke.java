package dev.slinkywinky.instrument;

import java.lang.reflect.Field;
import java.net.URL;
import java.security.CodeSource;
import java.security.ProtectionDomain;
import java.security.cert.Certificate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.objectweb.asm.*;

/** Synthetic Java8 JVM, real production ASM tick weaving, genuine reflected pr.bn
 * field transaction. Does not launch Minecraft, inject external processes or
 * provide commercial 66-module parity evidence. */
public final class R1241OriginalNoJumpDelaySourceSmoke implements Opcodes {
    private static void must(boolean v,String why) {
        if(!v)throw new AssertionError("R1241 "+why);
    }
    private static byte[] cls(String name,String parent,boolean badField) {
        ClassWriter w=new ClassWriter(0);
        w.visit(V1_8,ACC_PUBLIC|ACC_SUPER,name,null,parent,null);
        if("pr".equals(name))w.visitField(ACC_PROTECTED,"bn",
            badField?"J":"I",null,null).visitEnd();
        if("pk".equals(name))
            w.visitField(ACC_PUBLIC,"sprint","Z",null,null).visitEnd();
        if("wn".equals(name))
            w.visitField(ACC_PUBLIC,"using","Z",null,null).visitEnd();
        if("beu".equals(name))
            w.visitField(ACC_PUBLIC,"b","F",null,null).visitEnd();
        if("bew".equals(name))
            w.visitField(ACC_PUBLIC,"b","Lbeu;",null,null).visitEnd();
        if("axu".equals(name)) {
            // R1294: disposable GuiScreen dimensions, never Mojang source.
            w.visitField(ACC_PUBLIC,"l","I",null,null).visitEnd();
            w.visitField(ACC_PUBLIC,"m","I",null,null).visitEnd();
        }
        if("ave".equals(name)){
            w.visitField(ACC_PUBLIC|ACC_STATIC,"INSTANCE","Lave;",null,null).visitEnd();
            w.visitField(ACC_PUBLIC,"f","Lbdb;",null,null).visitEnd();
            w.visitField(ACC_PUBLIC,"h","Lbew;",null,null).visitEnd();
            w.visitField(ACC_PUBLIC,"m","Laxu;",null,null).visitEnd();
        }
        MethodVisitor v=w.visitMethod(ACC_PUBLIC,"<init>","()V",null,null);
        v.visitCode();
        v.visitVarInsn(ALOAD,0);
        v.visitMethodInsn(INVOKESPECIAL,parent,"<init>","()V",false);
        if("axu".equals(name)) {
            v.visitVarInsn(ALOAD,0);
            v.visitIntInsn(SIPUSH,854);
            v.visitFieldInsn(PUTFIELD,"axu","l","I");
            v.visitVarInsn(ALOAD,0);
            v.visitIntInsn(SIPUSH,480);
            v.visitFieldInsn(PUTFIELD,"axu","m","I");
        }
        v.visitInsn(RETURN);v.visitMaxs("axu".equals(name)?2:1,1);v.visitEnd();
        if("pk".equals(name)){
            v=w.visitMethod(ACC_PUBLIC,"aw","()Z",null,null);
            v.visitCode();v.visitVarInsn(ALOAD,0);
            v.visitFieldInsn(GETFIELD,"pk","sprint","Z");
            v.visitInsn(IRETURN);v.visitMaxs(1,1);v.visitEnd();
            v=w.visitMethod(ACC_PUBLIC,"d","(Z)V",null,null);
            v.visitCode();v.visitVarInsn(ALOAD,0);v.visitVarInsn(ILOAD,1);
            v.visitFieldInsn(PUTFIELD,"pk","sprint","Z");
            v.visitInsn(RETURN);v.visitMaxs(2,2);v.visitEnd();
        }
        if("wn".equals(name)){
            v=w.visitMethod(ACC_PUBLIC,"bS","()Z",null,null);
            v.visitCode();v.visitVarInsn(ALOAD,0);
            v.visitFieldInsn(GETFIELD,"wn","using","Z");
            v.visitInsn(IRETURN);v.visitMaxs(1,1);v.visitEnd();
        }
        if("ave".equals(name)){
            v=w.visitMethod(ACC_PUBLIC|ACC_STATIC,"A","()Lave;",null,null);
            v.visitCode();v.visitFieldInsn(GETSTATIC,"ave","INSTANCE","Lave;");
            v.visitInsn(ARETURN);v.visitMaxs(1,0);v.visitEnd();
            v=w.visitMethod(ACC_PUBLIC,"s","()V",null,null);
            v.visitCode();v.visitInsn(RETURN);v.visitMaxs(0,1);v.visitEnd();
            // Disposable GUI slot setter, only for R1294 same-hook tests.
            v=w.visitMethod(ACC_PUBLIC,"a","(Laxu;)V",null,null);
            v.visitCode();v.visitVarInsn(ALOAD,0);v.visitVarInsn(ALOAD,1);
            v.visitFieldInsn(PUTFIELD,"ave","m","Laxu;");
            v.visitInsn(RETURN);v.visitMaxs(2,2);v.visitEnd();
        }
        w.visitEnd();return w.toByteArray();
    }
    static final class Loader extends ClassLoader {
        final Map<String,byte[]> classes=new HashMap<String,byte[]>();
        final ProtectionDomain domain;
        Loader(boolean bad)throws Exception {
            super(R1241OriginalNoJumpDelaySourceSmoke.class.getClassLoader());
            domain=new ProtectionDomain(
                new CodeSource(new URL("file:/R1241-fake-original-189.jar"),
                    (Certificate[])null),null,this,null);
            classes.put("pk",cls("pk","java/lang/Object",false));
            classes.put("pr",cls("pr","pk",bad));
            classes.put("wn",cls("wn","pr",false));
            classes.put("bet",cls("bet","wn",false));
            classes.put("bew",cls("bew","bet",false));
            classes.put("beu",cls("beu","java/lang/Object",false));
            classes.put("bdb",cls("bdb","java/lang/Object",false));
            classes.put("axu",cls("axu","java/lang/Object",false));
            classes.put("r486",cls("r486","axu",false));
            classes.put("ave",OriginalVanillaNoJumpDelay189Trial.weaveGame(
                cls("ave","java/lang/Object",false)));
        }
        @Override protected synchronized Class<?> loadClass(
                String name,boolean resolve)throws ClassNotFoundException {
            if(!classes.containsKey(name))return super.loadClass(name,resolve);
            Class<?> type=findLoadedClass(name);
            if(type==null){
                byte[] raw=classes.get(name);
                type=defineClass(name,raw,0,raw.length,domain);
            }
            if(resolve)resolveClass(type);
            return type;
        }
    }
    static final class Fixture {
        final Loader loader;
        final Class<?> gameType;
        final Object game,player;
        final Field jump,world,screen,movement,forward,itemUse,sprint;
        Fixture(boolean bad)throws Exception {
            loader=new Loader(bad);
            gameType=Class.forName("ave",true,loader);
            game=gameType.newInstance();
            gameType.getField("INSTANCE").set(null,game);
            world=gameType.getField("f");
            screen=gameType.getField("m");
            world.set(game,Class.forName("bdb",true,loader).newInstance());
            player=Class.forName("bew",true,loader).newInstance();
            gameType.getField("h").set(game,player);
            jump=Class.forName("pr",true,loader).getDeclaredField("bn");
            jump.setAccessible(true);
            movement=Class.forName("bew",true,loader).getDeclaredField("b");
            forward=Class.forName("beu",true,loader).getDeclaredField("b");
            movement.set(player,Class.forName("beu",true,loader).newInstance());
            itemUse=Class.forName("wn",true,loader).getDeclaredField("using");
            sprint=Class.forName("pk",true,loader).getDeclaredField("sprint");
        }
        void set(int n)throws Exception{jump.setInt(player,n);}
        int get()throws Exception{return jump.getInt(player);}
        void move(float amount)throws Exception{forward.setFloat(movement.get(player),amount);}
        void use(boolean value)throws Exception{itemUse.setBoolean(player,value);}
        void sprinting(boolean value)throws Exception{sprint.setBoolean(player,value);}
        boolean sprinting()throws Exception{return sprint.getBoolean(player);}
        void tick()throws Exception{gameType.getMethod("s").invoke(game);}
        OriginalVanillaNoJumpDelay189Trial.Session arm(
                OriginalVanillaNoJumpDelay189Trial.StopKey key){
            OriginalVanillaNoJumpDelay189Trial.Session s=
                OriginalVanillaNoJumpDelay189Trial.testSession(
                    gameType,loader,key);
            OriginalVanillaNoJumpDelay189Trial.beginSyntheticTest(s);
            return s;
        }
        OriginalVanillaNoJumpDelay189Trial.Session armCombined(
                OriginalVanillaNoJumpDelay189Trial.StopKey key){
            OriginalVanillaNoJumpDelay189Trial.Session s=
                OriginalVanillaNoJumpDelay189Trial.testCombinedSession(
                    gameType,loader,key);
            OriginalVanillaNoJumpDelay189Trial.beginSyntheticTest(s);
            return s;
        }
        OriginalVanillaNoJumpDelay189Trial.Session armController(
                OriginalVanillaNoJumpDelay189Trial.StopKey stop,
                OriginalVanillaNoJumpDelay189Trial.StopKey jump,
                OriginalVanillaNoJumpDelay189Trial.StopKey sprint){
            OriginalVanillaNoJumpDelay189Trial.Session s=
                OriginalVanillaNoJumpDelay189Trial.testHotkeyControllerSession(
                    gameType,loader,stop,jump,sprint);
            OriginalVanillaNoJumpDelay189Trial.beginSyntheticTest(s);
            return s;
        }
    }
    private static final OriginalVanillaNoJumpDelay189Trial.StopKey UP=
        new OriginalVanillaNoJumpDelay189Trial.StopKey(){
            @Override public boolean down(){return false;}
        };
    public static void main(String[] args)throws Exception {
        must(args.length==0,"fixture must not attach to Minecraft");
        boolean wrongSource=false;
        try{OriginalVanillaNoJumpDelay189Trial.weaveGame(
            cls("wrong","java/lang/Object",false));}
        catch(IllegalArgumentException right){wrongSource=true;}
        must(wrongSource,"incorrect game class admitted");
        Fixture f=new Fixture(false);
        f.set(8);
        OriginalVanillaNoJumpDelay189Trial.Session s=f.arm(UP);
        f.tick();
        must(f.get()==0 && s.ticks==1 && s.writes==1 &&
             s.port!=null && s.port.writes()==1,
             "real woven tick failed to write original inherited cooldown");
        for(int i=0;i<32;i++)f.tick();
        must(s.ticks==33 && s.writes==1,"spurious cooldown writes");
        f.set(7);f.tick();
        must(f.get()==0 && s.writes==2,"second inherited cooldown denied");
        f.screen.set(f.game,Class.forName("axu",true,f.loader).newInstance());
        f.set(6);f.tick();
        must(s.stopped && s.failed && f.get()==6,"GUI epoch wrote jumpTicks");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);

        f=new Fixture(false);f.set(8);s=f.arm(UP);f.tick();
        f.world.set(f.game,Class.forName("bdb",true,f.loader).newInstance());
        f.set(7);f.tick();
        must(s.stopped && s.failed && f.get()==7,
             "world change kept stale original action lease");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);

        f=new Fixture(false);
        final AtomicBoolean key=new AtomicBoolean(true);
        f.set(9);
        s=f.arm(new OriginalVanillaNoJumpDelay189Trial.StopKey(){
            @Override public boolean down(){return key.get();}
        });
        f.tick();must(!s.stopped && f.get()==0,"preheld F8 aborted");
        key.set(false);f.tick();must(s.released,"F8 release not observed");
        f.set(6);key.set(true);f.tick();
        must(s.stopped && s.hotkeyStop && f.get()==6 && s.writes==1,
             "fresh F8 rising edge did not stop original write");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);

        f=new Fixture(true);
        f.jump.setLong(f.player,8L);
        s=f.arm(UP);f.tick();
        must(s.stopped && s.failed && f.jump.getLong(f.player)==8L,
             "wrong inherited field type admitted");
        OriginalVanillaNoJumpDelay189Trial.finishSyntheticTest(s);

        must(!OriginalVanillaNoJumpDelay189Trial.observing(),
             "source-only test leaked active session");
        System.out.println("R1241_ORIGINAL_NO_JUMP_JAVA8_FIELD_ACTION_PASS "+
            "ASMRealCallback=1 inherited=pr.bn written=2 "+
            "guiEpoch=denied worldSwap=denied F8Edge=stopped "+
            "wrongFieldType=denied originalMinecraft=NOT_LAUNCHED");
    }
}
