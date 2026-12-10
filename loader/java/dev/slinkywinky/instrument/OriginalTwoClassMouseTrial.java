package dev.slinkywinky.instrument;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.objectweb.asm.*;

/**
 * R1205: explicit, bounded ORIGINAL Java8 source-only two-class trial.
 * ave.s()V polls Mouse.next; axu.k()V reads GUI button/state.
 * No hardware authority, gameplay writes, attacks or module activation.
 */
public final class OriginalTwoClassMouseTrial {
    private static volatile Session current;
    private OriginalTwoClassMouseTrial() {}

    static final class Session {
        final CountDownLatch done=new CountDownLatch(1);
        Thread owner;
        int entered,exited,polls,buttons,states,paired;
        boolean ready,inTick,activeEvent,buttonKnown,stateKnown,pairedEvent,down;
        int button=-2;
        volatile boolean faulted,stopped;
        /** Ignore callbacks during a partially applied two-class weave.
         * Arm only after both original bytecode transformations are
         * accepted and the weaving transformer was removed.
         */
        synchronized void arm(){
            if(stopped || ready || entered!=0 || owner!=null)
                throw new IllegalStateException("R1211 two-class source arm denied");
            ready=true;
        }
        synchronized void tickStart() {
            if(!ready || stopped)return;
            if(owner==null)owner=Thread.currentThread();
            if(Thread.currentThread()!=owner || inTick || entered>=20){fail();return;}
            ++entered;inTick=true;activeEvent=false;buttonKnown=false;
            stateKnown=false;pairedEvent=false;button=-2;
        }
        synchronized void tickEnd() {
            // A game tick may have entered before the atomic two-class
            // admission completed. Discard its unmatched tail; only
            // the next fully observed tick can seed a source owner.
            if(!ready || owner==null)return;
            if(!owned())return;
            inTick=false;++exited;
            if(exited==20)done.countDown();
        }
        synchronized void next(boolean available) {
            if(!ready || owner==null)return;
            if(!owned())return;
            activeEvent=available;buttonKnown=false;stateKnown=false;
            pairedEvent=false;button=-2;
            if(available && ++polls>5120)fail();
        }
        synchronized void button(int value) {
            if(!ready || owner==null)return;
            if(!owned()||!activeEvent)return;
            if(value< -1||value>16||(buttonKnown&&button!=value)){fail();return;}
            button=value;buttonKnown=true;++buttons;pair();
        }
        synchronized void state(boolean value) {
            if(!ready || owner==null)return;
            if(!owned()||!activeEvent)return;
            if(stateKnown&&down!=value){fail();return;}
            down=value;stateKnown=true;++states;pair();
        }
        private void pair() {
            if(buttonKnown&&stateKnown&&!pairedEvent){pairedEvent=true;++paired;}
        }
        private boolean owned() {
            if(stopped)return false;
            if(!inTick || owner!=Thread.currentThread()){fail();return false;}
            return true;
        }
        synchronized void fail(){faulted=true;stopped=true;done.countDown();}
        synchronized void stop(){stopped=true;done.countDown();}
        synchronized int[] snapshot(){
            return new int[]{entered,exited,polls,buttons,states,paired,faulted?1:0};
        }
    }

    static Session testSession(){return new Session();}
    static boolean observing(){return current!=null;}
    static void tickStart(){call(0,false,0);}
    static void tickEnd(){call(1,false,0);}
    static void next(boolean b){call(2,b,0);}
    static void button(int b){call(3,false,b);}
    static void state(boolean b){call(4,b,0);}
    private static void call(int what,boolean b,int value) {
        final Session s=current;
        if(s==null)return;
        try {
            switch(what) {
                case 0:s.tickStart();break;
                case 1:s.tickEnd();break;
                case 2:s.next(b);break;
                case 3:s.button(value);break;
                case 4:s.state(b);break;
                default:s.fail();
            }
        } catch(Throwable failure){s.fail();}
    }

    static byte[] weaveGame(byte[] input) {
        ClassReader reader=new ClassReader(input);
        if(!"ave".equals(reader.getClassName()))
            throw new IllegalArgumentException("R1205 wrong original tick class");
        ClassWriter writer=new ClassWriter(reader,ClassWriter.COMPUTE_MAXS);
        final AtomicInteger matched=new AtomicInteger(),polls=new AtomicInteger(),
                            returns=new AtomicInteger();
        reader.accept(new ClassVisitor(Opcodes.ASM5,writer) {
            @Override public MethodVisitor visitMethod(int flags,String name,
                    String desc,String signature,String[] exceptions) {
                MethodVisitor target=super.visitMethod(flags,name,desc,signature,exceptions);
                if(!"s".equals(name)||!"()V".equals(desc)||
                   (flags&(Opcodes.ACC_STATIC|Opcodes.ACC_NATIVE|Opcodes.ACC_ABSTRACT))!=0)
                    return target;
                matched.incrementAndGet();
                return new MethodVisitor(Opcodes.ASM5,target){
                    @Override public void visitCode(){
                        super.visitCode();
                        super.visitMethodInsn(Opcodes.INVOKESTATIC,
                            "dev/slinkywinky/instrument/InstrumentationProbe",
                            "onR1205TickStart","()V",false);
                    }
                    @Override public void visitMethodInsn(int op,String owner,
                            String name,String desc,boolean itf) {
                        super.visitMethodInsn(op,owner,name,desc,itf);
                        if(op==Opcodes.INVOKESTATIC && !itf &&
                           "org/lwjgl/input/Mouse".equals(owner) &&
                           "next".equals(name) && "()Z".equals(desc)) {
                            polls.incrementAndGet();
                            super.visitInsn(Opcodes.DUP);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                "dev/slinkywinky/instrument/InstrumentationProbe",
                                "onR1205MouseNext","(Z)V",false);
                        }
                    }
                    @Override public void visitInsn(int opcode){
                        if(opcode==Opcodes.RETURN){
                            returns.incrementAndGet();
                            super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                "dev/slinkywinky/instrument/InstrumentationProbe",
                                "onR1205TickEnd","()V",false);
                        }
                        super.visitInsn(opcode);
                    }
                };
            }
        },0);
        if(matched.get()!=1||polls.get()!=1||returns.get()<1)
            throw new IllegalStateException("R1205 original tick owner source missing");
        return writer.toByteArray();
    }
    static byte[] weaveGui(byte[] input) {
        ClassReader reader=new ClassReader(input);
        if(!"axu".equals(reader.getClassName()))
            throw new IllegalArgumentException("R1205 wrong original GUI class");
        ClassWriter writer=new ClassWriter(reader,ClassWriter.COMPUTE_MAXS);
        final AtomicInteger methods=new AtomicInteger(),buttons=new AtomicInteger(),
                            states=new AtomicInteger();
        reader.accept(new ClassVisitor(Opcodes.ASM5,writer) {
            @Override public MethodVisitor visitMethod(int flags,String name,
                    String desc,String signature,String[] exceptions) {
                MethodVisitor target=super.visitMethod(flags,name,desc,signature,exceptions);
                if(OriginalVanillaGuiMouseValueWeaver.matches(name,desc,flags)){
                    methods.incrementAndGet();
                    return OriginalVanillaGuiMouseValueWeaver.wrap(target,buttons,states);
                }
                return target;
            }
        },0);
        if(methods.get()!=1||buttons.get()!=1||states.get()!=1)
            throw new IllegalStateException("R1205 original GuiScreen source missing");
        return writer.toByteArray();
    }

    /** Uninstall the pair; accept only two independently verified originals. */
    private static boolean restore(Instrumentation inst,
                                   final Class<?> game,final Class<?> gui) {
        final AtomicInteger seenGame=new AtomicInteger(),seenGui=new AtomicInteger(),
                            valid=new AtomicInteger();
        ClassFileTransformer audit=new ClassFileTransformer(){
            @Override public byte[] transform(ClassLoader loader,String name,
                    Class<?> type,ProtectionDomain domain,byte[] raw) {
                try{
                    if(type==game){
                        seenGame.incrementAndGet();
                        RendererLivePreflight.checkPinnedRuntimeInput(game,raw);
                        valid.incrementAndGet();
                    } else if(type==gui){
                        seenGui.incrementAndGet();
                        RendererLivePreflight.checkPinnedRuntimeGuiScreen(gui,raw);
                        valid.incrementAndGet();
                    }
                }catch(Throwable bad){System.err.println("R1205_SOURCE_RESTORE_MISMATCH");}
                return null;
            }
        };
        boolean added=false,removed=false;
        try{
            inst.addTransformer(audit,true);added=true;
            inst.retransformClasses(game,gui);
        }catch(Throwable failure){
            System.err.println("R1205_PAIR_RESTORE_FAILED");
        }finally{
            if(added)try{removed=inst.removeTransformer(audit);}
            catch(Throwable ignored){removed=false;}
        }
        return added&&removed&&seenGame.get()==1&&seenGui.get()==1&&valid.get()==2;
    }

    /** Called only by separately gated InstrumentationProbe.agentmain. */
    public static void start(final Instrumentation inst)throws Exception {
        if(inst==null||!inst.isRetransformClassesSupported()||current!=null)
            throw new IllegalStateException("R1205 invalid original attach owner");
        final Class<?> gui=OriginalGuiLoadedClassPreflight.admitGui(inst,true);
        final Class<?> game=Class.forName("ave",false,gui.getClassLoader());
        if(game.getClassLoader()!=gui.getClassLoader()||
           !inst.isModifiableClass(game)||!inst.isModifiableClass(gui))
            throw new IllegalStateException("R1205 original loaded owners mismatch");
        final Session s=new Session();
        final AtomicInteger seenGame=new AtomicInteger(),seenGui=new AtomicInteger(),
                            faults=new AtomicInteger();
        final ClassFileTransformer weave=new ClassFileTransformer(){
            @Override public byte[] transform(ClassLoader loader,String name,
                    Class<?> type,ProtectionDomain domain,byte[] raw){
                if(type!=game&&type!=gui)return null;
                try{
                    if(loader!=game.getClassLoader())
                        throw new IllegalStateException("R1205 foreign original loader");
                    if(type==game){
                        RendererLivePreflight.checkPinnedRuntimeInput(game,raw);
                        seenGame.incrementAndGet();
                        return weaveGame(raw);
                    }
                    RendererLivePreflight.checkPinnedRuntimeGuiScreen(gui,raw);
                    seenGui.incrementAndGet();
                    return weaveGui(raw);
                }catch(Throwable bad){faults.incrementAndGet();return null;}
            }
        };
        current=s;
        boolean added=false,removed=false;
        Throwable transformFailure=null;
        try{
            inst.addTransformer(weave,true);added=true;
            inst.retransformClasses(game,gui);
        }catch(Throwable failure){
            // A partial VM retransformation may have modified either
            // original class; never skip the paired restore attempt.
            transformFailure=failure;
        }finally{
            if(added)try{removed=inst.removeTransformer(weave);}
            catch(Throwable failure){removed=false;}
        }
        if(!removed){
            s.stop();current=null;
            throw new IllegalStateException("R1205 uncertain transformer removal");
        }
        if(transformFailure!=null||faults.get()!=0||
           seenGame.get()!=1||seenGui.get()!=1){
            s.stop();current=null;
            boolean restored=restore(inst,game,gui);
            InstrumentationProbe.finishRenderDiagnostic(restored);
            throw new IllegalStateException("R1205 source pair weaving denied");
        }
        // Only NOW can a new original ave.s tick and axu.k mouse event
        // jointly contribute to this source-only diagnostic.
        // On any admission error, perform a two-class source restore.
        try{s.arm();}
        catch(Throwable failure){
            s.stop();current=null;
            boolean restored=restore(inst,game,gui);
            InstrumentationProbe.finishRenderDiagnostic(restored);
            throw new IllegalStateException("R1211 source arm or dual restore failed",failure);
        }
        Thread supervisor=new Thread(new Runnable(){
            @Override public void run(){
                try{s.done.await(8000L,TimeUnit.MILLISECONDS);}
                catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
                finally{
                    s.stop();current=null;
                    int[] n=s.snapshot();
                    boolean restored=restore(inst,game,gui);
                    InstrumentationProbe.finishRenderDiagnostic(restored);
                    System.out.println("R1205_TWO_CLASS_ORIGINAL_SOURCE_SUMMARY "+
                        "ticks="+n[0]+" complete="+n[1]+" polls="+n[2]+
                        " buttonReads="+n[3]+" stateReads="+n[4]+
                        " pairedGuiEvents="+n[5]+" faults="+n[6]+
                        " bothRestored="+(restored?1:0)+
                        " sourceEventPresent="+(n[5]>0?1:0)+
                        " originalRuntime=REQUIRES_EXTERNAL_RECEIPT "+
                        "physicalInput=UNVERIFIED moduleEnabled=0 gameWrites=0");
                    if(!restored||n[6]!=0||n[1]!=20||n[5]<1)
                        System.err.println("R1205_TWO_CLASS_ACCEPTANCE_NOT_ESTABLISHED");
                }
            }
        },"SlinkyWinky-R1205-TwoClass-Restore");
        supervisor.setDaemon(true);
        try{supervisor.start();}
        catch(Throwable failure){
            s.stop();current=null;
            boolean restored=restore(inst,game,gui);
            InstrumentationProbe.finishRenderDiagnostic(restored);
            throw new IllegalStateException("R1205 supervisor unavailable",failure);
        }
    }
}
