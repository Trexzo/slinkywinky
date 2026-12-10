package dev.slinkywinky.instrument;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.security.ProtectionDomain;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.objectweb.asm.*;

/**
 * R1241: independently consented original 1.8.9 No Jump Delay gameplay
 * candidate. SHA-pinned original ave.s()V game tick, same-thread original
 * pr.bn:I jumpTicks clear, F8 local STOP and verified ave restoration.
 *
 * NOT the historical 66-module GUI or native event-17 owner yet.
 * Real original Minecraft acceptance must be witnessed separately.
 */
public final class OriginalVanillaNoJumpDelay189Trial {
    interface StopKey {boolean down() throws Exception;}
    static final int CAP=36000;
    static final class Session {
        final Class<?> game;
        final ClassLoader loader;
        final StopKey key;
        final boolean withSprint;
        final boolean controllerMode;
        final StopKey jumpToggleKey,sprintToggleKey;
        boolean jumpEnabled,sprintEnabled;
        boolean jumpKeyReleased,sprintKeyReleased,previousJumpKey,previousSprintKey;
        int jumpToggles,sprintToggles;
        OriginalVanillaSprint189Port sprintPort;
        int sprintWrites;
        final CountDownLatch done=new CountDownLatch(1);
        Thread owner;
        OriginalVanillaJumpTicks189Port port;
        int ticks,writes;
        boolean armed,released,previousDown,stopped,failed,hotkeyStop;
        String failureType="NONE";
        Session(Class<?> game,ClassLoader loader,StopKey key) {
            this(game,loader,key,false);
        }
        Session(Class<?> game,ClassLoader loader,StopKey key,
                boolean withSprint) {
            this(game,loader,key,withSprint,false,null,null);
        }
        Session(Class<?> game,ClassLoader loader,StopKey key,
                boolean withSprint,boolean controller,
                StopKey jumpToggle,StopKey sprintToggle) {
            if(game==null || loader==null || game.getClassLoader()!=loader ||
               !"ave".equals(game.getName()) || key==null ||
               (controller && (!withSprint || jumpToggle==null ||
                                sprintToggle==null)))
                throw new IllegalArgumentException("R1241 unadmitted original tick");
            this.game=game;this.loader=loader;this.key=key;
            this.withSprint=withSprint;
            controllerMode=controller;
            jumpToggleKey=jumpToggle;
            sprintToggleKey=sprintToggle;
            jumpEnabled=!controller;
            sprintEnabled=withSprint && !controller;
        }
        synchronized void arm() {
            if(armed || stopped || ticks!=0 || owner!=null)
                throw new IllegalStateException("R1241 rearm denied");
            armed=true;
        }
        synchronized void tick() {
            // Callbacks during retransformation are never a game action.
            if(!armed||stopped)return;
            if(owner==null)owner=Thread.currentThread();
            if(Thread.currentThread()!=owner){
                fail(new IllegalStateException("sourceOwnerThreadChanged"));return;
            }
            try {
                final boolean down=key.down();
                if(!down)released=true;
                if(down && released && !previousDown) {
                    hotkeyStop=true;stop();return;
                }
                // R1261: sample every key before mutating module state.
                // Keep F8's emergency stop ahead of other key reads.
                final boolean jumpDown=controllerMode && jumpToggleKey.down();
                final boolean sprintDown=controllerMode && sprintToggleKey.down();
                if(port==null)port=OriginalVanillaJumpTicks189Port.bind(game,loader);
                // R1261: validate world/player/GUI on the game thread
                // BEFORE committing a toggle, even when both actions are OFF.
                if(controllerMode)port.verifyEpoch();
                // R1263: prepare NEXT module state without mutation.
                // When Sprint will be active, both action bindings must
                // pass their source checks BEFORE any jump field write.
                final boolean nextSprintEnabled=controllerMode ?
                    (sprintEnabled ^ (sprintDown && sprintKeyReleased &&
                        !previousSprintKey)) : sprintEnabled;
                if(nextSprintEnabled){
                    if(sprintPort==null)
                        sprintPort=OriginalVanillaSprint189Port.bind(game,loader);
                    sprintPort.verifyEpoch();
                }
                previousDown=down;
                boolean changed=false;
                if(controllerMode) {
                    // Never admit a partial F7 transition when F9 read
                    // fails; the entire input observation is atomic.
                    if(!jumpDown)jumpKeyReleased=true;
                    if(!sprintDown)sprintKeyReleased=true;
                    if(jumpDown && jumpKeyReleased && !previousJumpKey) {
                        jumpEnabled=!jumpEnabled;
                        ++jumpToggles;changed=true;
                    }
                    if(sprintDown && sprintKeyReleased && !previousSprintKey) {
                        sprintEnabled=!sprintEnabled;
                        ++sprintToggles;changed=true;
                    }
                    previousJumpKey=jumpDown;
                    previousSprintKey=sprintDown;
                }
                if(jumpEnabled)writes+=port.clearIfPositive();
                if(sprintEnabled) {
                    // R1263: never acquire Sprint for the first time
                    // AFTER a Jump cooldown write on this tick.
                    sprintWrites+=sprintPort.sprintIfForwardAndFree();
                }
                if(changed)
                    System.out.println(
                        "R1260_ORIGINAL_MODULE_CONTROLLER_APPLIED "+
                        "source=ave.s owner=gameTick "+
                        "jump="+(jumpEnabled?1:0)+
                        " sprint="+(sprintEnabled?1:0)+
                        " generationTick="+ticks+
                        " realGameAcceptance=UNVERIFIED");
                if(++ticks>=CAP)stop();
            }catch(Throwable sourceFailure) {
                fail(sourceFailure);
            }
        }
        synchronized void fail(Throwable reason){
            if(!stopped && controllerMode){
                failureType=reason==null ? "Unknown" :
                    reason.getClass().getSimpleName();
                System.err.println("R1262_CONTROLLER_SOURCE_QUARANTINED "+
                    "failureType="+failureType+" sourceTick="+ticks+
                    " originalGameplayParity=UNVERIFIED");
            }
            fail();
        }
        synchronized void fail(){failed=true;stop();}
        synchronized void stop(){
            // R1264: retirement clears the requested module states too;
            // pending cleanup can never expose a phantom enabled toggle.
            stopped=true;
            if(controllerMode){jumpEnabled=false;sprintEnabled=false;}
            done.countDown();
        }
        synchronized int[] snapshot(){
            return new int[]{ticks,writes,failed?1:0,hotkeyStop?1:0,
                released?1:0,port==null?0:port.ticks(),
                sprintWrites,sprintPort==null?0:sprintPort.ticks(),
                jumpToggles,sprintToggles,controllerMode?1:0,
                jumpEnabled?1:0,sprintEnabled?1:0};
        }
    }

    private static volatile Session active;
    static Session testSession(Class<?> game,ClassLoader loader,StopKey key){
        return new Session(game,loader,key);
    }
    static Session testCombinedSession(Class<?> game,ClassLoader loader,
                                      StopKey key){
        return new Session(game,loader,key,true);
    }
    static Session testHotkeyControllerSession(Class<?> game,
            ClassLoader loader,StopKey stop,StopKey jump,StopKey sprint){
        return new Session(game,loader,stop,true,true,jump,sprint);
    }
    /** Disposable source-shaped JVM fixture; no Instrumentation capability. */
    static synchronized void beginSyntheticTest(Session s){
        if(active!=null)throw new IllegalStateException("R1241 busy");
        active=s;
        try{s.arm();}catch(Throwable e){active=null;throw e;}
    }
    static synchronized void finishSyntheticTest(Session s){
        if(active!=s)throw new IllegalStateException("R1241 wrong fixture");
        s.stop();active=null;
    }
    static boolean observing(){return active!=null;}
    /** Invoked by the actual game tick only, never by Attach worker. */
    public static void onOriginalTick(){
        final Session session=active;
        if(session!=null)try{session.tick();}
        catch(Throwable ignored){session.fail(ignored);}
    }
    static byte[] weaveGame(byte[] bytes) {
        final ClassReader reader=new ClassReader(bytes);
        if(!"ave".equals(reader.getClassName()))
            throw new IllegalArgumentException("R1241 wrong original game class");
        final ClassWriter writer=new ClassWriter(reader,ClassWriter.COMPUTE_MAXS);
        final AtomicInteger matched=new AtomicInteger();
        reader.accept(new ClassVisitor(Opcodes.ASM5,writer) {
            @Override public MethodVisitor visitMethod(int flags,String name,
                    String desc,String signature,String[] exceptions) {
                MethodVisitor visitor=super.visitMethod(flags,name,desc,
                    signature,exceptions);
                if(!"s".equals(name)||!"()V".equals(desc)||
                   (flags&(Opcodes.ACC_STATIC|Opcodes.ACC_NATIVE|
                            Opcodes.ACC_ABSTRACT))!=0)
                    return visitor;
                matched.incrementAndGet();
                return new MethodVisitor(Opcodes.ASM5,visitor){
                    @Override public void visitCode() {
                        super.visitCode();
                        super.visitMethodInsn(Opcodes.INVOKESTATIC,
                            "dev/slinkywinky/instrument/InstrumentationProbe",
                            "onR1241JumpTick","()V",false);
                    }
                };
            }
        },0);
        if(matched.get()!=1)
            throw new IllegalStateException("R1241 original ave.s()V missing");
        return writer.toByteArray();
    }
    private static StopKey bindOriginalF8(ClassLoader loader)
            throws ReflectiveOperationException {
        final Class<?> keyboard=Class.forName(
            "org.lwjgl.input.Keyboard",false,loader);
        final Method read=keyboard.getMethod("isKeyDown",Integer.TYPE);
        final Field f8=keyboard.getField("KEY_F8");
        if(read.getReturnType()!=Boolean.TYPE ||
           f8.getType()!=Integer.TYPE || f8.getInt(null)<1 ||
           f8.getInt(null)>255)
            throw new IllegalStateException("R1241 original F8 keyboard ABI");
        final int key=f8.getInt(null);
        return new StopKey(){
            @Override public boolean down() throws Exception {
                return ((Boolean)read.invoke(null,Integer.valueOf(key)))
                    .booleanValue();
            }
        };
    }
    /** R1260 read-only original LWJGL key status; no event consumption. */
    private static StopKey bindOriginalToggle(ClassLoader loader,
            String symbolicKey) throws ReflectiveOperationException {
        if(!"KEY_F7".equals(symbolicKey) &&
           !"KEY_F9".equals(symbolicKey))
            throw new IllegalArgumentException("R1260 unsupported original key");
        final Class<?> keyboard=Class.forName(
            "org.lwjgl.input.Keyboard",false,loader);
        final Method read=keyboard.getMethod("isKeyDown",Integer.TYPE);
        final Field field=keyboard.getField(symbolicKey);
        if(read.getReturnType()!=Boolean.TYPE ||
           !java.lang.reflect.Modifier.isPublic(read.getModifiers()) ||
           !java.lang.reflect.Modifier.isStatic(read.getModifiers()) ||
           field.getType()!=Integer.TYPE ||
           !java.lang.reflect.Modifier.isPublic(field.getModifiers()) ||
           !java.lang.reflect.Modifier.isStatic(field.getModifiers()))
            throw new IllegalStateException("R1260 invalid original key ABI");
        final int code=field.getInt(null);
        if(code<1 || code>255)
            throw new IllegalStateException("R1260 invalid key scan");
        return new StopKey(){
            @Override public boolean down() throws Exception {
                return ((Boolean)read.invoke(null,Integer.valueOf(code)))
                    .booleanValue();
            }
        };
    }

    /** Restore the original game class after the weaving transformer
     * was removed. Never release the global agent gate on uncertainty. */
    private static boolean restore(Instrumentation inst,final Class<?> game) {
        final AtomicInteger seen=new AtomicInteger(),valid=new AtomicInteger();
        final ClassFileTransformer audit=new ClassFileTransformer() {
            @Override public byte[] transform(ClassLoader owner,String name,
                    Class<?> type,ProtectionDomain domain,byte[] raw) {
                if(type==game) {
                    seen.incrementAndGet();
                    try {
                        RendererLivePreflight.checkPinnedRuntimeInput(game,raw);
                        valid.incrementAndGet();
                    }catch(Throwable wrong){
                        System.err.println("R1241_ORIGINAL_GAME_RESTORE_SOURCE_MISMATCH");
                    }
                }
                return null;
            }
        };
        boolean added=false,removed=false;
        try {
            inst.addTransformer(audit,true);added=true;
            inst.retransformClasses(game);
        }catch(Throwable failure){
            System.err.println("R1241_GAME_CLASS_RESTORE_FAILED");
        }finally{
            if(added)try{removed=inst.removeTransformer(audit);}
            catch(Throwable ignored){removed=false;}
        }
        return added&&removed&&seen.get()==1&&valid.get()==1;
    }
    public static void start(final Instrumentation inst)throws Exception {
        start(inst,false);
    }
    public static void start(final Instrumentation inst,
            final boolean withSprint)throws Exception {
        start(inst,withSprint,false);
    }
    public static void start(final Instrumentation inst,
            final boolean withSprint,final boolean controllerMode)throws Exception {
        if(controllerMode && !withSprint)
            throw new IllegalArgumentException("R1260 Sprint capability required");
        if(inst==null||!inst.isRetransformClassesSupported()||
           active!=null)
            throw new IllegalStateException("R1241 original attach refused");
        final Class<?> gui=OriginalGuiLoadedClassPreflight.admitGui(inst,true);
        final Class<?> game=Class.forName("ave",false,gui.getClassLoader());
        if(game.getClassLoader()!=gui.getClassLoader()||
           !inst.isModifiableClass(game))
            throw new IllegalStateException("R1241 loaded game mismatch");
        final StopKey keyboard=bindOriginalF8(game.getClassLoader());
        final StopKey jumpToggle=controllerMode ?
            bindOriginalToggle(game.getClassLoader(),"KEY_F7") : null;
        final StopKey sprintToggle=controllerMode ?
            bindOriginalToggle(game.getClassLoader(),"KEY_F9") : null;
        final Session session=new Session(game,game.getClassLoader(),keyboard,
            withSprint,controllerMode,jumpToggle,sprintToggle);
        final AtomicInteger seen=new AtomicInteger(),faults=new AtomicInteger();
        final ClassFileTransformer weave=new ClassFileTransformer(){
            @Override public byte[] transform(ClassLoader owner,String name,
                    Class<?> type,ProtectionDomain protection,byte[] raw) {
                if(type!=game)return null;
                try {
                    if(owner!=game.getClassLoader())
                        throw new IllegalStateException("R1241 foreign game loader");
                    RendererLivePreflight.checkPinnedRuntimeInput(game,raw);
                    seen.incrementAndGet();
                    return weaveGame(raw);
                }catch(Throwable failure){
                    faults.incrementAndGet();return null;
                }
            }
        };
        active=session;
        boolean added=false,removed=false;
        Throwable failure=null;
        try {
            inst.addTransformer(weave,true);added=true;
            inst.retransformClasses(game);
        }catch(Throwable bad){failure=bad;}
        finally{
            if(added)try{removed=inst.removeTransformer(weave);}
            catch(Throwable bad){removed=false;}
        }
        if(!removed){
            session.stop();active=null;
            throw new IllegalStateException(
                "R1241 uncertain first-party transformer removal");
        }
        if(failure!=null||faults.get()!=0||seen.get()!=1){
            session.stop();active=null;
            final boolean restored=restore(inst,game);
            InstrumentationProbe.finishRenderDiagnostic(restored);
            throw new IllegalStateException(
                "R1241 original game weave refused",failure);
        }
        try{session.arm();}
        catch(Throwable bad){
            session.stop();active=null;
            final boolean restored=restore(inst,game);
            InstrumentationProbe.finishRenderDiagnostic(restored);
            throw new IllegalStateException("R1241 source arm refused",bad);
        }
        final Thread supervisor=new Thread(new Runnable(){
            @Override public void run(){
                try{session.done.await(3600L,TimeUnit.SECONDS);}
                catch(InterruptedException stopped){Thread.currentThread().interrupt();}
                finally {
                    session.stop();
                    // No more gameplay callbacks after this flag, even
                    // while the JVM restores the exact original ave.s.
                    int[] result=session.snapshot();
                    final boolean restored=restore(inst,game);
                    if(restored)active=null;
                    InstrumentationProbe.finishRenderDiagnostic(restored);
                    System.out.println("R1241_ORIGINAL_NO_JUMP_ACTION_SUMMARY "+
                        "ticks="+result[0]+" writes="+result[1]+
                        " sprintEnabled="+(withSprint?1:0)+
                        " sprintWrites="+result[6]+
                        " controllerMode="+result[10]+
                        " jumpToggles="+result[8]+
                        " sprintToggles="+result[9]+
                        " failed="+result[2]+" F8Stop="+result[3]+
                        " originalRestored="+(restored?1:0)+
                        " java8Source=ave.s/pr.bn "+
                        "nativeEvent17=NOT_YET_INTEGRATED "+
                        "originalSprintNativeOwner=NOT_YET_INTEGRATED "+
                        "originalInGame=REQUIRES_EXTERNAL_RECEIPT");
                    // R1262: idle or Sprint-only controller sessions
                    // need not clear a single jump cooldown.
                    if(!restored || result[2]!=0 || result[0]<1 ||
                       (!controllerMode && (result[1]<1 ||
                        (withSprint && result[7]<1))))
                        System.err.println("R1241_NO_JUMP_ACCEPTANCE_NOT_ESTABLISHED");
                    else if(controllerMode && result[8]+result[9]==0)
                        System.out.println(
                            "R1262_CONTROLLER_IDLE_NO_ACTIONS "+
                            "sourceRestored=1 originalGameplayParity=UNVERIFIED");
                    else if(controllerMode)
                        System.out.println(
                            "R1262_CONTROLLER_TOGGLED_EXTERNAL_PROOF_REQUIRED "+
                            "sourceRestored=1 originalGameplayParity=UNVERIFIED");
                }
            }
        },"SlinkyWinky-R1241-OriginalJump-Restore");
        supervisor.setDaemon(true);
        try{supervisor.start();}
        catch(Throwable error){
            session.stop();
            final boolean restored=restore(inst,game);
            if(restored)active=null;
            InstrumentationProbe.finishRenderDiagnostic(restored);
            throw new IllegalStateException("R1241 supervisor unavailable",error);
        }
    }
}
