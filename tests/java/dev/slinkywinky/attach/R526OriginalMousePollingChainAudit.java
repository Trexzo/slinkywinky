package dev.slinkywinky.attach;

import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * R526: read-only ASM5 audit of original LWJGL2 Mouse.next() -> ave.s()V
 * -> axu.k()V -> Mouse event-data -> axu.a/b(III)V.
 *
 * Normal bytecode CFG only. No original-game hooks, input injection,
 * hardware identity, JNI writes, gameplay authority or module ACK.
 */
public final class R526OriginalMousePollingChainAudit implements Opcodes {
    private static final String MOUSE="org/lwjgl/input/Mouse";
    private static final String GUI="axu";
    private static final int CAP=20000;

    static final class Node {
        final int opcode;
        final Label target;
        final Label[] alternatives;
        final String called;
        Node(int op,Label to,Label[] options,String name) {
            opcode=op;target=to;alternatives=options;called=name;
        }
    }

    static final class PollPath {
        final int nextCalls,buttonReads,stateReads,xReads,yReads;
        final int guiHandlerCalls;
        final boolean directBooleanFork,pollTrueReachesGui,
            pollFalseReachesGui;
        PollPath(int next,int button,int state,int x,int y,int handler,
                 boolean direct,boolean yes,boolean no) {
            nextCalls=next;buttonReads=button;stateReads=state;
            xReads=x;yReads=y;guiHandlerCalls=handler;
            directBooleanFork=direct;pollTrueReachesGui=yes;
            pollFalseReachesGui=no;
        }
        boolean exactPollingToGui() {
            return nextCalls==1 && buttonReads==1 &&
                stateReads==1 && xReads==1 && yReads==1 &&
                guiHandlerCalls==1 && directBooleanFork &&
                pollTrueReachesGui && !pollFalseReachesGui;
        }
    }

    private static void require(boolean valid,String message) {
        if(!valid)throw new IllegalArgumentException("R526 "+message);
    }

    static PollPath inspect(byte[] minecraft,byte[] gui) {
        final ClassReader mcReader=new ClassReader(minecraft);
        final ClassReader guiReader=new ClassReader(gui);
        require("ave".equals(mcReader.getClassName()) &&
                GUI.equals(guiReader.getClassName()),
                "incorrect pinned original class identities");
        final List<Node> nodes=new ArrayList<Node>();
        final IdentityHashMap<Label,Integer> labels=
            new IdentityHashMap<Label,Integer>();
        final int[] methods={0};
        mcReader.accept(new ClassVisitor(ASM5) {
            @Override public MethodVisitor visitMethod(int access,
                    String name,String desc,String signature,
                    String[] exceptions) {
                if(!"s".equals(name) || !"()V".equals(desc))return null;
                require((access&(ACC_STATIC|ACC_ABSTRACT|ACC_NATIVE))==0,
                    "invalid original client game tick");
                ++methods[0];
                return new MethodVisitor(ASM5) {
                    void add(int opcode,Label target,Label[] options,
                             String called) {
                        if(nodes.size()>=CAP)
                            throw new IllegalArgumentException(
                                "R526 original tick too large for CFG");
                        nodes.add(new Node(opcode,target,options,called));
                    }
                    @Override public void visitLabel(Label label) {
                        labels.put(label,nodes.size());
                    }
                    @Override public void visitInsn(int opcode) {
                        add(opcode,null,null,null);
                    }
                    @Override public void visitIntInsn(int opcode,int value) {
                        add(opcode,null,null,null);
                    }
                    @Override public void visitVarInsn(int opcode,int local) {
                        add(opcode,null,null,null);
                    }
                    @Override public void visitTypeInsn(int opcode,String type) {
                        add(opcode,null,null,null);
                    }
                    @Override public void visitFieldInsn(int opcode,
                            String owner,String name,String desc) {
                        add(opcode,null,null,null);
                    }
                    @Override public void visitMethodInsn(int opcode,
                            String owner,String method,String desc,
                            boolean itf) {
                        String marker=null;
                        if(opcode==INVOKESTATIC && !itf &&
                           MOUSE.equals(owner) && "next".equals(method) &&
                           "()Z".equals(desc))marker="poll";
                        if(opcode==INVOKEVIRTUAL && !itf &&
                           GUI.equals(owner) && "k".equals(method) &&
                           "()V".equals(desc))marker="gui";
                        add(opcode,null,null,marker);
                    }
                    @Override public void visitInvokeDynamicInsn(String name,
                            String desc,org.objectweb.asm.Handle bootstrap,
                            Object... arguments) {
                        add(INVOKEDYNAMIC,null,null,null);
                    }
                    @Override public void visitJumpInsn(int opcode,
                            Label target) {
                        add(opcode,target,null,null);
                    }
                    @Override public void visitLdcInsn(Object value) {
                        add(LDC,null,null,null);
                    }
                    @Override public void visitIincInsn(int index,int increment) {
                        add(IINC,null,null,null);
                    }
                    @Override public void visitTableSwitchInsn(int min,int max,
                            Label fallback,Label... cases) {
                        Label[] all=new Label[cases.length+1];
                        all[0]=fallback;
                        System.arraycopy(cases,0,all,1,cases.length);
                        add(TABLESWITCH,null,all,null);
                    }
                    @Override public void visitLookupSwitchInsn(Label fallback,
                            int[] keys,Label[] cases) {
                        Label[] all=new Label[cases.length+1];
                        all[0]=fallback;
                        System.arraycopy(cases,0,all,1,cases.length);
                        add(LOOKUPSWITCH,null,all,null);
                    }
                    @Override public void visitMultiANewArrayInsn(
                            String desc,int dimensions) {
                        add(MULTIANEWARRAY,null,null,null);
                    }
                };
            }
        },ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        require(methods[0]==1,"missing exact original ave.s()V");
        final int[] fields={0,0,0,0};
        final int[] handler={0};
        guiReader.accept(new ClassVisitor(ASM5) {
            @Override public MethodVisitor visitMethod(int access,
                    String name,String desc,String signature,
                    String[] exceptions) {
                if(!"k".equals(name) || !"()V".equals(desc))return null;
                require((access&(ACC_STATIC|ACC_ABSTRACT|ACC_NATIVE))==0,
                    "invalid GUI input handler");
                ++handler[0];
                return new MethodVisitor(ASM5) {
                    @Override public void visitMethodInsn(int opcode,
                            String owner,String name,String desc,
                            boolean itf) {
                        if(opcode!=INVOKESTATIC || itf ||
                           !MOUSE.equals(owner))return;
                        if("getEventButton".equals(name) &&
                           "()I".equals(desc))++fields[0];
                        if("getEventButtonState".equals(name) &&
                           "()Z".equals(desc))++fields[1];
                        if("getEventX".equals(name) &&
                           "()I".equals(desc))++fields[2];
                        if("getEventY".equals(name) &&
                           "()I".equals(desc))++fields[3];
                    }
                };
            }
        },ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        require(handler[0]==1,"missing exact axu.k()V");
        int polls=0,guiCalls=0,at=-1;
        for(int i=0;i<nodes.size();i++) {
            if("poll".equals(nodes.get(i).called)) {
                ++polls;at=i;
            }
            if("gui".equals(nodes.get(i).called))++guiCalls;
        }
        boolean fork=false,yes=false,no=false;
        if(polls==1 && at+1<nodes.size()) {
            Node condition=nodes.get(at+1);
            if(condition.opcode==IFEQ || condition.opcode==IFNE) {
                Integer target=labels.get(condition.target);
                if(target!=null && target>=0 &&
                   target<nodes.size()) {
                    fork=true;
                    final int positive=condition.opcode==IFEQ?
                        at+2:target;
                    final int negative=condition.opcode==IFEQ?
                        target:at+2;
                    yes=reachableGui(nodes,labels,positive);
                    no=reachableGui(nodes,labels,negative);
                }
            }
        }
        return new PollPath(polls,fields[0],fields[1],
            fields[2],fields[3],guiCalls,fork,yes,no);
    }

    private static boolean reachableGui(List<Node> nodes,
            IdentityHashMap<Label,Integer> labels,int start) {
        final boolean[] seen=new boolean[nodes.size()];
        final ArrayDeque<Integer> pending=new ArrayDeque<Integer>();
        pending.add(start);
        while(!pending.isEmpty()) {
            int cursor=pending.removeFirst();
            if(cursor<0 || cursor>=nodes.size() || seen[cursor])continue;
            seen[cursor]=true;
            final Node node=nodes.get(cursor);
            if("gui".equals(node.called))return true;
            if(node.opcode==RETURN || node.opcode==ATHROW ||
               node.opcode==IRETURN || node.opcode==ARETURN ||
               node.opcode==LRETURN || node.opcode==DRETURN ||
               node.opcode==FRETURN)continue;
            if(node.target!=null) {
                final Integer jumped=labels.get(node.target);
                if(jumped==null)
                    throw new IllegalArgumentException(
                        "R526 unbound original control-flow label");
                pending.add(jumped);
                if(node.opcode!=GOTO && node.opcode!=JSR)
                    pending.add(cursor+1);
            } else if(node.alternatives!=null) {
                for(Label target:node.alternatives) {
                    final Integer jumped=labels.get(target);
                    if(jumped==null)
                        throw new IllegalArgumentException(
                            "R526 unbound original switch label");
                    pending.add(jumped);
                }
            } else pending.add(cursor+1);
        }
        return false;
    }

    private static byte[] testGui(boolean missingButton,
                                   boolean missingCoordinate,
                                   boolean missingState) {
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,GUI,null,
            "java/lang/Object",null);
        MethodVisitor m=writer.visitMethod(
            ACC_PUBLIC,"k","()V",null,null);
        m.visitCode();
        if(!missingButton)read(m,"getEventButton","()I");
        if(!missingCoordinate) {
            read(m,"getEventX","()I");
            read(m,"getEventY","()I");
        }
        if(!missingState)read(m,"getEventButtonState","()Z");
        m.visitInsn(RETURN);
        m.visitMaxs(1,1);
        m.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
    private static void read(MethodVisitor m,String name,String desc) {
        m.visitMethodInsn(INVOKESTATIC,MOUSE,name,desc,false);
        m.visitInsn(POP);
    }

    private static byte[] testMinecraft(boolean poll,boolean handler,
                                         boolean branch,boolean invert,
                                         boolean detached) {
        ClassWriter writer=new ClassWriter(0);
        writer.visit(V1_8,ACC_PUBLIC|ACC_SUPER,"ave",null,
            "java/lang/Object",null);
        MethodVisitor m=writer.visitMethod(
            ACC_PUBLIC,"s","()V",null,null);
        m.visitCode();
        Label beginning=new Label(),done=new Label();
        m.visitLabel(beginning);
        if(poll)
            m.visitMethodInsn(INVOKESTATIC,MOUSE,"next","()Z",false);
        else m.visitInsn(ICONST_1);
        if(branch)
            m.visitJumpInsn(invert?IFNE:IFEQ,done);
        else m.visitInsn(POP);
        if(handler && !detached) {
            m.visitInsn(ACONST_NULL);
            m.visitMethodInsn(INVOKEVIRTUAL,GUI,"k","()V",false);
        }
        m.visitJumpInsn(GOTO,done);
        m.visitLabel(done);
        m.visitInsn(RETURN);
        m.visitMaxs(1,1);
        m.visitEnd();
        if(detached) {
            MethodVisitor other=writer.visitMethod(
                ACC_PUBLIC,"other","()V",null,null);
            other.visitCode();
            other.visitInsn(ACONST_NULL);
            other.visitMethodInsn(INVOKEVIRTUAL,GUI,"k","()V",false);
            other.visitInsn(RETURN);
            other.visitMaxs(1,1);
            other.visitEnd();
        }
        writer.visitEnd();
        return writer.toByteArray();
    }

    /** R1168 counts direct original-client ave.s()V LWJGL value-call
     * sites, not the axu.k()V GUI input methods. Synthetic fixtures
     * and actual Mojang source are never linked into the loaded agent.
     */
    static int[] originalGameMouseValueSites(byte[] minecraft) {
        final int[] counts={0,0,0,0};
        new ClassReader(minecraft).accept(new ClassVisitor(ASM5) {
            @Override public MethodVisitor visitMethod(int access,String name,
                    String descriptor,String sig,String[] ex) {
                if(!"s".equals(name)||!"()V".equals(descriptor)||
                   (access&(ACC_STATIC|ACC_ABSTRACT|ACC_NATIVE))!=0)
                    return null;
                ++counts[0];
                return new MethodVisitor(ASM5) {
                    @Override public void visitMethodInsn(int op,
                            String owner,String method,String desc,
                            boolean itf) {
                        if(op!=INVOKESTATIC || itf ||
                           !"org/lwjgl/input/Mouse".equals(owner))return;
                        if("next".equals(method)&&"()Z".equals(desc))
                            ++counts[1];
                        if("getEventButton".equals(method)&&
                           "()I".equals(desc))++counts[2];
                        if("getEventButtonState".equals(method)&&
                           "()Z".equals(desc))++counts[3];
                    }
                };
            }
        },ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        return counts;
    }
    static boolean originalGameMouseValueSourceEligible(int[] counts) {
        return counts!=null && counts.length==4 &&
            counts[0]==1 && counts[1]==1 &&
            counts[2]>=1 && counts[2]<=64 &&
            counts[3]>=1 && counts[3]<=64;
    }

    /** R1187: the separate original axu.k()V handler owns its own
     * mouse button/state reads. This is NOT a second ave.s()V polling
     * source; no loaded class is woven by this audit.
     */
    static int[] originalGuiMouseValueSites(byte[] gui) {
        final int[] counts={0,0,0};
        final ClassReader reader=new ClassReader(gui);
        require(GUI.equals(reader.getClassName()),
                "R1187 original mouse handler class was not axu");
        reader.accept(new ClassVisitor(ASM5) {
            @Override public MethodVisitor visitMethod(int access,String name,
                    String descriptor,String sig,String[] ex) {
                if(!"k".equals(name)||!"()V".equals(descriptor)||
                   (access&(ACC_STATIC|ACC_ABSTRACT|ACC_NATIVE))!=0)
                    return null;
                ++counts[0];
                return new MethodVisitor(ASM5) {
                    @Override public void visitMethodInsn(int op,
                            String owner,String method,String desc,
                            boolean itf) {
                        if(op!=INVOKESTATIC || itf || !MOUSE.equals(owner))
                            return;
                        if("getEventButton".equals(method)&&"()I".equals(desc))
                            ++counts[1];
                        if("getEventButtonState".equals(method)&&"()Z".equals(desc))
                            ++counts[2];
                    }
                };
            }
        },ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        return counts;
    }
    static boolean originalGuiMouseValueSourceEligible(int[] counts) {
        return counts!=null && counts.length==3 &&
            counts[0]==1 && counts[1]==1 && counts[2]==1;
    }

    static void syntheticSmoke() {
        final int[] guiValues=originalGuiMouseValueSites(
            testGui(false,false,false));
        require(originalGuiMouseValueSourceEligible(guiValues),
            "R1187 exact GUI mouse value source missing");
        require(!originalGuiMouseValueSourceEligible(
                originalGuiMouseValueSites(testGui(true,false,false))),
            "R1187 missing GUI button call admitted");
        require(!originalGuiMouseValueSourceEligible(
                originalGuiMouseValueSites(testGui(false,false,true))),
            "R1187 missing GUI state call admitted");
        System.out.println(
            "R1187_SPLIT_ORIGINAL_MOUSE_VALUE_OWNERS_SYNTHETIC_PASS "+
            "gameTick=ave.s handler=axu.k duplicateMousePoll=0 "+
            "gameWrites=0 hardwareInput=UNVERIFIED");
        final int[] onlyNext=originalGameMouseValueSites(
            testMinecraft(true,true,true,false,false));
        require(onlyNext[0]==1 && onlyNext[1]==1 &&
                onlyNext[2]==0 && onlyNext[3]==0 &&
                !originalGameMouseValueSourceEligible(onlyNext),
            "R1168 Mouse.next alone was mistaken for a button-state source");
        final byte[] gui=testGui(false,false,false);
        PollPath okay=inspect(
            testMinecraft(true,true,true,false,false),gui);
        require(okay.exactPollingToGui(),
                "valid original-shaped polling path not recognized");
        require(!inspect(testMinecraft(false,true,true,false,false),gui)
                    .exactPollingToGui(),
                "Mouse.next() absent but event loop admitted");
        require(!inspect(testMinecraft(true,false,true,false,false),gui)
                    .exactPollingToGui(),
                "missing original GUI call admitted");
        require(!inspect(testMinecraft(true,true,false,false,false),gui)
                    .exactPollingToGui(),
                "uncontrolled poll result admitted");
        require(!inspect(testMinecraft(true,true,true,true,false),gui)
                    .exactPollingToGui(),
                "inverted poll admitted");
        require(!inspect(testMinecraft(true,false,true,false,true),gui)
                    .exactPollingToGui(),
                "GUI handler detached from tick admitted");
        require(!inspect(testMinecraft(true,true,true,false,false),
                    testGui(true,false,false)).exactPollingToGui(),
                "absent event button admitted");
        require(!inspect(testMinecraft(true,true,true,false,false),
                    testGui(false,true,false)).exactPollingToGui(),
                "missing LWJGL coordinates admitted");
        require(!inspect(testMinecraft(true,true,true,false,false),
                    testGui(false,false,true)).exactPollingToGui(),
                "missing event state admitted");
        boolean swapped=false;
        try{inspect(gui,testMinecraft(true,true,true,false,false));}
        catch(IllegalArgumentException right){swapped=true;}
        require(swapped,"swapped original class identities admitted");
        System.out.println(
            "R526_MOUSE_NEXT_TO_GUI_POLL_SYNTHETIC_NEGATIVES_PASS "+
            "cases=10 readOnly=1 physicalInput=unverified");
    }

    public static void main(String[] args)throws Exception {
        syntheticSmoke();
        if(args.length==0)return;
        require(args.length==1,
            "only one pinned original Mojang 1.8.9 JAR is permitted");
        R171VanillaJarInputSurface.inspectPinnedJar(args[0]);
        try(ZipFile jar=new ZipFile(Paths.get(args[0]).toFile())) {
            final byte[] minecraft=
                RenderCallsiteAudit.entry(jar,"ave.class");
            final byte[] gui=RenderCallsiteAudit.entry(jar,"axu.class");
            PollPath source=inspect(minecraft,gui);
            require(R494VanillaGuiInputEdgeAudit.exactCandidateIngress(
                    R494VanillaGuiInputEdgeAudit.inspect(minecraft,gui)),
                "R496 original tick and GUI callback chain changed");
            require(R497VanillaGuiMouseBranchAudit.exactSourcePressRelease(
                    R497VanillaGuiMouseBranchAudit.inspect(gui)),
                "R500 original press/release event-state fork changed");
            require(source.exactPollingToGui(),
                "Mojang original Mouse.next() polling ownership changed");
            // R1168 read-only compatibility signal: the latest original
            // shadow uses precisely these *game-tick* button/state sites,
            // not the already proven GUI axu.k()V sites. A missing site
            // remains BLOCKED until a separately grounded mapping exists.
            final int[] mouseSites=originalGameMouseValueSites(minecraft);
            final boolean queuedCompatible=
                originalGameMouseValueSourceEligible(mouseSites);
            final int[] guiSites=originalGuiMouseValueSites(gui);
            require(originalGuiMouseValueSourceEligible(guiSites),
                "R1187 original GUI mouse value source missing");
            // If ave.s has no direct button/state reads, its current
            // single-method shadow weaver cannot see axu.k values.
            // Source provenance does not authorize a two-class live
            // instrumentation operation; that requires separate
            // loaded axu admission and verified retirement.
            System.out.println(
                "R1187_PINNED_MOJANG_SPLIT_MOUSE_VALUE_SOURCE_AUDITED "+
                "aveNext="+mouseSites[1]+
                " aveButton="+mouseSites[2]+
                " aveState="+mouseSites[3]+
                " axuHandler="+guiSites[0]+
                " axuButton="+guiSites[1]+
                " axuState="+guiSites[2]+
                " twoClassLiveHook=UNVERIFIED gameWrites=0");
            if(!queuedCompatible)
                System.out.println(
                    "R1187_SINGLE_METHOD_ORIGINAL_MOUSE_SHADOW_BLOCKED "+
                    "requires=source-pinned-axu.k-admission");
            System.out.println(
                "R1168_PINNED_MOJANG_AVE_S_MOUSE_VALUE_SOURCE_AUDITED "+
                "method="+mouseSites[0]+" next="+mouseSites[1]+
                " button="+mouseSites[2]+" state="+mouseSites[3]+
                " queuedShadowEligible="+(queuedCompatible?1:0)+
                " originalPhysicalMouse=UNVERIFIED gameWrites=0");
            System.out.println(queuedCompatible?
                "R1168_ORIGINAL_MOUSE_QUEUED_SHADOW_STATIC_SOURCE_ELIGIBLE":
                "R1168_ORIGINAL_MOUSE_QUEUED_SHADOW_STATIC_SOURCE_BLOCKED");
            System.out.println(
                "R526_PINNED_MOJANG_189_MOUSE_POLL_CHAIN_PASS "+
                "tick=ave.s()V poll=Mouse.next()Z handler=axu.k()V "+
                "eventFields=button,state,x,y callbacks=a/b(III)V "+
                "normalCFG=sourceOnly physicalMouse=unverified");
            System.out.println(
                "R526_STATIC_ONLY_NO_INPUT_HOOK_NO_GAMEPLAY_ACK");
        }
    }

    private R526OriginalMousePollingChainAudit(){}
}
