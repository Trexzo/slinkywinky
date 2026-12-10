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
    public static void main(String[] args)throws Exception {
        must(args.length==0,"no original client or process arguments");
        byte[] game=OriginalTwoClassMouseTrial.weaveGame(make("ave"));
        byte[] gui=OriginalTwoClassMouseTrial.weaveGui(make("axu"));
        must(game.length>make("ave").length &&
             gui.length>make("axu").length,
             "expected two original shaped bytecode copies");
        for(int i=0;i<256;i++){
            OriginalTwoClassMouseTrial.Session s=OriginalTwoClassMouseTrial.testSession();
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
        wrong.tickStart();
        Thread foreign=new Thread(new Runnable(){
            @Override public void run(){wrong.button(0);}
        });
        foreign.start();foreign.join(3000L);
        must(!foreign.isAlive()&&wrong.snapshot()[6]==1,
             "foreign original GUI callback accepted");
        System.out.println("R1208_ORIGINAL_TWO_CLASS_SOURCE_JAVA8_PASS "+
            "sessions=256 sources=2 restored=NOT_TESTED_IN_FIXTURE "+
            "originalMinecraft=UNVERIFIED physicalInput=UNVERIFIED "+
            "moduleEnabled=0 gameWrites=0");
    }
}
