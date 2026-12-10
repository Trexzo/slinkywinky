package dev.slinkywinky.instrument;
import org.objectweb.asm.*;
/** R1208 disposable Java8 ASM5 two-class source-contract fixture. */
public final class R1208OriginalTwoClassSourceSmoke implements Opcodes {
    private static void must(boolean yes,String reason){
        if(!yes)throw new AssertionError("R1208 "+reason);
    }
    private static byte[] make(String name){
        ClassWriter w=new ClassWriter(0);
        w.visit(V1_8,ACC_PUBLIC,name,null,"java/lang/Object",null);
        MethodVisitor m=w.visitMethod(ACC_PUBLIC,
            "ave".equals(name)?"s":"k","()V",null,null);
        m.visitCode();
        if("ave".equals(name)){
            m.visitMethodInsn(INVOKESTATIC,"org/lwjgl/input/Mouse","next","()Z",false);
            m.visitInsn(POP);
        }else{
            m.visitMethodInsn(INVOKESTATIC,"org/lwjgl/input/Mouse",
                "getEventButton","()I",false);m.visitInsn(POP);
            m.visitMethodInsn(INVOKESTATIC,"org/lwjgl/input/Mouse",
                "getEventButtonState","()Z",false);m.visitInsn(POP);
        }
        m.visitInsn(RETURN);m.visitMaxs(1,1);m.visitEnd();w.visitEnd();
        return w.toByteArray();
    }
    private static int[] counts(byte[] bytes){
        final int[] n=new int[5];
        new ClassReader(bytes).accept(new ClassVisitor(ASM5){
            @Override public MethodVisitor visitMethod(int access,String name,
                    String desc,String sig,String[] ex){
                return new MethodVisitor(ASM5){
                    @Override public void visitMethodInsn(int op,String owner,
                            String name,String desc,boolean itf){
                        if("org/lwjgl/input/Mouse".equals(owner)){
                            if("next".equals(name))++n[0];
                            if("getEventButton".equals(name))++n[1];
                            if("getEventButtonState".equals(name))++n[2];
                        }
                        if("dev/slinkywinky/instrument/InstrumentationProbe".equals(owner))
                            ++n[3];
                    }
                    @Override public void visitInsn(int op){
                        if(op==DUP)++n[4];
                    }
                };
            }
        },0);
        return n;
    }
    public static void main(String[] args)throws Exception {
        must(args.length==0,"no original client or process arguments");
        byte[] game=OriginalTwoClassMouseTrial.weaveGame(make("ave"));
        byte[] gui=OriginalTwoClassMouseTrial.weaveGui(make("axu"));
        must(game.length>make("ave").length &&
             gui.length>make("axu").length,
             "expected two original shaped bytecode copies");
        int[] a=counts(game),g=counts(gui);
        must(a[0]==1 && a[1]==0 && a[2]==0 && a[3]==3 && a[4]==1,
             "original game poll changed or tick callbacks missing");
        must(g[0]==0 && g[1]==1 && g[2]==1 && g[3]==2 && g[4]==2,
             "original GUI input changed or callback stack copies missing");
        must(counts(make("ave"))[0]==1 &&
             counts(make("axu"))[1]==1 && counts(make("axu"))[2]==1,
             "source originals not preserved");
        boolean wrongGame=false,wrongGui=false;
        try{OriginalTwoClassMouseTrial.weaveGame(make("axu"));}
        catch(IllegalArgumentException right){wrongGame=true;}
        try{OriginalTwoClassMouseTrial.weaveGui(make("ave"));}
        catch(IllegalArgumentException right){wrongGui=true;}
        must(wrongGame && wrongGui,"wrong original class admitted");
        // A source callback during the first partial retransform is
        // not an owner receipt. A mid-tick ending after arm is ignored.
        OriginalTwoClassMouseTrial.Session admission=
            OriginalTwoClassMouseTrial.testSession();
        admission.tickStart();
        admission.next(true);
        admission.button(0);
        admission.state(true);
        admission.tickEnd();
        must(admission.snapshot()[0]==0&&admission.snapshot()[5]==0&&
             admission.snapshot()[6]==0,
             "pre-arm game/GUI callbacks invented a complete source");
        admission.arm();
        admission.tickEnd();
        admission.next(true);
        admission.button(0);
        admission.state(true);
        must(admission.snapshot()[0]==0&&admission.snapshot()[5]==0&&
             admission.snapshot()[6]==0,
             "mid-tick callbacks after admission invented input ownership");
        admission.tickStart();
        admission.next(true);
        admission.button(0);
        admission.state(true);
        admission.tickEnd();
        must(admission.snapshot()[0]==1&&admission.snapshot()[1]==1&&
             admission.snapshot()[5]==1&&admission.snapshot()[6]==0,
             "first fully admitted tick/GUI read failed");
        admission.stop();

        boolean duplicateArmRejected=false;
        try{admission.arm();}
        catch(IllegalStateException right){duplicateArmRejected=true;}
        must(duplicateArmRejected,"stopped source was rearmed");

        for(int i=0;i<256;i++){
            OriginalTwoClassMouseTrial.Session s=OriginalTwoClassMouseTrial.testSession();
            s.arm();
            for(int t=0;t<20;t++){
                s.tickStart();
                if(t==1){s.next(true);s.button(0);s.state(true);}
                s.tickEnd();
            }
            int[] n=s.snapshot();
            must(n[0]==20&&n[1]==20&&n[2]==1&&n[3]==1&&
                 n[4]==1&&n[5]==1&&n[6]==0,
                 "two-class source session mismatch");
            s.stop();
        }
        OriginalTwoClassMouseTrial.Session wrong=
            OriginalTwoClassMouseTrial.testSession();
        wrong.arm();
        wrong.tickStart();
        Thread foreign=new Thread(new Runnable(){
            @Override public void run(){wrong.button(0);}
        });
        foreign.start();foreign.join(3000L);
        must(!foreign.isAlive()&&wrong.snapshot()[6]==1,
             "foreign original GUI callback accepted");
        System.out.println("R1208_ORIGINAL_TWO_CLASS_SOURCE_JAVA8_PASS "+
            "sessions=256 sources=2 preArmIgnored=1 midTickIgnored=1 "+
            "duplicateArmDenied=1 restored=NOT_TESTED_IN_FIXTURE "+
            "originalMinecraft=UNVERIFIED physicalInput=UNVERIFIED "+
            "moduleEnabled=0 gameWrites=0");
    }
}
