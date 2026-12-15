package dev.slinkywinky.forge;

import dev.slinkywinky.R536NoHitDelayNative;
import dev.slinkywinky.R537ClickCooldownLease;
import dev.slinkywinky.R539UnifiedLocalProfile;
import dev.slinkywinky.R546ThreeNativeProfile;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * R537: optional in-world Java8 native C++ No Hit Delay mode 0
 * proposal -> exact Minecraft.leftClickCounter field action.
 *
 * Only actual Forge MouseInputEvent (real left-click down) can
 * trigger evaluation; no input is injected, consumed or replayed.
 * This is an isolated source experiment, NOT original-game parity.
 */
public final class ForgeR537NoHitDelayTrial {
    private static final String PROPERTY="slinkywinky.r537NoHitDelayTrial";
    private static final boolean R538_NATIVE_GUI=
        Boolean.getBoolean("slinkywinky.r538NoHitDelayGui");
    private static final String CONSENT="SLINKYWINKY_R537_LOCAL_ACTIONS";

    private static volatile ForgeR537NoHitDelayTrial r556Shared;
    private final boolean r556Combined;
    private final Minecraft mc;
    private final Thread owner=Thread.currentThread();
    private final KeyBinding toggle=new KeyBinding(
        "R537 LOCAL No Hit Delay native toggle",
        Keyboard.KEY_F9,"SlinkyWinky local trials");

    private R536NoHitDelayNative nativeOwner;
    private R537ClickCooldownLease lease;
    private Object world,player;
    private long generation,sourceSequence;
    private int sourcePresses,exactClears,deniedClicks;
    private boolean closed;

    ForgeR537NoHitDelayTrial(Minecraft game) {
        if(!Boolean.getBoolean(PROPERTY) || game==null ||
           game.mcDataDir==null || game.getSession()==null)
            throw new IllegalStateException(
                "R537 native click source consent absent");
        final File home=game.mcDataDir;
        final String username=game.getSession().getUsername();
        final boolean unified=
            R539UnifiedLocalProfile.current(username,home);
        final boolean legacy=
            "R537Offline".equals(username) &&
            "1".equals(System.getenv(CONSENT));
        if(!legacy && !unified)
            throw new IllegalStateException(
                "R537 single-module or R539 shared source consent absent");
        if(legacy) {
            try {
                File temp=new File(System.getProperty("java.io.tmpdir"))
                    .getCanonicalFile();
                String approved=temp.getPath()+File.separator+
                    "slinkywinky-r537-independent-forge-";
                if(!home.getCanonicalPath().startsWith(approved))
                    throw new IllegalStateException(
                        "R537 user game profile may not receive click writes");
            }catch(java.io.IOException wrong) {
                throw new IllegalStateException(
                    "R537 isolated gameDir identity unavailable",wrong);
            }
        }
        mc=game;
        r556Combined=Boolean.getBoolean(R546ThreeNativeProfile.PROPERTY);
        if(r556Combined) {
            if(!R546ThreeNativeProfile.current(username,home) ||
               r556Shared!=null)
                throw new IllegalStateException(
                    "R556 independent native Hit source unavailable");
            r556Shared=this;
        }
        ClientRegistry.registerKeyBinding(toggle);
        FMLCommonHandler.instance().bus().register(this);
        System.out.println(
            "R537_NO_HIT_DELAY_REAL_FORGE_MOUSE_SOURCE_READY "+
            "nativeOwner=R536 mode=0 defaultEnabled=0 "+
            "syntheticMouse=0 physicalInput=notProven"+
            " unifiedR539="+(unified?1:0));
    }

    private void checkOwner() {
        if(closed || Thread.currentThread()!=owner ||
           !mc.isCallingFromMinecraftThread())
            throw new IllegalStateException(
                "R537 closed or foreign source Minecraft owner");
    }
    private void retire() {
        if(closed)return;
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R537 foreign owner cleanup");
        if(lease!=null)lease.close();
        if(nativeOwner!=null)nativeOwner.close();
        lease=null;nativeOwner=null;world=player=null;
        if(r556Shared==this)r556Shared=null;
        closed=true;
        System.out.println(
            "R537_NO_HIT_DELAY_NATIVE_SOURCE_RETIRED "+
            "mousePresses="+sourcePresses+
            " exactClears="+exactClears+
            " denied="+deniedClicks);
    }
    /** Only return a current, independently owned native Hit source. */
    static ForgeR537NoHitDelayTrial r556SharedOwner(
            Minecraft game,Object sourceWorld,Object sourcePlayer,
            long sourceGeneration) {
        final ForgeR537NoHitDelayTrial found=r556Shared;
        if(found==null)return null;
        found.checkOwner();
        if(!found.r556Combined || found.mc!=game ||
           found.nativeOwner==null || found.lease==null ||
           found.world!=sourceWorld || found.player!=sourcePlayer ||
           found.generation!=sourceGeneration ||
           game.currentScreen!=null || !game.isSingleplayer())
            return null;
        return found;
    }

    /** R557 one combined original GuiScreen, independent Hit JNI owner. */
    R536NoHitDelayNative.State r556NativeMenuState(
            ForgeR556CombinedNativeMenu sourceScreen,
            Object sourceWorld,Object sourcePlayer,Object sourceGame,
            long sourceGeneration) {
        checkOwner();
        if(!r556Combined || nativeOwner==null || world==null ||
           sourceScreen==null || mc.currentScreen!=sourceScreen ||
           sourceWorld!=world || sourcePlayer!=player ||
           sourceGame!=mc || sourceGeneration!=generation ||
           mc.theWorld!=world || mc.thePlayer!=player ||
           !mc.isSingleplayer())
            throw new IllegalStateException("R557 foreign native Hit menu owner");
        final R536NoHitDelayNative.State state=nativeOwner.state();
        if(state.generation!=0 && state.generation!=generation)
            throw new IllegalStateException("R557 stale native Hit world epoch");
        return state;
    }

    void r556RequestFromMenu(ForgeR556CombinedNativeMenu screen,
            dev.slinkywinky.R538NoHitGuiRequestGate gate,
            Object sourceWorld,Object sourcePlayer,Object sourceGame,
            long sourceGeneration) {
        checkOwner();
        if(!r556Combined || gate==null)
            throw new IllegalStateException("R557 unapproved native Hit request");
        final R536NoHitDelayNative.State before=
            r556NativeMenuState(screen,sourceWorld,sourcePlayer,
                sourceGame,sourceGeneration);
        if(!gate.begin(screen,mc.currentScreen,world,player,mc,
                generation,mc.isCallingFromMinecraftThread(),
                mc.isSingleplayer(),before.requested,before.active,
                before.generation))
            throw new IllegalStateException(
                "R557 native Hit GuiScreen source rejected");
        final R536NoHitDelayNative.State after=
            nativeOwner.request(!before.requested);
        if(!gate.acknowledge(after.requested,after.active,
                             after.generation))
            throw new IllegalStateException(
                "R557 independent native Hit ACK missing");
        System.out.println(
            "R538_REAL_MINECRAFT_GUISCREEN_NO_HIT_NATIVE_ACK "+
            "generation="+generation+
            " nativeGeneration="+after.generation+
            " requested="+(after.requested?1:0)+
            " active="+(after.active?1:0)+
            " clicks="+gate.acknowledgedClicks()+
            " source=vanilla_gui_actionPerformed");
        System.out.println("R557_THREE_NATIVE_ROW_ACK module=NoHitDelay"+
            " generation="+generation+
            " requested="+(after.requested?1:0));
    }

    /** R538 genuine original GuiScreen selected this existing JNI owner. */
    R536NoHitDelayNative.State r538NativeGuiState(
            Object sourceWorld,Object sourcePlayer,Object sourceGame,
            long sourceGeneration) {
        checkOwner();
        if(!R538_NATIVE_GUI || nativeOwner==null || world==null ||
           sourceWorld!=world || sourcePlayer!=player ||
           sourceGame!=mc || sourceGeneration!=generation ||
           mc.currentScreen==null || mc.theWorld!=world ||
           mc.thePlayer!=player || !mc.isSingleplayer())
            throw new IllegalStateException(
                "R538 stale native No Hit Delay GUI world owner");
        return nativeOwner.state();
    }

    void r538RequestFromGui(ForgeR538NoHitDelayScreen screen,
            dev.slinkywinky.R538NoHitGuiRequestGate gate,
            Object sourceWorld,Object sourcePlayer,Object sourceGame,
            long sourceGeneration) {
        checkOwner();
        if(!R538_NATIVE_GUI || screen==null || gate==null ||
           mc.currentScreen!=screen)
            throw new IllegalStateException(
                "R538 unowned or disabled native GUI request");
        final R536NoHitDelayNative.State before=
            r538NativeGuiState(sourceWorld,sourcePlayer,sourceGame,
                sourceGeneration);
        if(!gate.begin(screen,mc.currentScreen,world,player,mc,
                generation,mc.isCallingFromMinecraftThread(),
                mc.isSingleplayer(),before.requested,before.active,
                before.generation))
            throw new IllegalStateException(
                "R538 original GuiScreen event untrusted");
        final R536NoHitDelayNative.State after=
            nativeOwner.request(!before.requested);
        if(!gate.acknowledge(after.requested,after.active,
                             after.generation))
            throw new IllegalStateException(
                "R538 first-party native No Hit Delay GUI ACK missing");
        System.out.println(
            "R538_REAL_MINECRAFT_GUISCREEN_NO_HIT_NATIVE_ACK "+
            "generation="+generation+
            " nativeGeneration="+after.generation+
            " requested="+(after.requested?1:0)+
            " active="+(after.active?1:0)+
            " clicks="+gate.acknowledgedClicks()+
            " source=vanilla_gui_actionPerformed");
    }

    void r538AbortOnClientThread() {
        checkOwner();
        retire();
    }

    private void openOwner() {
        checkOwner();
        if(nativeOwner!=null)return;
        nativeOwner=new R536NoHitDelayNative();
        try {
            lease=new R537ClickCooldownLease();
            R536NoHitDelayNative.State initial=nativeOwner.state();
            if(initial.requested || initial.active ||
               initial.generation!=0)
                throw new IllegalStateException(
                    "R537 initial native game module not disabled");
            System.out.println(
                "R537_REAL_NATIVE_NO_HIT_DELAY_OWNER_INITIAL_OFF_PASS");
        }catch(Throwable failed) {
            retire();
            throw new IllegalStateException(
                "R537 first-party native No Hit Delay init refused",failed);
        }
    }

    @SubscribeEvent public void onClientTick(
            TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || closed)return;
        try {
            checkOwner();
            if(mc.theWorld==null || mc.thePlayer==null ||
               !mc.theWorld.isRemote || !mc.isSingleplayer()) {
                if(world!=null)retire();
                return;
            }
            if(world!=mc.theWorld || player!=mc.thePlayer) {
                if(world!=null) {
                    retire();return; // Old world never authorizes new clicks.
                }
                world=mc.theWorld;player=mc.thePlayer;
                ++generation;
                sourceSequence=0;
            }
            if(mc.currentScreen!=null)return;
            openOwner();
            if(toggle.isPressed()) {
                if(R538_NATIVE_GUI) {
                    mc.displayGuiScreen(new ForgeR538NoHitDelayScreen(
                        this,world,player,mc,generation));
                    System.out.println(
                        "R538_REAL_MINECRAFT_NO_HIT_GUI_OPENED "+
                        "generation="+generation+
                        " nativeGeneration="+nativeOwner.state().generation);
                    return;
                }
                R536NoHitDelayNative.State before=nativeOwner.state();
                R536NoHitDelayNative.State after=nativeOwner.request(
                    !before.requested);
                if(after.requested==before.requested)
                    throw new IllegalStateException(
                        "R537 genuine native selection ACK missing");
                System.out.println(
                    "R537_REAL_NO_HIT_DELAY_NATIVE_TOGGLE_ACK "+
                    "requested="+(after.requested?1:0)+
                    " active="+(after.active?1:0)+
                    " generation="+after.generation);
            }
        }catch(Throwable failed) {
            System.err.println(
                "R537_NO_HIT_DELAY_CLIENT_SOURCE_ABORT "+
                failed.getClass().getSimpleName()+": "+
                failed.getMessage());
            try{retire();}
            catch(Throwable cleanup) {
                System.err.println("R537_NATIVE_CLEANUP_UNCERTAIN");
            }
        }
    }

    /** Source callback is posted from Minecraft's actual mouse pump. */
    @SubscribeEvent public void onMouseInput(
            InputEvent.MouseInputEvent event) {
        if(closed || world==null || nativeOwner==null || lease==null)
            return;
        try {
            checkOwner();
            if(mc.theWorld!=world || mc.thePlayer!=player ||
               !mc.theWorld.isRemote || !mc.isSingleplayer() ||
               mc.currentScreen!=null)return;
            // Do not call Mouse.next(), synthesize a click, change a
            // key binding or consume keyBindAttack.isPressed().
            if(Mouse.getEventButton()!=0 ||
               !Mouse.getEventButtonState() ||
               mc.gameSettings.keyBindAttack.getKeyCode()!=-100)
                return;
            final R536NoHitDelayNative.State current=
                nativeOwner.state();
            if(!current.requested)return;
            ++sourcePresses;

            final ForgeR537ClickCooldownPort port=
                new ForgeR537ClickCooldownPort(mc);
            final int observed=port.read();
            if(observed<0 || observed>10000) {
                ++deniedClicks;return;
            }
            final MovingObjectPosition hit=mc.objectMouseOver;
            final boolean target=hit!=null &&
                hit.typeOfHit!=MovingObjectPosition.MovingObjectType.MISS;
            final int type=target?hit.typeOfHit.ordinal()+1:0;
            final int[] context={
                1,1,observed,0,target?1:0,type,
                mc.thePlayer.isUsingItem()?1:0
            };
            final R536NoHitDelayNative.Decision decision=
                nativeOwner.evaluate(
                    generation,++sourceSequence,context);
            if(!decision.admitted || !decision.requested ||
               !decision.active || decision.swingArmProposal ||
               !decision.clearClickCounter) {
                ++deniedClicks;return;
            }
            final R537ClickCooldownLease.Frame receipt=
                new R537ClickCooldownLease.Frame(
                    world,player,mc,generation,decision.generation,
                    sourceSequence,true,true,true,true,
                    decision.requested,decision.active,
                    decision.admitted,decision.clearClickCounter,observed);
            if(!lease.admit(receipt)) {
                ++deniedClicks;return;
            }
            port.clearExact(observed);
            lease.actualWrite(observed,port.read());
            ++exactClears;
            System.out.println(
                "R537_REAL_MINECRAFT_CLICK_COOLDOWN_NATIVE_CLEAR "+
                "worldEpoch="+generation+" event="+sourceSequence+
                " before="+observed+" after=0"+
                " JNIrequested=1 JNIactive=1"+
                " source=FML_MouseInputEvent");
        }catch(Throwable failed) {
            System.err.println(
                "R537_NO_HIT_DELAY_MOUSE_SOURCE_ABORT "+
                failed.getClass().getSimpleName()+": "+
                failed.getMessage());
            try{retire();}
            catch(Throwable cleanup) {
                System.err.println("R537_MOUSE_OWNER_CLEANUP_UNCERTAIN");
            }
        }
    }
}
