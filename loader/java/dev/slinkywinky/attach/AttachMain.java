package dev.slinkywinky.attach;

import com.sun.tools.attach.VirtualMachine;
import com.sun.tools.attach.VirtualMachineDescriptor;
import java.io.File;
import java.util.List;
import java.util.Properties;

/** Java 8's supported same-user Attach API; no Forge, memory patching or stealth. */
public final class AttachMain {
    private static boolean recognizedMinecraft(String name) {
        return name != null && (name.contains("net.minecraft.launchwrapper.Launch") ||
            name.contains("net.minecraft.client.main.Main") ||
            name.contains("GradleStart") || name.contains("GradleStartCommon"));
    }
    // R532: this is an EXPLICIT launcher-only read-only original-input
    // admission. It never uses the native DLL path or test-mode bypass.
    // These pure policy checks are exercised without any VM.attach().
    static final String ORIGINAL_MOUSE_OPTION=
        "--original-mouse-polling-loaded-r527";
    static final String ORIGINAL_MOUSE_AGENT_MODE=
        "minecraft-original-mouse-polling-loaded-r527";
    static void requireOriginalMouseConsent(String request,
            String consent,boolean syntheticTest) {
        if(!ORIGINAL_MOUSE_OPTION.equals(request) ||
           !"1".equals(consent) || syntheticTest)
            throw new IllegalArgumentException(
                "R532 original mouse loaded-class admission requires "+
                "exact read-only option, independent consent and "+
                "non-synthetic Java8 target");
    }
    private static boolean originalLaunchName(String name) {
        if(name==null)return false;
        return name.equals("net.minecraft.launchwrapper.Launch") ||
               name.startsWith("net.minecraft.launchwrapper.Launch ") ||
               name.equals("net.minecraft.client.main.Main") ||
               name.startsWith("net.minecraft.client.main.Main ");
    }
    static void requireOriginalMouseTarget(String descriptor,
            String sunCommand,String javaVersion) {
        // GradleStart and arbitrary Java launchers are not accepted here,
        // even though other AttachMain diagnostic modes may support them.
        if(!originalLaunchName(descriptor) ||
           !originalLaunchName(sunCommand) ||
           javaVersion==null || !javaVersion.startsWith("1.8.")) {
            throw new IllegalArgumentException(
                "R532 requires genuine-looking Java8 Minecraft launcher "+
                "identity in BOTH Attach descriptor and JVM system props");
        }
        // These are necessary but not sufficient checks: R502/R527
        // independently pins loaded original Mojang bytecode and JAR.
    }
    // R1271 native owner requires independently opted-in launcher AND
    // target JVM environments. The launcher cannot set a running JVM's env.
    static final String ORIGINAL_NATIVE_OPTION =
        "--original-module-hotkeys-native=36000";
    static final String ORIGINAL_NATIVE_AGENT_PREFIX =
        "minecraft-original-module-hotkeys-native-r1271|";
    static void requireOriginalNativeControllerConsent(
            String option,String nativeConsent,boolean syntheticTest) {
        if(!ORIGINAL_NATIVE_OPTION.equals(option) ||
           !"1".equals(nativeConsent) || syntheticTest)
            throw new IllegalArgumentException(
                "R1271 requires exact native mode, separate consent and real Java8 target");
    }
    // R1294: reject an invalid GUI-to-native zero-mask opt-in BEFORE
    // target VM attach, class definition, retransformation or JNI load.
    // The disabled default leaves earlier GUI modes unchanged.
    static void requireOriginalGuiNativeZeroMaskConsent(
            String option,String reviewConsent,String nativeConsent,
            String jumpSourceConsent,boolean syntheticTest) {
        if(!"1".equals(reviewConsent))return;
        if(!"--original-gui-native-source-triple=6".equals(option) ||
           !"1".equals(nativeConsent) ||
           !"1".equals(jumpSourceConsent) || syntheticTest)
            throw new IllegalArgumentException(
                "R1294 requires exact original GUI triple, native source "+
                "and jump-source consents, non-synthetic target");
    }
    // R1295 keeps the *same* original GUI source hook admitted for at
    // most five post-close ZERO-mask R211 policy ticks. Never accepts
    // a synthetic target, alternate module mode or partial consent.
    static void requireOriginalGuiNativeSustainedConsent(
            String option,String boundedTicks,String zeroMaskConsent,
            String nativeConsent,String jumpSourceConsent,
            boolean syntheticTest) {
        if(boundedTicks==null)return;
        if(!"5".equals(boundedTicks) ||
           !"1".equals(zeroMaskConsent) ||
           !"--original-gui-native-source-triple=6".equals(option) ||
           !"1".equals(nativeConsent) ||
           !"1".equals(jumpSourceConsent) || syntheticTest)
            throw new IllegalArgumentException(
                "R1295 requires five same-source zero-mask post-close ticks");
    }
    // R1296: an original GUI callback candidate remains data ONLY.
    // The independently pinned original Mouse.next()/axu.k() passive
    // audit executes in the agent before any new first-party GUI class.
    // No original-source tick from a second agent is ever admitted.
    static void requireOriginalGuiCallbackJoinConsent(
            String option,String candidateOptIn,String sustainedTicks,
            String zeroMaskOptIn,String nativeConsent,
            String jumpSourceConsent,boolean syntheticTest) {
        if(candidateOptIn==null)return;
        if(!"1".equals(candidateOptIn) ||
           !"--original-gui-native-source-triple=6".equals(option) ||
           !"5".equals(sustainedTicks) ||
           !"1".equals(zeroMaskOptIn) ||
           !"1".equals(nativeConsent) ||
           !"1".equals(jumpSourceConsent) || syntheticTest)
            throw new IllegalArgumentException(
                "R1296 requires exact original GUI callback/read-only mouse audit "+
                "and five-tick zero-mask native source consents");
    }
    static String originalNativeControllerAgentOption(File agent)
            throws java.io.IOException {
        if(agent==null || !agent.isAbsolute() || !agent.isFile() ||
           !"slinkywinky_agent.dll".equalsIgnoreCase(agent.getName()))
            throw new IllegalArgumentException("R1271 original agent DLL unavailable");
        // Adjacent file existence is necessary, not a binary trust proof.
        final File nativeDll=new File(
            agent.getCanonicalFile().getParentFile(),"slinkywinky_jni.dll");
        if(!nativeDll.isFile())
            throw new IllegalArgumentException("R1271 adjacent JNI DLL unavailable");
        return ORIGINAL_NATIVE_AGENT_PREFIX+nativeDll.getCanonicalPath();
    }
    private static VirtualMachineDescriptor descriptor(String pid) {
        for (VirtualMachineDescriptor d : VirtualMachine.list()) {
            if (d.id().equals(pid)) return d;
        }
        return null;
    }
    public static void main(String[] args) {
        try {
            if (args.length == 1 && "list".equals(args[0])) {
                for (VirtualMachineDescriptor d : VirtualMachine.list()) {
                    System.out.println(d.id() + " " + d.displayName() +
                        (recognizedMinecraft(d.displayName()) ? " [minecraft-candidate]" : ""));
                }
                return;
            }
            if ((args.length != 3 && args.length != 4) || !"attach".equals(args[0]))
                throw new IllegalArgumentException("Usage: list | attach PID ABSOLUTE_DLL");
            // Direct Java callers must obey the same boundary as the
            // Windows loader, including a test-mode PID that might otherwise
            // accept a plain "probe" and misreport tick-hook installation.
            if (args.length == 4 && "--tick-probe".equals(args[3]))
                throw new IllegalArgumentException(
                    "R465_UNSUPPORTED_LATE_JVMTI_TICK_PROBE: use the gated --hook-probe Instrumentation path");
            final boolean tickProbe = false; // legacy branch cannot be selected

            final boolean instrumentProbe = args.length == 4 && "--instrument-probe".equals(args[3]);
            final boolean renderPreflight = args.length == 4 && "--render-preflight".equals(args[3]);
            final boolean renderCallback = args.length == 4 && "--render-callback=8".equals(args[3]);
            final boolean noHurtCamCanary = args.length == 4 &&
                "--no-hurt-cam-render-canary=8".equals(args[3]);
            final boolean noHurtCamActionTrial = args.length == 4 &&
                "--no-hurt-cam-render-action=1".equals(args[3]);
            final boolean noHurtCamEightFrames = args.length == 4 &&
                "--no-hurt-cam-render-action=8".equals(args[3]);
            final boolean noHurtCamLongSession = args.length == 4 &&
                "--no-hurt-cam-render-action=36000".equals(args[3]);
            final boolean noHurtCamStopSession = args.length == 4 &&
                "--no-hurt-cam-render-stop".equals(args[3]);
            final boolean renderContext = args.length == 4 && "--render-context=8".equals(args[3]);
            final boolean renderWindowAudit = args.length == 4 && "--render-window-audit=8".equals(args[3]);
            final boolean renderOverlay = args.length == 4 && "--render-overlay=8".equals(args[3]);
            final boolean renderMultiframe = args.length == 4 && "--render-overlay=72".equals(args[3]);
            final boolean renderRetained = args.length == 4 && "--render-retained=72".equals(args[3]);
            final boolean renderOperator = args.length == 4 && "--render-menu=operator".equals(args[3]);
            final boolean renderVisibility = args.length == 4 && "--render-visibility=72".equals(args[3]);
            final boolean manualVisibility = args.length == 4 && "--render-visibility=manual".equals(args[3]);
            // R510 finite (six game ticks) first-party original GL11 preview.
            final boolean originalGuiGl11=args.length==4 &&
                "--original-gui-gl11=6".equals(args[3]);
            final boolean originalGuiRows=args.length==4 &&
                "--original-gui-painted-rows=6".equals(args[3]);
            final boolean originalGuiSwitches=args.length==4 &&
                "--original-gui-preview-switches=6".equals(args[3]);
            final boolean originalGuiNativeOwner=args.length==4 &&
                "--original-gui-native-owner-readonly=6".equals(args[3]);
            final boolean originalGuiNativePaint=args.length==4 &&
                "--original-gui-native-owner-gl11=6".equals(args[3]);
            final boolean originalGuiSprintSource=args.length==4 &&
                "--original-gui-sprint-source-gl11=6".equals(args[3]);
            final boolean originalGuiSprintIntent=args.length==4 &&
                "--original-gui-sprint-intent-readonly=6".equals(args[3]);
            final boolean originalGuiOwnerReview=args.length==4 &&
                "--original-gui-sprint-owner-review=6".equals(args[3]);
            final boolean originalGuiMovement=args.length==4 &&
                "--original-gui-movement-source=6".equals(args[3]);
            final boolean originalGuiSprintKey=args.length==4 &&
                "--original-gui-sprint-key-source=6".equals(args[3]);
            final boolean originalGuiItemUse=args.length==4 &&
                "--original-gui-item-use-source=6".equals(args[3]);
            final boolean originalGuiNativeTriple=args.length==4 &&
                "--original-gui-native-source-triple=6".equals(args[3]);
            final boolean originalGuiNative=
                originalGuiGl11||originalGuiRows||
                originalGuiSwitches||originalGuiNativeOwner||
                originalGuiNativePaint||originalGuiSprintSource||
                originalGuiSprintIntent||originalGuiOwnerReview||
                originalGuiMovement||originalGuiSprintKey||
                originalGuiItemUse||originalGuiNativeTriple;
            final String requestedOption = args.length == 4 ? args[3] : "";
            final boolean originalMouseR527=
                ORIGINAL_MOUSE_OPTION.equals(requestedOption);
            final boolean originalTwoClassR1205=
                "--original-two-class-source-r1205".equals(requestedOption);
            final boolean originalNoJumpR1241=
                "--original-no-jump-delay=36000".equals(requestedOption);
            final boolean originalJumpSprintR1250=
                "--original-no-jump-and-sprint=36000".equals(requestedOption);
            final boolean originalHotkeysR1260=
                "--original-module-hotkeys=36000".equals(requestedOption);
            final boolean originalNativeR1271=
                ORIGINAL_NATIVE_OPTION.equals(requestedOption);
            requireOriginalGuiNativeZeroMaskConsent(
                requestedOption,
                System.getenv("SLINKYWINKY_R1294_NATIVE_POST_CLOSE_POLICY_READONLY"),
                System.getenv("SLINKYWINKY_ORIGINAL_CONTROLLER_NATIVE"),
                System.getenv("SLINKYWINKY_ORIGINAL_NO_JUMP_SOURCE"),
                "1".equals(System.getenv("SLINKYWINKY_ATTACH_TEST")));
            requireOriginalGuiNativeSustainedConsent(
                requestedOption,
                System.getenv("SLINKYWINKY_R1295_NATIVE_POST_CLOSE_TICKS"),
                System.getenv("SLINKYWINKY_R1294_NATIVE_POST_CLOSE_POLICY_READONLY"),
                System.getenv("SLINKYWINKY_ORIGINAL_CONTROLLER_NATIVE"),
                System.getenv("SLINKYWINKY_ORIGINAL_NO_JUMP_SOURCE"),
                "1".equals(System.getenv("SLINKYWINKY_ATTACH_TEST")));
            requireOriginalGuiCallbackJoinConsent(
                requestedOption,
                System.getenv("SLINKYWINKY_R1296_SOURCE_GUI_CANDIDATE_JOIN_READONLY"),
                System.getenv("SLINKYWINKY_R1295_NATIVE_POST_CLOSE_TICKS"),
                System.getenv("SLINKYWINKY_R1294_NATIVE_POST_CLOSE_POLICY_READONLY"),
                System.getenv("SLINKYWINKY_ORIGINAL_CONTROLLER_NATIVE"),
                System.getenv("SLINKYWINKY_ORIGINAL_NO_JUMP_SOURCE"),
                "1".equals(System.getenv("SLINKYWINKY_ATTACH_TEST")));
            if(originalNativeR1271)
                requireOriginalNativeControllerConsent(
                    requestedOption,
                    System.getenv("SLINKYWINKY_ORIGINAL_CONTROLLER_NATIVE"),
                    "1".equals(System.getenv("SLINKYWINKY_ATTACH_TEST")));
            if((originalNoJumpR1241||originalJumpSprintR1250||
                originalHotkeysR1260||originalNativeR1271) &&
               (!"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_NO_JUMP_ACTION")) ||
                !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_NO_JUMP_SOURCE")) ||
                "1".equals(System.getenv("SLINKYWINKY_ATTACH_TEST"))))
                throw new IllegalArgumentException(
                    "R1241/R1250 explicit original source/action consent required");
            if((originalJumpSprintR1250||originalHotkeysR1260||
                originalNativeR1271) &&
               !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_SPRINT_ACTION")))
                throw new IllegalArgumentException(
                    "R1250/R1260 requires separately approved original Sprint action");
            if((originalHotkeysR1260||originalNativeR1271) &&
               !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_CONTROLLER")))
                throw new IllegalArgumentException(
                    "R1260 requires separately approved original module controller");
            if(originalTwoClassR1205 &&
               (!"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_TWO_CLASS_READONLY")) ||
                "1".equals(System.getenv("SLINKYWINKY_ATTACH_TEST"))))
                throw new IllegalArgumentException("R1205 requires independent source consent");
            if(originalMouseR527)
                requireOriginalMouseConsent(
                    requestedOption,
                    System.getenv("SLINKYWINKY_ORIGINAL_MOUSE_POLLING_READONLY"),
                    "1".equals(System.getenv("SLINKYWINKY_ATTACH_TEST")));
            final boolean sourceExtended="--source-tick-readonly=600".equals(requestedOption);
            final boolean sourceHook=sourceExtended||
                "--source-tick-readonly".equals(requestedOption);
            final boolean clickExtended=
                "--source-click-readonly=600".equals(requestedOption);
            final boolean clickHook=clickExtended||
                "--source-click-readonly".equals(requestedOption);
            // R1090: reuses pinned original ave.aw()V read-only callback.
            // Separate explicit flag and consent; never a gameplay module.
            final boolean originalShadowReadOnly=
                "--original-nohit-native-shadow-readonly-r1130".equals(requestedOption);
            final boolean originalCounterReadOnly=
                "--original-click-counter-readonly-r1090".equals(requestedOption) ||
                originalShadowReadOnly;
            final boolean networkExtended=
                "--source-network-readonly=600".equals(requestedOption);
            final boolean networkHook=networkExtended||
                "--source-network-readonly".equals(requestedOption);
            final boolean sourceDiagnostic=
                sourceHook||clickHook||networkHook||originalCounterReadOnly;
            final boolean extendedHook = "--hook-probe=120".equals(requestedOption) ||
                                         "--hook-probe=600".equals(requestedOption);
            final boolean continuousHook = "--hook-probe=continuous".equals(requestedOption);
            final boolean hookProbe = "--hook-probe".equals(requestedOption) ||
                                      extendedHook || continuousHook;
            if (originalGuiNativeTriple &&
                !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_GUI_NATIVE_SOURCE_TRIPLE_READONLY")))
                throw new IllegalArgumentException(
                    "R521 original native Sprint input triple requires independent read-only consent");
            if ((originalGuiItemUse||originalGuiNativeTriple) &&
                !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_GUI_ITEM_USE_SOURCE_READONLY")))
                throw new IllegalArgumentException(
                    "R520 original player item-use source requires separate read-only consent");
            if ((originalGuiSprintKey||originalGuiItemUse||originalGuiNativeTriple) &&
                !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_GUI_SPRINT_KEY_SOURCE_READONLY")))
                throw new IllegalArgumentException(
                    "R519 authentic vanilla sprint binding memory requires independent read-only consent");
            if ((originalGuiMovement||originalGuiSprintKey||originalGuiItemUse||originalGuiNativeTriple) &&
                !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_GUI_MOVEMENT_SOURCE_READONLY")))
                throw new IllegalArgumentException(
                    "R518 original movement fields require independent read-only consent");
            if ((originalGuiOwnerReview||originalGuiMovement||originalGuiSprintKey||originalGuiItemUse||originalGuiNativeTriple) &&
                !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_GUI_SPRINT_OWNER_REVIEW")))
                throw new IllegalArgumentException(
                    "R517 requires independent genuine native owner request review consent");
            if ((originalGuiSprintIntent||originalGuiOwnerReview||originalGuiMovement||originalGuiSprintKey||originalGuiItemUse||originalGuiNativeTriple) &&
                !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_GUI_SPRINT_INTENT_READONLY")))
                throw new IllegalArgumentException(
                    "R516 original Sprint intent requires separate read-only consent");
            if ((originalGuiSprintSource||originalGuiSprintIntent||originalGuiOwnerReview||originalGuiMovement||originalGuiSprintKey||originalGuiItemUse||originalGuiNativeTriple) &&
                !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_GUI_SPRINT_SOURCE_GL11")))
                throw new IllegalArgumentException(
                    "R515 needs independent read-only Sprint source paint consent");
            if ((originalGuiNativePaint||originalGuiSprintSource||originalGuiSprintIntent||originalGuiOwnerReview||originalGuiMovement||originalGuiSprintKey||originalGuiItemUse||originalGuiNativeTriple) &&
                !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_GUI_NATIVE_OWNER_GL11")))
                throw new IllegalArgumentException(
                    "R514 requires independent native owner-to-GL11 consent");
            if ((originalGuiNativeOwner||originalGuiNativePaint||originalGuiSprintSource||originalGuiSprintIntent||originalGuiOwnerReview||originalGuiMovement||originalGuiSprintKey||originalGuiItemUse||originalGuiNativeTriple) &&
                !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_GUI_NATIVE_OWNER_READONLY")))
                throw new IllegalArgumentException(
                    "R513 requires independent original native owner consent");
            if ((originalGuiSwitches||originalGuiNativeOwner||originalGuiNativePaint||originalGuiSprintSource||originalGuiSprintIntent||originalGuiOwnerReview||originalGuiMovement||originalGuiSprintKey||originalGuiItemUse||originalGuiNativeTriple) &&
                !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_GUI_PREVIEW_SWITCHES")))
                throw new IllegalArgumentException(
                    "R512 requires separate preview-switch diagnostic consent");
            if ((originalGuiRows||originalGuiSwitches||originalGuiNativeOwner||originalGuiNativePaint||originalGuiSprintSource||originalGuiSprintIntent||originalGuiOwnerReview||originalGuiMovement||originalGuiSprintKey||originalGuiItemUse||originalGuiNativeTriple) &&
                !"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_GUI_PAINTED_ROWS")))
                throw new IllegalArgumentException(
                    "R511 requires independent painted-row diagnostic consent");
            if (originalGuiNative &&
                (!"1".equals(System.getenv("SLINKYWINKY_ORIGINAL_GUI_GL11")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_RENDER_CALLBACK")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_RENDER_CONTEXT")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_RENDER_OVERLAY"))))
                throw new IllegalArgumentException(
                    "R510 requires separate GUI, WGL and GL11 overlay consent");
            if (renderWindowAudit && (!"1".equals(System.getenv("SLINKYWINKY_RENDER_WINDOW")) ||
                                      !"1".equals(System.getenv("SLINKYWINKY_RENDER_CONTEXT")) ||
                                      !"1".equals(System.getenv("SLINKYWINKY_RENDER_CALLBACK"))))
                throw new IllegalArgumentException("R103 read-only original WGL window audit requires separate consent");
            if (renderOperator && (!"1".equals(System.getenv("SLINKYWINKY_RENDER_OPERATOR")) ||
                                    !"1".equals(System.getenv("SLINKYWINKY_RENDER_OVERLAY")) ||
                                    !"1".equals(System.getenv("SLINKYWINKY_RENDER_CONTEXT")) ||
                                    !"1".equals(System.getenv("SLINKYWINKY_RENDER_CALLBACK"))))
                throw new IllegalArgumentException("R100 requires independent original-only operator-menu consent");
            if (renderRetained && (!"1".equals(System.getenv("SLINKYWINKY_RENDER_RETAINED")) ||
                                    !"1".equals(System.getenv("SLINKYWINKY_RENDER_OVERLAY")) ||
                                    !"1".equals(System.getenv("SLINKYWINKY_RENDER_CONTEXT")) ||
                                    !"1".equals(System.getenv("SLINKYWINKY_RENDER_CALLBACK"))))
                throw new IllegalArgumentException("R99 needs separate finite retained original-menu consent");
            if (manualVisibility && (!"1".equals(System.getenv("SLINKYWINKY_RENDER_MANUAL")) ||
                                     !"1".equals(System.getenv("SLINKYWINKY_RENDER_OVERLAY")) ||
                                     !"1".equals(System.getenv("SLINKYWINKY_RENDER_CONTEXT")) ||
                                     !"1".equals(System.getenv("SLINKYWINKY_RENDER_CALLBACK"))))
                throw new IllegalArgumentException("R94 requires explicit manual visibility consent");
            if (renderVisibility && (!"1".equals(System.getenv("SLINKYWINKY_RENDER_VISIBILITY")) ||
                                     !"1".equals(System.getenv("SLINKYWINKY_RENDER_OVERLAY")) ||
                                     !"1".equals(System.getenv("SLINKYWINKY_RENDER_CONTEXT")) ||
                                     !"1".equals(System.getenv("SLINKYWINKY_RENDER_CALLBACK"))))
                throw new IllegalArgumentException("R93 needs explicit scripted visibility consent");
            if (renderMultiframe && (!"1".equals(System.getenv("SLINKYWINKY_RENDER_MULTIFRAME")) ||
                                     !"1".equals(System.getenv("SLINKYWINKY_RENDER_OVERLAY")) ||
                                     !"1".equals(System.getenv("SLINKYWINKY_RENDER_CONTEXT")) ||
                                     !"1".equals(System.getenv("SLINKYWINKY_RENDER_CALLBACK"))))
                throw new IllegalArgumentException("R92 requires explicit finite multi-frame overlay consent");
            if (renderOverlay && (!"1".equals(System.getenv("SLINKYWINKY_RENDER_OVERLAY")) ||
                                  !"1".equals(System.getenv("SLINKYWINKY_RENDER_CONTEXT")) ||
                                  !"1".equals(System.getenv("SLINKYWINKY_RENDER_CALLBACK"))))
                throw new IllegalArgumentException("R91 requires explicitly enabled overlay, context and callback");
            if (renderContext && (!"1".equals(System.getenv("SLINKYWINKY_RENDER_CONTEXT")) ||
                                  !"1".equals(System.getenv("SLINKYWINKY_RENDER_CALLBACK"))))
                throw new IllegalArgumentException("R78 requires SLINKYWINKY_RENDER_CONTEXT=1 and SLINKYWINKY_RENDER_CALLBACK=1");
            if (renderCallback && !"1".equals(System.getenv("SLINKYWINKY_RENDER_CALLBACK")))
                throw new IllegalArgumentException("R75 requires SLINKYWINKY_RENDER_CALLBACK=1");
            if(noHurtCamLongSession &&
                (!"1".equals(System.getenv("SLINKYWINKY_NO_HURT_CAM_LONG_SESSION")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_NO_HURT_CAM_ACTION_TRIAL")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_NO_HURT_CAM_CANARY")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_RENDER_PREFLIGHT")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_RENDER_CALLBACK"))))
                throw new IllegalArgumentException(
                    "R1230 long original field action requires five explicit opt-ins");
            if(noHurtCamEightFrames &&
                (!"1".equals(System.getenv("SLINKYWINKY_NO_HURT_CAM_EIGHT_FRAME")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_NO_HURT_CAM_ACTION_TRIAL")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_NO_HURT_CAM_CANARY")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_RENDER_PREFLIGHT")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_RENDER_CALLBACK"))))
                throw new IllegalArgumentException(
                    "R482 eight-frame original action requires five explicit opt-ins");
            if(noHurtCamActionTrial &&
                (!"1".equals(System.getenv("SLINKYWINKY_NO_HURT_CAM_ACTION_TRIAL")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_NO_HURT_CAM_CANARY")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_RENDER_PREFLIGHT")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_RENDER_CALLBACK"))))
                throw new IllegalArgumentException(
                    "R478 original field action requires four independent opt-in flags");
            if(noHurtCamCanary &&
                (!"1".equals(System.getenv("SLINKYWINKY_NO_HURT_CAM_CANARY")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_RENDER_PREFLIGHT")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_RENDER_CALLBACK"))))
                throw new IllegalArgumentException(
                    "R476 read-only renderer canary requires three independent consent flags");
            if (renderPreflight && !"1".equals(System.getenv("SLINKYWINKY_RENDER_PREFLIGHT")))
                throw new IllegalArgumentException("Render preflight requires SLINKYWINKY_RENDER_PREFLIGHT=1");
            if (sourceDiagnostic &&
                (!"1".equals(System.getenv("SLINKYWINKY_EXPERIMENTAL_HOOK")) ||
                 !"1".equals(System.getenv("SLINKYWINKY_SOURCE_NATIVE_READONLY"))))
                throw new IllegalArgumentException(
                    "R359 requires separate original source and experimental hook consent");
            if ((clickHook||networkHook||originalCounterReadOnly) &&
                !"1".equals(System.getenv("SLINKYWINKY_SOURCE_CLICK_READONLY")))
                throw new IllegalArgumentException(
                    "R363 exact source click diagnostic needs separate click consent");
            if (networkHook &&
                !"1".equals(System.getenv("SLINKYWINKY_SOURCE_PACKET_READONLY")))
                throw new IllegalArgumentException(
                    "R366 network packet entry diagnostic requires separate packet consent");
            if ((sourceExtended||clickExtended||networkExtended) &&
                !"1".equals(System.getenv("SLINKYWINKY_EXTENDED_DIAGNOSTIC")))
                throw new IllegalArgumentException(
                    "R359 600 ticks require the extended diagnostic consent");
            if (hookProbe && !"1".equals(System.getenv("SLINKYWINKY_EXPERIMENTAL_HOOK")))
                throw new IllegalArgumentException("Unverified hook requires explicit SLINKYWINKY_EXPERIMENTAL_HOOK=1");
            if (extendedHook && !"1".equals(System.getenv("SLINKYWINKY_EXTENDED_DIAGNOSTIC")))
                throw new IllegalArgumentException("Extended read-only hook requires SLINKYWINKY_EXTENDED_DIAGNOSTIC=1");
            if (continuousHook && !"1".equals(System.getenv("SLINKYWINKY_CONTINUOUS_OBSERVATION")))
                throw new IllegalArgumentException("Continuous hook requires SLINKYWINKY_CONTINUOUS_OBSERVATION=1");
            if (args.length == 4 && !tickProbe && !instrumentProbe &&
                !renderPreflight && !renderCallback && !noHurtCamCanary && !noHurtCamActionTrial && !noHurtCamEightFrames &&
                !noHurtCamLongSession && !noHurtCamStopSession && !renderContext && !renderWindowAudit && !renderOverlay && !renderMultiframe && !renderRetained && !renderOperator && !renderVisibility && !manualVisibility && !originalGuiNative && !originalMouseR527 && !originalTwoClassR1205 &&
                !originalNoJumpR1241 && !originalJumpSprintR1250 &&
                !originalHotkeysR1260 && !originalNativeR1271 &&
                !hookProbe && !sourceDiagnostic) throw new IllegalArgumentException("Unknown option");
            final String pid = args[1];
            if (!pid.matches("[0-9]{1,10}"))
                throw new IllegalArgumentException("Numeric PID required");
            final File dll = new File(args[2]);
            if (!dll.isAbsolute() || !dll.isFile() || !dll.getName().equalsIgnoreCase("slinkywinky_agent.dll"))
                throw new IllegalArgumentException("Expected an absolute path to slinkywinky_agent.dll");
            // Preflight library location before touching a running JVM.
            final String nativeAgentOptions=originalNativeR1271 ?
                originalNativeControllerAgentOption(dll) : null;
            VirtualMachineDescriptor target = descriptor(pid);
            if (target == null) throw new IllegalArgumentException("Target is not an attachable JVM owned by this user");
            final boolean test = "1".equals(System.getenv("SLINKYWINKY_ATTACH_TEST"));
            if((originalMouseR527||originalTwoClassR1205||
                originalNoJumpR1241||originalJumpSprintR1250||
                originalHotkeysR1260||originalNativeR1271) && test)
                throw new IllegalArgumentException(
                    "R532 original loaded mouse preflight forbids fixture JVMs");
            // Never allow the synthetic Attach-test bypass for the original-only R75 hook.
            if (originalCounterReadOnly &&
                !"1".equals(System.getenv(
                    "SLINKYWINKY_ORIGINAL_CLICK_COUNTER_READONLY")))
                throw new IllegalArgumentException(
                    "R1090 original cooldown source requires independent consent");
            if (originalShadowReadOnly &&
                !"1".equals(System.getenv(
                    "SLINKYWINKY_ORIGINAL_NOHIT_NATIVE_SHADOW_READONLY")))
                throw new IllegalArgumentException(
                    "R1130 original native shadow requires independent operator consent");
            if (sourceDiagnostic && test)
                throw new IllegalArgumentException(
                    "R359 original source JNI cannot run in synthetic Attach test mode");
            if ((renderCallback || noHurtCamCanary || noHurtCamActionTrial || noHurtCamEightFrames ||
                 noHurtCamLongSession || noHurtCamStopSession || renderContext || renderWindowAudit || renderOverlay || renderMultiframe || renderRetained || renderOperator || originalGuiNative) && test)
                throw new IllegalArgumentException("R75 cannot run in Attach test mode");
            if (!test && !recognizedMinecraft(target.displayName()))
                throw new IllegalArgumentException("Refusing non-Minecraft target: " + target.displayName());
            VirtualMachine vm = VirtualMachine.attach(target);
            try {
                if(originalMouseR527 || originalTwoClassR1205 ||
                   originalNoJumpR1241 || originalJumpSprintR1250 ||
                   originalHotkeysR1260 || originalNativeR1271) {
                    // Must happen before loadAgent. A launcher label alone
                    // is not enough; JVM properties must independently
                    // identify Java 8 and an original-compatible main.
                    final Properties props=vm.getSystemProperties();
                    requireOriginalMouseTarget(target.displayName(),
                        props==null?null:props.getProperty("sun.java.command"),
                        props==null?null:props.getProperty("java.version"));
                }
                if (originalMouseR527 || originalTwoClassR1205 ||
                    originalNoJumpR1241 || originalJumpSprintR1250 ||
                    originalHotkeysR1260 || originalNativeR1271 ||
                    instrumentProbe || hookProbe || sourceDiagnostic || renderPreflight || renderCallback || noHurtCamCanary || noHurtCamActionTrial || noHurtCamEightFrames ||
                 noHurtCamLongSession || noHurtCamStopSession || renderContext || renderWindowAudit || renderOverlay || renderMultiframe || renderRetained || renderOperator || renderVisibility || manualVisibility || originalGuiNative) {
                    File instrumentationJar = new File(dll.getParentFile(), "slinkywinky_instrument.jar");
                    if (!instrumentationJar.isFile())
                        throw new IllegalArgumentException("Missing instrumentation agent JAR");
                    String options = renderMultiframe ? "minecraft-render-overlay-r92|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath() :
                                     (renderOverlay ? "minecraft-render-overlay-r91|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath() :
                                     (renderContext ? "minecraft-render-context-r78|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath() :
                                     (renderCallback ? "minecraft-render-callback-r75" :
                                     (renderPreflight ? "minecraft-render-preflight" :
                                     (test ? "probe" : "minecraft")))));
                    if(noHurtCamCanary) options =
                        "minecraft-render-no-hurt-cam-canary-r476";
                    if(noHurtCamActionTrial) options =
                        "minecraft-render-no-hurt-cam-action-trial-r478";
                    if(noHurtCamEightFrames) options =
                        "minecraft-render-no-hurt-cam-action-trial-r482";
                    if(noHurtCamLongSession) options =
                        "minecraft-render-no-hurt-cam-action-session-r1230";
                    if(noHurtCamStopSession) options =
                        "minecraft-render-no-hurt-cam-stop-r1230";
                    if (originalGuiGl11) options = "minecraft-original-guiscreen-gl11-r510|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (originalGuiRows) options = "minecraft-original-guiscreen-rows-r511|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (originalGuiSwitches) options = "minecraft-original-guiscreen-switches-r512|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (originalGuiNativeOwner) options = "minecraft-original-guiscreen-native-owner-readonly-r513|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (originalGuiNativePaint) options = "minecraft-original-guiscreen-native-owner-gl11-r514|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (originalGuiSprintSource) options = "minecraft-original-guiscreen-sprint-source-gl11-r515|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (originalGuiSprintIntent) options = "minecraft-original-guiscreen-sprint-intent-r516|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (originalGuiOwnerReview) options = "minecraft-original-guiscreen-sprint-owner-review-r517|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (originalGuiMovement) options = "minecraft-original-guiscreen-movement-source-r518|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (originalGuiSprintKey) options = "minecraft-original-guiscreen-sprint-key-source-r519|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (originalGuiItemUse) options = "minecraft-original-guiscreen-item-use-source-r520|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (originalGuiNativeTriple) options = "minecraft-original-guiscreen-native-source-triple-r521|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (renderWindowAudit) options = "minecraft-render-window-audit-r101|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (renderOperator) options = "minecraft-render-menu-r100|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (renderRetained) options = "minecraft-render-retained-r99|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (manualVisibility) options = "minecraft-render-manual-r94|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if (renderVisibility) options = "minecraft-render-visibility-r93|" +
                        new File(dll.getParentFile(),"slinkywinky_jni.dll").getCanonicalPath();
                    if ((renderContext || renderWindowAudit || renderOverlay || renderMultiframe || renderRetained || renderOperator || renderVisibility || manualVisibility || originalGuiNative) && !new File(dll.getParentFile(),"slinkywinky_jni.dll").isFile())
                        throw new IllegalArgumentException("R78 requires standalone JNI library");
                    if(originalMouseR527)options=ORIGINAL_MOUSE_AGENT_MODE;
                    if(originalTwoClassR1205)
                        options="minecraft-original-two-class-source-r1205";
                    if(originalNoJumpR1241)
                        options="minecraft-original-no-jump-delay-r1241";
                    if(originalJumpSprintR1250)
                        options="minecraft-original-jump-and-sprint-r1250";
                    if(originalHotkeysR1260)
                        options="minecraft-original-module-hotkeys-r1260";
                    if(originalNativeR1271)
                        options=nativeAgentOptions;
                    if (hookProbe || sourceDiagnostic) {
                        File jniLibrary = new File(dll.getParentFile(), "slinkywinky_jni.dll");
                        if (!jniLibrary.isFile())
                            throw new IllegalArgumentException("Missing standalone JNI library");
                        final String selectedMode=originalShadowReadOnly ?
                            "minecraft-original-nohit-native-shadow-readonly-r1130" :
                            originalCounterReadOnly ?
                            "minecraft-original-click-counter-readonly-r1090" :
                            networkHook ? "minecraft-network-source-readonly" :
                            (clickHook ? "minecraft-click-source-readonly" :
                            (sourceHook ? "minecraft-source-readonly" :
                             (continuousHook ? (test ? "hook-continuous" : "minecraft-continuous") :
                                              (test ? "hook-probe" : "minecraft-hook"))));
                        options = selectedMode + "|" + jniLibrary.getCanonicalPath() +
                            ((sourceExtended||clickExtended||networkExtended) ? "|600" :
                             (extendedHook ? "|" + requestedOption.substring("--hook-probe=".length()) : ""));
                    }
                    vm.loadAgent(instrumentationJar.getCanonicalPath(), options);
                } else {
                    vm.loadAgentPath(dll.getCanonicalPath(), test ? "probe" : (tickProbe ? "minecraft-ticks" : "minecraft"));
                }
            } finally {
                vm.detach();
            }
            String receipt = renderWindowAudit ? " mode=render-window-audit-r103" :
                (renderOperator ? " mode=render-menu-r100" :
                (renderRetained ? " mode=render-retained-r99" :
                (manualVisibility ? " mode=render-manual-r94" :
                (renderVisibility ? " mode=render-visibility-r93" :
                (renderMultiframe ? " mode=render-overlay-r92" : (renderOverlay ? " mode=render-overlay-r91" : (renderContext ? " mode=render-context-r78" : (renderCallback ? " mode=render-callback-r75" : (renderPreflight ? " mode=render-preflight" : (hookProbe ? " mode=hook-probe" : (instrumentProbe ? " mode=instrument-probe" : (test ? " mode=probe" : (tickProbe ? " mode=minecraft-ticks" : " mode=minecraft")))))))))))));
            if(noHurtCamCanary)receipt=" mode=render-no-hurt-cam-canary-r476";
            if(noHurtCamActionTrial)receipt=" mode=render-no-hurt-cam-action-r478";
            if(noHurtCamEightFrames)receipt=" mode=render-no-hurt-cam-action-r482";
            if(noHurtCamLongSession) {
                System.out.println("R1230_ORIGINAL_RENDER_ACTION_ATTACH_RETURNED "+
                    "pid="+pid+" longSession=36000 "+
                    "sourceAcceptance=UNVERIFIED targetJVMReceiptRequired=1");
                return;
            }
            if(noHurtCamStopSession) {
                System.out.println("R1230_ORIGINAL_RENDER_STOP_SENT "+
                    "pid="+pid+" restore=NOT_ACKNOWLEDGED_BY_ATTACH");
                return;
            }
            if(sourceHook)receipt=" mode=original-source-readonly-r359";
            if(clickHook)receipt=" mode=original-click-readonly-r363";
            if(networkHook)receipt=" mode=original-network-readonly-r366";
            if(originalGuiGl11)receipt=" mode=original-gui-gl11-r510";
            if(originalGuiRows)receipt=" mode=original-gui-painted-rows-r511";
            if(originalGuiSwitches)receipt=" mode=original-gui-preview-switches-r512";
            if(originalGuiNativeOwner)receipt=" mode=original-gui-native-owner-readonly-r513";
            if(originalGuiNativePaint)receipt=" mode=original-gui-native-owner-gl11-r514";
            if(originalGuiSprintSource)receipt=" mode=original-gui-sprint-source-gl11-r515";
            if(originalGuiSprintIntent)receipt=" mode=original-gui-sprint-intent-readonly-r516";
            if(originalGuiOwnerReview)receipt=" mode=original-gui-sprint-owner-review-r517";
            if(originalGuiMovement)receipt=" mode=original-gui-movement-source-r518";
            if(originalGuiSprintKey)receipt=" mode=original-gui-sprint-key-source-r519";
            if(originalGuiItemUse)receipt=" mode=original-gui-item-use-source-r520";
            if(originalGuiNativeTriple)receipt=" mode=original-gui-native-source-triple-r521";
            if(originalNativeR1271) {
                // loadAgent return does not certify target native ACK,
                // world actions, restoration or original parity.
                System.out.println("R1271_NATIVE_CONTROLLER_ATTACH_RETURNED "+
                    "pid="+pid+" originalRuntimeAcceptance=UNVERIFIED "+
                    "targetJvmNativeConsent=REQUIRED_BEFORE_GAME_LAUNCH "+
                    "bothModulesInitially=OFF F7=JumpToggle "+
                    "F9=SprintToggle F8=Stop nativeAck=TARGET_JVM_REQUIRED");
                return;
            }
            if(originalHotkeysR1260) {
                System.out.println("R1260_ORIGINAL_CONTROLLER_ATTACH_RETURNED "+
                    "pid="+pid+" originalRuntimeAcceptance=UNVERIFIED "+
                    "bothModulesInitially=OFF F7=JumpToggle "+
                    "F9=SprintToggle F8=Stop targetJVMReceiptRequired=1");
                return;
            }
            if(originalJumpSprintR1250) {
                System.out.println("R1250_ORIGINAL_JUMP_AND_SPRINT_ATTACH_RETURNED "+
                    "pid="+pid+" originalRuntimeAcceptance=UNVERIFIED "+
                    "singleGameHook=ave.s ownerF8=stop "+
                    "nativeSprintOwner=NOT_YET_INTEGRATED");
                return;
            }
            if(originalNoJumpR1241) {
                System.out.println("R1241_ORIGINAL_NO_JUMP_ATTACH_RETURNED "+
                    "pid="+pid+" originalRuntimeAcceptance=UNVERIFIED "+
                    "key=F8 source=ave.s/pr.bn nativeEvent17=NOT_YET_INTEGRATED");
                return;
            }
            if(originalTwoClassR1205) {
                System.out.println("R1205_ATTACH_RETURNED originalSourceAcceptance=UNVERIFIED "+
                    "targetJVMReceiptRequired=1 gameWrites=0");return;
            }
            if(originalMouseR527) {
                // VM.loadAgent returned, but output from agentmain is sent
                // to the TARGET JVM. Require its R527 PASS and RELEASED
                // receipts before stating that original admission passed.
                System.out.println("R532_ORIGINAL_MOUSE_LIVE_ATTACH_API_RETURNED "+
                    "pid="+pid+" mode=original-mouse-loaded-r527 "+
                    "lookFor=R527_LOADED_ORIGINAL_189_MOUSE_POLL_CHAIN_PASS "+
                    "and=R527_PASSIVE_MOUSE_POLLING_ADMISSION_RELEASED "+
                    "liveReceipt=not_observed_by_launcher");
                return;
            }
            System.out.println("ATTACH_RESULT=SUCCESS pid=" + pid + receipt);
        } catch (Exception failure) {
            System.err.println("ATTACH_RESULT=FAIL " + failure.getClass().getSimpleName() + ": " + failure.getMessage());
            System.exit(2);
        }
    }
}
