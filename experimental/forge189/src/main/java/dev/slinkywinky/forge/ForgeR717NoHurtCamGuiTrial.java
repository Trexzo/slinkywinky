package dev.slinkywinky.forge;

import dev.slinkywinky.NoHurtCamFieldActions;
import dev.slinkywinky.NoHurtCamRenderLease;
import dev.slinkywinky.R717NoHurtCamGuiAdmission;
import java.io.File;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

/**
 * R717-R725: deliberately finite, operator-initiated No Hurt Cam field
 * action at the REAL Forge RenderTick.START/END callback boundary.
 *
 * F6 opens a real Minecraft GuiScreen, then a genuine in-world click
 * may admit one eight-frame original Forge player field transaction.
 * Restores maxHurtTime after the eighth vanilla camera render, on
 * invalid source transition, on lost frame, or on renderer exception.
 *
 * Exclusive: fresh named child JVM TEMP, R717Offline dummy identity,
 * environment consent, system-property opt in, actual local world and
 * GUI action. No automatic world launch. No native manager registration,
 * no default toggle, packet writes or original-client parity claim.
 */
public final class ForgeR717NoHurtCamGuiTrial {
    public static final String PROPERTY="slinkywinky.r717NoHurtCamGuiTrial";
    private static final String ENV="SLINKYWINKY_R717_NO_HURT_GUI";
    // R733: CI-only integrated-world acceptance. Never enabled by normal
    // Forge launch or a regular manual F6 trial.
    private static final boolean R733_CI=
        Boolean.getBoolean("slinkywinky.r733NoHurtCamCi");
    // R738: separate CI-only X11 delivered hotkey and mouse-button path.
    // These are synthetic OS input events, not physical user input.
    private static final boolean R738_OS_INPUT_CI=
        Boolean.getBoolean("slinkywinky.r738NoHurtCamOsInputCi");
    private final Minecraft mc;
    private final Thread owner=Thread.currentThread();
    private final KeyBinding key=new KeyBinding(
        "R717 LOCAL No Hurt Cam | bounded GUI",Keyboard.KEY_F6,
        "SlinkyWinky local trials");
    private final R717NoHurtCamGuiAdmission gate=
        new R717NoHurtCamGuiAdmission();
    private final NoHurtCamRenderLease lease=
        new NoHurtCamRenderLease(R717NoHurtCamGuiAdmission.FRAME_LIMIT);
    private Object lastWorld,lastPlayer,lastInput;
    private long epoch;
    private boolean frameOpen,finished,registeredFirst,restoreVerified;
    private int originalMax,restored,verifiedEnds,ciMenuTicks;
    private boolean ciWorldRequested,ciGuiSubmitted,ciOsReadyLogged;
    private int ciWorldTicks,r738GuiPendingTicks,r801NotReadyTicks;
    private int r895PollingTicks;
    private boolean r895SawRawF6;
    private int r958RenderInputFrames;
    private int r1013OsHotkeyTicks;
    // R990: only CI may temporarily release Minecraft 1.8.9's own
    // F6 Twitch streaming key; its GuiStreamUnavailable steals focus.
    private int r990VanillaStreamOriginal=Keyboard.KEY_NONE;
    private boolean r990VanillaStreamLeased;
    // R799: exact stage of the first real client field failure. Never
    // manufacture a successful render receipt from an unverified phase.
    private String r799Stage="NOT_ARMED";
    private int r799StartCount,r799EndCount;
    private ForgeNoHurtCamFieldPort framePort;
    private NoHurtCamFieldActions.Port cleanupPort;

    public ForgeR717NoHurtCamGuiTrial(Minecraft client) {
        if(!Boolean.getBoolean(PROPERTY) || client==null ||
           client.mcDataDir==null || client.getSession()==null ||
           !"R717Offline".equals(client.getSession().getUsername()) ||
           !"1".equals(System.getenv(ENV)) ||
           (R733_CI && R738_OS_INPUT_CI) ||
           ((R733_CI || R738_OS_INPUT_CI) &&
            !"true".equals(System.getenv("GITHUB_ACTIONS"))))
            throw new IllegalStateException("R717 distinct TEMP/gui consent absent");
        try{
            final File home=client.mcDataDir.getCanonicalFile();
            final File temp=new File(System.getProperty("java.io.tmpdir"))
                .getCanonicalFile();
            if(!temp.equals(home.getParentFile()) ||
               !home.getName().matches(
                 "slinkywinky-r717-independent-forge-[A-Za-z0-9._-]+"))
                throw new IllegalStateException(
                    "R717 requires named fresh TEMP child gameDir");
        }catch(IOException invalid){
            throw new IllegalStateException(
                "R717 invalid TEMP gameDir",invalid);
        }
        mc=client;
        // R801: the isolated virtual X11 display may not have focus until
        // the CI driver acquires the window. A lost-focus pause can deadlock
        // a driver that waits for the gameplay-ready marker. This one
        // setting is changed ONLY for the separately consented CI trials,
        // never for an ordinary client or the manual F6 profile.
        if(R733_CI || R738_OS_INPUT_CI) {
            mc.gameSettings.pauseOnLostFocus=false;
            System.out.println(
                "R801_NO_HURT_GUI_CI_LOST_FOCUS_PAUSE_DISABLED "+
                "ciOnly=1 gameFieldWrites=0");
        }
        if(R738_OS_INPUT_CI) {
            // R990: Minecraft 1.8.9 binds F6 to legacy Twitch start/stop.
            // That vanilla route opened GuiStreamUnavailable in R985 CI.
            // This precise dummy-world CI owns a *temporary in-memory*
            // lease; we do not call GameSettings.saveOptions.
            final KeyBinding vanilla=mc.gameSettings.keyBindStreamStartStop;
            if(vanilla==null || vanilla.getKeyCode()!=Keyboard.KEY_F6)
                throw new IllegalStateException(
                    "R990 expected stock Minecraft 1.8.9 Twitch F6");
            r990VanillaStreamOriginal=vanilla.getKeyCode();
            vanilla.setKeyCode(Keyboard.KEY_NONE);
            KeyBinding.resetKeyBindingArrayAndHash();
            if(vanilla.getKeyCode()!=Keyboard.KEY_NONE)
                throw new IllegalStateException(
                    "R990 vanilla Twitch F6 lease not established");
            r990VanillaStreamLeased=true;
            System.out.println(
                "R990_REAL_FORGE_VANILLA_STREAM_F6_RELEASED "+
                "originalF6="+r990VanillaStreamOriginal+
                " temporarilyDisabled=1 "+
                " nativeModuleKeyUnchanged=1 settingsSaved=0");
        }
        ClientRegistry.registerKeyBinding(key);
        if(R738_OS_INPUT_CI && key.getKeyCode()!=Keyboard.KEY_F6)
            throw new IllegalStateException(
                "R1013 native trial F6 binding changed during registration");
        System.out.println(
            "R717_NO_HURT_CAM_REAL_FORGE_GUI_TEMP_GATE_PASS "+
            "manualF6=1 nativeRegistered=0 originalRenderer=UNVERIFIED");
    }

    private void restoreR990VanillaStreamF6(){
        if(!r990VanillaStreamLeased)return;
        ownerOnly();
        final KeyBinding vanilla=mc.gameSettings.keyBindStreamStartStop;
        if(key.getKeyCode()!=Keyboard.KEY_F6)
            throw new IllegalStateException(
                "R1013 foreign No Hurt Cam F6 writer detected");
        if(vanilla==null || vanilla.getKeyCode()!=Keyboard.KEY_NONE)
            throw new IllegalStateException(
                "R990 foreign vanilla streaming-key writer detected");
        vanilla.setKeyCode(r990VanillaStreamOriginal);
        KeyBinding.resetKeyBindingArrayAndHash();
        if(vanilla.getKeyCode()!=r990VanillaStreamOriginal)
            throw new IllegalStateException(
                "R990 original streaming key not restored");
        r990VanillaStreamLeased=false;
        System.out.println(
            "R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED "+
            "restoredF6="+vanilla.getKeyCode()+
            " nativeModuleKeyUnchanged=1 settingsSaved=0");
    }
    private void ownerOnly(){
        if(Thread.currentThread()!=owner ||
           !mc.isCallingFromMinecraftThread())
            throw new IllegalStateException("R717 wrong Minecraft owner thread");
    }
    private boolean worldReady(){
        return mc.isSingleplayer() && mc.theWorld!=null &&
            mc.theWorld.isRemote && mc.thePlayer!=null &&
            mc.thePlayer.movementInput!=null;
    }
    private void updateSource(){
        Object world=mc.theWorld,player=mc.thePlayer;
        Object movement=player==null?null:mc.thePlayer.movementInput;
        if(world!=lastWorld || player!=lastPlayer || movement!=lastInput){
            lastWorld=world;lastPlayer=player;lastInput=movement;
            ++epoch;
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event){
        if(finished || event.phase!=TickEvent.Phase.END)return;
        ownerOnly();
        // R733 only: CI creates a genuine integrated Minecraft 1.8.9
        // world using the same game path as the established R381 test.
        // No world automation is compiled into the user-facing manual
        // F6 path because this property is false by default.
        if((R733_CI || R738_OS_INPUT_CI) &&
           !ciWorldRequested && mc.theWorld==null &&
           mc.currentScreen instanceof GuiMainMenu &&
           ++ciMenuTicks>=30) {
            ciWorldRequested=true;
            if(R733_CI)
                System.out.println("R733_REAL_FORGE_GUI_CI_LOCAL_WORLD_REQUESTED");
            else
                System.out.println("R738_REAL_FORGE_GUI_CI_LOCAL_WORLD_REQUESTED");
            mc.launchIntegratedServer(
                R733_CI?"R733-local-only":"R738-local-only",
                "No Hurt Cam eight-frame local source trial",
                new WorldSettings(733L,WorldSettings.GameType.CREATIVE,
                    false,false,WorldType.FLAT));
            return;
        }
        if(gate.armed() && (!worldReady() ||
           mc.theWorld!=lastWorld || mc.thePlayer!=lastPlayer ||
           mc.thePlayer.movementInput!=lastInput ||
           mc.currentScreen!=null)) {
            fail(new IllegalStateException(
                "R723 No Hurt Cam game source changed or GUI opened"));
            return;
        }
        if(!gate.armed()) {
            updateSource();
            if(R738_OS_INPUT_CI && ciWorldRequested && !ciOsReadyLogged &&
               ++r801NotReadyTicks>1200) {
                fail(new IllegalStateException(
                    "R801 virtual-X11 gameplay did not become ready; "+
                    "world="+(mc.theWorld!=null?1:0)+
                    " player="+(mc.thePlayer!=null?1:0)+
                    " focused="+(mc.inGameHasFocus?1:0)+
                    " screen="+(mc.currentScreen==null?"null":
                        mc.currentScreen.getClass().getSimpleName())));
                return;
            }
            // R741 CI OS-click must reach vanilla GuiScreen.actionPerformed.
            // A dismissed/stuck GUI must never be treated as acceptance.
            if(R738_OS_INPUT_CI && ciGuiSubmitted) {
                if(mc.currentScreen instanceof ForgeR717NoHurtCamGuiScreen &&
                   ++r738GuiPendingTicks<=400)return;
                fail(new IllegalStateException(
                    "R741 X11 GUI click timed out or screen was dismissed"));
                return;
            }
            if(R738_OS_INPUT_CI && mc.currentScreen!=null &&
               "GuiStreamUnavailable".equals(
                   mc.currentScreen.getClass().getSimpleName())) {
                fail(new IllegalStateException(
                    "R990 unexpected vanilla Twitch F6 consumed OS input"));
                return;
            }
            if(!worldReady() || mc.currentScreen!=null)return;
            if(R738_OS_INPUT_CI && ciWorldRequested &&
               !ciOsReadyLogged && ++ciWorldTicks>=40) {
                ciOsReadyLogged=true;
                System.out.println(
                    "R738_REAL_FORGE_OS_INPUT_READY "+
                    "game=integratedWorld gui=null frames=8");
                return;
            }
            if(R733_CI && ciWorldRequested && !ciGuiSubmitted) {
                ciGuiSubmitted=true;
                final ForgeR717NoHurtCamGuiScreen screen=
                    new ForgeR717NoHurtCamGuiScreen(
                        this,mc,lastWorld,lastPlayer,lastInput,epoch);
                mc.displayGuiScreen(screen);
                // This is a SIMULATED button activation on the actual
                // Minecraft GUI, not an operator's physical mouse click.
                // CI must never claim manual UI parity from this receipt.
                screen.r733CiSimulatedClick();
                System.out.println(
                    "R733_REAL_FORGE_GUI_CI_SIMULATED_CLICK_SUBMITTED "+
                    "manualClickVerified=0 realGuiScreen=1");
                return;
            }
            // R895 CI-only: distinguish X11/LWJGL raw F6 never arriving
            // from a game KeyBinding event swallowed before Forge tick.
            // These are observations only; never synthesize onTick,
            // call actionPerformed, or claim physical keyboard parity.
            if(R738_OS_INPUT_CI && ciOsReadyLogged && !ciGuiSubmitted) {
                if(++r1013OsHotkeyTicks>1600) {
                    fail(new IllegalStateException(
                        "R1013 real OS F6 never reached custom Forge keybinding"));
                    return;
                }
                ++r895PollingTicks;
                final boolean rawF6=Keyboard.isCreated() &&
                    Keyboard.isKeyDown(Keyboard.KEY_F6);
                if(rawF6 && !r895SawRawF6) {
                    r895SawRawF6=true;
                    System.out.println(
                        "R895_REAL_MINECRAFT_LWJGL_F6_RAW_OBSERVED "+
                        "focus="+(mc.inGameHasFocus?1:0)+
                        " keybindingAdmissionPending=1 "+
                        " physicalKeyVerified=0");
                }
                if(r895PollingTicks==40) {
                    System.out.println(
                        "R895_REAL_MINECRAFT_X11_INPUT_DIAGNOSTIC "+
                        "focus="+(mc.inGameHasFocus?1:0)+
                        " keyboardCreated="+(Keyboard.isCreated()?1:0)+
                        " rawF6Seen="+(r895SawRawF6?1:0)+
                        " gui="+(mc.currentScreen==null?"null":
                          mc.currentScreen.getClass().getSimpleName()));
                }
            }
            if(key.isPressed()) {
                if(R738_OS_INPUT_CI) {
                    if(!ciOsReadyLogged || ciGuiSubmitted)
                        throw new IllegalStateException(
                            "R738 F6 input outside accepted CI window");
                    ciGuiSubmitted=true;
                    System.out.println(
                        "R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED "+
                        "source=LWJGL_Keyboard physicalKeyVerified=0");
                }
                mc.displayGuiScreen(new ForgeR717NoHurtCamGuiScreen(
                    this,mc,lastWorld,lastPlayer,lastInput,epoch));
                System.out.println(
                    "R718_REAL_FORGE_GUI_OPENED noFieldWrites=1");
            }
        }
    }

    /** Called ONLY by the real GuiScreen.actionPerformed identity. */
    void armFromRealGui(ForgeR717NoHurtCamGuiScreen menu,
            net.minecraft.client.gui.GuiButton button,
            Object world,Object player,Object input,long generation){
        ownerOnly();
        if(finished || menu==null || button==null ||
           generation!=epoch ||
           button.id!=717 || !button.visible || !button.enabled ||
           !worldReady() || mc.theWorld!=world ||
           mc.thePlayer!=player || mc.thePlayer.movementInput!=input ||
           !gate.arm(menu,mc.currentScreen,world,player,input,generation,
                     true,mc.isSingleplayer(),true)) {
            throw new IllegalStateException(
                "R718 exact GUI source action admission refused");
        }
        r799Stage="GUI_ACCEPTED";
        System.out.println(
            "R718_REAL_FORGE_NO_HURT_CAM_GUI_CLICK_ACK "+
            "epoch="+epoch+" maxFrames=8 fieldWrites=0");
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event){
        // R958: separate actual Forge render-phase keyboard diagnostics.
        // This is observation of the real LWJGL key/focus status only.
        // It neither invokes KeyBinding.onTick nor arms the GUI/field.
        if(R738_OS_INPUT_CI && !finished && !gate.armed() &&
           ciOsReadyLogged && !ciGuiSubmitted &&
           event.phase==TickEvent.Phase.END &&
           ++r958RenderInputFrames<=160 &&
           r958RenderInputFrames%40==0) {
            System.out.println(
                "R958_REAL_FORGE_RENDER_INPUT_DIAGNOSTIC "+
                "renderFrames="+r958RenderInputFrames+
                " focus="+(mc.inGameHasFocus?1:0)+
                " keyboardCreated="+(Keyboard.isCreated()?1:0)+
                " rawF6="+(Keyboard.isCreated() &&
                  Keyboard.isKeyDown(Keyboard.KEY_F6)?1:0)+
                " world="+(mc.theWorld!=null?1:0)+
                " gui="+(mc.currentScreen==null?"null":
                         mc.currentScreen.getClass().getSimpleName())+
                " physicalKeyVerified=0 originalRenderer=UNVERIFIED");
        }
        if(finished || !gate.armed())return;
        ownerOnly();
        try{
            if(event.phase==TickEvent.Phase.START){
                r799Stage="BEFORE_START_GATE";
                ++r799StartCount;
                if(frameOpen)
                    throw new IllegalStateException("R722 missing render END");
                if(!worldReady() || mc.currentScreen!=null ||
                   !gate.start(mc.theWorld,mc.thePlayer,
                       mc.thePlayer.movementInput,epoch,true,true,true))
                    throw new IllegalStateException(
                        "R722 wrong pre-camera owner or source");
                r799Stage="BEFORE_LIVE_FIELD_PORT";
                final ForgeNoHurtCamFieldPort live=
                    new ForgeNoHurtCamFieldPort(mc);
                r799Stage="BEFORE_READ_ORIGINAL_FIELD";
                final int current=live.readMaxHurtTime();
                if(!registeredFirst) {
                    if(current==NoHurtCamFieldActions.SENTINEL)
                        throw new IllegalStateException(
                            "R721 another render field already owns MAX");
                    originalMax=current;
                    registeredFirst=true;
                }else if(current!=NoHurtCamFieldActions.SENTINEL) {
                    throw new IllegalStateException(
                        "R722 unexpected external render-field writer");
                }
                r799Stage="BEFORE_MAX_FIELD_APPLY";
                // Cache old-player cleanup BEFORE attempting the MAX write.
                final NoHurtCamFieldActions.Port old=live.restorationOnly();
                if(!lease.start(live,old,epoch,true,true) ||
                   live.readMaxHurtTime()!=NoHurtCamFieldActions.SENTINEL)
                    throw new IllegalStateException(
                        "R721 MAX sentinel was not applied at render START");
                framePort=live;
                cleanupPort=old;
                frameOpen=true;
                r799Stage="MAX_APPLIED_WAIT_FOR_RENDER_END";
                if(R733_CI || R738_OS_INPUT_CI)
                    System.out.println(
                        "R799_REAL_FORGE_RENDER_START_SENTINEL "+ 
                        "frame="+r799StartCount+
                        " observedBefore="+current+
                        " after="+live.readMaxHurtTime()+
                        " originalRenderer=UNVERIFIED");
                return;
            }
            if(event.phase!=TickEvent.Phase.END || !frameOpen)return;
            ++r799EndCount;
            r799Stage="END_BEFORE_SENTINEL_READ";
            if(framePort==null ||
               framePort.readMaxHurtTime()!=NoHurtCamFieldActions.SENTINEL)
                throw new IllegalStateException(
                    "R722 render END did not observe original MAX field");
            r799Stage="END_BEFORE_LEASE_CONFIRM";
            if(!lease.end(true))
                throw new IllegalStateException(
                    "R722 old-player restoration lease rejected END");
            ++verifiedEnds;
            boolean finalFrame=lease.closed();
            if(finalFrame){
                if(cleanupPort==null || lease.hasPendingRestore() ||
                   cleanupPort.readMaxHurtTime()!=originalMax)
                    throw new IllegalStateException(
                        "R724 old player original maxHurtTime not restored");
                restored=cleanupPort.readMaxHurtTime();
                restoreVerified=true;
            }
            r799Stage="END_BEFORE_GUI_ADMISSION_CONFIRM";
            if(!gate.end(mc.theWorld,mc.thePlayer,
                    mc.thePlayer.movementInput,epoch,true,true,
                    mc.currentScreen==null,true))
                throw new IllegalStateException(
                    "R722 Forge START/END gate denied a render pair");
            frameOpen=false;framePort=null;
            r799Stage="END_CONFIRMED";
            if(R733_CI || R738_OS_INPUT_CI)
                System.out.println(
                    "R799_REAL_FORGE_RENDER_END_CONFIRMED "+ 
                    "frame="+verifiedEnds+" originalRenderer=UNVERIFIED");
            if(finalFrame){
                if(!gate.completed() ||
                   verifiedEnds!=R717NoHurtCamGuiAdmission.FRAME_LIMIT ||
                   gate.starts()!=gate.ends() || !restoreVerified)
                    throw new IllegalStateException(
                        "R724 forged original renderer restoration receipt");
                finished=true;
                if(R738_OS_INPUT_CI)restoreR990VanillaStreamF6();
                System.out.println(
                    "R724_REAL_FORGE_GUI_NO_HURT_CAM_EIGHT_FRAME_PASS "+
                    "frames=8 nativeRegistered=0 source=FML_RenderTick "+
                    "restoredValue="+restored+
                    " originalRenderer=UNVERIFIED");
                if(R733_CI || R738_OS_INPUT_CI) {
                    if(R733_CI)
                        System.out.println(
                            "R733_REAL_FORGE_GUI_EIGHT_RENDER_FRAMES_CI_PASS "+
                            "frames="+verifiedEnds+" originalMax="+originalMax+
                            " restoredMax="+restored+
                            " simulatedGuiClick=1 physicalClickVerified=0 "+
                            "originalRenderer=UNVERIFIED");
                    if(R738_OS_INPUT_CI)
                        System.out.println(
                            "R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS "+
                            "frames="+verifiedEnds+" originalMax="+originalMax+
                            " restoredMax="+restored+
                            " x11Keyboard=1 x11Mouse=1 physicalClickVerified=0 "+
                            "originalRenderer=UNVERIFIED");
                    mc.shutdown();
                }
            }
        }catch(RuntimeException | LinkageError failure){
            fail(failure);
        }
    }

    private void fail(Throwable error){
        finished=true;
        if(!gate.closed())gate.abort();
        boolean clean=false;
        try{
            lease.close();
            clean=!lease.hasPendingRestore();
        }catch(RuntimeException | Error cleanup){
            error.addSuppressed(cleanup);
        }
        if(R738_OS_INPUT_CI) {
            try {
                restoreR990VanillaStreamF6();
            } catch(RuntimeException | Error restorationFailure) {
                error.addSuppressed(restorationFailure);
                clean=false;
            }
        }
        if(R733_CI || R738_OS_INPUT_CI) {
            System.err.println("R799_REAL_FORGE_RENDER_FAILURE_DETAIL "+ 
                "stage="+r799Stage+
                " startEvents="+r799StartCount+
                " endEvents="+r799EndCount+
                " frameOpen="+(frameOpen?1:0)+
                " exception="+error.getClass().getName()+
                " detail="+String.valueOf(error.getMessage()));
            error.printStackTrace(System.err);
        }
        System.err.println(
            "R723_REAL_FORGE_GUI_NO_HURT_CAM_FAIL "+
            "oldFieldRestoreConfirmed="+(clean?1:0)+
            " frameStarts="+gate.starts()+" frameEnds="+gate.ends()+
            " cause="+error.getClass().getSimpleName());
        if(R733_CI || R738_OS_INPUT_CI) {
            System.err.println(
                R733_CI?"R733_REAL_FORGE_GUI_CI_ABORT noAcceptanceReceipt=1":
                "R738_REAL_FORGE_X11_GUI_CI_ABORT noAcceptanceReceipt=1");
            mc.shutdown();
        }
        if(!clean)
            throw new IllegalStateException(
                "R723 old No Hurt Cam field restoration uncertain",error);
    }
}
