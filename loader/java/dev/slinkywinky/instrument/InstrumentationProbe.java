package dev.slinkywinky.instrument;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import dev.slinkywinky.SourceRuntimePreview;
import dev.slinkywinky.SourcePacketReadOnlyQueue;
import java.lang.ref.WeakReference;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Opt-in, read-only, bounded Java 8 tick-hook experiment. */
public final class InstrumentationProbe {
    private static final String PREFIX = "[SlinkyWinkyInstrument] ";
    private static final AtomicInteger ticks = new AtomicInteger();
    private static final int DEFAULT_TICK_LIMIT = 20;
    // Stop-command driven observation is still bounded if the operator forgets to stop.
    // 36,000 client ticks are approximately 30 minutes at nominal 20 TPS.
    private static final int MAX_CONTINUOUS_TICKS = 36000;
    private static final AtomicBoolean stopRequested = new AtomicBoolean();
    // An extended diagnostic is bounded and explicitly authorized by the loader.
    private static volatile int tickLimit = DEFAULT_TICK_LIMIT;
    private static final AtomicBoolean cleanupStarted = new AtomicBoolean();
    private static final AtomicBoolean hookInstalled = new AtomicBoolean();
    private static volatile boolean active;
    private static volatile Instrumentation installedVia;
    private static volatile Class<?> installedClass;
    private static volatile byte[] originalClassFingerprint;
    private static native int nativeZeroActionTick();
    private static native long nativeOpenObservation();
    private static native int nativeEnableStopSignal(long handle);
    private static native int nativePollStopSignal(long handle);
    // R467.1: preserve the original six-argument native observation wire.
    // Read-only Sprint source fields use a NEW JNI symbol; never mutate the
    // old method descriptor or silently reinterpret its default values.
    private static native int nativeObserveFrame(long handle,long timeMs,long generation,int flags,
                                                  double[] xyz,float[] angles);
    private static native int nativeObserveFrameWithSprint(long handle,long timeMs,long generation,int flags,
                                                  double[] xyz,float[] angles,
                                                  boolean sprintKnown,boolean sprinting);
    // R468 keeps both earlier observation ABI symbols unchanged.
    // guiScreenState is -1 unknown, 0 original screen absent, 1 present.
    private static native int nativeObserveFrameWithGuiSource(long handle,long timeMs,long generation,int flags,
                                                  double[] xyz,float[] angles,
                                                  boolean sprintKnown,boolean sprinting,int guiScreenState);
    // R466 native owner copy-only Sprint observation, not a module state.
    private static native long[] nativeReadOriginalSprintSource(long handle);
    private static native long[] nativeReadOriginalSprintOwner(long handle);
    private static native long[] nativeReadOriginalSprintOwnerWithGui(long handle);
    private static native int nativeCloseObservation(long handle);
    // R1270 original source -> real R211 C++ module owner, source-thread only.
    private static native long nativeR1270OriginalOwnerOpen();
    private static native long[] nativeR1270OriginalOwnerTick(
        long handle,long tick,int requestedMask,int jumpTicks,
        float forward,boolean usingItem,boolean observedSprinting);
    private static native int nativeR1270OriginalOwnerPostEffect(
        long handle,long tick,int requestedMask,int jumpAfter,
        boolean jumpWrote,boolean sprintWrote,
        boolean sprintObserved,boolean sprintAfter);
    private static native int nativeR1270OriginalOwnerClose(long handle);
    static long r1270OriginalOwnerOpen(){
        return nativeR1270OriginalOwnerOpen();
    }
    static long[] r1270OriginalOwnerTick(
        long handle,long tick,int requestedMask,int jumpTicks,
        float forward,boolean usingItem,boolean observedSprinting){
        return nativeR1270OriginalOwnerTick(handle,tick,requestedMask,
            jumpTicks,forward,usingItem,observedSprinting);
    }
    static boolean r1270OriginalOwnerPostEffect(
        long handle,long tick,int requestedMask,int jumpAfter,
        boolean jumpWrote,boolean sprintWrote,
        boolean sprintObserved,boolean sprintAfter){
        return nativeR1270OriginalOwnerPostEffect(handle,tick,requestedMask,
            jumpAfter,jumpWrote,sprintWrote,
            sprintObserved,sprintAfter)==1;
    }
    static boolean r1270OriginalOwnerClose(long handle){
        return nativeR1270OriginalOwnerClose(handle)==1;
    }
    // R1130: five thin symbol bridges into the exact SAME first-party
    // C++ R536 JNI NoHitDelayController. Proposals only: no game write,
    // input replay, field action or actual Minecraft module activation.
    private static native long nativeR1130NoHitCreate();
    private static native boolean nativeR1130NoHitRequest(long h,boolean requested);
    private static native long[] nativeR1130NoHitState(long h);
    private static native long[] nativeR1130NoHitEvaluate(
        long h,long[] clocks,int[] context);
    private static native void nativeR1130NoHitClose(long h);
    // R513 original GuiScreen uses the already-existing R467/R468
    // JNI observation + real C++ Sprint owner, NEVER a second fake
    // native manager and NEVER a GUI-driven request/ACK.
    static long r513OpenNativeOwner() {
        return nativeOpenObservation();
    }
    static int r513ObserveNativeOwner(long handle,ObservedState.Frame frame) {
        return nativeObserveFrameWithGuiSource(
            handle,frame.timeMs,frame.generation,frame.flags,
            frame.xyz,frame.angles,frame.sprintKnown,frame.sprinting,1);
    }
    static long[] r513ReadNativeOwner(long handle) {
        return nativeReadOriginalSprintOwnerWithGui(handle);
    }
    static boolean r513CloseNativeOwner(long handle) {
        return nativeCloseObservation(handle)==1;
    }
    /** R53: read-only native sample status, query on the owning client thread. */
    private static native double[] nativeReadObservationStatus(long handle);
    /** Read-only cross-thread copy; null for unknown, closed or unpublished sessions.
     * The tenth item is a strictly increasing per-session publication sequence.
     */
    private static native double[] nativeReadPublishedStatus(long handle);
    private static volatile long nativeContext;
    private static volatile boolean nativeSessionCloseOk;
    // R258: one read-only source envelope per actual admitted Minecraft
    // client-thread tick; never produces module actions or game writes.
    private static R258Event8ReadOnlyObservation event8Observation;
    // R60: counters are owned solely by the admitted Minecraft client thread.
    // They record validated read-only frames, never entity identities or locations.
    private static int acceptedFrames, worldPlayerFrames, rayTargetFrames, generationChanges;
    private static long lastAcceptedGeneration = -1L;
    // R359: set only after claiming original agent owner, never a global flag.
    private static volatile boolean r358SourceReadOnly;
    // R468: only exact SHA-pinned original source mode can bind this
    // already-audited ave.A().m/Laxu; read-only GUI observer.
    private static OriginalGuiScreenProbe r468GuiScreenProbe;
    private static final String R358_ORIGINAL_AVE_SHA256 =
        "430a17aa1911bcd0251aa4dcecb013b6c5b251bb5d0122c7305de0e36dc33e82";
    private static SourceRuntimePreview r358Source;
    private static SourceAttackTickFence r360AttackFence;
    private static SourceClickAttackFence r362ClickFence;
    private static volatile boolean r362ExactClickMode,r362CallbackFault;
    // R1091: ONLY the independently opted-in original click diagnostic
    // reuses the already SHA-pinned ave.aw()V normal-return callback.
    // Read-only: never touches a JNI gameplay controller or field writer.
    private static volatile boolean r1090OriginalCounterReadOnly;
    private static OriginalVanillaClickCounter189Port r1090CounterSource;
    private static long r1090ClickCounterReads,r1090CounterTickReads,
                        r1090LastCounterSequence;
    private static volatile boolean r1130NoHitShadowReadOnly;
    private static long r1130NoHitShadowHandle,r1130NoHitShadowProposals,
                        r1130NoHitShadowEvents,r1130NoHitShadowLastSequence;
    private static boolean r1130NoHitShadowClosed;
    // R1155: original ave.s()V LWJGL2 Mouse queue primitive-only
    // correlation. Not an authenticated hardware mouse press and never
    // an authorization to write the original cooldown field.
    private static OriginalVanillaMousePressCandidate189 r1151MouseCandidate;
    private static int r1151MouseMatchedClickReturns,
                       r1151TotalPolls,r1151PressCandidates;
    private static boolean r1151MouseRetired;
    private static Thread r362OwnerThread;
    private static int r358Executed,r358CandidateTargets,r360AttackCallbacks;
    private static long r362ClickReturns,r362AcceptedClicks;
    // R366: exact original NetworkManager packet bridge. Explicit opt-in
    // and NO source packet hold/replay, only read-only proposals.
    private static final String R365_ORIGINAL_EK_SHA256 =
        "0b898cf41a16e432dd4e873ed3bfbaf2536c149d44269910f31dca5f242d9436";
    private static volatile boolean r366PacketMode,r366PacketFault;
    private static volatile Vanilla189OutboundPrimitiveQueue r366Outbound;
    private static volatile WeakReference<Object> r368ActiveNetworkManager;
    private static volatile Class<?> installedNetworkClass;
    private static volatile byte[] networkOriginalClassFingerprint;
    private static Class<?> r366PacketBase,r366MovementBase;
    private static Class<?> r369AttackBase,r369ActionBase,r369ActionEnum;
    private static long r369AttackPackets,r369StopSprintPackets;
    private static long r370AttackReleases,r370SprintReleases,r370PositionsRecorded;
    private static long r366WorldGeneration,r366Packets,r366NativeEvent3,r366HoldProposals;

    private static byte[] sha256(byte[] bytes) {
        try { return MessageDigest.getInstance("SHA-256").digest(bytes); }
        catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("JDK SHA-256 missing", impossible);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) out.append(String.format("%02x", b & 0xff));
        return out.toString();
    }
    private static boolean recognized(String name, boolean test) {
        return test ? "dev.slinkywinky.attach.AttachTarget".equals(name) :
            ("net.minecraft.client.Minecraft".equals(name) || "ave".equals(name));
    }
    private static boolean isTickMethod(String method,boolean test,boolean vanilla) {
        if(test) return "tick".equals(method);
        return vanilla?"s".equals(method):
            ("runTick".equals(method)||"func_71407_l".equals(method));
    }

    private static int parseExtendedLimit(String value) {
        if ("120".equals(value)) return 120;
        if ("600".equals(value)) return 600;
        throw new IllegalArgumentException("Unsupported diagnostic tick limit");
    }

    /**
     * R366 observational original NetworkManager ek.a(Lff;)V ENTRY.
     * The packet argument is used transiently to copy primitive metadata;
     * this callback NEVER retains a Packet, Channel, World or JNI reference.
     * Network sends always continue through the original method unmodified.
     */
    public static void onOriginalOutboundPacket(Object manager,Object packet){
        if(!active||!r366PacketMode)return;
        try{
            final Class<?> bound=installedNetworkClass;
            if(bound==null||manager==null||manager.getClass()!=bound)
                throw new IllegalStateException("R366 unknown network owner");
            final WeakReference<Object> owner=r368ActiveNetworkManager;
            // A second original ek may still send while a world changes.
            // Ignore it: never associate a stale channel with active JNI e3.
            if(owner==null||owner.get()!=manager)return;
            final Vanilla189OutboundPrimitiveQueue ingress=r366Outbound;
            if(ingress!=null&&!ingress.observe(packet,System.nanoTime()))
                r366PacketFault=true;
        }catch(Throwable fail){
            // Never propagate into NetworkManager/sendPacket.
            r366PacketFault=true;
        }
    }

    /**
     * R362 normal RETURN from SHA-pinned original ave.aw()V / clickMouse.
     * Never throws into the game, never cancels a real click and never alters
     * an on-wire packet. Errors abort the finite diagnostic on next tick.
     */
    public static void onOriginalClickReturn(){
        if(!active||!r362ExactClickMode)return;
        if(r362OwnerThread==null||r362ClickFence==null||r358Source==null)return;
        try{
            if(Thread.currentThread()!=r362OwnerThread)
                throw new IllegalStateException("R362 click callback on foreign game thread");
            final ObservedState.AttackClockFrame evidence=
                ObservedState.captureOnOriginalClickReturn();
            ++r362ClickReturns;
            if(evidence!=null&&r362ClickFence.onClick(
                evidence.generation,evidence.clock)){
                final long n=ticks.get();
                if(n<=0)throw new IllegalStateException("No admitted original game tick");
                final SourceRuntimePreview.Receipt attack=r358Source.observe(
                    evidence.worldToken,evidence.playerToken,evidence.generation,n,
                    SourceRuntimePreview.LAG_RANGE_ATTACK,
                    new int[]{1,1},new double[0]);
                if(attack.sourceEvent!=15||attack.at(2)!=1||attack.at(3)!=1)
                    throw new IllegalStateException("R362 native e15 click receipt denied");
                if(r1090OriginalCounterReadOnly) {
                    final OriginalVanillaClickCounter189Port source=
                        r1090CounterSource;
                    if(source==null)
                        throw new IllegalStateException(
                            "R1091 original click counter not source-bound");
                    final OriginalVanillaClickCounter189Port.Sample sample=
                        source.read();
                    if(sample.sequence<=r1090LastCounterSequence ||
                       sample.leftClickCounter<0 ||
                       sample.leftClickCounter>10000)
                        throw new IllegalStateException(
                            "R1091 stale/unbounded original cooldown receipt");
                    r1090LastCounterSequence=sample.sequence;
                    if(r1130NoHitShadowReadOnly) {
                        final long h=r1130NoHitShadowHandle;
                        if(h<=0 || evidence.generation<=0 ||
                           sample.sequence<=r1130NoHitShadowLastSequence)
                            throw new IllegalStateException(
                                "R1134 shadow native source stale or unbound");
                        // Original ave.aw()V normal-return is ONE genuine
                        // Minecraft click-function event, but does NOT prove
                        // a hardware left-mouse press or target kind.
                        // Always use mode 0 and UNKNOWN target, and never
                        // call an original field writer even if C++ proposes.
                        final long[] decision=nativeR1130NoHitEvaluate(
                            h,new long[]{evidence.generation,sample.sequence},
                            new int[]{1,1,sample.leftClickCounter,0,0,0,0});
                        final long expectedClear=sample.leftClickCounter>0?1:0;
                        if(decision==null || decision.length!=7 ||
                           decision[0]!=1 || decision[1]!=1 ||
                           decision[2]!=1 || decision[3]!=1 ||
                           decision[4]!=expectedClear ||
                           decision[5]!=0 ||
                           decision[6]!=evidence.generation)
                            throw new IllegalStateException(
                                "R1134 native R536 shadow event14 proposal contradicted source");
                        // R1148 require a SECOND independent JNI state
                        // read after the native policy evaluation. A lone
                        // proposal array cannot claim an active, current
                        // first-party C++ module owner.
                        final long[] after=nativeR1130NoHitState(h);
                        if(after==null || after.length!=4 ||
                           after[0]!=1 || after[1]!=1 ||
                           after[2]!=1 || after[3]!=evidence.generation)
                            throw new IllegalStateException(
                                "R1148 first-party C++ native shadow state ACK drift");
                        r1130NoHitShadowLastSequence=sample.sequence;
                        ++r1130NoHitShadowEvents;
                        if(expectedClear==1)++r1130NoHitShadowProposals;
                        final OriginalVanillaMousePressCandidate189 queued=
                            r1151MouseCandidate;
                        final boolean correlated=queued!=null &&
                            queued.correlateClick(ticks.get());
                        if(correlated) {
                            ++r1151MouseMatchedClickReturns;
                            if(r1151MouseMatchedClickReturns==1)
                                System.out.println(PREFIX+
                                    "R1155_ORIGINAL_LWJGL_PRIMARY_CANDIDATE_CORRELATED "+
                                    "sameClientTick=1 priorMouseQueuePress=1 "+
                                    "hardwareInput=UNVERIFIED nativeAction=0 "+
                                    "gameWrites=0");
                        }
                        if(r1130NoHitShadowEvents==1)
                            System.out.println(PREFIX+
                                "R1134_ORIGINAL_AVE_AW_CPP_EVENT14_SHADOW_PASS "+
                                "cooldown="+sample.leftClickCounter+
                                " nativeAdmitted=1 clearProposed="+expectedClear+
                                " actualPrimaryMouse=UNVERIFIED "+
                                "gameplayEnabled=0 fieldWrites=0");
                    }
                    if(++r1090ClickCounterReads==1)
                        System.out.println(PREFIX+
                            "R1091_ORIGINAL_AVE_AW_COOLDOWN_RETURN_READONLY_PASS "+
                            "source=ave.aw normalReturn=1 "+
                            "cooldown="+sample.leftClickCounter+" "+
                            "sameOwner=1 nativeAction=0 gameWrites=0 "+
                            "originalPhysicalMouse=UNVERIFIED");
                }
                ++r362AcceptedClicks;
                if(r362AcceptedClicks==1)
                    System.out.println(PREFIX+
                        "R362_REAL_ORIGINAL_CLICK_TO_NATIVE_E15 normalReturn=1 "+
                        "timestampMatched=1 gameWrites=0 packetWrites=0");
            }
        }catch(Throwable failure){
            r362CallbackFault=true;
            System.err.println(PREFIX+"R362_CLICK_CALLBACK_ABORT "+failure);
        }
    }

    /** R1155: after original Mouse.next()Z; copies a Boolean result only. */
    public static void onOriginalMouseNext(boolean available) {
        if(!active || !r1130NoHitShadowReadOnly || r362CallbackFault)return;
        try {
            if(Thread.currentThread()!=r362OwnerThread)
                throw new IllegalStateException("R1155 original queued mouse poll on foreign thread");
            final OriginalVanillaMousePressCandidate189 source=r1151MouseCandidate;
            if(source!=null)source.next(available);
        }catch(Throwable failure) {
            r362CallbackFault=true;
            System.err.println(PREFIX+"R1155_ORIGINAL_MOUSE_POLL_ABORT "+failure);
        }
    }
    /** R1241 source-pinned original game tick action, not an Attach-thread write. */
    public static void onR1241JumpTick(){
        OriginalVanillaNoJumpDelay189Trial.onOriginalTick();
    }
    /** R1205 independent original tick/Mouse.next source-only callbacks. */
    public static void onR1205TickStart(){OriginalTwoClassMouseTrial.tickStart();}
    public static void onR1205TickEnd(){OriginalTwoClassMouseTrial.tickEnd();}
    public static void onR1205MouseNext(boolean b){OriginalTwoClassMouseTrial.next(b);}

    /** R1155: after original Mouse.getEventButton()I; no new poll. */
    public static void onOriginalMouseButton(int button) {
        if(OriginalTwoClassMouseTrial.observing()){
            OriginalTwoClassMouseTrial.button(button);return;
        }
        if(!active || !r1130NoHitShadowReadOnly || r362CallbackFault)return;
        try {
            if(Thread.currentThread()!=r362OwnerThread)
                throw new IllegalStateException("R1155 original mouse button on foreign thread");
            final OriginalVanillaMousePressCandidate189 source=r1151MouseCandidate;
            if(source!=null)source.button(button);
        }catch(Throwable failure) {
            r362CallbackFault=true;
            System.err.println(PREFIX+"R1155_ORIGINAL_MOUSE_BUTTON_ABORT "+failure);
        }
    }
    /** R1155: after original Mouse.getEventButtonState()Z; no new poll. */
    public static void onOriginalMouseButtonState(boolean pressed) {
        if(OriginalTwoClassMouseTrial.observing()){
            OriginalTwoClassMouseTrial.state(pressed);return;
        }
        if(!active || !r1130NoHitShadowReadOnly || r362CallbackFault)return;
        try {
            if(Thread.currentThread()!=r362OwnerThread)
                throw new IllegalStateException("R1155 original mouse state on foreign thread");
            final OriginalVanillaMousePressCandidate189 source=r1151MouseCandidate;
            if(source!=null)source.state(pressed);
        }catch(Throwable failure) {
            r362CallbackFault=true;
            System.err.println(PREFIX+"R1155_ORIGINAL_MOUSE_STATE_ABORT "+failure);
        }
    }

    /** Runs on the actual target thread. Never changes Minecraft state. */
    public static void onGameTick() {
        if (!active) return;
        final int n = ticks.incrementAndGet();
        boolean nativeOk = false;
        ObservedState.Frame observed=null;
        try {
            if(r362CallbackFault)
                throw new IllegalStateException("R362 prior click callback failed closed");
            if(r366PacketFault)
                throw new IllegalStateException("R366 packet entry stream incomplete");
            observed=ObservedState.sample();
            if(nativeContext==0) {
                nativeContext=nativeOpenObservation(); // Runs on exact admitted game thread.
                if(nativeContext!=0) {
                    if(tickLimit==MAX_CONTINUOUS_TICKS &&
                       nativeEnableStopSignal(nativeContext)!=1)
                        throw new IllegalStateException("Win32 stop-only gate unavailable");
                    System.out.println(PREFIX+"NATIVE_SESSION_OPEN_PASS");
                    System.out.flush();
                }
            }
            if(nativeContext!=0 && tickLimit==MAX_CONTINUOUS_TICKS) {
                final int signal=nativePollStopSignal(nativeContext);
                if(signal<0) throw new IllegalStateException("Win32 stop gate lost");
                if(signal==1) stopRequested.set(true);
            }
            // The original GUI probe is pinned to this Minecraft tick
            // thread. Other modes MUST report unknown, not "screen closed".
            final OriginalGuiScreenProbe guiProbe=r468GuiScreenProbe;
            final int guiState=guiProbe==null ?
                OriginalGuiScreenProbe.REFUSED : guiProbe.observe();
            if(r358SourceReadOnly && guiState==OriginalGuiScreenProbe.REFUSED)
                throw new IllegalStateException("R468 original GUI source observation refused");
            nativeOk=nativeContext!=0 && nativeObserveFrameWithGuiSource(nativeContext,
                observed.timeMs,observed.generation,observed.flags,
                observed.xyz,observed.angles,
                observed.sprintKnown,observed.sprinting,guiState)==1;
            if(nativeOk && r1130NoHitShadowReadOnly) {
                if((observed.flags&3)==3 && guiState==0) {
                    if(r1151MouseCandidate==null)
                        r1151MouseCandidate=new OriginalVanillaMousePressCandidate189();
                    r1151MouseCandidate.beginTick(n,true,true);
                } else if(r1151MouseCandidate!=null) {
                    // Once source-bound, GUI/world loss retires original
                    // queued-input provenance rather than replaying a press.
                    r1151MouseCandidate.beginTick(n,false,false);
                }
            }
            // Bind the new read-only port on the already admitted EXACT
            // original game thread and same JNI-observed world. Never
            // turn a GUI/menu callback into a cooldown source.
            if(nativeOk && r1090OriginalCounterReadOnly) {
                if(r1090CounterSource!=null && guiState!=0)
                    throw new IllegalStateException(
                        "R1091 original click source GUI epoch closed");
                if((observed.flags&3)==3 && guiState==0 &&
                   r1090CounterSource==null) {
                    final Class<?> gameType=installedClass;
                    if(gameType==null || !"ave".equals(gameType.getName()))
                        throw new IllegalStateException(
                            "R1091 original Minecraft class not installed");
                    r1090CounterSource=
                        OriginalVanillaClickCounter189Port.bind(
                            gameType,gameType.getClassLoader());
                    System.out.println(PREFIX+
                        "R1091_ORIGINAL_COOLDOWN_READONLY_SOURCE_BOUND "+
                        "owner=ave.ag fieldWrites=0 originalModule=OFF");
                    if(r1130NoHitShadowReadOnly) {
                        // This native session is source-observation-only.
                        // Even a positive native clear proposal can NEVER
                        // reach the dormant original field-action writer.
                        final long h=nativeR1130NoHitCreate();
                        if(h<=0)throw new IllegalStateException(
                            "R1130 native No Hit Delay shadow owner unavailable");
                        r1130NoHitShadowHandle=h;
                        if(!nativeR1130NoHitRequest(h,true))
                            throw new IllegalStateException(
                                "R1130 native shadow requested-state refused");
                        final long[] initial=nativeR1130NoHitState(h);
                        if(initial==null || initial.length!=4 ||
                           initial[0]!=1 || initial[1]!=1 ||
                           initial[2]!=0 || initial[3]!=0)
                            throw new IllegalStateException(
                                "R1130 native No Hit Delay shadow admission mismatch");
                        System.out.println(PREFIX+
                            "R1134_ORIGINAL_NOHIT_CPP_SHADOW_OPEN_PASS "+
                            "owner=original-client-thread nativeR536=REAL "+
                            "nativeRequested=1 gameplayEnabled=0 "+
                            "fieldWrites=0 inputOrigin=UNVERIFIED");
                    }
                }
                if(r1090CounterSource!=null) {
                    // R1095 independently recheck the *same* original
                    // field owner on EACH actual tick; world/player/GUI
                    // drift fails closed even when nobody clicks again.
                    final OriginalVanillaClickCounter189Port.Sample tickSource=
                        r1090CounterSource.read();
                    if(tickSource.sequence<=r1090LastCounterSequence ||
                       tickSource.leftClickCounter<0 ||
                       tickSource.leftClickCounter>10000)
                        throw new IllegalStateException(
                            "R1095 original source tick counter stale");
                    r1090LastCounterSequence=tickSource.sequence;
                    ++r1090CounterTickReads;
                }
            }
            if(nativeOk&&(n==1 || lastAcceptedGeneration!=observed.generation)){
                final long[] source=nativeReadOriginalSprintOwnerWithGui(nativeContext);
                final boolean worldPlayer=(observed.flags&3)==3;
                if(source==null || source.length!=8 ||
                   source[0]!=n || source[1]!=observed.generation ||
                   source[2]!=(worldPlayer?1L:0L) ||
                   source[3]!=(observed.sprintKnown?1L:0L) ||
                   source[4]!=(observed.sprinting?1L:0L) ||
                   source[5]!=0L || source[6]!=0L ||
                   source[7]!=guiState)
                    throw new IllegalStateException(
                        "R467 native Sprint manager/source receipt diverged from admitted original tick");
                System.out.println(PREFIX+"R466_SPRINT_SOURCE_NATIVE_PASS "+
                    "tick="+n+" generation="+observed.generation+
                    " world="+source[2]+" known="+source[3]+
                    " sprinting="+source[4]+" gameplayWrites=0 moduleEnabled=0");
                System.out.println(PREFIX+"R467_SPRINT_NATIVE_DISABLED_OWNER_PASS "+
                    "tick="+n+" generation="+source[1]+
                    " selection="+source[5]+" active="+source[6]+
                    " gameplayWrites=0");
                System.out.println(PREFIX+"R468_ORIGINAL_GUI_SOURCE_OWNER_PASS "+
                    "tick="+n+" generation="+source[1]+
                    " guiState="+source[7]+
                    " verified="+(source[7]<0?0:1)+
                    " nativeClickDelivery=0 gameplayWrites=0");
            }
            if(nativeOk&&r358SourceReadOnly){
                if(r358Source==null)r358Source=new SourceRuntimePreview();
                final Vanilla189SourceEvidence.Sample remote=observed.source;
                final boolean worldPlayer=(observed.flags&3)==3;
                if(r362ExactClickMode){
                    // R362 precise original vanilla clickMouse normal-return
                    // replaces R360's tick-only candidate in this CLI mode.
                    if(r362ClickFence==null)r362ClickFence=new SourceClickAttackFence();
                    r362OwnerThread=Thread.currentThread();
                    r362ClickFence.prime(
                        worldPlayer?observed.generation:0,
                        worldPlayer?observed.combatClock:null);
                }else{
                    if(r360AttackFence==null)
                        r360AttackFence=new SourceAttackTickFence();
                    // Legacy original prelaunch property mode retains R360
                    // tick-only inference; it never duplicates R362 e15.
                    final boolean phaseCandidate=r360AttackFence.observe(
                        worldPlayer?observed.generation:0,
                        worldPlayer?observed.combatClock:null);
                    if(phaseCandidate){
                        final SourceRuntimePreview.Receipt attack=r358Source.observe(
                            observed.worldToken,observed.playerToken,observed.generation,n,
                            SourceRuntimePreview.LAG_RANGE_ATTACK,
                            new int[]{1,1},new double[0]);
                        if(attack.sourceEvent!=15||attack.at(2)!=1||attack.at(3)!=1)
                            throw new IllegalStateException("R360 native e15 phase receipt denied");
                        ++r360AttackCallbacks;
                    }
                }
                final int[] bits={worldPlayer?1:0,0,
                    worldPlayer&&remote!=null?1:0,0,0,0,0,0,0,0,0,0};
                final double[] vals={0,10,0,0,0,150};
                if(worldPlayer&&remote!=null){
                    final double dx=observed.xyz[0]-observed.xyz[3];
                    final double dy=observed.xyz[1]-observed.xyz[4];
                    final double dz=observed.xyz[2]-observed.xyz[5];
                    final double distance=dx*dx+dy*dy+dz*dz;
                    if(!Double.isFinite(distance)||distance>900000000000000d)
                        throw new IllegalStateException("R358 invalid player/target distance");
                    vals[0]=distance;
                    vals[2]=remote.x;vals[3]=remote.y;vals[4]=remote.z;
                    ++r358CandidateTargets;
                }
                // Opaque tokens + actual sampler generation, no Java refs.
                final SourceRuntimePreview.Receipt nativeTick=r358Source.observe(
                    observed.worldToken,observed.playerToken,observed.generation,n,
                    SourceRuntimePreview.LAG_RANGE_TICK,bits,vals);
                if(nativeTick.sourceEvent!=18||nativeTick.at(2)!=1)
                    throw new IllegalStateException("R358 native source e18 did not execute");
                ++r358Executed;
                if(r358Executed==1)
                    System.out.println(PREFIX+
                        "R358_REAL_ORIGINAL_CLIENT_SOURCE_NATIVE_E18 generation="+
                        observed.generation+" candidateTarget="+
                        (remote==null?0:1)+" packetWrites=0 gameWrites=0");
                if(r366PacketMode){
                    // R365 primitive-only, 256-cap, client-thread FIFO.
                    // Never schedule JNI on a foreign NetworkManager thread.
                    final Object originalManager=worldPlayer?
                        ObservedState.currentOriginalNetworkManager():null;
                    if(originalManager==null){
                        r368ActiveNetworkManager=null;
                        if(r366Outbound!=null){
                            r366Outbound.close();r366Outbound=null;
                        }
                        r366WorldGeneration=0;
                    }else{
                        final WeakReference<Object> bound=r368ActiveNetworkManager;
                        if(r366Outbound==null||
                           r366WorldGeneration!=observed.generation||
                           bound==null||bound.get()!=originalManager){
                            r368ActiveNetworkManager=null;
                            if(r366Outbound!=null)r366Outbound.close();
                            r366Outbound=new Vanilla189OutboundPrimitiveQueue(
                                r366PacketBase,r366MovementBase,
                                r369AttackBase,r369ActionBase,r369ActionEnum);
                            r366WorldGeneration=observed.generation;
                            r368ActiveNetworkManager=
                                new WeakReference<Object>(originalManager);
                        }
                        if(!r366Outbound.healthy())
                            throw new IllegalStateException("R366 original packet queue poisoned");
                        final SourcePacketReadOnlyQueue.Batch observations=
                            r366Outbound.drain(32);
                        for(SourcePacketReadOnlyQueue.Observation row:observations.rows){
                            if(row.kind==SourcePacketReadOnlyQueue.ATTACK)++r369AttackPackets;
                            if(row.kind==SourcePacketReadOnlyQueue.STOP_SPRINT)
                                ++r369StopSprintPackets;
                            final long age=System.nanoTime()-row.nanoTime;
                            if(age<0||age>100000000L)
                                throw new IllegalStateException("R366 stale original packet evidence");
                            final int k=row.kind==SourcePacketReadOnlyQueue.MOVEMENT?1:
                                (row.kind==SourcePacketReadOnlyQueue.ATTACK?2:
                                 (row.kind==SourcePacketReadOnlyQueue.STOP_SPRINT?3:0));
                            final SourceRuntimePreview.Receipt proposal=r358Source.observe(
                                observed.worldToken,observed.playerToken,observed.generation,n,
                                SourceRuntimePreview.LAG_RANGE_PACKET,
                                new int[]{k,row.sequence,row.moving?1:0,1},
                                new double[]{age/1000000L,row.x,row.y,row.z});
                            if(proposal.sourceEvent!=3||proposal.at(2)!=1||
                               proposal.generation!=observed.generation||
                               proposal.tick!=n)
                                throw new IllegalStateException("R370 native e3 source owner mismatch");
                            final Vanilla189LagPacketReceiptVerifier.Status verdict=
                                Vanilla189LagPacketReceiptVerifier.verify(
                                    k,row.moving,proposal.at(3),proposal.at(4),
                                    proposal.at(5),proposal.at(6));
                            ++r366NativeEvent3;
                            if(verdict.hypotheticalHold)++r366HoldProposals;
                            if(verdict.attackRelease)++r370AttackReleases;
                            if(verdict.sprintRelease)++r370SprintReleases;
                            if(verdict.positionRecorded)++r370PositionsRecorded;
                        }
                        r366Packets+=observations.rows.size();
                    }
                }
            }
            // R396: source event8 observation belongs to the SAME admitted
            // original-client tick try block. It must not close that block
            // ahead of its fail-closed catch and lifecycle cleanup.
            if(nativeOk) {
                if(event8Observation==null)
                    event8Observation=new R258Event8ReadOnlyObservation();
                R258Event8ReadOnlyObservation.Receipt event8=
                    event8Observation.capture(observed);
                if(event8.hasAllSourceEvent8Inputs())
                    throw new IllegalStateException("R258 incomplete source evidence promoted");
                if(event8.sequence==1)
                    System.out.println(PREFIX+"R258_READ_ONLY_EVENT8_OBSERVED_PASS"+
                        " flags="+event8.flags+" generation="+event8.generation);
            }
        }
        catch (Throwable failure) {
            // A source JNI refusal must terminate the observation rather
            // than preserving the nativeOk bit from the earlier JNI frame.
            nativeOk=false;
            System.err.println(PREFIX + "NATIVE_GAME_THREAD_PROBE_FAIL " + failure);
        }
        if (nativeOk && observed != null) {
            acceptedFrames++;
            if ((observed.flags & 3) == 3) {
                worldPlayerFrames++;
                if (worldPlayerFrames == 1)
                    System.out.println(PREFIX+"NATIVE_WORLD_PLAYER_OBSERVED tick="+n);
            }
            if ((observed.flags & 4) != 0) {
                rayTargetFrames++;
                if (rayTargetFrames == 1)
                    System.out.println(PREFIX+"NATIVE_RAY_ENTITY_OBSERVED tick="+n);
            }
            if (lastAcceptedGeneration != -1L &&
                observed.generation != lastAcceptedGeneration) generationChanges++;
            lastAcceptedGeneration = observed.generation;
        }
        if(n==1 && nativeOk && observed!=null)
            System.out.println(PREFIX+"NATIVE_OBSERVATION_PASS world="+((observed.flags&1)!=0?1:0)+
                " player="+((observed.flags&2)!=0?1:0)+" target="+((observed.flags&4)!=0?1:0));
        if (n == 1 && nativeOk) {
            System.out.println(PREFIX + "NATIVE_GAME_THREAD_CXX_PASS thread=" +
                Thread.currentThread().getName());
            System.out.flush();
        }
        if (!nativeOk) {
            System.err.println(PREFIX + "NATIVE_GAME_THREAD_PROBE_REJECTED tick=" + n);
            active = false;
        }
        if (n == 1) {
            System.out.println(PREFIX + "GAME_THREAD_TICK_ENTRY_PASS thread=" +
                Thread.currentThread().getName());
            System.out.flush();
        }
        final boolean requestedStop = stopRequested.get() && tickLimit == MAX_CONTINUOUS_TICKS;
        if ((n >= tickLimit || requestedStop || !nativeOk) &&
            cleanupStarted.compareAndSet(false, true)) {
            active = false;
            // Retire both native and original player-clock owners on
            // exactly the Minecraft game thread, before class restoration.
            boolean sourceClosed=true;
            r368ActiveNetworkManager=null;
            if(r366Outbound!=null){
                try{r366Outbound.close();}
                catch(Throwable failure){
                    sourceClosed=false;
                    System.err.println(PREFIX+"R366_PACKET_PRIMITIVE_CLOSE_FAIL "+failure);
                } finally{r366Outbound=null;r366WorldGeneration=0;}
            }
            if(r1151MouseCandidate!=null) {
                try {
                    r1151TotalPolls=r1151MouseCandidate.polls();
                    r1151PressCandidates=r1151MouseCandidate.candidates();
                    if(r1151MouseCandidate.correlations()!=
                       r1151MouseMatchedClickReturns)
                        throw new IllegalStateException(
                            "R1157 original mouse candidate/callback counts diverged");
                    r1151MouseCandidate.retire();
                    r1151MouseRetired=true;
                    System.out.println(PREFIX+
                        "R1157_ORIGINAL_MOUSE_QUEUE_CORRELATION_SUMMARY "+
                        "polls="+r1151TotalPolls+
                        " primaryCandidates="+r1151PressCandidates+
                        " correlatedClicks="+r1151MouseMatchedClickReturns+
                        " retired=1 hardwareInput=UNVERIFIED "+
                        "gameplayEnabled=0 fieldWrites=0");
                } catch(Throwable failure) {
                    sourceClosed=false;
                    System.err.println(PREFIX+
                        "R1157_ORIGINAL_MOUSE_QUEUE_RETIRE_FAILED "+failure);
                } finally {
                    r1151MouseCandidate=null;
                }
            }
            if(r1130NoHitShadowReadOnly) {
                final long h=r1130NoHitShadowHandle;
                r1130NoHitShadowHandle=0;
                if(h<=0) {
                    sourceClosed=false;
                    System.err.println(PREFIX+
                        "R1135_ORIGINAL_CPP_SHADOW_UNOPENED");
                } else {
                    try {
                        nativeR1130NoHitClose(h);
                        // R1149 JNI nativeClose returns void; that alone
                        // was never evidence the C++ handle was erased.
                        // Ask the SAME first-party native owner to reject
                        // this exact closed handle, on the same game thread.
                        boolean postCloseRefused=false;
                        try {
                            nativeR1130NoHitState(h);
                        } catch(IllegalStateException expected) {
                            postCloseRefused=true;
                        }
                        if(!postCloseRefused)
                            throw new IllegalStateException(
                                "R1149 native C++ shadow handle survived close");
                        r1130NoHitShadowClosed=true;
                    } catch(Throwable failure) {
                        sourceClosed=false;
                        System.err.println(PREFIX+
                            "R1135_ORIGINAL_CPP_SHADOW_CLOSE_FAILED "+failure);
                    }
                }
                System.out.println(PREFIX+
                    "R1135_ORIGINAL_CPP_SHADOW_SUMMARY nativeEvents="+
                    r1130NoHitShadowEvents+
                    " nativeClearProposals="+r1130NoHitShadowProposals+
                    " closed="+(r1130NoHitShadowClosed?1:0)+
                    " postCloseStateDenied="+(r1130NoHitShadowClosed?1:0)+
                    " originalHardwareInput=UNVERIFIED "+
                    "gameplayEnabled=0 fieldWrites=0");
            }
            if(r1090CounterSource!=null){
                try { r1090CounterSource.retire(); }
                catch(Throwable failure) {
                    sourceClosed=false;
                    System.err.println(PREFIX+
                        "R1091_ORIGINAL_COUNTER_RETIRE_FAILED "+failure);
                } finally {r1090CounterSource=null;}
            }
            if(r1090OriginalCounterReadOnly)
                System.out.println(PREFIX+
                    "R1091_ORIGINAL_COUNTER_READONLY_SUMMARY reads="+
                    r1090ClickCounterReads+
                    " ownerTicks="+r1090CounterTickReads+
                    " fieldWrites=0 nativeActivation=0 "+
                    "sourceClosed="+(sourceClosed?1:0));
            if(r362ClickFence!=null){
                try{r362ClickFence.close();}
                catch(Throwable failure){
                    sourceClosed=false;
                    System.err.println(PREFIX+"R362_CLICK_FENCE_CLOSE_FAIL "+failure);
                } finally{r362ClickFence=null;}
            }
            if(r360AttackFence!=null){
                try{r360AttackFence.close();}
                catch(Throwable failure){
                    sourceClosed=false;
                    System.err.println(PREFIX+"R360_ATTACK_FENCE_CLOSE_FAIL "+failure);
                } finally{r360AttackFence=null;}
            }
            if(r358Source!=null){
                try {r358Source.close();}
                catch(Throwable failure){
                    sourceClosed=false;
                    System.err.println(PREFIX+"R358_NATIVE_SOURCE_CLOSE_FAIL "+failure);
                } finally {r358Source=null;}
            }
            if(r358SourceReadOnly)
                System.out.println(PREFIX+"R358_NATIVE_SOURCE_SUMMARY executed="+
                    r358Executed+" candidateTargets="+r358CandidateTargets+
                    " attackPhaseCandidates="+r360AttackCallbacks+
                    " clickReturns="+r362ClickReturns+
                    " clickEvidenceNativeE15="+r362AcceptedClicks+
                    " nativeClosed="+(sourceClosed?1:0)+" gameWrites=0");
            if(r366PacketMode)
                System.out.println(PREFIX+"R366_ORIGINAL_NETWORK_SOURCE_SUMMARY "+
                    "packetRows="+r366Packets+" nativeEvent3="+r366NativeEvent3+
                    " hypotheticalHold="+r366HoldProposals+
                    " originalC02="+r369AttackPackets+
                    " originalStopSprint="+r369StopSprintPackets+
                    " nativeAttackReleases="+r370AttackReleases+
                    " nativeSprintReleases="+r370SprintReleases+
                    " nativePositionsRecorded="+r370PositionsRecorded+
                    " packetWrites=0 packetCancelled=0");
            // Destroy on the same client thread that created this C++ context.
            long closing=nativeContext;
            nativeContext=0;
            boolean closed=closing==0;
            try {
                if(closing!=0) closed=nativeCloseObservation(closing)==1;
            } catch(Throwable problem) {
                System.err.println(PREFIX+"NATIVE_SESSION_CLOSE_FAIL "+problem);
            }
            nativeSessionCloseOk=closed&&sourceClosed;
            // Summarize native-accepted observations before the Java sampler
            // releases all references. A UI cannot mistake this for combat proof.
            System.out.println(PREFIX+"NATIVE_OBSERVATION_SUMMARY accepted="+acceptedFrames+
                " worldPlayer="+worldPlayerFrames+" rayEntity="+rayTargetFrames+
                " generations="+generationChanges);
            // R258: retire the event-8 metadata view before releasing the
            // original world/player reflection cache, on its owning thread.
            if(event8Observation!=null) {
                try { event8Observation.close(); }
                catch(RuntimeException failure) {
                    closed=false;
                    System.err.println(PREFIX+"R258_EVENT8_CLOSE_FAIL "+failure);
                } finally {event8Observation=null;}
            }
            // R1105: only after successful native/source retirement and a
            // FULL original 20-tick session may the async restore worker
            // eventually emit its exact source+native+bytecode witness.
            // These are immutable primitives; no world/player object escapes
            // the game thread and no module gains input/action authority.
            final long r1105CapturedClicks=r1090ClickCounterReads;
            final long r1105CapturedTicks=r1090CounterTickReads;
            final long r1105CapturedE15=r362AcceptedClicks;
            final boolean r1135ShadowMode=r1130NoHitShadowReadOnly;
            final long r1135CapturedShadowEvents=r1130NoHitShadowEvents;
            final long r1135CapturedShadowProposals=r1130NoHitShadowProposals;
            final int r1157CapturedMouseMatches=r1151MouseMatchedClickReturns;
            final int r1157CapturedMousePolls=r1151TotalPolls;
            final boolean r1105Candidate=
                r1090OriginalCounterReadOnly &&
                r1090CounterSource==null &&
                r1105CapturedClicks>=1 &&
                r1105CapturedTicks>=1 &&
                r1105CapturedTicks<=DEFAULT_TICK_LIMIT &&
                r1105CapturedClicks==r1105CapturedE15 &&
                r362ClickReturns>=r1105CapturedE15 &&
                !r362CallbackFault && nativeOk && sourceClosed &&
                closed && nativeSessionCloseOk &&
                n==DEFAULT_TICK_LIMIT &&
                tickLimit==DEFAULT_TICK_LIMIT && r358Executed==n;
            final boolean r1135ShadowCandidate=
                r1105Candidate && r1135ShadowMode &&
                r1130NoHitShadowClosed &&
                r1135CapturedShadowEvents>=1 &&
                r1135CapturedShadowEvents==r1105CapturedClicks &&
                r1135CapturedShadowProposals<=r1135CapturedShadowEvents;
            final boolean r1157Candidate=r1135ShadowCandidate &&
                r1151MouseRetired &&
                r1157CapturedMouseMatches>=1 &&
                r1157CapturedMouseMatches<=r1135CapturedShadowEvents &&
                r1157CapturedMousePolls>=r1157CapturedMouseMatches;
            // Drop Java world, player and reflection references on the exact client
            // thread before the asynchronous class restoration worker begins.
            ObservedState.release();
            r468GuiScreenProbe=null;
            r366PacketMode=false;r366PacketFault=false;
            r362ExactClickMode=false;r362CallbackFault=false;
            r1090OriginalCounterReadOnly=false;r1090CounterSource=null;
            r1130NoHitShadowReadOnly=false;r1130NoHitShadowHandle=0;
            r362OwnerThread=null;
            r358SourceReadOnly=false;
            System.out.println(PREFIX+"OBSERVATION_RELEASE_PASS");
            if(closed) System.out.println(PREFIX+"NATIVE_SESSION_CLOSE_PASS");
            else System.err.println(PREFIX+"NATIVE_SESSION_CLOSE_REJECTED");
            if(nativeOk && requestedStop) {
                System.out.println(PREFIX+"CONTINUOUS_STOP_ON_CLIENT_THREAD_PASS ticks="+n);
            } else if(n>=tickLimit && nativeOk) {
                System.out.println(PREFIX+"GAME_THREAD_TICK_"+tickLimit+"_PASS ticks="+n);
            } else {
                System.err.println(PREFIX+"GAME_THREAD_HOOK_ABORT ticks="+n);
            }
            System.out.flush();
            final Instrumentation instrumentation = installedVia;
            final Class<?> target = installedClass;
            Thread cleanup = new Thread(new Runnable() {
                @Override public void run() {
                    boolean restored = false;
                    final byte[] expected = originalClassFingerprint;
                    final Class<?> networkTarget=installedNetworkClass;
                    final byte[] networkExpected=networkOriginalClassFingerprint;
                    final AtomicInteger observed = new AtomicInteger();
                    final AtomicBoolean sameBytes = new AtomicBoolean();
                    final AtomicInteger networkObserved=new AtomicInteger();
                    final AtomicBoolean sameNetworkBytes=new AtomicBoolean();
                    ClassFileTransformer verifier = new ClassFileTransformer() {
                        @Override public byte[] transform(ClassLoader loader, String name,
                                Class<?> type, ProtectionDomain protection, byte[] bytes) {
                            if (type == target) {
                                observed.incrementAndGet();
                                sameBytes.set(Arrays.equals(expected, sha256(bytes)));
                            }else if(networkTarget!=null&&type==networkTarget){
                                networkObserved.incrementAndGet();
                                sameNetworkBytes.set(
                                    Arrays.equals(networkExpected,sha256(bytes)));
                            }
                            return null;
                        }
                    };
                    try {
                        if (expected == null ||
                           (networkTarget!=null&&networkExpected==null))
                            throw new IllegalStateException("Missing original class fingerprint(s)");
                        instrumentation.addTransformer(verifier, true);
                        try {
                            // The hook transformer was removed after installation.
                            // This second retransform restores its unmodified input.
                            if(networkTarget==null)
                                instrumentation.retransformClasses(target);
                            else
                                instrumentation.retransformClasses(target,networkTarget);
                        } finally {
                            instrumentation.removeTransformer(verifier);
                        }
                        if (observed.get() != 1 || !sameBytes.get()||
                            (networkTarget!=null&&
                             (networkObserved.get()!=1||!sameNetworkBytes.get())))
                            throw new IllegalStateException(
                                "Original Minecraft and/or NetworkManager restore fingerprint mismatch");
                        if(!nativeSessionCloseOk) throw new IllegalStateException("Native client-thread context was not released");
                        restored = true;
                        System.out.println(PREFIX + "CLASS_BYTECODE_RESTORE_PASS sha256=" +
                            hex(expected));
                        if(networkTarget!=null)
                            System.out.println(PREFIX+
                                "R366_ORIGINAL_NETWORK_MANAGER_RESTORE_PASS sha256="+
                                hex(networkExpected));
                        System.out.println(PREFIX + "GAME_THREAD_HOOK_CLEANUP_PASS");
                        if(r1105Candidate)
                            System.out.println(PREFIX+
                                "R1105_ORIGINAL_CLICK_DIAGNOSTIC_SOURCE_NATIVE_RESTORED_PASS "+
                                "ticks=20 sourceReads="+r1105CapturedClicks+
                                " ownerTicks="+r1105CapturedTicks+
                                " nativeClickE15="+r1105CapturedE15+
                                " fieldWrites=0 originalPhysicalMouse=UNVERIFIED "+
                                "moduleEnabled=0");
                        if(r1135ShadowCandidate)
                            System.out.println(PREFIX+
                                "R1135_ORIGINAL_REAL_CPP_EVENT14_SHADOW_RESTORED_PASS "+
                                "ticks=20 events="+r1135CapturedShadowEvents+
                                " clearProposals="+r1135CapturedShadowProposals+
                                " nativeController=R536 postCloseStateDenied=1 "+
                                "originalHardware=UNVERIFIED "+
                                "gameplayEnabled=0 fieldWrites=0");
                        if(r1157Candidate)
                            System.out.println(PREFIX+
                                "R1157_ORIGINAL_MOUSE_QUEUE_CPP_SHADOW_RESTORED_PASS "+
                                "ticks=20 mouseCorrelations="+r1157CapturedMouseMatches+
                                " mousePolls="+r1157CapturedMousePolls+
                                " cppEvent14="+r1135CapturedShadowEvents+
                                " hardwareInput=UNVERIFIED "+
                                "gameplayEnabled=0 fieldWrites=0");
                    } catch (Throwable problem) {
                        System.err.println(PREFIX + "GAME_THREAD_HOOK_CLEANUP_FAIL " + problem);
                    } finally {
                        if (restored) {
                            originalClassFingerprint = null;
                            networkOriginalClassFingerprint=null;
                            installedNetworkClass=null;
                            r366PacketBase=r366MovementBase=null;
                            r369AttackBase=r369ActionBase=r369ActionEnum=null;
                            installedVia = null;
                            installedClass = null;
                            hookInstalled.set(false);
                        } else {
                            // A failed restore must not permit reinstrumentation.
                            active = false;
                            System.err.println(PREFIX + "HOOK_REATTACH_LOCKED_AFTER_RESTORE_FAILURE");
                        }
                    }
                }
            }, "SlinkyWinky-ReadOnly-HookCleanup");
            cleanup.setDaemon(true);
            cleanup.start();
        }
    }

    /**
     * LaunchWrapper may try findClass before parent delegation. Its documented
     * exclusion API makes the agent's existing system-loaded class visible to
     * the Minecraft class loader. Validate exact identity *before* retransform.
     */
    static void verifyCallbackVisibility(Class<?> target) {
        final ClassLoader loader = target.getClassLoader();
        if (loader == null) throw new IllegalStateException("Unexpected bootstrap target");
        if (loader != InstrumentationProbe.class.getClassLoader()) {
            if (!"net.minecraft.launchwrapper.LaunchClassLoader".equals(loader.getClass().getName()))
                throw new IllegalStateException("Unsupported Minecraft class loader: " + loader);
            try {
                Method exclude = loader.getClass().getMethod("addClassLoaderExclusion", String.class);
                exclude.invoke(loader, "dev.slinkywinky.instrument.");
            } catch (ReflectiveOperationException failure) {
                throw new IllegalStateException("Cannot register safe class-loader delegation", failure);
            }
        }
        try {
            Class<?> resolved = Class.forName(InstrumentationProbe.class.getName(), false, loader);
            if (resolved != InstrumentationProbe.class)
                throw new IllegalStateException("Callback resolved to a different class loader");
            System.out.println(PREFIX + "CALLBACK_CLASSLOADER_VALIDATED loader=" + loader);
            System.out.flush();
        } catch (ClassNotFoundException failure) {
            throw new IllegalStateException("Game loader cannot resolve callback", failure);
        }
    }

    /** R75 hook gate stays held permanently if restoration cannot be proven. */
    static void finishRenderDiagnostic(boolean restorationVerified) {
        if(restorationVerified) hookInstalled.set(false);
    }

    /**
     * R80: only RendererFrameDiagnostic's pre-weave catch may use this path.
     * It has not registered the bytecode-changing transformer. Never call
     * this after a transformation attempt, even if that attempt throws.
     */
    static void finishUnmodifiedRenderAdmission() {
        hookInstalled.set(false);
    }

    public static void agentmain(String options, Instrumentation instrumentation) {
        // R1230: second attach only requests source-owner STOP. It must
        // not claim restoration, write an entity field or bypass existing
        // exclusive first-attach admission for any gameplay action.
        if("minecraft-render-no-hurt-cam-stop-r1230".equals(options)){
            if(!OriginalNoHurtCam189RenderTrial.requestExternalStop())
                throw new IllegalStateException("R1230 no admitted original render action");
            System.out.println("R1230_ORIGINAL_RENDER_STOP_REQUESTED "+
                "oldPlayerRestore=PENDING_OWNER_RENDER_CALLBACK");
            return;
        }
        // R1271: separate opt-in original game thread + real native R211 ACK.
        final String nativeControllerPrefix=
            "minecraft-original-module-hotkeys-native-r1271|";
        if(options!=null && options.startsWith(nativeControllerPrefix)){
            if(!"1".equals(System.getenv(
                    "SLINKYWINKY_ORIGINAL_CONTROLLER_NATIVE")))
                throw new IllegalStateException("R1271 native consent absent");
            final String dll=options.substring(nativeControllerPrefix.length());
            if(!dll.endsWith("slinkywinky_jni.dll") ||
               !new java.io.File(dll).isAbsolute() ||
               !new java.io.File(dll).isFile())
                throw new IllegalArgumentException("R1271 native path invalid");
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("R1271 instrumentation busy");
            try{
                System.load(dll);
                OriginalVanillaNoJumpDelay189Trial.start(
                    instrumentation,true,true,true);
            }catch(Throwable failure){
                throw new IllegalStateException(
                    "R1271 original native module owner refused",failure);
            }
            return;
        }
        // R1260: original game-thread hotkey controller, both modules
        // initially OFF. F7/F9 change per-module state, F8 retires
        // the single source-authenticated Java8 game tick owner.
        if("minecraft-original-module-hotkeys-r1260".equals(options)){
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("R1260 instrumentation busy");
            try{OriginalVanillaNoJumpDelay189Trial.start(instrumentation,true,true);}
            catch(Exception denied){
                throw new IllegalStateException("R1260 module controller refused",denied);
            }
            return;
        }
        // R1250: one original ave.s tick drives two independent game
        // actions, with distinct source-verified Sprint opt-in and
        // shared F8/world/player/GUI/thread retirement.
        if("minecraft-original-jump-and-sprint-r1250".equals(options)){
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("R1250 instrumentation busy");
            try{OriginalVanillaNoJumpDelay189Trial.start(instrumentation,true);}
            catch(Exception denied){
                throw new IllegalStateException("R1250 combined source refused",denied);
            }
            return;
        }
        // R1241 independent original 1.8.9 No Jump Delay original tick.
        if("minecraft-original-no-jump-delay-r1241".equals(options)){
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("R1241 original instrumentation busy");
            try{OriginalVanillaNoJumpDelay189Trial.start(instrumentation);}
            catch(Exception denied){
                throw new IllegalStateException("R1241 original jump field action refused",denied);
            }
            return;
        }
        // R1205 exclusive opt-in, finite, read-only two-class input owner.
        if("minecraft-original-two-class-source-r1205".equals(options)){
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Original source instrumentation busy");
            try{OriginalTwoClassMouseTrial.start(instrumentation);}
            catch(Exception failure){
                // Restoration releases this lock ONLY when BOTH original
                // classes are verified. Ambiguous source remains locked.
                throw new IllegalStateException("R1205 original source refused",failure);
            }
            return;
        }
        // R527: explicit read-only original ave+axu execution-shape proof.
        // R526's SHA-pinned static Mouse.next branch must be identical to
        // the classes loaded by the current JVM. No input interception.
        if("minecraft-original-mouse-polling-loaded-r527".equals(options)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            boolean removalConfirmed=true;
            boolean admitted=false;
            try {
                OriginalMouseLoadedPollingPreflight.run(instrumentation);
                admitted=true;
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                removalConfirmed=false; // Never allow unsafe second Attach.
                throw new IllegalStateException(
                    "R527 passive original mouse observer cleanup uncertain",
                    uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R527 loaded original mouse-polling preflight refused",
                    failure);
            } catch(Error error) {
                removalConfirmed=false;
                throw error;
            } finally {
                if(removalConfirmed) {
                    hookInstalled.set(false);
                    if(admitted) {
                        System.out.println(
                            "R527_PASSIVE_MOUSE_POLLING_ADMISSION_RELEASED");
                        System.out.flush();
                    }
                }
            }
            return;
        }
        // R521: native owner receives an immutable, separately read-back
        // source TRIPLE. Never interpret this as an activation or ACK.
        final String originalNativeTriplePrefix=
            "minecraft-original-guiscreen-native-source-triple-r521|";
        if(options!=null && options.startsWith(originalNativeTriplePrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            try {
                OriginalVanillaGuiMountedTrial.start(instrumentation,
                    options.substring(originalNativeTriplePrefix.length()),
                    true,true,true,true,true,true,true,true,true,true,true,true);
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                throw new IllegalStateException(
                    "R521 original source-triple transformer cleanup uncertain",uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R521 source triple native receipt refused",failure);
            }
            return;
        }
        // R520: actual vanilla EntityPlayer.isUsingItem() source joins
        // R519 key memory and R518 movement on the SAME owner tick.
        // Never enable Sprint or claim physical input ownership.
        final String originalItemUsePrefix=
            "minecraft-original-guiscreen-item-use-source-r520|";
        if(options!=null && options.startsWith(originalItemUsePrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            try {
                OriginalVanillaGuiMountedTrial.start(instrumentation,
                    options.substring(originalItemUsePrefix.length()),
                    true,true,true,true,true,true,true,true,true,true,true);
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                throw new IllegalStateException(
                    "R520 original source item-use transformer cleanup uncertain",uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R520 original item-use source rejected",failure);
            }
            return;
        }
        // R519: exact original in-game sprint binding memory state,
        // with R518 movement from the SAME original source tick.
        // Hardware key and item-use provenance remain UNKNOWN.
        final String originalKeyPrefix=
            "minecraft-original-guiscreen-sprint-key-source-r519|";
        if(options!=null && options.startsWith(originalKeyPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            try {
                OriginalVanillaGuiMountedTrial.start(instrumentation,
                    options.substring(originalKeyPrefix.length()),
                    true,true,true,true,true,true,true,true,true,true);
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                throw new IllegalStateException(
                    "R519 original source key transformer cleanup uncertain",uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R519 original keybinding memory source refused",failure);
            }
            return;
        }
        // R518: actual vanilla EntityPlayerSP.b MovementInput.a/b on
        // the SAME authenticated original Minecraft owner tick.
        // No key-binding / item-use provenance yet; native Sprint OFF.
        final String originalMovementPrefix=
            "minecraft-original-guiscreen-movement-source-r518|";
        if(options!=null && options.startsWith(originalMovementPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            try {
                OriginalVanillaGuiMountedTrial.start(instrumentation,
                    options.substring(originalMovementPrefix.length()),
                    true,true,true,true,true,true,true,true,true);
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                throw new IllegalStateException(
                    "R518 original source movement transformer cleanup uncertain",uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R518 original player MovementInput source refused",failure);
            }
            return;
        }
        // R517: a source-authenticated Sprint input is sent only to
        // the REAL native owner for a denied, non-actionable review.
        final String originalRequestReviewPrefix=
            "minecraft-original-guiscreen-sprint-owner-review-r517|";
        if(options!=null && options.startsWith(originalRequestReviewPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            try {
                OriginalVanillaGuiMountedTrial.start(instrumentation,
                    options.substring(originalRequestReviewPrefix.length()),
                    true,true,true,true,true,true,true,true);
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                throw new IllegalStateException(
                    "R517 original owner review cleanup uncertain",uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R517 native Sprint owner request review refused",failure);
            }
            return;
        }
        // R516: the original Sprint switch's physically drawn source
        // geometry creates only a read-only one-shot native input intent.
        final String originalSprintIntentPrefix=
            "minecraft-original-guiscreen-sprint-intent-r516|";
        if(options!=null && options.startsWith(originalSprintIntentPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            try {
                OriginalVanillaGuiMountedTrial.start(instrumentation,
                    options.substring(originalSprintIntentPrefix.length()),
                    true,true,true,true,true,true,true);
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                throw new IllegalStateException(
                    "R516 original input transformer cleanup uncertain",uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R516 original Sprint intent read-only trial refused",failure);
            }
            return;
        }
        // R515: actual disabled Sprint is rendered on its original
        // Move-tab row, but remains an unclickable read-only preview.
        final String originalSprintRowPrefix=
            "minecraft-original-guiscreen-sprint-source-gl11-r515|";
        if(options!=null && options.startsWith(originalSprintRowPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            try {
                OriginalVanillaGuiMountedTrial.start(instrumentation,
                    options.substring(originalSprintRowPrefix.length()),
                    true,true,true,true,true,true);
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                throw new IllegalStateException(
                    "R515 original Sprint row transformer cleanup uncertain",uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R515 native Sprint source GL11 row refused",failure);
            }
            return;
        }
        // R514: original WGL paint and independent genuine disabled
        // Sprint owner state are verified in the SAME JNI draw.
        final String originalNativePaintPrefix=
            "minecraft-original-guiscreen-native-owner-gl11-r514|";
        if(options!=null && options.startsWith(originalNativePaintPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            try {
                OriginalVanillaGuiMountedTrial.start(instrumentation,
                    options.substring(originalNativePaintPrefix.length()),
                    true,true,true,true,true);
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                throw new IllegalStateException(
                    "R514 original owner/GL11 transformer cleanup uncertain",uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R514 native-owner painted-frame diagnostic refused",failure);
            }
            return;
        }
        // R513: join actual source game ticks with the already-existing
        // disabled native Sprint owner, while native GUI remains preview.
        final String originalNativeOwnerPrefix=
            "minecraft-original-guiscreen-native-owner-readonly-r513|";
        if(options!=null && options.startsWith(originalNativeOwnerPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            try {
                OriginalVanillaGuiMountedTrial.start(instrumentation,
                    options.substring(originalNativeOwnerPrefix.length()),
                    true,true,true,true);
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                throw new IllegalStateException(
                    "R513 original source transformer cleanup unconfirmed",uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R513 original native Sprint owner read refused",failure);
            }
            return;
        }
        // R512: opt-in native GL11 painted switch geometry only. No
        // native owner source, requests, ACKs or preview-state writes.
        final String originalSwitchPrefix=
            "minecraft-original-guiscreen-switches-r512|";
        if(options!=null && options.startsWith(originalSwitchPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            try {
                OriginalVanillaGuiMountedTrial.start(instrumentation,
                    options.substring(originalSwitchPrefix.length()),
                    true,true,true);
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                throw new IllegalStateException(
                    "R512 source transformer cleanup unconfirmed",uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R512 original GUI switch receipt refused",failure);
            }
            return;
        }
        // R511: six owner-tick GL11 preview paint frames with
        // read-only native-painted row geometry and no module actions.
        final String originalRowsPrefix=
            "minecraft-original-guiscreen-rows-r511|";
        if(options!=null && options.startsWith(originalRowsPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            try {
                OriginalVanillaGuiMountedTrial.start(instrumentation,
                    options.substring(originalRowsPrefix.length()),true,true);
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                throw new IllegalStateException(
                    "R511 source transformer cleanup unconfirmed",uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R511 original GUI painted row diagnostic refused",failure);
            }
            return;
        }
        // R510: separately opted-in, finite original GUI GL11 paint.
        // No real module toggle or input interception.
        final String originalGl11Prefix=
            "minecraft-original-guiscreen-gl11-r510|";
        if(options!=null && options.startsWith(originalGl11Prefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            try {
                OriginalVanillaGuiMountedTrial.start(instrumentation,
                    options.substring(originalGl11Prefix.length()),true);
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                throw new IllegalStateException(
                    "R510 source transformer cleanup unconfirmed",uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R510 original GUI GL11 bounded paint refused",failure);
            }
            return;
        }
        // R509: a separate, explicit WGL-only read audit of original
        // first-party GuiScreen callbacks. The original source SHA+ABI
        // gate and R504 restoration requirements are unchanged.
        final String originalWglPrefix=
            "minecraft-original-guiscreen-wgl-r509|";
        if(options!=null && options.startsWith(originalWglPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            try {
                OriginalVanillaGuiMountedTrial.start(instrumentation,
                    options.substring(originalWglPrefix.length()));
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                throw new IllegalStateException(
                    "R509 source transformer cleanup unconfirmed",uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R509 original GUI WGL read audit refused",failure);
            }
            return;
        }
        // R504: finite explicit original game-thread first-party GUI lifecycle.
        // Never enabled by R502/R503; native gameplay modules stay disabled.
        if("minecraft-original-guiscreen-mount-r504".equals(options)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            try {
                OriginalVanillaGuiMountedTrial.start(instrumentation);
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                throw new IllegalStateException(
                    "R504 source transformer cleanup unconfirmed",uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R504 original GUI lifecycle refused",failure);
            }
            return;
        }
        // R503: explicitly requested original classloader definition trial.
        // R502 SHA/loaded-VM admission MUST succeed first; this defines
        // exactly one r503 subclass but NEVER opens a GUI or owns input.
        if("minecraft-original-guiscreen-define-r503".equals(options)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            boolean removalConfirmed=true;
            try {
                OriginalVanillaGuiSubclassInstaller.run(instrumentation);
            } catch(RendererLivePreflight.InspectorRemovalUncertain bad) {
                removalConfirmed=false; // Don't allow unsafe reattach.
                throw new IllegalStateException(
                    "R503 original screen source observer leaked",bad);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R503 first-party GuiScreen definition refused",failure);
            } catch(Error error) {
                removalConfirmed=false;
                throw error;
            } finally {
                if(removalConfirmed)hookInstalled.set(false);
            }
            return;
        }
        // R502: independent, opt-in PASSIVE original GuiScreen classloader
        // and runtime source admission. It never opens a GUI or owns input.
        if("minecraft-original-guiscreen-loaded-r502".equals(options)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            boolean removalConfirmed=true;
            boolean admitted=false;
            try {
                OriginalGuiLoadedClassPreflight.run(instrumentation);
                admitted=true;
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                removalConfirmed=false; // Never allow unsafe second Attach.
                throw new IllegalStateException(
                    "R502 passive class observer removal unconfirmed",uncertain);
            } catch(Exception failure) {
                throw new IllegalStateException(
                    "R502 live original GuiScreen preflight refused",failure);
            } catch(Error error) {
                removalConfirmed=false;
                throw error;
            } finally {
                if(removalConfirmed) {
                    hookInstalled.set(false);
                    if(admitted) {
                        System.out.println(
                            "R502_PASSIVE_ORIGINAL_GUISCREEN_ADMISSION_RELEASED");
                        System.out.flush();
                    }
                }
            }
            return;
        }
        // R240: opt-in original ave.s()V method-entry counter, not an
        // input queue hook. No vanilla event is intercepted or suppressed.
        if("minecraft-input-dispatch-readonly-r240".equals(options)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Instrumentation already active");
            try {OriginalInputFrameDiagnostic.start(instrumentation);}
            catch(Exception problem) {
                throw new IllegalStateException(
                    "R240 read-only original input dispatcher refused",problem);
            }
            return;
        }
        // R103: explicit original-only, read-only render-HDC-to-HWND audit.
        // No drawing, input forwarding, focus manipulation or gameplay.
        final String windowAuditPrefix="minecraft-render-window-audit-r101|";
        if(options!=null && options.startsWith(windowAuditPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Minecraft instrumentation already active");
            try {
                RendererFrameDiagnostic.start(instrumentation,
                    options.substring(windowAuditPrefix.length()),
                    false,false,false,false,false,false,true);
            } catch(Exception error) {
                throw new IllegalStateException(
                    "R103 source-pinned original renderer window audit refused",error);
            }
            return;
        }
        // R100: manual external PID/birth-scoped operator menu commands,
        // acknowledged on the source-pinned original WGL render owner.
        // No game keyboard/mouse hooks or gameplay changes are admitted.
        final String operatorPrefix="minecraft-render-menu-r100|";
        if(options!=null && options.startsWith(operatorPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Minecraft instrumentation already active");
            try {
                RendererFrameDiagnostic.start(instrumentation,
                    options.substring(operatorPrefix.length()),
                    true,false,false,false,false,true);
            } catch(Exception error) {
                throw new IllegalStateException("R100 operator original menu refused",error);
            }
            return;
        }
        // R99: 72-frame source-pinned GL11 retained model, with four
        // first-party scripted navigation actions. No game input/control.
        final String retainedPrefix="minecraft-render-retained-r99|";
        if(options!=null && options.startsWith(retainedPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Minecraft instrumentation already active");
            try {
                RendererFrameDiagnostic.start(instrumentation,
                    options.substring(retainedPrefix.length()),
                    true,false,false,false,true);
            } catch(Exception error) {
                throw new IllegalStateException("R99 retained original menu refused",error);
            }
            return;
        }
        // R94: admitted only by exact original source and operator consent.
        final String manualPrefix="minecraft-render-manual-r94|";
        if(options!=null && options.startsWith(manualPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Minecraft instrumentation already active");
            try {
                RendererFrameDiagnostic.start(instrumentation,
                    options.substring(manualPrefix.length()),true,false,false,true);
            } catch(Exception error) {
                throw new IllegalStateException("R94 manual menu activation refused",error);
            }
            return;
        }
        // R93: isolated, bounded show / hide / show. Never intercepts input.
        final String visibilityPrefix="minecraft-render-visibility-r93|";
        if(options!=null && options.startsWith(visibilityPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Minecraft instrumentation already active");
            try {
                RendererFrameDiagnostic.start(instrumentation,
                    options.substring(visibilityPrefix.length()),true,false,true);
            } catch(Exception error) {
                throw new IllegalStateException("R93 scripted visibility refused",error);
            }
            return;
        }
        // R92: finite 8-preflight + 64-overlay original render callbacks.
        // Explicitly separated from read-only R90 and one-frame R91.
        final String multiPrefix="minecraft-render-overlay-r92|";
        if(options!=null && options.startsWith(multiPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Minecraft instrumentation already active");
            try {
                RendererFrameDiagnostic.start(instrumentation,
                    options.substring(multiPrefix.length()),true,true);
            } catch(Exception error) {
                throw new IllegalStateException("R92 multi-frame native overlay refused",error);
            }
            return;
        }
        // R91: one-frame GL11 renderer, never on by default. The original
        // source-pinned R90 renderer, owner thread, finite callback and native
        // WGL context gates remain mandatory. No combat or input controls.
        final String overlayPrefix="minecraft-render-overlay-r91|";
        if(options!=null && options.startsWith(overlayPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Minecraft instrumentation already active");
            try {
                RendererFrameDiagnostic.start(instrumentation,
                    options.substring(overlayPrefix.length()),true);
            } catch(Exception error) {
                throw new IllegalStateException("R91 one-frame native overlay refused",error);
            }
            return;
        }
        // R78 is an entirely separate, explicitly gated read-only native WGL
        // observation mode. Original Mojang class SHA admission is still
        // required before loading JNI or weaving any bytecode.
        final String contextPrefix="minecraft-render-context-r78|";
        if(options!=null && options.startsWith(contextPrefix)) {
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Minecraft instrumentation already active");
            try {
                RendererFrameDiagnostic.start(instrumentation,
                    options.substring(contextPrefix.length()));
            } catch(Exception error) {
                throw new IllegalStateException("R78 passive render-context audit refused",error);
            }
            return;
        }
        // R1230: one bounded long-lived source-only ORIGINAL game field
        // mode. The same renderer owner MUST restore the old player
        // either at the frame cap or via a second explicit stop attach.
        if("minecraft-render-no-hurt-cam-action-session-r1230".equals(options)){
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Minecraft instrumentation already active");
            try {
                OriginalNoHurtCam189RenderTrial.start(instrumentation,36000);
            }catch(Exception error) {
                throw new IllegalStateException(
                    "R1230 extended original render action refused",error);
            }
            return;
        }
        // R482: a second independent, explicit EIGHT-FRAME operator
        // admission. It is finite and cannot be selected by a native
        // GUI or enabled automatically. It preserves the R478 one-frame ABI.
        if("minecraft-render-no-hurt-cam-action-trial-r482".equals(options)){
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Minecraft instrumentation already active");
            try {
                OriginalNoHurtCam189RenderTrial.start(instrumentation,8);
            }catch(Exception error) {
                throw new IllegalStateException(
                    "R482 eight-frame original renderer action refused",error);
            }
            return;
        }
        // R478: independent, explicit external OPERATOR permission for
        // exactly one original renderer field action. No retained GUI,
        // automatic enablement, server interaction or action-loop mode.
        if("minecraft-render-no-hurt-cam-action-trial-r478".equals(options)){
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Minecraft instrumentation already active");
            try {
                OriginalNoHurtCam189RenderTrial.start(instrumentation);
            }catch(Exception error) {
                throw new IllegalStateException(
                    "R478 original-source one-frame field action refused",error);
            }
            return;
        }
        // R476: separate opt-in, finite, READ-ONLY live canary for R473's
        // exception-safe original bfk wrapper. No field actions or GUI hooks.
        if("minecraft-render-no-hurt-cam-canary-r476".equals(options)){
            if(!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Minecraft instrumentation already active");
            try {
                OriginalNoHurtCam189RenderCanary.start(instrumentation);
            }catch(Exception error){
                throw new IllegalStateException(
                    "R476 original-source read-only renderer canary refused",error);
            }
            return;
        }
        // R75: explicit finite original-only renderer diagnostic. Neither
        // continuous nor auto-enabled. Does not render or read game state.
        if ("minecraft-render-callback-r75".equals(options)) {
            if (!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Minecraft instrumentation already active");
            try {
                RendererFrameDiagnostic.start(instrumentation);
            } catch(Exception error) {
                // A failed installation may have touched class bytes. Only
                // RendererFrameDiagnostic's verified restore releases the gate.
                throw new IllegalStateException("R75 render diagnostic refused",error);
            }
            return;
        }
        // R73: strictly passive, explicitly opted-in loaded renderer fingerprint
        // preflight. This never installs a render callback or loads native GL.
        if ("minecraft-render-preflight".equals(options)) {
            if (!hookInstalled.compareAndSet(false,true))
                throw new IllegalStateException("Minecraft instrumentation already active");
            boolean inspectorRemovalConfirmed=true;
            boolean preflightSucceeded=false;
            try {
                RendererLivePreflight.run(instrumentation);
                preflightSucceeded=true;
            } catch(RendererLivePreflight.InspectorRemovalUncertain uncertain) {
                // R80: a passive inspector may still be registered. Preserve
                // the lock, even if no renderer bytecode was changed.
                inspectorRemovalConfirmed=false;
                throw new IllegalStateException(
                    "R73 passive renderer inspector removal unconfirmed",uncertain);
            } catch (Exception error) {
                throw new IllegalStateException("R73 renderer preflight refused",error);
            } catch (Error unexpectedVmError) {
                // We cannot prove the passive-inspector lifecycle after a VM
                // or linkage error. Stay locked rather than permit reattach.
                inspectorRemovalConfirmed=false;
                throw unexpectedVmError;
            } finally {
                if(inspectorRemovalConfirmed) {
                    hookInstalled.set(false);
                    // R83: the R73 preflight PASS marker is printed BEFORE
                    // this finally block. The harness must instead wait for
                    // the explicit release receipt to sequence the next Attach.
                    if(preflightSucceeded) {
                        System.out.println("R83_ORIGINAL_PREFLIGHT_ADMISSION_RELEASED_PASS");
                        System.out.flush();
                    }
                }
            }
            return;
        }
        final int delimiter = options == null ? -1 : options.indexOf('|');
        final String mode = delimiter < 0 ? options : options.substring(0, delimiter);
        // A stop request is delivered through a separate, stop-only Win32
        // event. Never recursively Java Attach into a live instrumented JVM.
        final boolean continuous = "hook-continuous".equals(mode) ||
                                   "minecraft-continuous".equals(mode);
        final boolean packetMode="minecraft-network-source-readonly".equals(mode);
        final boolean shadowMode=
            "minecraft-original-nohit-native-shadow-readonly-r1130".equals(mode);
        final boolean counterMode=
            "minecraft-original-click-counter-readonly-r1090".equals(mode) ||
            shadowMode;
        final boolean clickMode=
            "minecraft-click-source-readonly".equals(mode)||packetMode||counterMode;
        final boolean sourceMode="minecraft-source-readonly".equals(mode)||clickMode;
        final boolean test = "probe".equals(mode) || "hook-probe".equals(mode) ||
                             "hook-continuous".equals(mode);
        final boolean hook = "hook-probe".equals(mode) ||
                             "minecraft-hook".equals(mode) || continuous || sourceMode;
        if (!test && !"minecraft".equals(mode) && !hook)
            throw new IllegalArgumentException("Unsupported instrument mode");
        if (!instrumentation.isRetransformClassesSupported())
            throw new IllegalStateException("Live retransformation unavailable");
        Class<?> target = null;
        for (Class<?> c : instrumentation.getAllLoadedClasses()) {
            if (recognized(c.getName(), test)) { target = c; break; }
        }
        if (target == null || !instrumentation.isModifiableClass(target))
            throw new IllegalStateException("Target class not loaded or unmodifiable");
        final AtomicInteger seen = new AtomicInteger();
        final AtomicInteger modified = new AtomicInteger();
        final AtomicInteger modifiedNetwork = new AtomicInteger();
        ClassFileTransformer transformer = new ClassFileTransformer() {
            @Override public byte[] transform(ClassLoader loader, String name, Class<?> type,
                                               ProtectionDomain protection, byte[] bytes) {
                if(type!=null&&packetMode&&type==installedNetworkClass){
                    // Exactly one original, SHA-pinned NetworkManager method
                    // in the SAME original vanilla classloader. No other
                    // method is modified and no send is intercepted.
                    final byte[] digest=sha256(bytes);
                    if(!R365_ORIGINAL_EK_SHA256.equals(hex(digest)))
                        throw new IllegalStateException(
                            "R366 original Mojang 1.8.9 ek.class hash mismatch");
                    final ClassReader packetReader=new ClassReader(bytes);
                    final ClassWriter packetWriter=
                        new ClassWriter(packetReader,ClassWriter.COMPUTE_MAXS);
                    final AtomicInteger packetMethods=new AtomicInteger();
                    final AtomicInteger packetEntryHooks=new AtomicInteger();
                    packetReader.accept(new ClassVisitor(Opcodes.ASM5,packetWriter){
                        @Override public MethodVisitor visitMethod(int access,String method,
                                String descriptor,String signature,String[] exceptions){
                            MethodVisitor downstream=super.visitMethod(access,method,
                                descriptor,signature,exceptions);
                            if(Vanilla189OutboundEntryWeaver.matches(method,descriptor,access)){
                                packetMethods.incrementAndGet();
                                return Vanilla189OutboundEntryWeaver.wrap(
                                    downstream,packetEntryHooks);
                            }
                            return downstream;
                        }
                    },0);
                    if(packetMethods.get()!=1||packetEntryHooks.get()!=1)
                        throw new IllegalStateException(
                            "R366 exact original outbound packet method unavailable");
                    networkOriginalClassFingerprint=digest;
                    modifiedNetwork.incrementAndGet();
                    return packetWriter.toByteArray();
                }
                if (type == null || !recognized(type.getName(), test)) return null;
                seen.incrementAndGet();
                if (!hook) return null;
                if(r358SourceReadOnly &&
                   (!"ave".equals(type.getName())||
                    !R358_ORIGINAL_AVE_SHA256.equals(hex(sha256(bytes)))))
                    throw new IllegalStateException("R358 original Mojang 1.8.9 class hash mismatch");
                originalClassFingerprint = sha256(bytes);
                ClassReader reader = new ClassReader(bytes);
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                final AtomicInteger exact = new AtomicInteger();
                final AtomicInteger clickMethods = new AtomicInteger();
                final AtomicInteger clickReturns = new AtomicInteger();
                final AtomicInteger r1156PollNext=new AtomicInteger();
                final AtomicInteger r1156PollButton=new AtomicInteger();
                final AtomicInteger r1156PollState=new AtomicInteger();
                ClassVisitor visitor = new ClassVisitor(Opcodes.ASM5, writer) {
                    @Override public MethodVisitor visitMethod(int access, String method,
                            String descriptor, String signature, String[] exceptions) {
                        MethodVisitor downstream =
                            super.visitMethod(access, method, descriptor, signature, exceptions);
                        if(r362ExactClickMode &&
                           Vanilla189ClickExitWeaver.matches(method,descriptor,access)){
                            clickMethods.incrementAndGet();
                            return Vanilla189ClickExitWeaver.wrap(downstream,clickReturns);
                        }
                        if (isTickMethod(method,test,"ave".equals(type.getName())) && "()V".equals(descriptor) &&
                            (access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) == 0) {
                            exact.incrementAndGet();
                            MethodVisitor tickEntry=new MethodVisitor(
                                    Opcodes.ASM5, downstream) {
                                @Override public void visitCode() {
                                    super.visitCode();
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                        "dev/slinkywinky/instrument/InstrumentationProbe",
                                        "onGameTick", "()V", false);
                                }
                            };
                            if(r1130NoHitShadowReadOnly &&
                               Vanilla189MousePollValueWeaver.matches(
                                   method,descriptor,access))
                                return Vanilla189MousePollValueWeaver.wrap(
                                    tickEntry,r1156PollNext,
                                    r1156PollButton,r1156PollState);
                            return tickEntry;
                        }
                        return downstream;
                    }
                };
                reader.accept(visitor, 0);
                if (exact.get() != 1)
                    throw new IllegalStateException("Exact tick mapping unavailable: " + exact.get());
                if (r362ExactClickMode &&
                    (clickMethods.get()!=1||clickReturns.get()<1))
                    throw new IllegalStateException(
                        "R362 exact original ave.aw()V click return mapping unavailable");
                if(r1130NoHitShadowReadOnly &&
                   (r1156PollNext.get()!=1 || r1156PollButton.get()<1 ||
                    r1156PollState.get()<1 ||
                    r1156PollButton.get()>64 || r1156PollState.get()>64))
                    throw new IllegalStateException(
                        "R1187 source mismatch: ave.s()V mouse event values unavailable; "+
                        "original axu.k()V needs separate exact-source admission");
                modified.incrementAndGet();
                return writer.toByteArray();
            }
        };
        // Claim admission BEFORE loading native state or resetting mapped observations.
        // A competing attach must not disturb an already-running game-thread hook.
        // One class retransformation at a time: even a passive probe could
        // otherwise restore an active diagnostic hook unexpectedly.
        if (!hookInstalled.compareAndSet(false, true))
            throw new IllegalStateException("Minecraft instrumentation already active");
        if (hook) {
            r358SourceReadOnly=sourceMode||
                Boolean.getBoolean("slinkywinky.r358OriginalSourceTickReadOnly");
            r362ExactClickMode=clickMode;
            r1090OriginalCounterReadOnly=counterMode;
            r1130NoHitShadowReadOnly=shadowMode;
            r366PacketMode=packetMode;
            try {
                if (delimiter < 0 || delimiter == options.length() - 1)
                    throw new IllegalArgumentException("Missing exact JNI library path");
                String path = options.substring(delimiter + 1);
                int requestedLimit = continuous ? MAX_CONTINUOUS_TICKS : DEFAULT_TICK_LIMIT;
                final int durationDelimiter = path.indexOf('|');
                if (durationDelimiter >= 0) {
                    if (continuous)
                        throw new IllegalArgumentException("Continuous mode takes no tick suffix");
                    requestedLimit = parseExtendedLimit(path.substring(durationDelimiter + 1));
                    path = path.substring(0, durationDelimiter);
                }
                if (!path.endsWith("slinkywinky_jni.dll"))
                    throw new IllegalArgumentException("Unexpected JNI library path");
                if(counterMode && requestedLimit!=DEFAULT_TICK_LIMIT)
                    throw new IllegalArgumentException(
                        "R1091 original counter bounded to 20 game ticks");
                System.load(path);
                tickLimit = requestedLimit;
                if (nativeZeroActionTick() != 1)
                    throw new IllegalStateException("Disabled C++ decision returned action/error");
                if(r358SourceReadOnly)
                    SourceRuntimePreview.admitPreloadedLibrary();
                System.out.println(PREFIX + "NATIVE_CXX_PREFLIGHT_PASS");
                try { ObservedState.admit(target); }
                catch (ReflectiveOperationException mappingFailure) {
                    throw new IllegalStateException("Unknown Minecraft observation mapping", mappingFailure);
                }
                System.out.println(PREFIX + "OBSERVATION_MAPPING_ADMITTED");
                if(r358SourceReadOnly){
                    if(test||!"ave".equals(target.getName()))
                        throw new IllegalStateException("R358 only admits original vanilla Minecraft");
                    ObservedState.enableOriginalSourceReadOnly(true);
                    // The pinned R173 original ave.A().m and axu shape is
                    // independently checked, but merely observing it grants
                    // no ClickGUI input ownership.
                    r468GuiScreenProbe=OriginalGuiScreenProbe.bind(
                        target,target.getClassLoader());
                }
                verifyCallbackVisibility(target);
                if(packetMode){
                    // Both classes must be loaded already, modifiable,
                    // and resolved from the SAME original vanilla loader.
                    Class<?> network=null;
                    for(Class<?> c:instrumentation.getAllLoadedClasses()){
                        if("ek".equals(c.getName())&&
                           c.getClassLoader()==target.getClassLoader()){
                            if(network!=null)
                                throw new IllegalStateException("Duplicate original NetworkManager");
                            network=c;
                        }
                    }
                    if(network==null||!instrumentation.isModifiableClass(network))
                        throw new IllegalStateException("Original ek NetworkManager not already loaded");
                    ClassLoader loader=network.getClassLoader();
                    Class<?> packet=Class.forName("ff",false,loader);
                    Class<?> movement=Class.forName("ip",false,loader);
                    Class<?> useEntity=Class.forName("in",false,loader);
                    Class<?> entityAction=Class.forName("is",false,loader);
                    Class<?> actionEnum=Class.forName("is$a",false,loader);
                    // Validate exact original primitive and combat packet
                    // names/types BEFORE modifying either original class.
                    Vanilla189OutboundPacketSampler preflight=
                        new Vanilla189OutboundPacketSampler(packet,movement,
                            useEntity,entityAction,actionEnum);
                    preflight.close();
                    ObservedState.enableOriginalNetworkBinding(network);
                    installedNetworkClass=network;
                    r366PacketBase=packet;r366MovementBase=movement;
                    r369AttackBase=useEntity;r369ActionBase=entityAction;
                    r369ActionEnum=actionEnum;
                }
            } catch (RuntimeException | LinkageError | ReflectiveOperationException failure) {
                ObservedState.release();
                r468GuiScreenProbe=null;
                r358SourceReadOnly=false;
                r362ExactClickMode=false;
                r1090OriginalCounterReadOnly=false;
                r1090CounterSource=null;
                r1130NoHitShadowReadOnly=false;
                r1130NoHitShadowHandle=0;
                r366PacketMode=false;
                installedNetworkClass=null;
                r368ActiveNetworkManager=null;
                r366PacketBase=r366MovementBase=null;
                r369AttackBase=r369ActionBase=r369ActionEnum=null;
                hookInstalled.set(false); // No transformer was installed.
                if(failure instanceof RuntimeException)
                    throw (RuntimeException)failure;
                if(failure instanceof Error)
                    throw (Error)failure;
                throw new IllegalStateException(
                    "R366 checked reflective preflight rejected",failure);
            }
        }
        if (hook) {
            System.out.println(PREFIX+"DIAGNOSTIC_TICK_LIMIT="+tickLimit);
            ticks.set(0);
            cleanupStarted.set(false);
            nativeContext=0;
            nativeSessionCloseOk=false;
            stopRequested.set(false);
            acceptedFrames=0;
            worldPlayerFrames=0;
            rayTargetFrames=0;
            generationChanges=0;
            lastAcceptedGeneration=-1L;
            r358Source=null;r360AttackFence=null;r362ClickFence=null;
            r362OwnerThread=null;r362CallbackFault=false;
            r1090CounterSource=null;r1090ClickCounterReads=0;
            r1090CounterTickReads=r1090LastCounterSequence=0;
            r1130NoHitShadowHandle=r1130NoHitShadowEvents=0;
            r1130NoHitShadowProposals=r1130NoHitShadowLastSequence=0;
            r1130NoHitShadowClosed=false;
            r1151MouseCandidate=null;
            r1151MouseMatchedClickReturns=r1151TotalPolls=r1151PressCandidates=0;
            r1151MouseRetired=false;
            r366Outbound=null;r366PacketFault=false;r366WorldGeneration=0;
            r368ActiveNetworkManager=null;
            r366Packets=r366NativeEvent3=r366HoldProposals=0;
            r369AttackPackets=r369StopSprintPackets=0;
            r370AttackReleases=r370SprintReleases=r370PositionsRecorded=0;
            r358Executed=r358CandidateTargets=r360AttackCallbacks=0;
            r362ClickReturns=r362AcceptedClicks=0;
            installedVia = instrumentation;
            installedClass = target;
            active = true;
        }
        boolean transformerInstalled = false;
        boolean retransformStarted = false;
        try {
            instrumentation.addTransformer(transformer, true);
            transformerInstalled = true;
            retransformStarted = true;
            if(packetMode){
                if(installedNetworkClass==null)
                    throw new IllegalStateException("Original NetworkManager admission missing");
                instrumentation.retransformClasses(target,installedNetworkClass);
            }else{
                instrumentation.retransformClasses(target);
            }
            if (seen.get() != 1 || (hook && modified.get() != 1)||
                (packetMode&&
                 (modifiedNetwork.get()!=1||networkOriginalClassFingerprint==null)))
                throw new IllegalStateException("Expected exact original transformed target(s)");
            System.out.println(PREFIX + (hook ? "GAME_THREAD_HOOK_INSTALLED" :
                "INSTRUMENT_RETRANSFORM_PASS") + " class=" + target.getName());
            if(packetMode)
                System.out.println(PREFIX+
                    "R366_ORIGINAL_EK_PACKET_OBSERVER_INSTALLED "+
                    "sha256="+R365_ORIGINAL_EK_SHA256+
                    " method=a(Lff;)V packetWrites=0");
            System.out.flush();
        } catch (Throwable problem) {
            active = false;
            if (hook && retransformStarted) {
                // A partially applied transform is an unknown JVM state. Never
                // allow another attachment to overwrite it until process exit.
                System.err.println(PREFIX + "HOOK_REATTACH_LOCKED_AFTER_TRANSFORM_FAILURE");
            } else if (hook) {
                ObservedState.release();
                installedVia = null; installedClass = null;
                hookInstalled.set(false); // Nothing was transformed.
            }
            System.err.println(PREFIX + "INSTRUMENT_TRANSFORM_FAIL: " + problem);
            throw new IllegalStateException("Instrumentation admission failed", problem);
        } finally {
            if (transformerInstalled) instrumentation.removeTransformer(transformer);
            if (!hook) hookInstalled.set(false); // Pass-through probe is no longer active.
        }
    }
}
