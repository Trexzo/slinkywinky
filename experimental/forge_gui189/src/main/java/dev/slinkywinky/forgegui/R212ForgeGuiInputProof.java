package dev.slinkywinky.forgegui;

import java.io.File;
import java.io.IOException;
import dev.slinkywinky.AntiDebuffFieldActions;
import dev.slinkywinky.NativeAntiDebuffFieldBridge;
import dev.slinkywinky.SourceRuntimePreview;
import dev.slinkywinky.SprintObservationProbe;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;

/**
 * R212: real Minecraft 1.8.9's OWN GuiScreen dispatcher, as an independently
 * opt-in, TEMP-only proof. No LWJGL interception, no native module action,
 * no SlinkyWinky injector, no player/world/packet setters. This is an
 * input-ownership alternative to unsafe Mouse.next/Keyboard.next rewriting.
 */
@Mod(modid="slinkyguiinputproof",name="Slinky GUI Input Proof",
     version="0.1.0",clientSideOnly=true)
public final class R212ForgeGuiInputProof {
    private static final String OPT_IN="slinkywinky.r212GuiInputProof";
    private static final String AUTO_TEST="slinkywinky.r212GuiAutoProof";
    private static final String MANUAL_TEST="slinkywinky.r212GuiManualProof";
    private Thread clientOwner;
    private ProbeScreen screen;
    private int ticks,stage;
    private GuiScreen savedScreen;
    private boolean finished;
    private long lastRequestId;
    private boolean requestedSprint;
    private R213NativeSprintBridge nativeSprint;
    private R214NativeMenuOverlay nativeGl11;
    // R401: separate, explicitly opted-in, title-screen-only four-module
    // GUI proof. The older Sprint GL11 flow remains untouched.
    private static final String FOUR_AUTO=
        "slinkywinky.r401FourNativeGuiAutoProof";
    private R401FourNativeScreen r401Screen;
    private int r401Actions;
    private static final String[] R401_SEQUENCE={
        "No Jump Delay","No Slow","Sprint","Anti Debuff",
        "No Jump Delay","No Slow","Sprint","Anti Debuff"
    };
    // R416 is a separate CI-only source GUI -> same JNI owner ->
    // local singleplayer native event 18 field trial. R401 is unchanged.
    private static final String R416_WORLD =
        "slinkywinky.r416GuiWorldAntiDebuffTrial";
    private static final String[] R416_SEQUENCE={"Anti Debuff"};
    private SourceRuntimePreview r416Source;
    private NativeAntiDebuffFieldBridge r416Handoff;
    private SourceRuntimePreview.Receipt r416LastReceipt;
    private long r416SourceTick=1L,r416Clock=41600L;
    private long[] r438PreviousNativeClaim;
    private int r416WorldPhase;
    private Object r416World,r416Player;
    // R421: deliberately retain one read-only old-world Port for the
    // post-unload negative check. No world/player references cross threads.
    private boolean r421UnloadRequested;
    private R416LocalAntiDebuffPort r421StalePort;
    private static boolean r416Enabled() {
        return Boolean.getBoolean(R416_WORLD) &&
            "true".equals(System.getenv("GITHUB_ACTIONS"));
    }
    private static boolean r418Enabled() {
        return r416Enabled() &&
            Boolean.getBoolean("slinkywinky.r418InWorldGuiTrial");
    }
    private static boolean r419Enabled() {
        return r418Enabled() &&
            Boolean.getBoolean("slinkywinky.r419WorldNativeGl11");
    }
    private static boolean r420Enabled() {
        return r419Enabled() &&
            Boolean.getBoolean("slinkywinky.r420SourceWorldInput");
    }
    // R453: isolated CI-only same-owner Effects click acceptance.
    // Original standalone game hooks remain unverified and disabled.
    private static boolean r453Enabled() {
        return r420Enabled() &&
            Boolean.getBoolean("slinkywinky.r453EffectsWorldInput");
    }
    private static boolean r421Enabled() {
        return r420Enabled() &&
            Boolean.getBoolean("slinkywinky.r421WorldUnloadingTrial");
    }
    private static String[] currentFourSequence() {
        return r416Enabled()?R416_SEQUENCE:R401_SEQUENCE;
    }
    private static boolean sourceMouseMode() {
        return Boolean.getBoolean("slinkywinky.r215SourceMouseAuto") ||
               Boolean.getBoolean("slinkywinky.r215SourceMouseManual");
    }

    @Mod.EventHandler public void initialize(FMLInitializationEvent unused) {
        FMLCommonHandler.instance().bus().register(this);
        System.out.println("[R212GuiProof] loaded, dormant unless TEMP-only opt-in");
    }
    private static boolean admitted(Minecraft mc) {
        if(!Boolean.getBoolean(OPT_IN) || mc==null ||
           mc.getSession()==null ||
           !"R212GuiOffline".equals(mc.getSession().getUsername()))
            return false;
        try {
            File game=mc.mcDataDir.getCanonicalFile();
            File tmp=new File(System.getProperty("java.io.tmpdir")).getCanonicalFile();
            String path=game.getPath().replace('\\','/');
            String temp=tmp.getPath().replace('\\','/');
            final boolean gameIsolated=game.getParentFile().equals(tmp) &&
                path.startsWith(temp+"/slinkywinky-r212-gui-");
            return gameIsolated && (
                (mc.theWorld==null && mc.thePlayer==null) ||
                (r416Enabled() && mc.isSingleplayer() &&
                 mc.theWorld!=null && mc.theWorld.isRemote &&
                 mc.thePlayer!=null));
        } catch(IOException badPath) {
            return false;
        }
    }
    @SubscribeEvent public void clientTick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || finished)return;
        final Minecraft mc=Minecraft.getMinecraft();
        if(!admitted(mc))return;
        if(clientOwner==null)clientOwner=Thread.currentThread();
        if(clientOwner!=Thread.currentThread())
            throw new IllegalStateException("R212 wrong Minecraft GUI owner");
        ++ticks;
        if(r421UnloadRequested) {
            // Do not null the Minecraft player/world from the END of a
            // vanilla runTick(): Minecraft 1.8.9 still dereferences both
            // after Forge ClientTickEvent.END. The R421 render-END callback
            // owns the safe teardown boundary instead.
            return;
        }
        if(Boolean.getBoolean(FOUR_AUTO)) {
            r401FourNativeTick(mc);
            return;
        }
        final boolean automatic=Boolean.getBoolean(AUTO_TEST);
        if(automatic) {
            if(stage==0 && ticks>=8 && mc.currentScreen instanceof GuiMainMenu) {
                savedScreen=mc.currentScreen;
                if(Boolean.getBoolean("slinkywinky.r213NativeSprintBridge")) {
                    nativeSprint=new R213NativeSprintBridge();
                    R213NativeSprintBridge.Ack initial=nativeSprint.snapshot();
                    if(initial.requested || initial.active || initial.id!=0)
                        throw new IllegalStateException("R213 initial native state");
                    System.out.println("R213_REAL_NATIVE_SPRINT_INITIAL_OFF_PASS");
                    if(Boolean.getBoolean("slinkywinky.r214NativeGuiOverlay")) {
                        nativeGl11=new R214NativeMenuOverlay(initial);
                        R214NativeMenuOverlay.View v=nativeGl11.view();
                        if(v.sourceSequence!=1 || v.requested || v.active ||
                           v.activeRows!=0)
                            throw new IllegalStateException("R214 source initial mismatch");
                        System.out.println("R214_NATIVE_GL11_SOURCE_INITIAL_OFF_PASS");
                    }
                }
                screen=new ProbeScreen(this,savedScreen);
                mc.displayGuiScreen(screen);
                if(mc.currentScreen!=screen)
                    throw new IllegalStateException("R212 GuiScreen not installed");
                System.out.println("R212_REAL_FORGE_GUI_SCREEN_INSTALLED");
                stage=1;
            } else if(stage==1 && ticks>=12) {
                if(nativeGl11!=null && nativeGl11.paintedFrames()==0)
                    throw new IllegalStateException("R214 GL11 menu never painted");
                assertAuthoritativeSwitchVisual(1,false);
                if(mc.currentScreen!=screen || screen.actionCount()!=0)
                    throw new IllegalStateException("R212 synthetic click precondition");
                if(Boolean.getBoolean("slinkywinky.r215SourceMouseAuto"))
                    screen.disposableInvokePaintedNativeToggle();
                else screen.disposableInvokeVanillaMouseClicked();
                if(lastRequestId!=1L || !requestedSprint ||
                   screen.actionCount()!=1 ||
                   mc.currentScreen!=screen)
                    throw new IllegalStateException("R212 vanilla mouse dispatch");
                System.out.println("R212_REAL_FORGE_GUI_BUTTON_ACTION_REQUESTED");
                stage=2;
            } else if(stage==2 && nativeSprint!=null && ticks>=
                      (Boolean.getBoolean("slinkywinky.r215SourceMouseAuto") ? 30 : 14)) {
                assertAuthoritativeSwitchVisual(2,true);
                if(Boolean.getBoolean("slinkywinky.r215SourceMouseAuto"))
                    screen.disposableInvokePaintedNativeToggle();
                else screen.disposableInvokeVanillaMouseClicked();
                if(lastRequestId!=2 || requestedSprint ||
                   screen.actionCount()!=2 || !screen.showsNativeAck(2,false,false))
                    throw new IllegalStateException("R213 native disable/GUI state");
                System.out.println("R213_REAL_JNI_SPRINT_DISABLE_AND_RENDER_RECEIPT_PASS");
                stage=3;
            } else if(stage==3 && nativeSprint!=null && ticks>=
                      (Boolean.getBoolean("slinkywinky.r215SourceMouseAuto") ? 50 : 16)) {
                assertAuthoritativeSwitchVisual(3,false);
                if(Boolean.getBoolean("slinkywinky.r215SourceMouseAuto"))
                    screen.disposableInvokePaintedNativeToggle();
                else screen.disposableInvokeVanillaMouseClicked();
                if(lastRequestId!=3 || !requestedSprint ||
                   screen.actionCount()!=3 || !screen.showsNativeAck(3,true,false))
                    throw new IllegalStateException("R213 native reenable/GUI state");
                System.out.println("R213_REAL_JNI_SPRINT_REENABLE_AND_RENDER_RECEIPT_PASS");
                stage=4;
            } else if((stage==2 && nativeSprint==null && ticks>=16) ||
                      (stage==4 && nativeSprint!=null && ticks>=
                          (Boolean.getBoolean("slinkywinky.r215SourceMouseAuto") ? 70 : 20))) {
                assertAuthoritativeSwitchVisual(4,true);
                // R218: a held source click must cancel on vanilla Escape
                // without dispatch, even though JNI and preview are active.
                final boolean assertHeldClose=
                    Boolean.getBoolean("slinkywinky.r215SourceMouseAuto");
                if(assertHeldClose)screen.disposableHoldSourceBeforeEscape();
                // ESC is sent to the OWN screen's real vanilla key handler.
                // This is a scripted in-process invocation, NOT physical input.
                screen.disposableInvokeVanillaEscape();
                if(assertHeldClose) {
                    if(!screen.heldCanceledOnClose() || lastRequestId!=3)
                        throw new IllegalStateException("R218 held Escape leaked request");
                    System.out.println("R218_HELD_CLICK_ESCAPE_CLOSE_CANCELED_PASS");
                }
                if(mc.currentScreen!=savedScreen || screen.actionCount()!=
                   (nativeSprint==null?1:3))
                    throw new IllegalStateException("R212 GUI restore failed");
                if(nativeSprint!=null) {
                    R213NativeSprintBridge.Ack ack=nativeSprint.snapshot();
                    if(ack.id!=3 || !ack.requested || ack.active)
                        throw new IllegalStateException("R213 native final state");
                    if(nativeGl11!=null) {
                        R214NativeMenuOverlay.View v=nativeGl11.view();
                        if(v.sourceSequence!=4 || !v.requested || v.active ||
                           v.activeRows!=0 || v.drawCount<1)
                            throw new IllegalStateException("R214 final native source mismatch");
                        nativeGl11.close();
                        nativeGl11=null;
                        System.out.println("R214_NATIVE_GL11_GUI_AND_FEED_CLOSED_PASS");
                    }
                    nativeSprint.close();
                    nativeSprint=null;
                    System.out.println("R213_REAL_JNI_SPRINT_OWNER_CLOSE_PASS");
                }
                screen=null;
                System.out.println("R212_REAL_FORGE_GUI_ESC_RESTORES_PREVIOUS_SCREEN");
                stage=5;
                System.out.println(
                    "R212_FORGE189_OWN_GUIScreen_MOUSE_AND_ESCAPE_PASS");
            } else if(stage==5 && ticks>=
                (Boolean.getBoolean("slinkywinky.r215SourceMouseAuto") ? 74 : 24)) {
                // Stop ONLY the isolated test client after the vanilla
                // previous screen is restored. No external PID kill or
                // other running Minecraft instance is touched.
                finished=true;
                System.out.println("R212_ISOLATED_CLIENT_CLEAN_SHUTDOWN");
                FMLCommonHandler.instance().exitJava(0,false);
            }
        } else if(Boolean.getBoolean(MANUAL_TEST)) {
            // An optional interactive test is opened ONLY on the disposable
            // title screen; all physical clicks/keys remain Minecraft-owned.
            if(stage==0 && ticks>=8 && mc.currentScreen instanceof GuiMainMenu) {
                savedScreen=mc.currentScreen;
                if(Boolean.getBoolean("slinkywinky.r215SourceMouseManual")) {
                    nativeSprint=new R213NativeSprintBridge();
                    R213NativeSprintBridge.Ack initial=nativeSprint.snapshot();
                    if(initial.requested || initial.active)
                        throw new IllegalStateException("R215 manual initial owner state");
                    nativeGl11=new R214NativeMenuOverlay(initial);
                    System.out.println("R215_MANUAL_GL11_SOURCE_MOUSE_READY");
                }
                screen=new ProbeScreen(this,savedScreen);
                mc.displayGuiScreen(screen);
                if(mc.currentScreen!=screen)
                    throw new IllegalStateException("R212 manual GUI not installed");
                stage=1;
                System.out.println("R212_MANUAL_OWNED_GUI_READY");
            } else if(stage==1 && mc.currentScreen!=screen) {
                if(nativeGl11!=null) {
                    nativeGl11.close();
                    nativeGl11=null;
                }
                if(nativeSprint!=null) {
                    nativeSprint.close();
                    nativeSprint=null;
                }
                screen=null;
                finished=true;
                System.out.println("R212_MANUAL_GUI_CLOSED_VANILLA_RESTORED");
            } else if(stage==1 && sourceMouseMode() &&
                      nativeGl11!=null) {
                // R218: cancel BOTH the native press and Java screen's
                // held edge on observed window focus loss. No raw queue hooks.
                screen.observeFocus(Display.isActive());
            }
        }
    }

    // R401: a REAL Minecraft-owned GuiScreen (not the recovered Slinky
    // standalone injector). All native actions remain requested-only and
    // inactive because this exact isolated client has no loaded world.
    private void r405PaintedSourceRequest(
            R405NativeFourGl11.Request request) {
        if(request==null || r401Screen==null ||
           Minecraft.getMinecraft().currentScreen!=r401Screen ||
           Thread.currentThread()!=clientOwner ||
           !Boolean.getBoolean("slinkywinky.r405FourNativeGl11") ||
           r401Actions>=currentFourSequence().length)
            throw new IllegalStateException("R405 unowned native mouse release");
        final String expectedName=currentFourSequence()[r401Actions];
        final boolean expectedEnabled=r416Enabled() || r401Actions<4;
        if(!expectedName.equals(request.canonical) ||
           request.id!=lastRequestId+1 ||
           request.observedSequence!=request.id ||
           request.generation!=0 ||
           request.enable!=expectedEnabled)
            throw new IllegalStateException(
                "R405 native painted identity/ordering mismatch");
        final R213NativeSprintBridge.Ack before=
            nativeSprint.snapshot(request.canonical);
        if(before.requested==request.enable || before.active)
            throw new IllegalStateException("R405 preview/owner state drift");
        final R213NativeSprintBridge.Ack acknowledged=
            nativeSprint.request(request.id,request.canonical,request.enable);
        r401Screen.acceptR405Ack(request,acknowledged);
        lastRequestId=acknowledged.id;
        System.out.println("R405_REAL_MINECRAFT_GUIScreen_GL11_NATIVE_ACK "+
            "id="+acknowledged.id+" canonical="+acknowledged.module+
            " requested="+acknowledged.requested+
            " active="+acknowledged.active+" source=painted");
    }

    private void r401FourNativeTick(Minecraft mc) {
        if(!Boolean.getBoolean(OPT_IN) ||
           !Boolean.getBoolean("slinkywinky.r213NativeSprintBridge") ||
           Boolean.getBoolean("slinkywinky.r214NativeGuiOverlay") ||
           sourceMouseMode() || Boolean.getBoolean(MANUAL_TEST) ||
           (Boolean.getBoolean(R416_WORLD) &&
             (!r416Enabled() ||
              !Boolean.getBoolean("slinkywinky.r405FourNativeGl11"))))
            throw new IllegalStateException("R401 isolated native-owner gate missing");
        if(stage==0 && ticks>=8 && mc.currentScreen instanceof GuiMainMenu) {
            savedScreen=mc.currentScreen;
            nativeSprint=new R213NativeSprintBridge();
            for(R213NativeSprintBridge.Ack a:nativeSprint.expandedSnapshot())
                if(a.id!=0 || a.generation!=0 || a.requested || a.active)
                    throw new IllegalStateException("R401 false initial native state");
            r401Screen=new R401FourNativeScreen(this,savedScreen);
            mc.displayGuiScreen(r401Screen);
            if(mc.currentScreen!=r401Screen)
                throw new IllegalStateException("R401 Minecraft GuiScreen absent");
            stage=1;
            System.out.println("R401_REAL_FORGE189_FOUR_NATIVE_GUIScreen_OPEN");
        } else if(stage==1 && ticks>=12+
            (Boolean.getBoolean("slinkywinky.r405FourNativeGl11")?
                4:2)*r401Actions) {
            if(mc.currentScreen!=r401Screen ||
               r401Actions>=currentFourSequence().length)
                throw new IllegalStateException("R401 lost source-owned screen");
            final String canonical=currentFourSequence()[r401Actions];
            final boolean expected=r416Enabled() || r401Actions<4;
            if(Boolean.getBoolean("slinkywinky.r405FourNativeGl11"))
                r401Screen.fixtureNativePaintedToggle(canonical);
            else
                r401Screen.fixtureVanillaButtonClick(canonical);
            if(lastRequestId!=r401Actions+1 ||
               r401Screen.actionCount()!=r401Actions+1 ||
               nativeSprint.snapshot(canonical).requested!=expected ||
               !r401Screen.nativeStateMatches(canonical,expected,lastRequestId))
                throw new IllegalStateException("R401/R405 native owner receipt mismatch");
            ++r401Actions;
            if(r401Actions==currentFourSequence().length)stage=2;
        } else if(r416Enabled() && stage==2 && ticks>=18) {
            // The very same SprintObservationProbe JNI owner survives
            // closing the GL11 UI and opening the real local world.
            final R213NativeSprintBridge.Ack selection=
                nativeSprint.snapshot("Anti Debuff");
            if(selection.id!=1L || !selection.requested ||
               selection.active || selection.generation!=0L ||
               r401Screen.actionCount()!=1 || lastRequestId!=1)
                throw new IllegalStateException("R416 GUI owner selection not preserved");
            for(R213NativeSprintBridge.Ack other:nativeSprint.expandedSnapshot())
                if(!"Anti Debuff".equals(other.module) && other.requested)
                    throw new IllegalStateException("R416 unrelated GUI module enabled");
            // R443: both actual original settings are selected through
            // this title-screen's keyboard callbacks and confirmed by
            // the SAME native JNI owner as the GUI module toggle.
            r401Screen.fixtureNativeAntiDebuffSettingKeys();
            r401Screen.fixtureVanillaEscape();
            if(mc.currentScreen!=savedScreen)
                throw new IllegalStateException("R416 vanilla screen not restored");
            r401Screen=null;
            // Do not close the selected native session here.
            System.out.println("R416_SAME_JNI_OWNER_GUI_SELECTED_PASS "+
                "id=1 canonical=Anti Debuff selected=true active=false");
            if(r438Enabled()) {
                // Use the acknowledged title-screen R390 JNI selection
                // BEFORE any new world's event18 callback can be built.
                R435RunTickAgent.stageAntiDebuffSelection(
                    mc,selection.requested);
                boolean duplicateStageDenied=false;
                try {
                    R435RunTickAgent.stageAntiDebuffSelection(
                        mc,selection.requested);
                }catch(IllegalStateException expected) {
                    duplicateStageDenied=expected.getMessage()!=null &&
                        expected.getMessage().contains(
                            "R442 duplicate or foreign preworld GUI selection");
                }
                if(!duplicateStageDenied)
                    throw new IllegalStateException(
                        "R442 duplicate preworld owner admission accepted");
                System.out.println(
                    "R442_DUPLICATE_PREWORLD_SELECTION_DENIED_PASS");
            }
            stage=3;
            mc.launchIntegratedServer("R416-local-only",
                "R416 GUI-to-native singleplayer field acceptance",
                new WorldSettings(416L,WorldSettings.GameType.CREATIVE,
                    false,false,WorldType.FLAT));
            System.out.println("R416_ISOLATED_SINGLEPLAYER_REQUESTED");
        } else if(r416Enabled() && stage==3 && mc.theWorld!=null &&
                  mc.thePlayer!=null) {
            r416WorldTick(mc);
        } else if(stage==2 && ticks>=30) {
            for(R213NativeSprintBridge.Ack a:nativeSprint.expandedSnapshot())
                if(a.requested || a.active || a.generation!=0)
                    throw new IllegalStateException("R401 final native state drift");
            if(r401Screen.actionCount()!=8 || lastRequestId!=8)
                throw new IllegalStateException("R401 incomplete GUI input sequence");
            r401Screen.fixtureVanillaEscape();
            if(mc.currentScreen!=savedScreen)
                throw new IllegalStateException("R401 original screen not restored");
            nativeSprint.close();
            nativeSprint=null;
            r401Screen=null;
            stage=3;
            if(Boolean.getBoolean("slinkywinky.r405FourNativeGl11")) {
                System.out.println(
                    "R405_REAL_FORGE189_GL11_PAIRED_FOUR_NATIVE_SWITCH_PASS " +
                    "controls=4 paired_source_mouse=8 native_jni_ack=8 " +
                    "game_writes=0 original_injector=UNVERIFIED restore=1");
            } else {
                System.out.println(
                    "R401_REAL_FORGE189_FOUR_GUI_BUTTONS_NATIVE_JNI_ACK_PASS " +
                    "buttons=4 requests=8 native_ack=8 game_writes=0 " +
                    "original_gl11=UNVERIFIED restore=1");
            }
        } else if(!r416Enabled() && stage==3 && ticks>=34) {
            // R416 keeps stage 3 while the integrated singleplayer server
            // initializes. Never run the title-screen-only R401 exit in
            // that interval; only r416WorldTick owns the eventual shutdown.
            finished=true;
            System.out.println("R401_ISOLATED_CLIENT_CLEAN_SHUTDOWN");
            FMLCommonHandler.instance().exitJava(0,false);
        }
    }

    // R416: real local Forge player field action, but the original Slinky
    // event-18 hook is intentionally NOT claimed. SourceRuntimePreview
    // emits a synthetic event-18 receipt in the same disposable process.
    private SourceRuntimePreview.Receipt r416SourceReceipt() {
        if(r416Source==null)
            throw new IllegalStateException("R416 source event owner absent");
        final SourceRuntimePreview.Receipt result=r416Source.observe(
            501,502,1,r416SourceTick++,
            SourceRuntimePreview.LAG_RANGE_TICK,
            new int[]{1,0,0,0,0,0,0,0,0,0,0,0},
            new double[]{0,10,0,0,0,150});
        if(result==null)
            throw new IllegalStateException("R416 synthetic e18 source refused");
        return result;
    }
    // R443: derive both original settings from the retained native GUI
    // session, never from a caller-selected boolean or world-test constant.
    private int[] r443NativeAntiDebuffContext(R416LocalAntiDebuffPort port) {
        final SprintObservationProbe.AntiDebuffSettingsSnapshot flags=
            nativeSprint.antiDebuffSettings();
        if(!flags.overridden)
            throw new IllegalStateException(
                "R443 native GUI did not configure original Anti Debuff settings");
        return new int[]{18,1,flags.blindness?1:0,flags.nausea?1:0,
                         port.blindnessEffectPresent()?1:0};
    }

    private AntiDebuffFieldActions.Result r416Apply(
            R416LocalAntiDebuffPort port,
            SourceRuntimePreview.Receipt receipt,boolean permitted) {
        final int[] context=r443NativeAntiDebuffContext(port);
        return r416Handoff.applyNativeSourceReceipt(
            receipt,new long[]{r416Clock++,1L},
            new int[]{3,0,0,0,0,0,0,0},
            new double[6],new float[2],new float[3],
            new int[]{1,0,0,0,-1},new float[]{1,1,1},
            context,port,permitted);
    }
    // R417: Minecraft legitimately decrements potion durations and
    // interpolates portal distortion BETWEEN real client ticks. Refusal
    // tests must compare a same-callback before/after snapshot, not seeded
    // values from a previous tick. Also require the exact rejection gate.
    // R438: true native claim goes through the *same* JNI-selected R390
    // policy and original Java field action, never SourceRuntimePreview.
    private boolean r438Enabled() {
        return Boolean.getBoolean("slinkywinky.r438NativeFieldTest");
    }
    private AntiDebuffFieldActions.Result r438Apply(
            R416LocalAntiDebuffPort port,
            NativeAntiDebuffFieldBridge.NativePhaseClaim claim,
            boolean permitted) {
        final int[] context=r443NativeAntiDebuffContext(port);
        return r416Handoff.applyNativePhaseClaim(claim,
            new long[]{r416Clock++,1L},
            new int[]{3,0,0,0,0,0,0,0},new double[6],
            new float[2],new float[3],
            new int[]{1,0,0,0,-1},new float[]{1,1,1},
            context,port,permitted);
    }
    private void r443AssertForgedSettingsDenied(
            R416LocalAntiDebuffPort port) {
        final int oldDuration=port.blindnessEffectPresent()
            ?port.blindnessDuration():-1;
        final float oldPortal=port.timeInPortal();
        final float oldPrevPortal=port.prevTimeInPortal();
        final int[] foreign=r443NativeAntiDebuffContext(port);
        foreign[2]=foreign[2]==1?0:1;
        boolean denied=false;
        try {
            r416Handoff.applyNativePhaseClaim(
                () -> {throw new AssertionError(
                    "R443 forged settings consumed native event18 claim");},
                new long[]{r416Clock++,1L},new int[]{3,0,0,0,0,0,0,0},
                new double[6],new float[2],new float[3],
                new int[]{1,0,0,0,-1},new float[]{1,1,1},
                foreign,port,true);
        } catch(IllegalStateException expected) {
            denied=expected.getMessage()!=null &&
                expected.getMessage().contains(
                    "R443 external settings differ from native GUI owner");
        }
        if(!denied || oldDuration!=
           (port.blindnessEffectPresent()?port.blindnessDuration():-1) ||
           port.timeInPortal()!=oldPortal ||
           port.prevTimeInPortal()!=oldPrevPortal)
            throw new IllegalStateException(
                "R443 forged setting request modified local player fields");
        System.out.println(
            "R443_FORGED_ANTI_DEBUFF_SETTINGS_DENIED_PASS claim=UNCONSUMED "+
            "fields_unchanged=true");
    }

    private void r438AssertDeniedUnchanged(
            R416LocalAntiDebuffPort port,
            NativeAntiDebuffFieldBridge.NativePhaseClaim claim,
            boolean permitted,String rejection) {
        final int before=port.blindnessEffectPresent()?port.blindnessDuration():-1;
        final float portal=port.timeInPortal(),previous=port.prevTimeInPortal();
        boolean denied=false;
        try {r438Apply(port,claim,permitted);}
        catch(IllegalStateException failure) {
            denied=failure.getMessage()!=null &&
                   failure.getMessage().contains(rejection);
        }
        if(!denied || before!=
            (port.blindnessEffectPresent()?port.blindnessDuration():-1) ||
            port.timeInPortal()!=portal || port.prevTimeInPortal()!=previous)
            throw new IllegalStateException(
                "R438 rejected event18 modified Minecraft fields or wrong gate");
    }

    private void r416AssertDeniedUnchanged(
            R416LocalAntiDebuffPort port,
            SourceRuntimePreview.Receipt receipt,boolean local,
            String rejection) {
        final boolean beforePresent=port.blindnessEffectPresent();
        final int beforeDuration=beforePresent?port.blindnessDuration():-1;
        final float beforePortal=port.timeInPortal();
        final float beforePrev=port.prevTimeInPortal();
        boolean expectedDenied=false;
        try {r416Apply(port,receipt,local);}
        catch(IllegalStateException failure) {
            expectedDenied=failure.getMessage()!=null &&
                failure.getMessage().contains(rejection);
        }
        final boolean afterPresent=port.blindnessEffectPresent();
        if(!expectedDenied || beforePresent!=afterPresent ||
           (beforePresent && port.blindnessDuration()!=beforeDuration) ||
           port.timeInPortal()!=beforePortal ||
           port.prevTimeInPortal()!=beforePrev)
            throw new IllegalStateException(
                "R417 denied native event changed real fields or wrong gate: "+
                rejection);
    }
    private void r416Seed(Minecraft mc,int duration,float portal,float previous) {
        mc.thePlayer.removePotionEffect(Potion.blindness.getId());
        mc.thePlayer.addPotionEffect(
            new PotionEffect(Potion.blindness.getId(),duration,0));
        mc.thePlayer.timeInPortal=portal;
        mc.thePlayer.prevTimeInPortal=previous;
    }
    private void r416WorldTick(Minecraft mc) {
        if(!r416Enabled() || stage!=3 || nativeSprint==null ||
           !mc.isCallingFromMinecraftThread() || !mc.isSingleplayer() ||
           mc.theWorld==null || !mc.theWorld.isRemote || mc.thePlayer==null)
            throw new IllegalStateException("R416 world gate or thread refused");
        if(r416World==null) {
            r416World=mc.theWorld;
            r416Player=mc.thePlayer;
            System.out.println("R416_REAL_SINGLEPLAYER_WORLD_READY");
        }
        if(mc.theWorld!=r416World || mc.thePlayer!=r416Player)
            throw new IllegalStateException("R416 stale Minecraft world/player");
        final SprintObservationProbe shared=
            nativeSprint.retainedLocalWorldSession();
        final R416LocalAntiDebuffPort port=
            new R416LocalAntiDebuffPort(mc);
        switch(r416WorldPhase) {
        case 0: {
            final SprintObservationProbe.ControlState before=
                shared.moduleState(SprintObservationProbe.ANTI_DEBUFF);
            if(!before.requestedEnabled || before.activeInWorld ||
               before.worldGeneration!=0)
                throw new IllegalStateException(
                    "R416 GL11 GUI selection not retained by JNI world owner");
            r416Source=new SourceRuntimePreview();
            r416Handoff=new NativeAntiDebuffFieldBridge(shared);
            final SprintObservationProbe.AntiDebuffSettingsSnapshot settings=
                shared.antiDebuffSettings();
            if(!settings.overridden || !settings.blindness ||
               !settings.nausea || settings.generation!=0L)
                throw new IllegalStateException(
                    "R443 title GUI settings not retained by live native owner");
            System.out.println(
                "R443_REAL_WORLD_NATIVE_GUI_SETTINGS_RETAINED_PASS "+
                "blindness=true nausea=true generation=0");
            if(r438Enabled()) {
                // Source of truth is the JNI owner's ACK, not GUI paint.
                R435RunTickAgent.syncAntiDebuffSelection(
                    mc,before.requestedEnabled);
                boolean duplicateSyncDenied=false;
                try {
                    R435RunTickAgent.syncAntiDebuffSelection(
                        mc,before.requestedEnabled);
                }catch(IllegalStateException expected) {
                    duplicateSyncDenied=expected.getMessage()!=null &&
                        expected.getMessage().contains(
                            "R441 stale or unpaired native selection admission");
                }
                if(!duplicateSyncDenied)
                    throw new IllegalStateException(
                        "R441 duplicate native selection was accepted");
                System.out.println(
                    "R441_DUPLICATE_NATIVE_GUI_SYNC_DENIED_PASS");
            }
            r416Seed(mc,100,0.625F,0.375F);
            if(Boolean.getBoolean("slinkywinky.r437Event18FieldGate")
                    && !r438Enabled()) {
                // In the R437 isolated profile the original R416 source
                // observer is NOT sufficient. A genuine JNI event18 tick
                // must already have completed on this client/world owner.
                final int blindnessBefore=port.blindnessDuration();
                final float portalBefore=port.timeInPortal();
                final float previousBefore=port.prevTimeInPortal();
                final long[] phase=
                    R435RunTickAgent.consumeEvent18ForWorld(mc);
                if(phase==null || phase.length!=3 ||
                   phase[0]!=1L || phase[1]<=0L || phase[2]!=18L)
                    throw new IllegalStateException(
                        "R437 native event18 receipt unverified");
                boolean replayDenied=false;
                try {R435RunTickAgent.consumeEvent18ForWorld(mc);}
                catch(IllegalStateException denied) {
                    replayDenied=denied.getMessage()!=null &&
                        denied.getMessage().contains(
                            "R437 native E18 missing, stale, replayed or foreign");
                }
                if(!replayDenied ||
                   port.blindnessDuration()!=blindnessBefore ||
                   port.timeInPortal()!=portalBefore ||
                   port.prevTimeInPortal()!=previousBefore)
                    throw new IllegalStateException(
                        "R437 duplicate native event changed game fields");
                System.out.println(
                    "R437_REAL_CALLSITE_EVENT18_EXTRA_FIELD_GATE_PASS "+
                    "gen="+phase[0]+" tick="+phase[1]+
                    " replay=DENIED original_hook=UNVERIFIED fields_unchanged=true");
            }
            final AntiDebuffFieldActions.Result result;
            if(r438Enabled()) {
                r443AssertForgedSettingsDenied(port);
                final long[][] captured={null};
                result=r438Apply(port,() -> {
                    final long[] accepted=
                        R435RunTickAgent.consumeEvent18ForWorld(mc);
                    if(accepted!=null)captured[0]=accepted.clone();
                    return accepted;
                },true);
                if(captured[0]==null || captured[0].length!=4 ||
                   captured[0][3]!=1L)
                    throw new IllegalStateException(
                        "R440 native Anti Debuff subscriber claim absent");
                r438PreviousNativeClaim=captured[0].clone();
                System.out.println(
                    "R438_NATIVE_OWNER_DIRECT_FIELD_ACTION_PASS gen="+
                    r438PreviousNativeClaim[0]+" tick="+
                    r438PreviousNativeClaim[1]+
                    " synthetic_source=NOT_REQUIRED original_hook=UNVERIFIED");
            } else {
                // Older test-only R416/R437 flows still verify the legacy
                // synthetic source receipt and replay refusal.
                r416LastReceipt=r416SourceReceipt();
                result=r416Apply(port,r416LastReceipt,true);
            }
            if(r438Enabled()) {
                final int blindness=port.blindnessDuration();
                final float portal=port.timeInPortal();
                final float previous=port.prevTimeInPortal();
                boolean refused=false;
                try {R435RunTickAgent.consumeEvent18ForWorld(mc);}
                catch(IllegalStateException expected) {
                    refused=expected.getMessage()!=null &&
                        expected.getMessage().contains(
                            "R438 native E18 missing, stale, replayed or foreign");
                }
                if(!refused || blindness!=port.blindnessDuration() ||
                    portal!=port.timeInPortal() ||
                    previous!=port.prevTimeInPortal())
                    throw new IllegalStateException(
                        "R438 duplicate C++ claim changed real player fields");
                System.out.println(
                    "R438_CXX_DUPLICATE_EVENT18_DENIED_PASS fields_unchanged=true");
            }
            final SprintObservationProbe.ControlState after=
                shared.moduleState(SprintObservationProbe.ANTI_DEBUFF);
            if(!result.admitted || !result.blindnessDurationCleared ||
               !result.portalFieldsCleared ||
               port.blindnessDuration()!=0 ||
               port.timeInPortal()!=0.0F ||
               port.prevTimeInPortal()!=0.0F ||
               !after.requestedEnabled || !after.activeInWorld ||
               after.worldGeneration!=1L)
                throw new IllegalStateException(
                    "R416 same JNI GUI-selected native real-world action failed");
            System.out.println(
                "R416_SAME_JNI_OWNER_REAL_FIELDS_PASS "+
                "gui_id=1 native_generation=1 "+
                (r438Enabled()
                  ? "event18=FIRST_PARTY_NATIVE original_event18=UNVERIFIED "
                  : "event18=SIMULATED ")+
                "blindness=0 portal=0 previous_portal=0");
            break;
        }
        case 1: {
            r416Seed(mc,80,0.5F,0.25F);
            if(r438Enabled()) {
                r438AssertDeniedUnchanged(port,
                    () -> r438PreviousNativeClaim.clone(),true,
                    "R438 stale, replayed or foreign native phase receipt");
                // Even a direct JNI claim for the already consumed tick
                // must fail without modifying these seeded game fields.
                // R440: a recipient-tampered claim must be denied before
                // either player field is touched, independently of replay.
                r438AssertDeniedUnchanged(port,() -> {
                    final long[] wrong=r438PreviousNativeClaim.clone();
                    wrong[3]=0L;
                    return wrong;
                },true,"R440 foreign native Anti Debuff subscriber");
                r438AssertDeniedUnchanged(port,() ->
                    new long[]{r438PreviousNativeClaim[0],
                               r438PreviousNativeClaim[1],18L},
                    true,"R440 foreign native Anti Debuff subscriber");
                System.out.println(
                    "R440_NATIVE_SUBSCRIBER_TAMPER_AND_LEGACY_DENIED_PASS");
                System.out.println(
                    "R438_REPLAYED_NATIVE_PHASE_RECEIPT_DENIED_PASS");
            } else {
                r416AssertDeniedUnchanged(port,r416LastReceipt,true,
                    "R393 stale, replayed or foreign native source receipt");
                System.out.println("R416_REPLAYED_SOURCE_RECEIPT_DENIED_PASS");
            }
            break;
        }
        case 2: {
            if(r438Enabled()) {
                r438AssertDeniedUnchanged(port,
                    () -> R435RunTickAgent.consumeEvent18ForWorld(mc),false,
                    "R438 missing or contradictory native event18 admission");
                System.out.println(
                    "R438_UNPERMITTED_NATIVE_PHASE_ACTION_DENIED_PASS");
                // R444: a genuine in-world Minecraft GuiScreen keyboard
                // callback changes the retained R390 owner's Nausea
                // option; the next distinct C++ event18 phase must clear
                // blindness without touching either portal field.
                r444WorldSettingsKey(mc,'n',Keyboard.KEY_N);
                final SprintObservationProbe.AntiDebuffSettingsSnapshot noNausea=
                    nativeSprint.antiDebuffSettings();
                if(!noNausea.overridden || !noNausea.blindness ||
                   noNausea.nausea || noNausea.generation!=1L)
                    throw new IllegalStateException(
                        "R444 world GUI nausea-off state was not acknowledged");
                r416Seed(mc,93,0.6875F,0.3125F);
                final AntiDebuffFieldActions.Result changed=r438Apply(
                    port,() -> R435RunTickAgent.consumeEvent18ForWorld(mc),true);
                if(!changed.admitted || !changed.blindnessDurationCleared ||
                   changed.portalFieldsCleared || port.blindnessDuration()!=0 ||
                   port.timeInPortal()!=0.6875F ||
                   port.prevTimeInPortal()!=0.3125F)
                    throw new IllegalStateException(
                        "R444 nausea OFF changed portal fields or blocked blindness");
                System.out.println(
                    "R444_WORLD_GUI_NAUSEA_OFF_FIELD_ACTION_PASS "+
                    "gen=1 tick=3 blindness=0 portal=retained "+
                    "original_hook=UNVERIFIED");
                r444WorldSettingsKey(mc,'n',Keyboard.KEY_N);
                final SprintObservationProbe.AntiDebuffSettingsSnapshot restored=
                    nativeSprint.antiDebuffSettings();
                if(!restored.overridden || !restored.blindness ||
                   !restored.nausea || restored.generation!=1L)
                    throw new IllegalStateException(
                        "R444 in-world original settings restoration absent");
                System.out.println(
                    "R444_WORLD_GUI_NAUSEA_REENABLED_PASS "+
                    "blindness=true nausea=true generation=1");
            } else {
                r416AssertDeniedUnchanged(port,r416SourceReceipt(),false,
                    "R393 missing or contradictory native event-18 field admission");
                System.out.println("R416_UNPERMITTED_WORLD_ACTION_DENIED_PASS");
            }
            break;
        }
        case 3: {
            if(r418Enabled()) {
                // In-world Minecraft's real GuiScreen callback dispatch,
                // using the SAME module manager selected by the title GUI.
                r418ClickWorldScreen(mc,2L,false);
            } else {
                if(r438Enabled()) {
                    // R445: complementary independent-setting case. A real
                    // in-world GuiScreen disables only Blindness, while a
                    // NEW native event18 claim must clear both portal
                    // fields without touching the seeded potion duration.
                    r444WorldSettingsKey(mc,'b',Keyboard.KEY_B);
                    final SprintObservationProbe.AntiDebuffSettingsSnapshot noBlind=
                        nativeSprint.antiDebuffSettings();
                    if(!noBlind.overridden || noBlind.blindness ||
                       !noBlind.nausea || noBlind.generation!=1L)
                        throw new IllegalStateException(
                            "R445 in-world Blindness-OFF JNI settings ACK absent");
                    r416Seed(mc,71,0.8125F,0.1875F);
                    final AntiDebuffFieldActions.Result nauseaOnly=r438Apply(
                        port,() -> R435RunTickAgent.consumeEvent18ForWorld(mc),true);
                    if(!nauseaOnly.admitted ||
                       nauseaOnly.blindnessDurationCleared ||
                       !nauseaOnly.portalFieldsCleared ||
                       port.blindnessDuration()!=71 ||
                       port.timeInPortal()!=0.0F ||
                       port.prevTimeInPortal()!=0.0F)
                        throw new IllegalStateException(
                            "R445 Blindness OFF changed potion or blocked Nausea");
                    System.out.println(
                        "R445_WORLD_GUI_BLINDNESS_OFF_FIELD_ACTION_PASS "+
                        "gen=1 tick=4 blindness=retained portal=0 "+
                        "previous_portal=0 original_hook=UNVERIFIED");
                    r444WorldSettingsKey(mc,'b',Keyboard.KEY_B);
                    final SprintObservationProbe.AntiDebuffSettingsSnapshot restored=
                        nativeSprint.antiDebuffSettings();
                    if(!restored.overridden || !restored.blindness ||
                       !restored.nausea || restored.generation!=1L)
                        throw new IllegalStateException(
                            "R445 original Blindness setting was not restored");
                    System.out.println(
                        "R445_WORLD_GUI_BLINDNESS_REENABLED_PASS "+
                        "blindness=true nausea=true generation=1");
                }
                shared.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,false);
                if(shared.moduleState(SprintObservationProbe.ANTI_DEBUFF)
                        .requestedEnabled)
                    throw new IllegalStateException("R416 native disable rejected");
                if(r438Enabled()) {
                    final SprintObservationProbe.ControlState off=
                        shared.moduleState(SprintObservationProbe.ANTI_DEBUFF);
                    R435RunTickAgent.syncAntiDebuffSelection(
                        mc,off.requestedEnabled);
                    final int duration=port.blindnessEffectPresent()
                        ?port.blindnessDuration():-1;
                    final float portal=port.timeInPortal();
                    final float previous=port.prevTimeInPortal();
                    boolean disabledClaimDenied=false;
                    try {R435RunTickAgent.consumeEvent18ForWorld(mc);}
                    catch(IllegalStateException expected) {
                        disabledClaimDenied=expected.getMessage()!=null &&
                            expected.getMessage().contains(
                                "R438 native E18 missing, stale, replayed or foreign");
                    }
                    if(!disabledClaimDenied ||
                       duration!=(port.blindnessEffectPresent()
                           ?port.blindnessDuration():-1) ||
                       portal!=port.timeInPortal() ||
                       previous!=port.prevTimeInPortal())
                        throw new IllegalStateException(
                            "R441 disabled native subscriber authorized a write");
                    System.out.println(
                        "R441_DISABLED_NATIVE_SUBSCRIBER_CLAIM_DENIED_PASS");
                }
                r416AssertDeniedUnchanged(port,r416SourceReceipt(),true,
                    "R390 module is not selected");
                System.out.println("R416_DISABLED_NATIVE_OWNER_DENIED_PASS");
                r416Close(mc);
                return;
            }
            break;
        }
        case 4: {
            if(!r418Enabled())
                throw new IllegalStateException("R418 unwanted world phase");
            r416AssertDeniedUnchanged(port,r416SourceReceipt(),true,
                "R390 module is not selected");
            System.out.println("R418_IN_WORLD_GUI_DISABLED_ACTION_DENIED_PASS");
            // Deny the reused world GUI request id and a foreign module
            // before JNI mutation. The true next request id=3 remains free.
            boolean reusedDenied=false,foreignDenied=false;
            try {
                nativeSprint.requestWorld(
                    2L,"Anti Debuff",true,1L);
            } catch(IllegalStateException expected) {
                reusedDenied=expected.getMessage()!=null &&
                    expected.getMessage().contains(
                        "R418 rejected foreign or out-of-order");
            }
            try {
                nativeSprint.requestWorld(
                    3L,"Sprint",true,1L);
            } catch(IllegalStateException expected) {
                foreignDenied=expected.getMessage()!=null &&
                    expected.getMessage().contains(
                        "R418 rejected foreign or out-of-order");
            }
            final SprintObservationProbe.ControlState stillOff=
                shared.moduleState(SprintObservationProbe.ANTI_DEBUFF);
            if(!reusedDenied || !foreignDenied ||
               stillOff.requestedEnabled || stillOff.activeInWorld ||
               stillOff.worldGeneration!=1L)
                throw new IllegalStateException(
                    "R418 rejected GUI input altered native owner state");
            System.out.println(
                "R418_DUPLICATE_OR_FOREIGN_WORLD_REQUESTS_DENIED_PASS "+
                "reused_id=2 foreign=Sprint native_state=OFF");
            break;
        }
        case 5: {
            if(!r418Enabled())
                throw new IllegalStateException("R418 unwanted world phase");
            r418ClickWorldScreen(mc,3L,true);
            break;
        }
        case 6: {
            if(!r418Enabled())
                throw new IllegalStateException("R418 unwanted world phase");
            r416Seed(mc,110,0.6875F,0.3125F);
            final AntiDebuffFieldActions.Result effect=
                r416Apply(port,r416SourceReceipt(),true);
            final SprintObservationProbe.ControlState live=
                shared.moduleState(SprintObservationProbe.ANTI_DEBUFF);
            if(!effect.admitted || !effect.blindnessDurationCleared ||
               !effect.portalFieldsCleared || port.blindnessDuration()!=0 ||
               port.timeInPortal()!=0F || port.prevTimeInPortal()!=0F ||
               !live.requestedEnabled || !live.activeInWorld ||
               live.worldGeneration!=1L)
                throw new IllegalStateException(
                    "R418 in-world GUI reenable did not restore real action");
            System.out.println("R418_IN_WORLD_GUI_REENABLED_REAL_FIELDS_PASS "+
                "jni_owner=same generation=1 event18=SIMULATED");
            break;
        }
        case 7: {
            if(!r418Enabled())
                throw new IllegalStateException("R418 unwanted final phase");
            System.out.println("R418_IN_WORLD_GUI_SAME_NATIVE_OWNER_PASS "+
                "requests=3 native_generation=1 original_gui=PARTIAL");
            if(r421Enabled()) {
                // Capture identity BEFORE real client-world teardown; a
                // stale Port must fail once vanilla disconnects the player.
                r421StalePort=port;
                r421UnloadRequested=true;
                System.out.println(
                    "R421_REAL_WORLD_UNLOAD_QUEUED_AFTER_CLIENT_TICK_PASS "+
                    "generation=1 render_boundary=pending");
                return;
            }
            r416Close(mc);
            return;
        }
        default:
            throw new IllegalStateException("R416 invalid world trial phase");
        }
        ++r416WorldPhase;
    }

    @SubscribeEvent
    public void r421RenderCycleEnd(TickEvent.RenderTickEvent event) {
        if(!r421UnloadRequested || finished ||
           event.phase!=TickEvent.Phase.END)return;
        final Minecraft mc=Minecraft.getMinecraft();
        if(!r421Enabled() || Thread.currentThread()!=clientOwner ||
           !mc.isCallingFromMinecraftThread() ||
           mc.theWorld!=r416World || mc.thePlayer!=r416Player ||
           !mc.isSingleplayer() || r421StalePort==null)
            throw new IllegalStateException(
                "R421 unload attempted outside live client render owner");
        // R421.1: never unload from ClientTickEvent.END. The vanilla
        // runTick() stack still uses player/world after it fires END and
        // crashed at Minecraft.runTick:2005 on the first attempt.
        // RenderTickEvent.END occurs after runTick and frame rendering.
        mc.loadWorld((WorldClient)null);
        mc.displayGuiScreen(new GuiMainMenu());
        if(mc.theWorld!=null || mc.thePlayer!=null ||
           !(mc.currentScreen instanceof GuiMainMenu))
            throw new IllegalStateException(
                "R421 vanilla world/player unload not complete");
        System.out.println(
            "R421_REAL_SINGLEPLAYER_WORLD_UNLOADED_PASS "+
            "old_generation=1 client_world=null player=null");
        r421RetireAfterWorldUnload(mc);
    }

    private void r421RetireAfterWorldUnload(Minecraft mc) {
        if(!r421Enabled() || !r421UnloadRequested || stage!=3 ||
           Thread.currentThread()!=clientOwner ||
           !mc.isCallingFromMinecraftThread() ||
           mc.theWorld!=null || mc.thePlayer!=null ||
           r416World==null || r416Player==null ||
           r421StalePort==null || nativeSprint==null ||
           r416Handoff==null || r416Source==null)
            throw new IllegalStateException(
                "R421 unowned, incomplete or premature world retirement");
        boolean staleWorldDenied=false,stalePlayerDenied=false;
        try {r421StalePort.worldIdentity();}
        catch(IllegalStateException expected) {
            staleWorldDenied=expected.getMessage()!=null &&
                expected.getMessage().contains(
                    "R416 world/player/owner drift");
        }
        try {r421StalePort.playerIdentity();}
        catch(IllegalStateException expected) {
            stalePlayerDenied=expected.getMessage()!=null &&
                expected.getMessage().contains(
                    "R416 world/player/owner drift");
        }
        if(!staleWorldDenied || !stalePlayerDenied)
            throw new IllegalStateException(
                "R421 unloaded player/world accepted stale field Port");
        System.out.println(
            "R421_STALE_WORLD_AND_PLAYER_FIELD_OWNER_DENIED_PASS "+
            "world=denied player=denied");

        final R213NativeSprintBridge priorOwner=nativeSprint;
        final SourceRuntimePreview priorSource=r416Source;
        final SprintObservationProbe shared=
            priorOwner.retainedLocalWorldSession();
        final SprintObservationProbe.ControlState before=
            shared.moduleState(SprintObservationProbe.ANTI_DEBUFF);
        if(!before.requestedEnabled || !before.activeInWorld ||
           before.worldGeneration!=1L)
            throw new IllegalStateException(
                "R421 pre-unload native lease not in expected world epoch");
        // Even with the original world gone, forcibly deactivate native
        // controls BEFORE retiring JNI. Never let a stale source receipt
        // mutate the departed player or a future Minecraft world.
        shared.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,false);
        final SprintObservationProbe.ControlState after=
            shared.moduleState(SprintObservationProbe.ANTI_DEBUFF);
        if(after.requestedEnabled || after.activeInWorld ||
           after.worldGeneration!=1L)
            throw new IllegalStateException(
                "R421 abandoned native control remained enabled");
        System.out.println(
            "R421_NATIVE_MODULE_DEACTIVATED_ON_UNLOAD_PASS "+
            "generation=1 requested=false active=false");

        r416ReleaseNativeLeases();
        boolean closedJniDenied=false,closedSourceDenied=false;
        try {priorOwner.retainedLocalWorldSession();}
        catch(IllegalStateException expected) {
            closedJniDenied=expected.getMessage()!=null &&
                expected.getMessage().contains("Invalid R397 native module owner");
        }
        try {
            priorSource.observe(501,502,1,r416SourceTick++,
                SourceRuntimePreview.LAG_RANGE_TICK,
                new int[]{1,0,0,0,0,0,0,0,0,0,0,0},
                new double[]{0,10,0,0,0,150});
        } catch(IllegalStateException expected) {
            closedSourceDenied=expected.getMessage()!=null &&
                expected.getMessage().contains(
                    "Closed or foreign source preview");
        }
        if(!closedJniDenied || !closedSourceDenied)
            throw new IllegalStateException(
                "R421 closed JNI or original-source fixture accepted stale use");
        r416World=null;
        r416Player=null;
        r421StalePort=null;
        r421UnloadRequested=false;
        finished=true;
        System.out.println(
            "R421_UNLOADED_WORLD_SESSION_FULLY_RETIRED_PASS "+
            "stale_jni=denied stale_event18=denied native_release=1");
        System.out.println("R416_GUI_TO_REAL_WORLD_CLEAN_SHUTDOWN_PASS "+
            "same_jni_owner=true original_event18=SIMULATED "+
            "original_injector=NOT_TESTED");
        mc.shutdown();
    }

    private void r416ReleaseNativeLeases() {
        if(r416Handoff==null || r416Source==null || nativeSprint==null)
            throw new IllegalStateException("R421 native cleanup lease absent");
        r416Handoff.close();r416Handoff=null;
        r416Source.close();r416Source=null;
        nativeSprint.close();nativeSprint=null;
    }

    private void r416Close(Minecraft mc) {
        if(Boolean.getBoolean("slinkywinky.r436NativePhaseTest"))
            R435RunTickAgent.retireForWorld(mc);
        r416ReleaseNativeLeases();
        finished=true;
        System.out.println("R416_GUI_TO_REAL_WORLD_CLEAN_SHUTDOWN_PASS "+
            "same_jni_owner=true original_event18=SIMULATED "+
            "original_injector=NOT_TESTED");
        mc.shutdown();
    }

    // R444: use a real Minecraft-owned in-world GuiScreen keyboard
    // callback to change the two original module settings on the SAME
    // retained native JNI owner. Scripted key delivery is CI-only.
    private static final class R444WorldSettingsScreen extends GuiScreen {
        private final R212ForgeGuiInputProof host;
        private final Object expectedWorld,expectedPlayer;
        private final Thread expectedThread;
        R444WorldSettingsScreen(R212ForgeGuiInputProof host,Minecraft mc) {
            this.host=host;
            expectedWorld=mc.theWorld;
            expectedPlayer=mc.thePlayer;
            expectedThread=Thread.currentThread();
        }
        private void requireOwner() {
            if(mc==null || mc.currentScreen!=this ||
               Thread.currentThread()!=expectedThread ||
               Thread.currentThread()!=host.clientOwner ||
               !mc.isCallingFromMinecraftThread() || !mc.isSingleplayer() ||
               mc.theWorld!=expectedWorld || mc.thePlayer!=expectedPlayer ||
               host.nativeSprint==null || host.finished)
                throw new IllegalStateException(
                    "R444 foreign in-world Anti Debuff settings screen");
        }
        @Override public void drawScreen(int x,int y,float partial) {
            requireOwner();
            drawDefaultBackground();
            drawCenteredString(fontRendererObj,"Anti Debuff settings",
                width/2,height/2-12,0xFFFFFF);
            super.drawScreen(x,y,partial);
        }
        @Override protected void keyTyped(char ch,int code)
                throws IOException {
            requireOwner();
            if(code!=Keyboard.KEY_B && code!=Keyboard.KEY_N) {
                super.keyTyped(ch,code);
                return;
            }
            final SprintObservationProbe.ControlState selected=
                host.nativeSprint.retainedLocalWorldSession().moduleState(
                    SprintObservationProbe.ANTI_DEBUFF);
            if(!selected.requestedEnabled || !selected.activeInWorld ||
               selected.worldGeneration!=1L)
                throw new IllegalStateException(
                    "R444 settings key without active native module owner");
            final SprintObservationProbe.AntiDebuffSettingsSnapshot before=
                host.nativeSprint.antiDebuffSettings();
            if(!before.overridden || before.generation!=1L)
                throw new IllegalStateException(
                    "R444 native settings not attached to current world");
            final boolean blindness=code==Keyboard.KEY_B
                ?!before.blindness:before.blindness;
            final boolean nausea=code==Keyboard.KEY_N
                ?!before.nausea:before.nausea;
            final SprintObservationProbe.AntiDebuffSettingsSnapshot after=
                host.nativeSprint.configureAntiDebuffSettings(blindness,nausea);
            if(!after.overridden || after.generation!=1L ||
               after.blindness!=blindness || after.nausea!=nausea)
                throw new IllegalStateException(
                    "R444 in-world GUI/native settings acknowledgement drift");
            System.out.println("R444_WORLD_NATIVE_SETTINGS_GUI_ACK setting="+
                (code==Keyboard.KEY_B?"blindness":"nausea")+
                " enabled="+(code==Keyboard.KEY_B?blindness:nausea)+
                " blindness="+blindness+" nausea="+nausea+
                " generation=1");
        }
        void fixtureKey(char ch,int code) {
            requireOwner();
            if(!Boolean.getBoolean("slinkywinky.r438NativeFieldTest"))
                throw new IllegalStateException("R444 settings fixture disabled");
            try {keyTyped(ch,code);}
            catch(IOException rejected) {
                throw new IllegalStateException(
                    "R444 Minecraft keyboard callback failed",rejected);
            }
        }
        @Override public boolean doesGuiPauseGame(){return true;}
    }

    private void r444WorldSettingsKey(Minecraft mc,char ch,int code) {
        if(!r438Enabled() || Thread.currentThread()!=clientOwner ||
           !mc.isCallingFromMinecraftThread() || !mc.isSingleplayer() ||
           mc.currentScreen!=null || mc.theWorld!=r416World ||
           mc.thePlayer!=r416Player || nativeSprint==null)
            throw new IllegalStateException(
                "R444 missing native Minecraft world settings owner");
        final R444WorldSettingsScreen screen=new R444WorldSettingsScreen(this,mc);
        mc.displayGuiScreen(screen);
        if(mc.currentScreen!=screen)
            throw new IllegalStateException("R444 settings screen not admitted");
        try {
            screen.fixtureKey(ch,code);
            screen.drawScreen(screen.width/2,screen.height/2,0.0F);
        } finally {
            if(mc.currentScreen==screen)mc.displayGuiScreen(null);
        }
        if(mc.currentScreen!=null)
            throw new IllegalStateException("R444 settings GuiScreen not retired");
        // R444: a stale screen cannot emit another native settings request
        // after vanilla screen ownership has been revoked.
        final SprintObservationProbe.AntiDebuffSettingsSnapshot retained=
            nativeSprint.antiDebuffSettings();
        boolean staleRejected=false;
        try {screen.fixtureKey(ch,code);}
        catch(IllegalStateException expected) {
            staleRejected=expected.getMessage()!=null &&
                expected.getMessage().contains(
                    "R444 foreign in-world Anti Debuff settings screen");
        }
        final SprintObservationProbe.AntiDebuffSettingsSnapshot after=
            nativeSprint.antiDebuffSettings();
        if(!staleRejected || retained.blindness!=after.blindness ||
           retained.nausea!=after.nausea ||
           retained.generation!=after.generation)
            throw new IllegalStateException(
                "R444 closed in-world settings GUI accepted a stale key");
        System.out.println(
            "R444_CLOSED_WORLD_SETTINGS_GUI_KEY_REJECTED_PASS "+
            "native_state_unchanged=true");
    }

    private void r418ClickWorldScreen(
            Minecraft mc,long id,boolean target) {
        if(!r418Enabled() || clientOwner!=Thread.currentThread() ||
           mc.currentScreen!=null || r416World!=mc.theWorld ||
           r416Player!=mc.thePlayer || nativeSprint==null)
            throw new IllegalStateException("R418 world GuiScreen gate absent");
        R418WorldControlScreen screen=
            new R418WorldControlScreen(this,mc.theWorld,mc.thePlayer,id,target);
        mc.displayGuiScreen(screen);
        if(mc.currentScreen!=screen)
            throw new IllegalStateException("R418 native world GuiScreen absent");
        try {
            // R419: invoke the REAL world GuiScreen renderer on the
            // Minecraft client/GL11 thread, before and after a JNI ACK.
            // These are scripted in-process calls, not physical input.
            screen.fixturePaint();
            if(r453Enabled())screen.fixtureEffectRoundTrip();
            screen.fixtureClick();
            screen.fixturePaint();
            if(!screen.acknowledged())
                throw new IllegalStateException("R418 native world GuiScreen did not ACK");
        } finally {
            // Always release the actual vanilla GuiScreen even if the native
            // owner rejects an input; no stale screen survives into the world.
            mc.displayGuiScreen(null);
        }
        if(mc.currentScreen!=null)
            throw new IllegalStateException("R418 vanilla world screen not restored");
        // A prior GuiScreen object must not retain authority to mint a
        // second mouse click once Minecraft has closed that screen.
        boolean closedScreenDenied=false;
        try {screen.fixtureClick();}
        catch(IllegalStateException refused) {
            closedScreenDenied=refused.getMessage()!=null &&
                refused.getMessage().contains(
                    "R418 stale/foreign in-world source GUI input");
        }
        if(!closedScreenDenied)
            throw new IllegalStateException(
                "R418 stale closed screen accepted a second mouse click");
        System.out.println("R418_CLOSED_WORLD_GUI_STALE_MOUSE_DENIED_PASS id="+id);
        final SprintObservationProbe.ControlState state=
            nativeSprint.retainedLocalWorldSession().moduleState(
                SprintObservationProbe.ANTI_DEBUFF);
        if(state.worldGeneration!=1L || state.requestedEnabled!=target ||
           state.activeInWorld!=target)
            throw new IllegalStateException("R418 source screen JNI state drift");
    }

    // R418: the source of the in-world mouse edge is Minecraft's actual
    // GuiScreen dispatch; native selection is exclusively the persistent JNI
    // module owner, not the label, and no new native context is created.
    private static final class R418WorldControlScreen extends GuiScreen {
        private final R212ForgeGuiInputProof host;
        private final Object world,player;
        private final long requestId;
        private final boolean target;
        private Thread owner;
        private GuiButton control;
        private R419WorldNativeGl11 worldGl11;
        private boolean accepted,r420Held,r453Held;
        private int heldGuiWidth,heldGuiHeight;
        R418WorldControlScreen(R212ForgeGuiInputProof host,
                Object world,Object player,long id,boolean target) {
            this.host=host;this.world=world;this.player=player;
            requestId=id;this.target=target;
        }
        @Override public void initGui() {
            owner=Thread.currentThread();
            buttonList.clear();
            control=new GuiButton(418,width/2-115,height/2-12,230,24,
                "Anti Debuff | native world control");
            buttonList.add(control);
            // R420 has NO vanilla fallback. The source-owned GL11
            // visual switch is the only selectable surface.
            if(r420Enabled())control.visible=false;
            if(r419Enabled())
                worldGl11=new R419WorldNativeGl11(
                    host.nativeSprint.retainedLocalWorldSession(),
                    requestId,1L);
        }
        private void requireOwner() {
            if(!r418Enabled() || Thread.currentThread()!=owner ||
               host.clientOwner!=owner || mc==null ||
               !mc.isCallingFromMinecraftThread() ||
               mc.currentScreen!=this || !mc.isSingleplayer() ||
               mc.theWorld!=world || mc.thePlayer!=player ||
               host.nativeSprint==null)
                throw new IllegalStateException(
                    "R418 stale/foreign in-world source GUI input");
        }
        @Override protected void actionPerformed(GuiButton clicked)
                throws IOException {
            requireOwner();
            if(r420Enabled())
                throw new IllegalStateException(
                    "R420 vanilla GUI button action forbidden");
            if(accepted || clicked!=control || clicked.id!=418)
                throw new IllegalStateException("R418 duplicate/foreign control click");
            final R213NativeSprintBridge.Ack ack=
                host.nativeSprint.requestWorld(
                    requestId,"Anti Debuff",target,1L);
            if(ack.id!=requestId || ack.generation!=1L ||
               ack.requested!=target || ack.active!=target ||
               !"Anti Debuff".equals(ack.module))
                throw new IllegalStateException(
                    "R418 Minecraft source callback native ACK mismatch");
            if(worldGl11!=null) {
                final R419WorldNativeGl11.View rendered=
                    worldGl11.publishAfterAcknowledgement(ack);
                if(rendered.sequence!=requestId+1L ||
                   rendered.generation!=1L ||
                   rendered.requested("Anti Debuff")!=target ||
                   rendered.active("Anti Debuff")!=target)
                    throw new IllegalStateException(
                        "R419 native GL11 world ACK publication drift");
            }
            accepted=true;
            control.displayString="Anti Debuff | "+(ack.requested?"ON":"OFF");
            System.out.println("R418_REAL_MINECRAFT_IN_WORLD_GUIScreen_NATIVE_ACK "+
                "id="+ack.id+" canonical="+ack.module+
                " requested="+ack.requested+" active="+ack.active+
                " generation="+ack.generation+" source=vanilla_gui");
        }
        // R454: GuiScreen coordinates are scaled top-left GUI pixels,
        // never the physical WGL framebuffer positions. Refuse malformed
        // or out-of-viewport coordinates rather than guessing a hit.
        private int[] framebufferPoint(int mouseX,int mouseY) {
            final int[] pixel=R454GuiFramebufferCoordinates.guiToFramebuffer(
                mouseX,mouseY,width,height,mc.displayWidth,mc.displayHeight);
            if(pixel==null)
                throw new IllegalStateException(
                    "R454 invalid Minecraft scaled GUI mouse coordinate");
            return pixel;
        }
        // Only a test helper: WGL fixture physical point -> the GUI cell
        // that the Minecraft callback would actually receive.
        private int[] callbackPoint(int sourceX,int sourceY) {
            final int[] point=R454GuiFramebufferCoordinates.framebufferToGui(
                sourceX,sourceY,width,height,mc.displayWidth,mc.displayHeight);
            if(point==null)
                throw new IllegalStateException(
                    "R454 source hit outside Minecraft GuiScreen");
            return point;
        }
        // R420: Minecraft's real GuiScreen callback surface routes a
        // paired pointer edge only to the independently painted native
        // switch. It never allows a vanilla GuiButton fallback.
        @Override protected void mouseClicked(
                int mouseX,int mouseY,int button) throws IOException {
            if(!r420Enabled()) {
                super.mouseClicked(mouseX,mouseY,button);
                return;
            }
            requireOwner();
            if(button!=0 || accepted || r420Held || r453Held ||
               worldGl11==null)
                throw new IllegalStateException(
                    "R420 invalid native source mouse down phase");
            final int[] pixel=framebufferPoint(mouseX,mouseY);
            if(r453Enabled() &&
               worldGl11.effectMouseDown(mc.displayWidth,mc.displayHeight,
                   pixel[0],pixel[1])) {
                r453Held=true;
                heldGuiWidth=width;heldGuiHeight=height;
                return;
            }
            worldGl11.mouseDown(mc.displayWidth,mc.displayHeight,
                pixel[0],pixel[1]);
            r420Held=true;
            heldGuiWidth=width;heldGuiHeight=height;
        }
        @Override protected void mouseReleased(
                int mouseX,int mouseY,int button) {
            if(!r420Enabled()) {
                super.mouseReleased(mouseX,mouseY,button);
                return;
            }
            requireOwner();
            if(button!=0 || accepted || worldGl11==null ||
               (r420Held==r453Held))
                throw new IllegalStateException(
                    "R420/R453 invalid native source mouse release phase");
            // R454: changing GUI scale (or window size) mid-press
            // invalidates capture even if the native WGL viewport is
            // coincidentally the same. Never map Up using a new scale.
            if(width!=heldGuiWidth || height!=heldGuiHeight) {
                worldGl11.cancelPointer();
                r420Held=r453Held=false;
                throw new IllegalStateException(
                    "R454 changed GuiScreen scale while mouse held");
            }
            final int[] pixel=framebufferPoint(mouseX,mouseY);
            if(r453Held) {
                r453Held=false;
                final R419WorldNativeGl11.EffectSourceRequest candidate=
                    worldGl11.effectMouseUp(
                        mc.displayWidth,mc.displayHeight,pixel[0],pixel[1]);
                final SprintObservationProbe.AntiDebuffSettingsSnapshot ack=
                    worldGl11.acknowledgeEffectSourceRequest(
                        candidate,host.nativeSprint);
                if(ack.generation!=1L || !ack.overridden)
                    throw new IllegalStateException(
                        "R453 original source settings owner lost world");
                System.out.println(
                    "R453_REAL_FORGE_189_GUI_INPUT_NATIVE_EFFECTS_ACK "+
                    "id="+requestId+" setting="+(candidate.settingIndex==0?"blindness":"nausea")+
                    " enabled="+candidate.desired+
                    " blindness="+ack.blindness+" nausea="+ack.nausea+
                    " generation="+ack.generation+
                    " source=paired_gl11_minecraft_callback");
                return;
            }
            r420Held=false;
            final R419WorldNativeGl11.SourceRequest source=
                worldGl11.mouseUp(mc.displayWidth,mc.displayHeight,
                    pixel[0],pixel[1]);
            if(source.observedSequence!=requestId ||
               source.generation!=1L || source.enable!=target ||
               !"Anti Debuff".equals(source.canonical) ||
               source.catalogIndex!=27)
                throw new IllegalStateException(
                    "R420 source-painted GL11 request identity drift");
            final R213NativeSprintBridge.Ack ack=
                host.nativeSprint.requestWorld(
                    requestId,source.canonical,source.enable,source.generation);
            final R419WorldNativeGl11.View rendered=
                worldGl11.acknowledgeSourceRequest(source,ack);
            if(ack.id!=requestId || ack.requested!=target ||
               ack.active!=target || ack.generation!=1L ||
               rendered.sequence!=requestId+1L ||
               rendered.generation!=1L ||
               rendered.requested("Anti Debuff")!=target ||
               rendered.active("Anti Debuff")!=target)
                throw new IllegalStateException(
                    "R420 native source ACK mismatched real JNI module owner");
            accepted=true;
            System.out.println("R420_REAL_IN_WORLD_PAINTED_GL11_JNI_ACK "+
                "id="+ack.id+" native_id="+source.id+
                " sequence="+source.observedSequence+
                " generation="+ack.generation+
                " requested="+ack.requested+" active="+ack.active+
                " source=paired_gl11_minecraft_callback");
        }
        // Render GL11 from the in-world GuiScreen's actual drawing method,
        // never from a preview value or external game/OS mouse injection.
        @Override public void drawScreen(
                int mouseX,int mouseY,float partialTicks) {
            requireOwner();
            drawDefaultBackground();
            if(worldGl11!=null) {
                final R419WorldNativeGl11.View v=
                    worldGl11.paint(mc.displayWidth,mc.displayHeight);
                final boolean expected=accepted?target:!target;
                if(v.sequence!=requestId+(accepted?1L:0L) ||
                   v.generation!=1L ||
                   v.requested("Anti Debuff")!=expected ||
                   v.active("Anti Debuff")!=expected)
                    throw new IllegalStateException(
                        "R419 real in-world GL11 source state mismatch");
            }
            super.drawScreen(mouseX,mouseY,partialTicks);
        }
        void fixturePaint() {
            requireOwner();
            if(worldGl11==null)return; // R418 remains unchanged
            drawScreen(width/2,height/2,0.0F);
            final R419WorldNativeGl11.View v=worldGl11.view();
            final boolean expected=accepted?target:!target;
            if(v.sequence!=requestId+(accepted?1L:0L) ||
               v.generation!=1L || v.frames<1L ||
               v.requested("Anti Debuff")!=expected ||
               v.active("Anti Debuff")!=expected)
                throw new IllegalStateException(
                    "R419 painted world switch differs from native JNI owner");
            if(!accepted) {
                worldGl11.verifyWorldFeedIsolation();
                System.out.println("R419_REPLAY_FOREIGN_GENERATION_AND_FORGED_ACTIVE_DENIED_PASS "+
                    "id="+requestId+" sequence="+v.sequence);
                if(r420Enabled()) {
                    worldGl11.verifySourceInputRefusals(
                        mc.displayWidth,mc.displayHeight);
                    System.out.println(
                        "R420_ORPHAN_RELEASE_AND_OFF_SURFACE_PRESS_DENIED_PASS "+
                        "id="+requestId+" sequence="+v.sequence);
                }
            }
            System.out.println("R419_REAL_IN_WORLD_GL11_SNAPSHOT_PASS "+
                "id="+requestId+" phase="+(accepted?"after":"before")+
                " requested="+expected+" active="+expected+
                " generation=1 sequence="+v.sequence+
                " source=jni_world_snapshot");
        }
        @Override public void onGuiClosed() {
            if((r420Held || r453Held) && worldGl11!=null) {
                worldGl11.cancelPointer();
                r420Held=r453Held=false;
            }
            if(worldGl11!=null) {
                worldGl11.close();worldGl11=null;
            }
            super.onGuiClosed();
        }
        void fixtureEffectRoundTrip() {
            requireOwner();
            if(!r453Enabled() || accepted || worldGl11==null)
                throw new IllegalStateException("R453 fixture not admitted");
            final SprintObservationProbe.AntiDebuffSettingsSnapshot original=
                host.nativeSprint.antiDebuffSettings();
            if(!original.overridden || original.generation!=1L)
                throw new IllegalStateException(
                    "R453 original native options source missing");
            // R461: the native gesture owner rejects a second activation
            // of the SAME painted control within its 500ms double-click
            // window. The previous fixture fired toggles back-to-back and
            // was intermittently rejected by the genuine owner (as intended).
            // Preserve runtime input policy; pace only this isolated test's
            // four scripted GuiScreen callbacks with real monotonic time.
            long previousUpNanos=0L;
            for(int kind=0;kind<2;++kind)for(int repeat=0;repeat<2;++repeat) {
                if(repeat==1) {
                    final long sinceUp=System.nanoTime()-previousUpNanos;
                    if(sinceUp<0L)
                        throw new IllegalStateException(
                            "R461 nonmonotonic scripted Effects clock");
                    final long minimumNanos=600000000L; // > native 500ms
                    if(sinceUp<minimumNanos) {
                        try {
                            java.util.concurrent.TimeUnit.NANOSECONDS.sleep(
                                minimumNanos-sinceUp);
                        } catch(InterruptedException stopped) {
                            Thread.currentThread().interrupt();
                            throw new IllegalStateException(
                                "R461 scripted Effects click interrupted",stopped);
                        }
                    }
                    final long gapMs=
                        (System.nanoTime()-previousUpNanos)/1000000L;
                    if(gapMs<=500L)
                        throw new IllegalStateException(
                            "R461 scripted Effects double-click window not elapsed");
                    System.out.println(
                        "R461_REAL_EFFECTS_REPEAT_WINDOW_PASS id="+requestId+
                        " setting="+(kind==0?"blindness":"nausea")+
                        " gap_ms="+gapMs+" source=system_nanoTime");
                }
                drawScreen(width/2,height/2,0.0F);
                final int[] pixel=worldGl11.fixtureEffectPoint(
                    mc.displayWidth,mc.displayHeight,kind,width,height);
                final int[] guiPixel=callbackPoint(pixel[0],pixel[1]);
                try {
                    mouseClicked(guiPixel[0],guiPixel[1],0);
                    mouseReleased(guiPixel[0],guiPixel[1],0);
                }catch(IOException failure) {
                    throw new IllegalStateException(
                        "R453 owned Minecraft callback rejected",failure);
                }
                previousUpNanos=System.nanoTime();
                drawScreen(width/2,height/2,0.0F);
            }
            final SprintObservationProbe.AntiDebuffSettingsSnapshot finalState=
                host.nativeSprint.antiDebuffSettings();
            if(!finalState.overridden ||
               finalState.blindness!=original.blindness ||
               finalState.nausea!=original.nausea ||
               finalState.generation!=original.generation)
                throw new IllegalStateException(
                    "R453 paired original options did not round-trip");
            System.out.println(
                "R453_ORIGINAL_EFFECTS_GAME_CALLBACK_ROUNDTRIP_PASS "+
                "id="+requestId+" clicks=4 settings=2 native_owner=SAME_JNI_SESSION "+
                "original_hook=UNVERIFIED");
        }
        void fixtureClick() {
            requireOwner();
            if(accepted || control==null)
                throw new IllegalStateException("R418 fixture click replayed");
            try {
                final int[] sourcePixel=r420Enabled()?
                    worldGl11.fixturePoint(mc.displayWidth,mc.displayHeight):
                    new int[]{
                        control.xPosition+control.width/2,
                        control.yPosition+control.height/2
                    };
                final int[] guiPixel=r420Enabled()?
                    callbackPoint(sourcePixel[0],sourcePixel[1]):sourcePixel;
                mouseClicked(guiPixel[0],guiPixel[1],0);
                mouseReleased(guiPixel[0],guiPixel[1],0);
            } catch(IOException failure) {
                throw new IllegalStateException(
                    "R418 Minecraft-owned mouse callback rejected",failure);
            }
        }
        boolean acknowledged(){return accepted;}
        @Override public boolean doesGuiPauseGame(){return true;}
    }

    private static final class R401FourNativeScreen extends GuiScreen {
        private final R212ForgeGuiInputProof host;
        private final GuiScreen prior;
        private final GuiButton[] buttons=new GuiButton[4];
        private R405NativeFourGl11 nativeGl11;
        private Thread owner;
        private int actions;
        private boolean sourceHeld;
        private long sourceClock;
        // R411: foreground revocation is independent of JNI/GUI toggle state.
        // Scripted title-screen tests report synthetic focus events explicitly;
        // live input must sample the real LWJGL window instead.
        private boolean foregroundObserved=true;
        private int focusLossCancelCount;

        R401FourNativeScreen(R212ForgeGuiInputProof host,GuiScreen prior) {
            this.host=host;this.prior=prior;
            if(Boolean.getBoolean("slinkywinky.r405FourNativeGl11"))
                nativeGl11=new R405NativeFourGl11(host.nativeSprint);
        }
        @Override public void initGui() {
            owner=Thread.currentThread();
            buttonList.clear();
            final String[] names=R213NativeSprintBridge.controlledNames();
            if(names.length!=4)
                throw new IllegalStateException("R401 JNI catalogue mismatch");
            for(int i=0;i<names.length;i++) {
                buttons[i]=new GuiButton(401+i,width/2-110,
                    height/2-68+i*30,220,24,names[i]+" | native OFF");
                if(nativeGl11!=null)buttons[i].visible=false;
                buttonList.add(buttons[i]);
            }
        }
        private void requireOwner() {
            if(Thread.currentThread()!=owner || mc==null ||
               mc.currentScreen!=this || mc.theWorld!=null ||
               mc.thePlayer!=null || host.nativeSprint==null)
                throw new IllegalStateException("R401 foreign/gameplay GUI owner");
        }
        @Override protected void actionPerformed(GuiButton clicked)
                throws IOException {
            requireOwner();
            if(nativeGl11!=null)
                throw new IllegalStateException(
                    "R405 native source-only screen refused vanilla button");
            for(int i=0;i<buttons.length;i++) {
                if(clicked!=buttons[i] || clicked.id!=401+i)continue;
                final String canonical=R213NativeSprintBridge.controlledNames()[i];
                final R213NativeSprintBridge.Ack before=
                    host.nativeSprint.snapshot(canonical);
                if(before.active || before.generation!=0)
                    throw new IllegalStateException("R401 world not absent");
                final R213NativeSprintBridge.Ack ack=
                    host.nativeSprint.request(host.lastRequestId+1,
                        canonical,!before.requested);
                if(ack.id!=host.lastRequestId+1 ||
                   !canonical.equals(ack.module) ||
                   ack.requested==before.requested || ack.active ||
                   ack.generation!=0)
                    throw new IllegalStateException("R401 unowned JNI ack");
                host.lastRequestId=ack.id;
                actions++;
                clicked.displayString=canonical+" | native "+
                    (ack.requested?"ON":"OFF");
                System.out.println("R401_MINECRAFT_GUIScreen_NATIVE_ACK "+
                    "id="+ack.id+" canonical="+canonical+
                    " requested="+ack.requested+" active="+ack.active);
                return;
            }
            throw new IllegalStateException("R401 unknown GUI button");
        }
        private long nextSourceTime() {
            long now=System.nanoTime()/1000000L;
            if(now<=sourceClock)now=sourceClock+1L;
            sourceClock=now;
            return now;
        }
        private int rawX(int x) {
            return (int)((long)x*mc.displayWidth/width);
        }
        private int rawY(int y) {
            return (int)((long)y*mc.displayHeight/height);
        }
        // R411: native Down and Java-held state form one focus-owned pair.
        // An inactive interval destroys both; stale Up cannot mint a request.
        private void observeSourceForeground(boolean active) {
            requireOwner();
            if(nativeGl11==null)return;
            if(!active) {
                final boolean wasHeld=sourceHeld;
                nativeGl11.cancelMouse();
                sourceHeld=false;
                foregroundObserved=false;
                if(wasHeld)++focusLossCancelCount;
            } else if(!foregroundObserved) {
                foregroundObserved=true;
            }
        }
        private boolean sourceForeground() {
            if(!Boolean.getBoolean(FOUR_AUTO))
                observeSourceForeground(Display.isActive());
            return foregroundObserved;
        }
        @Override protected void mouseClicked(int x,int y,int button)
                throws IOException {
            if(nativeGl11==null) {
                super.mouseClicked(x,y,button);
                return;
            }
            requireOwner();
            // The Minecraft-owned callback alone delivers these edges.
            // Source-background clicks must NOT fall through to controls.
            if(button==0 && !sourceHeld && sourceForeground() &&
               nativeGl11.mouseDown(mc.displayWidth,mc.displayHeight,
                                    rawX(x),rawY(y),nextSourceTime()))
                sourceHeld=true;
        }
        @Override protected void mouseReleased(int x,int y,int button) {
            if(nativeGl11==null) {
                super.mouseReleased(x,y,button);
                return;
            }
            requireOwner();
            if(!sourceForeground()) {
                observeSourceForeground(false);
                return; // lost foreground: native and Java edge revoked
            }
            if(!sourceHeld)return; // orphan Up denied
            sourceHeld=false;
            if(button!=0) {
                nativeGl11.cancelMouse();
                return;
            }
            final R405NativeFourGl11.Request exact=
                nativeGl11.mouseUp(mc.displayWidth,mc.displayHeight,
                                   rawX(x),rawY(y),nextSourceTime());
            if(exact!=null) {
                host.r405PaintedSourceRequest(exact);
                ++actions;
            }
        }
        @Override public void drawScreen(int mouseX,int mouseY,float partial) {
            requireOwner();
            if(nativeGl11!=null && !Boolean.getBoolean(FOUR_AUTO))
                observeSourceForeground(Display.isActive());
            drawDefaultBackground();
            if(nativeGl11!=null &&
               !nativeGl11.paint(mc.displayWidth,mc.displayHeight))
                throw new IllegalStateException("R405 actual GL11 source paint refused");
            super.drawScreen(mouseX,mouseY,partial);
        }
        @Override public void onGuiClosed() {
            if(nativeGl11!=null) {
                nativeGl11.cancelMouse();
                nativeGl11.close();
                nativeGl11=null;
            }
            sourceHeld=false;
            super.onGuiClosed();
        }
        void acceptR405Ack(R405NativeFourGl11.Request exact,
                           R213NativeSprintBridge.Ack realAck) {
            requireOwner();
            if(nativeGl11==null || exact==null || realAck==null)
                throw new IllegalStateException("R405 no actual painted ACK owner");
            nativeGl11.acknowledge(exact,realAck);
            R405NativeFourGl11.View v=nativeGl11.view();
            if(v.requested(exact.canonical)!=realAck.requested ||
               v.sequence!=exact.observedSequence+1L)
                throw new IllegalStateException("R405 source ACK publication drift");
        }
        boolean nativeStateMatches(String canonical,boolean expected,long id) {
            requireOwner();
            if(nativeGl11==null)return true;
            R405NativeFourGl11.View v=nativeGl11.view();
            return v.sequence==id+1L && v.requested(canonical)==expected;
        }
        void fixtureNativePaintedToggle(String canonical) {
            requireOwner();
            if(nativeGl11==null || sourceHeld ||
               !Boolean.getBoolean("slinkywinky.r401FourNativeGuiAutoProof"))
                throw new IllegalStateException("R405 scripted source proof missing");
            nativeGl11.focus(canonical,mc.displayWidth,mc.displayHeight);
            if(!nativeGl11.paint(mc.displayWidth,mc.displayHeight))
                throw new IllegalStateException("R405 source GL11 repaint refused");
            int[] p=nativeGl11.fixturePoint(
                canonical,mc.displayWidth,mc.displayHeight);
            final int x=(int)(((long)p[0]*width+mc.displayWidth/2)/
                              mc.displayWidth);
            final int y=(int)(((long)p[1]*height+mc.displayHeight/2)/
                              mc.displayHeight);
            try {
                // R411 real Java GuiScreen callback fixture: hold a genuine
                // painted source Down, revoke foreground, then prove neither
                // an orphan Up nor an inactive Down can reach the JNI owner.
                // This simulates focus notification, NOT an OS focus test.
                if(actions==0 && focusLossCancelCount==0) {
                    final R405NativeFourGl11.View before=nativeGl11.view();
                    mouseClicked(x,y,0);
                    if(!sourceHeld)
                        throw new IllegalStateException("R411 held Down absent");
                    observeSourceForeground(false);
                    if(sourceHeld || focusLossCancelCount!=1)
                        throw new IllegalStateException("R411 focus did not revoke held Down");
                    mouseReleased(x,y,0); // stale Up after focus loss
                    mouseClicked(x,y,0); // input while inactive
                    if(sourceHeld || actions!=0 || host.lastRequestId!=0)
                        throw new IllegalStateException("R411 inactive input accepted");
                    observeSourceForeground(true);
                    mouseReleased(x,y,0); // orphan Up after refocus
                    final R405NativeFourGl11.View after=nativeGl11.view();
                    if(sourceHeld || actions!=0 || host.lastRequestId!=0 ||
                       after.sequence!=before.sequence ||
                       after.requestedMask!=before.requestedMask)
                        throw new IllegalStateException("R411 replay changed native owner");
                    System.out.println(
                        "R411_SOURCE_FOCUS_LOSS_STALE_RELEASE_REFUSED_PASS " +
                        "held_cancel=1 inactive_down_denied=1 stale_up_denied=2 " +
                        "native_ack_added=0");
                }
                mouseClicked(x,y,0);
                if(!sourceHeld)
                    throw new IllegalStateException("R405 source Down not owned");
                mouseReleased(x,y,0);
                if(sourceHeld)
                    throw new IllegalStateException("R405 source Up not consumed");
            } catch(IOException failure) {
                throw new IllegalStateException("R405 Minecraft mouse callback failed",
                                                failure);
            }
        }
        @Override protected void keyTyped(char ch,int code)
                throws IOException {
            requireOwner();
            if(r416Enabled() &&
               (code==Keyboard.KEY_B || code==Keyboard.KEY_N)) {
                if(!host.nativeSprint.snapshot("Anti Debuff").requested)
                    throw new IllegalStateException(
                        "R443 GUI settings without selected Anti Debuff");
                final SprintObservationProbe.AntiDebuffSettingsSnapshot state=
                    host.nativeSprint.antiDebuffSettings();
                final boolean nextBlind=code==Keyboard.KEY_B
                    ?!state.blindness:state.blindness;
                final boolean nextNausea=code==Keyboard.KEY_N
                    ?!state.nausea:state.nausea;
                final SprintObservationProbe.AntiDebuffSettingsSnapshot ack=
                    host.nativeSprint.configureAntiDebuffSettings(
                        nextBlind,nextNausea);
                if(!ack.overridden || ack.blindness!=nextBlind ||
                   ack.nausea!=nextNausea || ack.generation!=0L)
                    throw new IllegalStateException(
                        "R443 GUI settings JNI readback mismatch");
                System.out.println("R443_TITLE_GUI_NATIVE_SETTINGS_ACK "+
                    "key="+(code==Keyboard.KEY_B?"blindness":"nausea")+
                    " blindness="+ack.blindness+" nausea="+ack.nausea);
                return;
            }
            if(code==Keyboard.KEY_ESCAPE)mc.displayGuiScreen(prior);
            else super.keyTyped(ch,code);
        }
        void fixtureNativeAntiDebuffSettingKeys() {
            requireOwner();
            if(!r416Enabled())
                throw new IllegalStateException(
                    "R443 source GUI settings fixture not enabled");
            final SprintObservationProbe.AntiDebuffSettingsSnapshot before=
                host.nativeSprint.antiDebuffSettings();
            if(before.overridden || before.blindness || before.nausea ||
               before.generation!=0L)
                throw new IllegalStateException(
                    "R443 initial native settings not at defaults");
            try {
                keyTyped('b',Keyboard.KEY_B);
                keyTyped('n',Keyboard.KEY_N);
            } catch(IOException fail) {
                throw new IllegalStateException(
                    "R443 source-owned keyboard callback rejected",fail);
            }
            final SprintObservationProbe.AntiDebuffSettingsSnapshot ack=
                host.nativeSprint.antiDebuffSettings();
            if(!ack.overridden || !ack.blindness || !ack.nausea ||
               ack.generation!=0L)
                throw new IllegalStateException(
                    "R443 final title GUI/native settings mismatch");
            System.out.println(
                "R443_TITLE_GUI_NATIVE_SETTINGS_PASS "+
                "blindness=true nausea=true owner=R390");
        }
        void fixtureVanillaButtonClick(String canonical) {
            requireOwner();
            final String[] names=R213NativeSprintBridge.controlledNames();
            for(int i=0;i<names.length;i++) {
                if(!names[i].equals(canonical))continue;
                try {
                    // In-process fixture invokes Minecraft's native GuiScreen
                    // input path, never LWJGL/OS dispatch or a forged JNI ACK.
                    mouseClicked(buttons[i].xPosition+buttons[i].width/2,
                                 buttons[i].yPosition+buttons[i].height/2,0);
                    mouseReleased(buttons[i].xPosition+buttons[i].width/2,
                                  buttons[i].yPosition+buttons[i].height/2,0);
                } catch(IOException fail) {
                    throw new IllegalStateException("R401 vanilla click refused",fail);
                }
                return;
            }
            throw new IllegalArgumentException("R401 unknown request target");
        }
        void fixtureVanillaEscape() {
            requireOwner();
            try {keyTyped((char)0,Keyboard.KEY_ESCAPE);}
            catch(IOException fail) {
                throw new IllegalStateException("R401 ESC failure",fail);
            }
        }
        int actionCount(){return actions;}
        @Override public boolean doesGuiPauseGame(){return true;}
    }

    private void assertAuthoritativeSwitchVisual(long expectedSequence,
                                                  boolean expectedRequested) {
        if(!Boolean.getBoolean("slinkywinky.r215SourceMouseAuto") ||
           nativeGl11==null)return;
        R214NativeMenuOverlay.Visual visual=nativeGl11.visual();
        if(!visual.matches(expectedSequence,expectedRequested))
            throw new IllegalStateException("R216 source-painted switch pixel mismatch seq="+
                visual.sequence+" requested="+visual.requested+
                " rgb="+Integer.toHexString(visual.rgb)+
                " preview="+visual.previewFlag);
        System.out.println("R216_GL11_ACKNOWLEDGED_SPRINT_SWITCH_PIXEL_PASS seq="+
            visual.sequence+" requested="+visual.requested+
            " rgb="+String.format("%06X",visual.rgb)+
            " preview=false frames="+visual.frames);
        System.out.println("R217_SINGLE_PASS_GL11_ACKNOWLEDGED_SWITCH_PASS seq="+
            visual.sequence+" calls="+nativeGl11.paintedFrames()+
            " nativeFrames="+visual.frames+" extra=1");
    }
    private void requestedFromOwnedScreen(ProbeScreen source,
                                          R214NativeMenuOverlay.Request exactFromMouse) {
        if(Thread.currentThread()!=clientOwner ||
           source==null || source!=screen ||
           Minecraft.getMinecraft().currentScreen!=source)
            throw new IllegalStateException("R212 unowned GUI request");
        final long nextId=lastRequestId+1;
        final boolean target=!requestedSprint;
        if(nativeSprint!=null) {
            R214NativeMenuOverlay.Request exact=null;
            if(nativeGl11!=null) {
                final Minecraft mc=Minecraft.getMinecraft();
                if(sourceMouseMode() && exactFromMouse==null)
                    throw new IllegalStateException("R215 native painted hit required");
                exact=exactFromMouse!=null ? exactFromMouse :
                    nativeGl11.request(mc.displayWidth,mc.displayHeight);
                if(exact.id!=nextId || exact.enable!=target ||
                   exact.observedSequence!=nextId)
                    throw new IllegalStateException("R214 painted source request mismatch");
            }
            R213NativeSprintBridge.Ack ack=nativeSprint.request(
                nextId,"Sprint",target);
            if(nativeGl11!=null) {
                nativeGl11.acknowledge(exact,ack);
                R214NativeMenuOverlay.View v=nativeGl11.view();
                if(v.sourceSequence!=nextId+1 || v.requested!=target ||
                   v.active || v.activeRows!=0 || v.drawCount<1)
                    throw new IllegalStateException("R214 native renderer source mismatch");
                if(exactFromMouse!=null)
                    System.out.println("R215_EXACT_SOURCE_PAIRED_MOUSE_ACK_PASS id="+
                        nextId+" requested="+v.requested+" active="+v.active+
                        " activeRows="+v.activeRows+" frames="+v.drawCount);
                System.out.println("R214_REAL_GL11_MENU_TO_JNI_TO_ARRAYLIST_FEED_PASS id="+
                    nextId+" requested="+v.requested+" active="+v.active+
                    " activeRows="+v.activeRows+" frames="+v.drawCount);
            }
            if(ack.id!=nextId || ack.requested!=target || ack.active)
                throw new IllegalStateException("R213 native acknowledgement mismatch");
            requestedSprint=ack.requested;
            lastRequestId=ack.id;
            source.showNativeAck(ack);
            System.out.println("R213_REAL_JNI_NATIVE_SPRINT_ACK id="+
                ack.id+" requested="+ack.requested+" active="+ack.active+
                " generation="+ack.generation);
        } else {
            requestedSprint=target;
            lastRequestId=nextId;
            // The legacy R212 acceptance stays request-only.
            System.out.println("[R212GuiProof] request-only canonical=Sprint id="+
                               lastRequestId+" requested="+requestedSprint+
                               " active=false");
        }
    }

    private static final class ProbeScreen extends GuiScreen {
        private final R212ForgeGuiInputProof host;
        private final GuiScreen previous;
        private Thread owner;
        private GuiButton sprint;
        private int actions;
        private R213NativeSprintBridge.Ack nativeAck;
        private boolean sourcePressed;
        private boolean foregroundObserved=true;
        private boolean heldCancelledOnClose;
        private int focusHeldCancels;
        private long lastPointerClock;

        ProbeScreen(R212ForgeGuiInputProof host,GuiScreen previous) {
            this.host=host;
            this.previous=previous;
        }
        @Override public void initGui() {
            owner=Thread.currentThread();
            buttonList.clear();
            sprint=new GuiButton(212, width/2-110, height/2-18,
                                 220,24,"Sprint | request ONLY");
            if(sourceMouseMode())sprint.visible=false;
            buttonList.add(sprint);
            if(sourceMouseMode())
                buttonList.add(new GuiButton(213,width-125,
                    height-26,120,20,"Close / restore"));
            else
                buttonList.add(new GuiButton(213,width/2-110,
                    height/2+16,220,24,"Close / restore vanilla"));
        }
        private boolean owned() {
            return owner==Thread.currentThread() &&
                   mc!=null && mc.currentScreen==this;
        }
        private long nextPointerTime() {
            long now=System.nanoTime()/1000000L;
            if(now<=lastPointerClock)now=lastPointerClock+1;
            lastPointerClock=now;
            return now;
        }
        // R218: takes an actual Display.isActive sample in MANUAL mode.
        // Automated acceptance explicitly feeds false/true without claiming
        // OS-level focus transitions. Always cancel the full Java+JNI pair.
        void observeFocus(boolean foreground) {
            if(!owned())throw new IllegalStateException("R218 lost focus owner");
            if(!foreground) {
                if(sourcePressed && host.nativeGl11!=null) {
                    host.nativeGl11.cancelMouse();
                    sourcePressed=false;
                    ++focusHeldCancels;
                    if(Boolean.getBoolean("slinkywinky.r215SourceMouseManual"))
                        System.out.println(
                            "R218_MANUAL_DISPLAY_INACTIVE_HELD_SOURCE_CANCELED");
                }
                foregroundObserved=false;
            } else if(!foregroundObserved) {
                foregroundObserved=true;
                if(Boolean.getBoolean("slinkywinky.r215SourceMouseManual"))
                    System.out.println("R218_MANUAL_DISPLAY_FOREGROUND_REOBSERVED");
            }
        }
        private boolean manualFocusAdmitted() {
            if(!Boolean.getBoolean("slinkywinky.r215SourceMouseManual"))
                return true; // scripted auto test has no physical focus claim
            final boolean foreground=Display.isActive();
            observeFocus(foreground);
            return foreground && foregroundObserved;
        }
        private int rawX(int x) {return (int)((long)x*mc.displayWidth/width);}
        private int rawY(int y) {return (int)((long)y*mc.displayHeight/height);}
        @Override protected void mouseClicked(int x,int y,int button)
                throws IOException {
            if(sourceMouseMode() && host.nativeGl11!=null && button==0) {
                if(!owned())throw new IllegalStateException("R215 mouse owner lost");
                // A manual input event must be observed in the foreground;
                // a duplicate Down must NEVER replace an unfinished edge.
                if(!manualFocusAdmitted())return;
                if(sourcePressed)return;
                if(host.nativeGl11.mouseDown(mc.displayWidth,mc.displayHeight,
                    rawX(x),rawY(y),nextPointerTime())) {
                    sourcePressed=true;
                    if(Boolean.getBoolean("slinkywinky.r215SourceMouseManual"))
                        System.out.println("R218_MANUAL_GUIScreen_SOURCE_DOWN_ACCEPTED");
                    return;
                }
            }
            super.mouseClicked(x,y,button);
        }
        @Override protected void mouseReleased(int x,int y,int button) {
            if(sourceMouseMode() && sourcePressed && host.nativeGl11!=null) {
                if(!owned())throw new IllegalStateException("R215 release owner lost");
                if(!manualFocusAdmitted())return; // canceled full pair
                sourcePressed=false;
                R214NativeMenuOverlay.Request req=button==0 ?
                    host.nativeGl11.mouseUp(mc.displayWidth,mc.displayHeight,
                        rawX(x),rawY(y),nextPointerTime()) : null;
                if(button!=0)host.nativeGl11.cancelMouse();
                if(req!=null) {
                    actions++;
                    host.requestedFromOwnedScreen(this,req);
                    if(Boolean.getBoolean("slinkywinky.r215SourceMouseManual"))
                        System.out.println(
                            "R218_MANUAL_GUIScreen_SOURCE_RELEASE_JNI_ACK id="+
                            host.lastRequestId);
                }
                return;
            }
            super.mouseReleased(x,y,button);
        }
        @Override public void onGuiClosed() {
            if(host.nativeGl11!=null && sourceMouseMode()) {
                heldCancelledOnClose=sourcePressed;
                host.nativeGl11.cancelMouse();
            }
            sourcePressed=false;
            foregroundObserved=false;
            super.onGuiClosed();
        }
        boolean heldCanceledOnClose() {return heldCancelledOnClose && !sourcePressed;}
        @Override protected void actionPerformed(GuiButton button)
                throws IOException {
            if(!owned())throw new IllegalStateException("R212 lost screen owner");
            if(button==sprint && button.id==212) {
                actions++;
                host.requestedFromOwnedScreen(this,null);
            } else if(button!=null && button.id==213)
                mc.displayGuiScreen(previous);
        }
        @Override protected void keyTyped(char ch,int code)
                throws IOException {
            if(!owned())throw new IllegalStateException("R212 lost keyboard owner");
            if(code==Keyboard.KEY_ESCAPE)mc.displayGuiScreen(previous);
            else super.keyTyped(ch,code);
        }
        @Override public void drawScreen(int mouseX,int mouseY,float partial) {
            drawDefaultBackground();
            if(host.nativeGl11!=null) {
                if(!host.nativeGl11.paint(mc.displayWidth,mc.displayHeight))
                    throw new IllegalStateException("R214 actual WGL menu paint refused");
            }
            final int statusY=sourceMouseMode()?height-55:height/2-56;
            drawCenteredString(fontRendererObj,
                "R215 Minecraft-owned source mouse | NO GAME ACTIONS",
                width/2,statusY,0xEEEEEE);
            drawCenteredString(fontRendererObj,
                nativeAck==null ? "No acknowledged native state yet" :
                "PR2 JNI ACK #"+nativeAck.id+
                    " Sprint requested="+nativeAck.requested+
                    " active="+nativeAck.active+" (no world)",
                width/2,statusY+16,0xAAAAAA);
            super.drawScreen(mouseX,mouseY,partial);
        }
        void showNativeAck(R213NativeSprintBridge.Ack ack) {
            if(!owned() || sprint==null || ack==null || ack.id!=actions ||
               !"Sprint".equals(ack.module))
                throw new IllegalStateException("R213 GUI cannot display unowned ack");
            nativeAck=ack;
            sprint.displayString="Sprint | requested "+
                (ack.requested?"ON":"OFF")+" | active "+
                (ack.active?"ON":"OFF");
        }
        boolean showsNativeAck(long id,boolean requested,boolean active) {
            return owned() && nativeAck!=null && nativeAck.id==id &&
                nativeAck.requested==requested && nativeAck.active==active &&
                sprint.displayString.equals("Sprint | requested "+
                    (requested?"ON":"OFF")+" | active "+
                    (active?"ON":"OFF"));
        }
        @Override public boolean doesGuiPauseGame() {return true;}
        int actionCount(){return actions;}
        void disposableInvokeVanillaMouseClicked() {
            if(!owned() || sprint==null)
                throw new IllegalStateException("R212 missing current GUI");
            try {
                mouseClicked(sprint.xPosition+sprint.width/2,
                             sprint.yPosition+sprint.height/2,0);
            } catch(IOException e) {throw new IllegalStateException(e);}
        }
        void disposableInvokePaintedNativeToggle() {
            if(!owned() || host.nativeGl11==null || !sourceMouseMode())
                throw new IllegalStateException("R215 painted source test absent");
            int[] px=host.nativeGl11.fixtureSourceTogglePoint(
                mc.displayWidth,mc.displayHeight);
            int sx=(int)(((long)px[0]*width+mc.displayWidth/2)/mc.displayWidth);
            int sy=(int)(((long)px[1]*height+mc.displayHeight/2)/mc.displayHeight);
            try {
                if(actions==0) {
                    // Orphan release and non-target down may not request.
                    mouseReleased(sx,sy,0);
                    mouseClicked(0,0,0);
                    mouseReleased(sx,sy,0);
                    if(actions!=0 || host.lastRequestId!=0)
                        throw new IllegalStateException("R215 orphan/non-target accepted");
                    // Wrong release location cancels a genuine held press.
                    mouseClicked(sx,sy,0);
                    mouseReleased(0,0,0);
                    if(actions!=0 || host.lastRequestId!=0)
                        throw new IllegalStateException("R215 mismatched release accepted");
                    System.out.println("R215_SOURCE_MOUSE_NEGATIVE_EDGES_REFUSED_PASS");
                    // R218: this is a *scripted* focus notification, not an
                    // observed OS transition or injected hardware event.
                    // A native held gesture must die with Java's held flag.
                    mouseClicked(sx,sy,0);
                    if(!sourcePressed)
                        throw new IllegalStateException("R218 held press missing");
                    mouseClicked(sx,sy,0); // duplicate Down cannot rearm
                    if(!sourcePressed)
                        throw new IllegalStateException("R218 duplicate Down changed hold");
                    observeFocus(false);
                    if(sourcePressed || focusHeldCancels!=1)
                        throw new IllegalStateException("R218 focus loss not canceled");
                    observeFocus(true);
                    mouseReleased(sx,sy,0); // orphan Up after restoration
                    if(actions!=0 || host.lastRequestId!=0)
                        throw new IllegalStateException("R218 stale release requested");
                    System.out.println("R218_FOCUS_LOSS_STALE_RELEASE_REFUSED_PASS");
                }
                mouseClicked(sx,sy,0);
                mouseReleased(sx,sy,0);
                if(!showsNativeAck(actions,host.requestedSprint,false))
                    throw new IllegalStateException("R215 real source toggle not acknowledged");
            } catch(IOException e) {throw new IllegalStateException(e);}
        }
        void disposableHoldSourceBeforeEscape() {
            if(!owned() || host.nativeGl11==null || !sourceMouseMode())
                throw new IllegalStateException("R218 escape cancel requires source");
            int[] px=host.nativeGl11.fixtureSourceTogglePoint(
                mc.displayWidth,mc.displayHeight);
            int sx=(int)(((long)px[0]*width+mc.displayWidth/2)/mc.displayWidth);
            int sy=(int)(((long)px[1]*height+mc.displayHeight/2)/mc.displayHeight);
            final int before=actions;
            try {mouseClicked(sx,sy,0);}
            catch(IOException e) {throw new IllegalStateException(e);}
            if(!sourcePressed || actions!=before)
                throw new IllegalStateException("R218 expected held source gesture");
        }
        void disposableInvokeVanillaEscape() {
            if(!owned())throw new IllegalStateException("R212 missing GUI");
            try {keyTyped((char)0,Keyboard.KEY_ESCAPE);}
            catch(IOException e) {throw new IllegalStateException(e);}
        }
    }
}
