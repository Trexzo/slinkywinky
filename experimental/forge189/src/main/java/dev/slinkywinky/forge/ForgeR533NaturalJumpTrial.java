package dev.slinkywinky.forge;

import dev.slinkywinky.OwnedModuleActions;
import dev.slinkywinky.R533NaturalJumpLease;
import dev.slinkywinky.R539UnifiedLocalProfile;
import dev.slinkywinky.SprintObservationProbe;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

/**
 * R533: opt-in real Minecraft 1.8.9 singleplayer No Jump Delay
 * integration candidate. Uses the existing JNI native module-control
 * owner and existing Forge jumpTicks action port. No key injection,
 * packet interception or original game-class modification.
 *
 * The user explicitly toggles F10 then holds their regular jump key.
 * Normal Forge preview and user profiles are unchanged.
 */
public final class ForgeR533NaturalJumpTrial {
    private static final String PROPERTY="slinkywinky.r533NaturalJumpTrial";
    private static final boolean R534_NATIVE_GUI=
        Boolean.getBoolean("slinkywinky.r534NaturalJumpGui");
    private static final String CONSENT="SLINKYWINKY_R533_LOCAL_ACTIONS";

    private final Thread owner=Thread.currentThread();
    private final KeyBinding toggle=new KeyBinding(
        "R533 LOCAL No Jump Delay native toggle",
        Keyboard.KEY_F10,"SlinkyWinky local trials");

    private final Minecraft mc;
    private SprintObservationProbe nativeOwner;
    private OwnedModuleActions actions;
    private R533NaturalJumpLease lease;
    private Object world,player,input;
    private long generation=0,lastMs=0;
    private boolean closed,lastGround,lastJumpKey;
    private int heldHops,successfulWrites;
    private boolean pairedHopsReported;

    public ForgeR533NaturalJumpTrial(Minecraft game) {
        if(!Boolean.getBoolean(PROPERTY) ||
           game==null || game.mcDataDir==null ||
           game.getSession()==null)
            throw new IllegalStateException(
                "R533 local native jump owner consent absent");
        final File home=game.mcDataDir;
        final String username=game.getSession().getUsername();
        final boolean unified=
            R539UnifiedLocalProfile.current(username,home);
        final boolean legacy=
            "R533Offline".equals(username) &&
            "1".equals(System.getenv(CONSENT));
        if(!legacy && !unified)
            throw new IllegalStateException(
                "R533 single-module or R539 shared source consent absent");
        if(legacy) {
            final File temp=new File(System.getProperty("java.io.tmpdir"));
            try {
                final String root=temp.getCanonicalPath()+File.separator+
                    "slinkywinky-r533-independent-forge-";
                if(!home.getCanonicalPath().startsWith(root))
                    throw new IllegalStateException(
                        "R533 trial refused non-TEMP gameDir");
            }catch(java.io.IOException malformed) {
                throw new IllegalStateException(
                    "R533 TEMP gameDir identity unavailable",malformed);
            }
        }
        mc=game;
        ClientRegistry.registerKeyBinding(toggle);
        FMLCommonHandler.instance().bus().register(this);
        System.out.println(
            "R533_NATURAL_JUMP_LOCAL_ISOLATION_GATE_PASS "+
            "nativeControls=1 injectedKeys=0 userMustToggleF10=1"+
            " unifiedR539="+(unified?1:0));
        System.out.flush();
    }

    private void assertOwner() {
        if(closed || Thread.currentThread()!=owner ||
           !mc.isCallingFromMinecraftThread())
            throw new IllegalStateException("R533 foreign or closed game owner");
    }

    private void closeOwner() {
        if(closed)return;
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R533 foreign cleanup owner");
        try {
            if(actions!=null)
                actions.close(ForgeModuleActionPort.currentOrNull(mc));
        } finally {
            try {
                if(lease!=null)lease.close();
            } finally {
                if(nativeOwner!=null)nativeOwner.close();
                nativeOwner=null;actions=null;lease=null;
                closed=true;
            }
        }
        System.out.println(
            "R533_NATURAL_JUMP_LOCAL_OWNER_RETIRED "+
            "hops="+heldHops+" ownedCooldownWrites="+successfulWrites);
    }

    /** R534 one actual vanilla GuiScreen click, never an input hook. */
    SprintObservationProbe.ControlState r534NativeGuiState(
            Object sourceWorld,Object sourcePlayer,Object sourceInput,
            long sourceGeneration) {
        assertOwner();
        if(!R534_NATIVE_GUI || nativeOwner==null || world==null ||
           mc.currentScreen==null || world!=sourceWorld ||
           player!=sourcePlayer || input!=sourceInput ||
           mc.theWorld!=world || mc.thePlayer!=player ||
           mc.thePlayer.movementInput!=input ||
           generation!=sourceGeneration ||
           !mc.isSingleplayer())
            throw new IllegalStateException(
                "R534 stale GUI state requested against another owner");
        return nativeOwner.moduleState(
            SprintObservationProbe.NO_JUMP_DELAY);
    }

    void r534RequestFromGui(ForgeR534JumpControlScreen gui,
            dev.slinkywinky.R534JumpGuiRequestGate gate,
            Object sourceWorld,Object sourcePlayer,Object sourceInput,
            long sourceGeneration) {
        assertOwner();
        if(gui==null || gate==null || mc.currentScreen!=gui ||
           !R534_NATIVE_GUI)
            throw new IllegalStateException("R534 unsupported GUI request");
        final SprintObservationProbe.ControlState before=
            r534NativeGuiState(sourceWorld,sourcePlayer,sourceInput,
                sourceGeneration);
        if(!gate.begin(gui,mc.currentScreen,world,player,input,
                generation,mc.isCallingFromMinecraftThread() &&
                           mc.isSingleplayer(),
                before.requestedEnabled,before.activeInWorld,
                before.worldGeneration))
            throw new IllegalStateException(
                "R534 GUI event not authenticated by owner fence");
        nativeOwner.setModuleEnabled(
            SprintObservationProbe.NO_JUMP_DELAY,
            !before.requestedEnabled);
        final SprintObservationProbe.ControlState after=
            r534NativeGuiState(sourceWorld,sourcePlayer,sourceInput,
                sourceGeneration);
        if(!gate.acknowledge(after.requestedEnabled,after.activeInWorld,
                             after.worldGeneration))
            throw new IllegalStateException(
                "R534 native JNI module toggle ACK invalid");
        System.out.println(
            "R534_REAL_MINECRAFT_GUISCREEN_JUMP_NATIVE_ACK "+
            "generation="+generation+
            " requested="+(after.requestedEnabled?1:0)+
            " active="+(after.activeInWorld?1:0)+
            " clicks="+gate.acknowledgedClicks()+
            " source=vanilla_gui_actionPerformed");
    }

    void r534AbortOnClientThread() {
        assertOwner();
        closeOwner();
    }

    private void beginOwner() {
        assertOwner();
        if(nativeOwner!=null)return;
        nativeOwner=new SprintObservationProbe();
        try {
            actions=new OwnedModuleActions();
            lease=new R533NaturalJumpLease();
            // The one native controlled module starts intentionally OFF.
            nativeOwner.setModuleEnabled(
                SprintObservationProbe.NO_JUMP_DELAY,false);
            nativeOwner.setModuleEnabled(
                SprintObservationProbe.NO_SLOW,false);
            nativeOwner.setModuleEnabled(
                SprintObservationProbe.MODULE_NAME,false);
            nativeOwner.setModuleEnabled(
                SprintObservationProbe.ANTI_DEBUFF,false);
            // R540.1: the source Sprint owner defaults to selected;
            // force all unrelated C++ module bits OFF before first tick.
            for(String other:new String[]{
                    SprintObservationProbe.MODULE_NAME,
                    SprintObservationProbe.NO_SLOW,
                    SprintObservationProbe.ANTI_DEBUFF}) {
                final SprintObservationProbe.ControlState state=
                    nativeOwner.moduleState(other);
                if(state.requestedEnabled || state.activeInWorld)
                    throw new IllegalStateException(
                        "R540.1 non-target native module still selected: "+
                        other);
            }
            final SprintObservationProbe.ControlState initial=
                nativeOwner.moduleState(
                    SprintObservationProbe.NO_JUMP_DELAY);
            if(initial.requestedEnabled || initial.activeInWorld)
                throw new IllegalStateException(
                    "R533 No Jump Delay owner did not start disabled");
            System.out.println(
                "R533_NATIVE_JUMP_OWNER_INITIAL_DISABLED_PASS");
        }catch(Throwable failed) {
            closeOwner();
            throw new IllegalStateException(
                "R533 actual JNI No Jump Delay owner failed",failed);
        }
    }

    private void reconcileWorld() {
        assertOwner();
        if(mc.theWorld==null || mc.thePlayer==null ||
           !mc.theWorld.isRemote || !mc.isSingleplayer() ||
           mc.thePlayer.movementInput==null) {
            if(world!=null) {
                if(actions!=null)
                    actions.release(ForgeModuleActionPort.currentOrNull(mc));
                if(lease!=null)lease.retireWorld();
            }
            world=player=input=null;
            lastJumpKey=lastGround=false;
            return;
        }
        final Object nextWorld=mc.theWorld;
        final Object nextPlayer=mc.thePlayer;
        final Object nextInput=mc.thePlayer.movementInput;
        if(world!=nextWorld || player!=nextPlayer || input!=nextInput) {
            if(actions!=null)
                actions.release(ForgeModuleActionPort.currentOrNull(mc));
            if(lease!=null)lease.retireWorld();
            world=nextWorld;player=nextPlayer;input=nextInput;
            ++generation;
            heldHops=0;lastJumpKey=lastGround=false;
            pairedHopsReported=false;
            System.out.println(
                "R533_NATIVE_JUMP_WORLD_EPOCH "+generation);
        }
    }

    @SubscribeEvent public void onClientTick(
            TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || closed)return;
        try {
            assertOwner();
            reconcileWorld();
            if(world==null || mc.currentScreen!=null)return;
            beginOwner();
            if(toggle.isPressed()) {
                if(R534_NATIVE_GUI) {
                    final SprintObservationProbe.ControlState observed=
                        nativeOwner.moduleState(
                            SprintObservationProbe.NO_JUMP_DELAY);
                    // World generation is minted by actual JNI client
                    // observation; never create a GUI authority before it.
                    if(observed.worldGeneration!=generation) {
                        System.out.println(
                            "R534_NATIVE_GUI_WAIT_FOR_JNI_WORLD_EPOCH");
                        return;
                    }
                    mc.displayGuiScreen(new ForgeR534JumpControlScreen(
                        this,world,player,input,generation));
                    System.out.println(
                        "R534_REAL_MINECRAFT_JUMP_GUI_OPENED "+
                        "generation="+generation+
                        " requested="+(observed.requestedEnabled?1:0));
                    return;
                }
                final SprintObservationProbe.ControlState before=
                    nativeOwner.moduleState(
                        SprintObservationProbe.NO_JUMP_DELAY);
                nativeOwner.setModuleEnabled(
                    SprintObservationProbe.NO_JUMP_DELAY,
                    !before.requestedEnabled);
                final SprintObservationProbe.ControlState after=
                    nativeOwner.moduleState(
                        SprintObservationProbe.NO_JUMP_DELAY);
                if(after.requestedEnabled==before.requestedEnabled)
                    throw new IllegalStateException(
                        "R533 native module request not acknowledged");
                System.out.println(
                    "R533_NATIVE_JUMP_TOGGLE_ACK requested="+
                    (after.requestedEnabled?1:0)+
                    " active="+(after.activeInWorld?1:0)+
                    " generation="+after.worldGeneration);
            }
        }catch(Throwable failure) {
            System.err.println(
                "R533_NATURAL_JUMP_LOCAL_ABORT "+
                failure.getClass().getSimpleName()+": "+
                failure.getMessage());
            try{closeOwner();}catch(Throwable cleanup) {
                System.err.println(
                    "R533_NATIVE_JUMP_OWNER_CLEANUP_UNCERTAIN");
            }
        }
    }

    @SubscribeEvent public void onPlayerTick(
            TickEvent.PlayerTickEvent event) {
        if(closed || event.phase!=TickEvent.Phase.END ||
           mc.thePlayer==null || event.player!=mc.thePlayer ||
           world==null || player!=mc.thePlayer)return;
        try {
            assertOwner();
            if(nativeOwner==null || actions==null || lease==null)
                return; // ClientTick initializes the JNI owner separately.
            if(mc.theWorld!=world || mc.thePlayer!=player ||
               mc.thePlayer.movementInput!=input ||
               !mc.theWorld.isRemote || !mc.isSingleplayer())
                throw new IllegalStateException(
                    "R533 source world or native owner diverged");

            final EntityPlayerSP local=mc.thePlayer;
            final ForgeModuleActionPort port=
                new ForgeModuleActionPort(mc);
            final boolean using=local.isUsingItem();
            final ItemStack held=local.getHeldItem();
            final int itemId=held==null?-1:
                Item.getIdFromItem(held.getItem());
            final Vec3 eye=local.getPositionEyes(1.0F);
            final boolean guiClosed=mc.currentScreen==null;
            final int[] flags={3,guiClosed?0:1,
                local.isSprinting()?1:0,using?1:0,0,0,0,0};
            final float[] movement={
                local.movementInput.moveForward,
                local.movementInput.moveStrafe,
                local.capabilities.getWalkSpeed()};
            final int[] moduleContext={
                1,Math.max(0,port.readJumpTicks()),
                using?1:0,held!=null?1:0,itemId};
            final long current=Math.max(
                System.nanoTime()/1000000L,lastMs+1L);
            lastMs=current;
            final SprintObservationProbe.ModuleDecision decision=
                nativeOwner.observeModules(
                    new long[]{current,generation},
                    flags,
                    new double[]{eye.xCoord,eye.yCoord,eye.zCoord,
                                 0,0,0},
                    new float[]{local.rotationYaw,local.rotationPitch},
                    movement,moduleContext,
                    new float[]{1f,1f,1f});
            final SprintObservationProbe.ControlState nativeJump=
                nativeOwner.moduleState(
                    SprintObservationProbe.NO_JUMP_DELAY);
            final boolean jumpHeld=
                mc.gameSettings.keyBindJump.isKeyDown();
            final R533NaturalJumpLease.Frame frame=
                new R533NaturalJumpLease.Frame(
                    world,player,input,generation,
                    nativeJump.worldGeneration,
                    true,true,guiClosed,jumpHeld,
                    nativeJump.requestedEnabled,
                    nativeJump.activeInWorld,
                    decision.sprint.admitted,
                    decision.sprint.worldReady,
                    decision.hasJumpTicks,
                    decision.proposedJumpTicks);
            if(lease.admit(frame)) {
                final OwnedModuleActions.Result action=
                    actions.apply(new OwnedModuleActions.Input(
                        true,true,generation,false,false,
                        0f,0f,true,decision.hasJumpTicks,
                        decision.proposedJumpTicks,false),port);
                if(!action.admitted || action.noSlowWritten)
                    throw new IllegalStateException(
                        "R533 unexpected native action shape");
                lease.recordWrite(action.jumpTicksWritten);
                if(action.jumpTicksWritten)++successfulWrites;
            }else{
                actions.release(port);
            }

            // Genuine client player positions and jump-key state.
            // Neither the key nor the player's motion is synthesized.
            final boolean grounded=local.onGround;
            if(!jumpHeld)heldHops=0;
            if(jumpHeld && lastJumpKey && lastGround &&
               !grounded && local.motionY>0.2D) {
                ++heldHops;
                System.out.println(
                    "R533_NATURAL_JUMP_HELD_KEY_HOP "+
                    "count="+heldHops+
                    " nativeRequested="+
                    (nativeJump.requestedEnabled?1:0)+
                    " nativeActive="+
                    (nativeJump.activeInWorld?1:0)+
                    " ownedWrites="+successfulWrites);
                if(heldHops>=2 && successfulWrites>0 &&
                   nativeJump.activeInWorld &&
                   !pairedHopsReported) {
                    pairedHopsReported=true;
                    System.out.println(
                        "R533_NATURAL_JUMP_LOCAL_REPEATED_HOPS_OBSERVED "+
                        "sameHeldKey=1 hops="+heldHops+
                        " nativeOwnerActive=1 writes="+successfulWrites+
                        " source=Forge_PlayerTick_END");
                }
            }
            lastGround=grounded;
            lastJumpKey=jumpHeld;
        }catch(Throwable failure) {
            System.err.println(
                "R533_NATURAL_JUMP_LOCAL_ABORT "+
                failure.getClass().getSimpleName()+": "+
                failure.getMessage());
            try{closeOwner();}catch(Throwable cleanup) {
                System.err.println("R533_NATIVE_JUMP_CLEANUP_UNCERTAIN");
            }
        }
    }
}
