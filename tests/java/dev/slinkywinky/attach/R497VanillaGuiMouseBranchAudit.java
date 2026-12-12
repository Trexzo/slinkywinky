package dev.slinkywinky.attach;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * R497 — source-only CFG probe of axu.k()V's original Mouse event-state fork.
 * Does not load Minecraft classes, capture physical events or modify the game.
 * The inferred branch semantics are diagnostics until exact-source accepted.
 */
public final class R497VanillaGuiMouseBranchAudit implements Opcodes {
    private static final String MOUSE="org/lwjgl/input/Mouse";
    private static final String GUI="axu";
    private static final String EVENT="getEventButtonState";
    private static final String BOOL="()Z";
    private static final String CALLBACK="(III)V";
    private static final int CAP=4096;

    static final class Node {
        final int opcode;
        final Label target;
        final Label[] alternatives;
        final String called;
        Node(int opcode,Label target,Label[] alternatives,String called) {
            this.opcode=opcode;this.target=target;
            this.alternatives=alternatives;this.called=called;
        }
    }

    static final class Branch {
        final boolean admitted;
        final int conditional;
        final String pressed, released;
        Branch(boolean admitted,int conditional,String pressed,String released) {
            this.admitted=admitted;this.conditional=conditional;
            this.pressed=pressed;this.released=released;
        }
        String report() {
            return "conditional="+conditional+
                   " trueReach="+pressed+" falseReach="+released+
                   " sourceOnly=1 physicalInput=unverified";
        }
    }

    static Branch inspect(byte[] source) {
        final ClassReader cr=new ClassReader(source);
        if(!GUI.equals(cr.getClassName()))
            throw new IllegalArgumentException("Only original axu source-shaped class");
        final ArrayList<Node> nodes=new ArrayList<Node>();
        final IdentityHashMap<Label,Integer> labels=new IdentityHashMap<Label,Integer>();
        final int[] methods={0};
        cr.accept(new ClassVisitor(ASM5) {
            @Override public MethodVisitor visitMethod(int access,String name,
                    String descriptor,String signature,String[] exceptions) {
                if(!"k".equals(name)||!"()V".equals(descriptor))return null;
                if((access & (ACC_STATIC|ACC_ABSTRACT|ACC_NATIVE))!=0)
                    throw new IllegalArgumentException("Unadmitted GUI mouse owner");
                ++methods[0];
                return new MethodVisitor(ASM5) {
                    void add(int opcode,Label target,Label[] alternatives,
                            String called) {
                        if(nodes.size()>=CAP)
                            throw new IllegalArgumentException("Oversized CFG");
                        nodes.add(new Node(opcode,target,alternatives,called));
                    }
                    @Override public void visitLabel(Label label) {
                        labels.put(label,nodes.size());
                    }
                    @Override public void visitInsn(int opcode) {
                        add(opcode,null,null,null);
                    }
                    @Override public void visitVarInsn(int opcode,int index) {
                        add(opcode,null,null,null);
                    }
                    @Override public void visitIntInsn(int opcode,int operand) {
                        add(opcode,null,null,null);
                    }
                    @Override public void visitTypeInsn(int opcode,String type) {
                        add(opcode,null,null,null);
                    }
                    @Override public void visitFieldInsn(int opcode,String owner,
                            String name,String descriptor) {
                        add(opcode,null,null,null);
                    }
                    @Override public void visitLdcInsn(Object value) {
                        add(LDC,null,null,null);
                    }
                    @Override public void visitIincInsn(int index,int increment) {
                        add(IINC,null,null,null);
                    }
                    @Override public void visitMethodInsn(int opcode,String owner,
                            String name,String descriptor,boolean itf) {
                        String target=null;
                        if(opcode==INVOKESTATIC && MOUSE.equals(owner) &&
                           EVENT.equals(name) && BOOL.equals(descriptor))
                            target="state";
                        if(opcode==INVOKEVIRTUAL && GUI.equals(owner) &&
                           CALLBACK.equals(descriptor) &&
                           ("a".equals(name)||"b".equals(name)))
                            target=name;
                        add(opcode,null,null,target);
                    }
                    @Override public void visitInvokeDynamicInsn(String name,
                            String descriptor,org.objectweb.asm.Handle bootstrap,
                            Object... arguments) {
                        add(INVOKEDYNAMIC,null,null,null);
                    }
                    @Override public void visitJumpInsn(int opcode,Label label) {
                        add(opcode,label,null,null);
                    }
                    @Override public void visitTableSwitchInsn(int min,int max,
                            Label fallback,Label... choices) {
                        Label[] all=new Label[choices.length+1];
                        all[0]=fallback;
                        System.arraycopy(choices,0,all,1,choices.length);
                        add(TABLESWITCH,null,all,null);
                    }
                    @Override public void visitLookupSwitchInsn(Label fallback,
                            int[] keys,Label[] choices) {
                        Label[] all=new Label[choices.length+1];
                        all[0]=fallback;
                        System.arraycopy(choices,0,all,1,choices.length);
                        add(LOOKUPSWITCH,null,all,null);
                    }
                    @Override public void visitMultiANewArrayInsn(
                            String descriptor,int dimensions) {
                        add(MULTIANEWARRAY,null,null,null);
                    }
                };
            }
        },ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        if(methods[0]!=1 || nodes.isEmpty())
            throw new IllegalArgumentException("Missing exact GUI mouse owner");
        int state=-1;
        for(int i=0;i<nodes.size();++i) {
            if("state".equals(nodes.get(i).called)) {
                if(state!=-1)throw new IllegalArgumentException(
                    "Multiple physical-button-state branch sources");
                state=i;
            }
        }
        if(state<0 || state+1>=nodes.size())
            return new Branch(false,-1,"none","none");
        // Source proof only when IFEQ/IFNE consumes the direct returned
        // getEventButtonState boolean without intervening instructions.
        Node branch=nodes.get(state+1);
        if(branch.opcode!=IFEQ && branch.opcode!=IFNE)
            return new Branch(false,branch.opcode,"unproven","unproven");
        Integer jumpTarget=labels.get(branch.target);
        if(jumpTarget==null || jumpTarget<0 ||
           jumpTarget>=nodes.size())
            return new Branch(false,branch.opcode,"unresolved","unresolved");
        final int positive=branch.opcode==IFEQ?state+2:jumpTarget;
        final int negative=branch.opcode==IFEQ?jumpTarget:state+2;
        String trueReach=reachableCallbacks(nodes,labels,positive);
        String falseReach=reachableCallbacks(nodes,labels,negative);
        return new Branch(true,branch.opcode,trueReach,falseReach);
    }

    /**
     * R500: only the exact independently observed Mojang 1.8.9
     * mouse-fork semantics can label A as pressed and B as released.
     * Every other normal CFG mapping denies this semantic contract.
     */
    static boolean exactSourcePressRelease(Branch branch) {
        return branch!=null && branch.admitted &&
               branch.conditional==IFEQ &&
               "a".equals(branch.pressed) &&
               "b".equals(branch.released);
    }

    private static String reachableCallbacks(List<Node> nodes,
            IdentityHashMap<Label,Integer> labels,int start) {
        final ArrayDeque<Integer> pending=new ArrayDeque<Integer>();
        final boolean[] seen=new boolean[nodes.size()];
        final Set<String> calls=new LinkedHashSet<String>();
        pending.add(start);
        while(!pending.isEmpty()) {
            int cursor=pending.removeFirst();
            if(cursor<0 || cursor>=nodes.size() || seen[cursor])continue;
            seen[cursor]=true;
            Node insn=nodes.get(cursor);
            if("a".equals(insn.called)||"b".equals(insn.called))
                calls.add(insn.called);
            if(insn.opcode==RETURN || insn.opcode==ATHROW ||
               insn.opcode==IRETURN || insn.opcode==ARETURN ||
               insn.opcode==LRETURN || insn.opcode==DRETURN ||
               insn.opcode==FRETURN)continue;
            if(insn.target!=null) {
                Integer at=labels.get(insn.target);
                if(at==null)throw new IllegalArgumentException("Unbound CFG label");
                pending.add(at);
                if(insn.opcode!=GOTO && insn.opcode!=JSR)
                    pending.add(cursor+1);
            } else if(insn.alternatives!=null) {
                for(Label target:insn.alternatives) {
                    Integer at=labels.get(target);
                    if(at==null)throw new IllegalArgumentException(
                        "Unbound switch label");
                    pending.add(at);
                }
            } else pending.add(cursor+1);
        }
        if(calls.isEmpty())return "none";
        StringBuilder text=new StringBuilder();
        for(String name:calls) {
            if(text.length()>0)text.append(",");
            text.append(name);
        }
        return text.toString();
    }

    private static byte[] testGui(boolean invert,boolean dropBranch) {
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,GUI,null,
            "java/lang/Object",null);
        MethodVisitor m=writer.visitMethod(ACC_PUBLIC,"k","()V",null,null);
        m.visitCode();
        m.visitMethodInsn(INVOKESTATIC,MOUSE,EVENT,BOOL,false);
        Label falseCase=new Label(),done=new Label();
        if(!dropBranch)m.visitJumpInsn(IFEQ,falseCase);
        else m.visitInsn(POP);
        callback(m,invert?"b":"a");
        m.visitJumpInsn(GOTO,done);
        m.visitLabel(falseCase);
        callback(m,invert?"a":"b");
        m.visitLabel(done);
        m.visitInsn(RETURN);
        m.visitMaxs(4,1);
        m.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
    private static void callback(MethodVisitor m,String name) {
        m.visitVarInsn(ALOAD,0);
        m.visitInsn(ICONST_0);
        m.visitInsn(ICONST_0);
        m.visitInsn(ICONST_0);
        m.visitMethodInsn(INVOKEVIRTUAL,GUI,name,CALLBACK,false);
    }

    private static void require(boolean valid,String message) {
        if(!valid)throw new AssertionError("R497 "+message);
    }

    static void syntheticSmoke() {
        Branch good=inspect(testGui(false,false));
        require(exactSourcePressRelease(good),
                "boolean true/false normal edges confused");
        Branch inverted=inspect(testGui(true,false));
        require(inverted.admitted && "b".equals(inverted.pressed) &&
                "a".equals(inverted.released) &&
                !exactSourcePressRelease(inverted),
                "inverted callbacks silently admitted as normal");
        Branch absent=inspect(testGui(false,true));
        require(!absent.admitted && !exactSourcePressRelease(absent),
                "missing direct event-state conditional invented provenance");
        boolean incorrectOwner=false;
        try{inspect(new byte[0]);}
        catch(RuntimeException expected){incorrectOwner=true;}
        require(incorrectOwner,"untrusted classfile accepted");
        System.out.println("R497_ORIGINAL_MOUSE_BRANCH_SYNTHETIC_PROOF_PASS "+
            "normal=true:a,false:b inversion=detected missingBranch=refused");
    }

    public static void main(String[] args)throws Exception {
        syntheticSmoke();
        if(args.length==0)return;
        require(args.length==1,"only exact pinned original 1.8.9 JAR");
        R171VanillaJarInputSurface.inspectPinnedJar(args[0]);
        Path jar=Paths.get(args[0]);
        try(ZipFile zip=new ZipFile(jar.toFile())) {
            Branch source=inspect(RenderCallsiteAudit.entry(zip,"axu.class"));
            require(exactSourcePressRelease(source),
                "original Mojang mouse press/release semantics changed");
            System.out.println(
                "R500_ORIGINAL_MOJANG_189_MOUSE_SEMANTICS_PASS "+
                "pressed=axu.a(III)V released=axu.b(III)V "+
                "source=Mouse.getEventButtonState directIFEQ=153 "+
                "physicalInput=unverified");
            System.out.println("R497_OFFICIAL_MOJANG_189_MOUSE_FORK_OBSERVED "+
                source.report());
            System.out.println("R497_READ_ONLY_GAME_CLASS_BYTES_UNCHANGED");
        }
    }
}
