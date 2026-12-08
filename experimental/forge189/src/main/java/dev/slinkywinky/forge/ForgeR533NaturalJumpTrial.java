package dev.slinkywinky.forge;

import dev.slinkywinky.OwnedModuleActions;
import dev.slinkywinky.R533NaturalJumpLease;
import dev.slinkywinky.R539UnifiedLocalProfile;
import dev.slinkywinky.R546ThreeNativeProfile;
import dev.slinkywinky.R547NoSlowSourceLease;
import dev.slinkywinky.R641FourthNativeSprintProfile;
import dev.slinkywinky.R642OwnedSprintActions;
import dev.slinkywinky.R665FifthNativeAntiDebuffProfile;
import dev.slinkywinky.R666OwnedAntiDebuffSourceActions;
import dev.slinkywinky.SprintObservationProbe;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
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

    private static volatile ForgeR533NaturalJumpTrial r546Active;
    private final boolean r546Three;
    private final boolean r641Fourth;
    private R642OwnedSprintActions r641Actions;
    private int r641FieldWrites;
    private final boolean r665Fifth;
    private R666OwnedAntiDebuffSourceActions r665Actions;
    private int r665BlindnessWrites,r665PortalWrites;
    private final KeyBinding noSlowToggle=new KeyBinding(
        "R546 LOCAL No Slow native GUI",Keyboard.KEY_F8,
        "SlinkyWinky local trials");
    private final KeyBinding combinedMenuToggle=new KeyBinding(
        "R556 LOCAL three native modules",Keyboard.KEY_F7,
        "SlinkyWinky local trials");
    private OwnedModuleActions r546SlowActions;
    private R547NoSlowSourceLease r546SlowLease;
    private int r546FieldWrites;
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
        r546Three=Boolean.getBoolean(R546ThreeNativeProfile.PROPERTY);
        if(r546Three && !R546ThreeNativeProfile.current(username,home))
            throw new IllegalStateException(
                "R546 third native gameplay module not independently consented");
        r641Fourth=Boolean.getBoolean(R641FourthNativeSprintProfile.PROPERTY);
        if(r641Fourth && (!r546Three ||
           !R641FourthNativeSprintProfile.current(username,home)))
            throw new IllegalStateException(
                "R641 fourth-native Sprint separate consent/TEMP source denied");
        r665Fifth=Boolean.getBoolean(R665FifthNativeAntiDebuffProfile.PROPERTY);
        if(r665Fifth && (!r546Three ||
           !R665FifthNativeAntiDebuffProfile.current(username,home)))
            throw new IllegalStateException(
                "R665 fifth native effects requires distinct TEMP consent");
        if(r546Three) {
            if(r546Active!=null)
                throw new IllegalStateException("R546 another source owner exists");
            r546Active=this;
            ClientRegistry.registerKeyBinding(noSlowToggle);
            ClientRegistry.registerKeyBinding(combinedMenuToggle);
        }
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

    private void nativeOwnerCloseAndClear() {
        try {
            if(nativeOwner!=null)nativeOwner.close();
        } finally {
            nativeOwner=null;actions=null;lease=null;
            r546SlowActions=null;r546SlowLease=null;
            r641Actions=null;r665Actions=null;
            closed=true;
        }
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
                try {
                    if(r546SlowActions!=null)
                        r546SlowActions.close(
                            ForgeModuleActionPort.currentOrNull(mc));
                } finally {
                    if(r546SlowLease!=null)r546SlowLease.close();
                    if(r546Active==this)r546Active=null;
                    try {
                        if(r641Actions!=null)r641Actions.close();
                        if(r665Actions!=null)r665Actions.close();
                    }finally {
                        nativeOwnerCloseAndClear();
                    }
                }
            }
        }
        if(r546Three)
            System.out.println("R546_THREE_MODULE_NO_SLOW_OWNER_RETIRED "+
                "preConsumeWrites="+r546FieldWrites);
        if(r641Fourth)
            System.out.println("R645_FOURTH_SPRINT_GAME_FIELD_OWNER_RETIRED "+
                "writtenSprinting="+r641FieldWrites+
                " distinctConsent=1");
        if(r665Fifth)
            System.out.println("R671_FIFTH_ANTIDEBUFF_GAME_FIELD_OWNER_RETIRED "+
                "blindnessWrites="+r665BlindnessWrites+
                " portalWrites="+r665PortalWrites+
                " originalEvent18=UNVERIFIED distinctConsent=1");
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

    /** R549 No Slow uses the existing real C++ Sprint/Jump owner. */
    SprintObservationProbe.ControlState r546NativeGuiState(
            Object sourceWorld,Object sourcePlayer,Object sourceInput,
            long sourceGeneration) {
        assertOwner();
        if(!r546Three || nativeOwner==null || world==null ||
           mc.currentScreen==null || world!=sourceWorld ||
           player!=sourcePlayer || input!=sourceInput ||
           mc.theWorld!=world || mc.thePlayer!=player ||
           mc.thePlayer.movementInput!=input ||
           generation!=sourceGeneration || !mc.isSingleplayer())
            throw new IllegalStateException("R549 stale No Slow GUI owner");
        return nativeOwner.moduleState(SprintObservationProbe.NO_SLOW);
    }

    void r546RequestFromGui(ForgeR546NoSlowControlScreen gui,
            dev.slinkywinky.R534JumpGuiRequestGate gate,
            Object sourceWorld,Object sourcePlayer,Object sourceInput,
            long sourceGeneration) {
        assertOwner();
        if(!r546Three || gui==null || gate==null ||
           mc.currentScreen!=gui)
            throw new IllegalStateException("R549 foreign source GUI");
        SprintObservationProbe.ControlState before=
            r546NativeGuiState(sourceWorld,sourcePlayer,sourceInput,
                sourceGeneration);
        if(!gate.begin(gui,mc.currentScreen,world,player,input,
                generation,mc.isCallingFromMinecraftThread() &&
                           mc.isSingleplayer(),
                before.requestedEnabled,before.activeInWorld,
                before.worldGeneration))
            throw new IllegalStateException("R549 GUI callback not owned");
        nativeOwner.setModuleEnabled(SprintObservationProbe.NO_SLOW,
            !before.requestedEnabled);
        SprintObservationProbe.ControlState after=
            r546NativeGuiState(sourceWorld,sourcePlayer,sourceInput,
                sourceGeneration);
        if(!gate.acknowledge(after.requestedEnabled,after.activeInWorld,
                             after.worldGeneration))
            throw new IllegalStateException("R549 native No Slow ACK missing");
        if(!after.requestedEnabled && r546SlowActions!=null)
            r546SlowActions.release(
                ForgeModuleActionPort.currentOrNull(mc));
        System.out.println("R549_REAL_MINECRAFT_GUISCREEN_NO_SLOW_NATIVE_ACK "+
            "generation="+generation+
            " requested="+(after.requestedEnabled?1:0)+
            " active="+(after.activeInWorld?1:0)+
            " clicks="+gate.acknowledgedClicks()+
            " source=vanilla_gui_actionPerformed");
    }

    /**
     * R548: exact R214 ASM location after vanilla slowdown but before
     * movement consumption. Does not fabricate held keys/item usage.
     */
    static void r546AfterVanillaSlowdown(EntityPlayerSP sourcePlayer) {
        ForgeR533NaturalJumpTrial active=r546Active;
        if(active!=null)active.r546NoSlowPreConsume(sourcePlayer);
    }

    private void r546NoSlowPreConsume(EntityPlayerSP sourcePlayer) {
        if(closed || !r546Three || nativeOwner==null ||
           r546SlowActions==null || r546SlowLease==null)
            return;
        try {
            assertOwner();
            if(sourcePlayer==null || mc.theWorld!=world ||
               mc.thePlayer!=sourcePlayer || player!=sourcePlayer ||
               sourcePlayer.movementInput!=input ||
               mc.currentScreen!=null || !mc.isSingleplayer() ||
               !mc.theWorld.isRemote || !sourcePlayer.isUsingItem())
                return;
            SprintObservationProbe.ControlState state=
                nativeOwner.moduleState(SprintObservationProbe.NO_SLOW);
            if(!state.requestedEnabled || !state.activeInWorld)
                return;
            final ItemStack held=sourcePlayer.getHeldItem();
            if(held==null)return;
            final ForgeModuleActionPort port=
                new ForgeModuleActionPort(mc);
            final float forward=sourcePlayer.movementInput.moveForward;
            final float strafe=sourcePlayer.movementInput.moveStrafe;
            if(forward==0f && strafe==0f)return;
            final long now=Math.max(
                System.nanoTime()/1000000L,lastMs+1L);
            lastMs=now;
            final Vec3 eye=sourcePlayer.getPositionEyes(1.0F);
            final SprintObservationProbe.ModuleDecision decision=
                nativeOwner.observeModules(
                    new long[]{now,generation},
                    new int[]{3,0,sourcePlayer.isSprinting()?1:0,
                              1,0,0,0,0},
                    new double[]{eye.xCoord,eye.yCoord,eye.zCoord,0,0,0},
                    new float[]{sourcePlayer.rotationYaw,
                                sourcePlayer.rotationPitch},
                    new float[]{forward,strafe,
                                sourcePlayer.capabilities.getWalkSpeed()},
                    new int[]{1,Math.max(0,port.readJumpTicks()),1,1,
                              Item.getIdFromItem(held.getItem())},
                    new float[]{1f,1f,1f});
            state=nativeOwner.moduleState(SprintObservationProbe.NO_SLOW);
            final R547NoSlowSourceLease.Frame frame=
                new R547NoSlowSourceLease.Frame(
                    world,player,input,generation,state.worldGeneration,now,
                    true,true,true,true,true,
                    state.requestedEnabled,state.activeInWorld,
                    decision.sprint.admitted,decision.sprint.worldReady,
                    decision.noSlowEvaluated,decision.replaceInput,
                    forward,strafe,
                    decision.proposedForward,decision.proposedStrafe);
            if(!r546SlowLease.admit(frame))
                return;
            OwnedModuleActions.Result written=r546SlowActions.apply(
                new OwnedModuleActions.Input(true,true,generation,
                    true,true,decision.proposedForward,decision.proposedStrafe,
                    false,false,0,true),port);
            if(!written.admitted || !written.noSlowWritten ||
               written.noSlowBlockedByPhase || written.jumpTicksWritten ||
               Float.compare(port.readForward(),decision.proposedForward)!=0 ||
               Float.compare(port.readStrafe(),decision.proposedStrafe)!=0)
                throw new IllegalStateException(
                    "R563 native No Slow real two-axis field action not acknowledged");
            r546SlowLease.actualWrite(true);
            ++r546FieldWrites;
            System.out.println("R548_REAL_MINECRAFT_PRECONSUME_NO_SLOW_NATIVE_WRITE "+
                "worldEpoch="+generation+" sourceMs="+now+
                " beforeForward="+forward+
                " afterForward="+port.readForward()+
                " beforeStrafe="+strafe+
                " afterStrafe="+port.readStrafe()+
                " source=EntityPlayerSP_onLivingUpdate_postSlow");
        }catch(RuntimeException | LinkageError failure) {
            System.err.println("R548_NO_SLOW_SOURCE_ABORT "+failure);
            try{closeOwner();}
            catch(Throwable cleanup){
                System.err.println("R548_NO_SLOW_CLEANUP_UNCERTAIN");
            }
            throw new IllegalStateException(
                "R548 isolated native No Slow source denied",failure);
        }
    }

    /** R556: read ONLY one of the two modules on the same real JNI owner. */
    SprintObservationProbe.ControlState r556NativeMenuState(
            ForgeR556CombinedNativeMenu sourceScreen,
            Object sourceWorld,Object sourcePlayer,Object sourceInput,
            long sourceGeneration,String module) {
        assertOwner();
        if(!r546Three || sourceScreen==null || nativeOwner==null ||
           mc.currentScreen!=sourceScreen || mc.theWorld!=world ||
           mc.thePlayer!=player || world==null ||
           sourceWorld!=world || sourcePlayer!=player ||
           sourceInput!=input || mc.thePlayer.movementInput!=input ||
           generation!=sourceGeneration || !mc.isSingleplayer() ||
           !(SprintObservationProbe.NO_JUMP_DELAY.equals(module) ||
             SprintObservationProbe.NO_SLOW.equals(module)))
            throw new IllegalStateException(
                "R556 foreign or obsolete movement JNI module row");
        return nativeOwner.moduleState(module);
    }

    /**
     * R569: expose only the two OTHER native C++ states to the same
     * Minecraft GUI as read-only, strict-OFF rows. This never grants
     * input or enables an unverified original gameplay module.
     */
    SprintObservationProbe.ControlState r569DormantNativeMenuState(
            ForgeR556CombinedNativeMenu sourceScreen,
            Object sourceWorld,Object sourcePlayer,Object sourceInput,
            long sourceGeneration,String module) {
        // Borrow the current world's validated source identity from the
        // existing writable No Slow reader, NOT its mutable module name.
        r556NativeMenuState(sourceScreen,sourceWorld,sourcePlayer,
            sourceInput,sourceGeneration,SprintObservationProbe.NO_SLOW);
        if(!(SprintObservationProbe.MODULE_NAME.equals(module) ||
             SprintObservationProbe.ANTI_DEBUFF.equals(module)))
            throw new IllegalStateException("R569 unsupported read-only row");
        final SprintObservationProbe.ControlState state=
            nativeOwner.moduleState(module);
        if(state.worldGeneration!=generation ||
           state.requestedEnabled || state.activeInWorld)
            throw new IllegalStateException(
                "R569 unverified native source unexpectedly selected");
        return state;
    }

    /** R643: extra-consented fourth REAL native module; others untouched. */
    boolean r641FourthSprintEnabled(){return r641Fourth;}

    SprintObservationProbe.ControlState r641SprintNativeMenuState(
            ForgeR556CombinedNativeMenu sourceScreen,
            Object sourceWorld,Object sourcePlayer,Object sourceInput,
            long sourceGeneration) {
        assertOwner();
        if(!r641Fourth)
            throw new IllegalStateException("R643 fourth source not opted in");
        r556NativeMenuState(sourceScreen,sourceWorld,sourcePlayer,
            sourceInput,sourceGeneration,SprintObservationProbe.NO_SLOW);
        final SprintObservationProbe.ControlState actual=
            nativeOwner.moduleState(SprintObservationProbe.MODULE_NAME);
        if(actual.worldGeneration!=generation ||
           (actual.activeInWorld && !actual.requestedEnabled))
            throw new IllegalStateException(
                "R643 native Sprint state is not source-coherent");
        return actual;
    }

    /** R644: original GUI click -> fourth native request and native ACK. */
    void r641SprintRequestFromMenu(
            ForgeR556CombinedNativeMenu screen,
            dev.slinkywinky.R534JumpGuiRequestGate gate,
            Object sourceWorld,Object sourcePlayer,Object sourceInput,
            long sourceGeneration) {
        assertOwner();
        if(!r641Fourth || gate==null)
            throw new IllegalStateException("R644 fourth native GUI denied");
        final SprintObservationProbe.ControlState before=
            r641SprintNativeMenuState(screen,sourceWorld,sourcePlayer,
                sourceInput,sourceGeneration);
        if(!gate.begin(screen,mc.currentScreen,world,player,input,
                generation,mc.isCallingFromMinecraftThread() &&
                           mc.isSingleplayer(),
                before.requestedEnabled,before.activeInWorld,
                before.worldGeneration))
            throw new IllegalStateException(
                "R644 Sprint GUI source request refused");
        nativeOwner.setModuleEnabled(SprintObservationProbe.MODULE_NAME,
            !before.requestedEnabled);
        final SprintObservationProbe.ControlState after=
            r641SprintNativeMenuState(screen,sourceWorld,sourcePlayer,
                sourceInput,sourceGeneration);
        if(!gate.acknowledge(after.requestedEnabled,after.activeInWorld,
                             after.worldGeneration))
            throw new IllegalStateException("R644 JNI Sprint native ACK invalid");
        if(!after.requestedEnabled && r641Actions!=null)
            r641Actions.release();
        System.out.println(
            "R644_REAL_MINECRAFT_GUISCREEN_SPRINT_NATIVE_ACK "+
            "generation="+generation+
            " requested="+(after.requestedEnabled?1:0)+
            " active="+(after.activeInWorld?1:0)+
            " clicks="+gate.acknowledgedClicks()+
            " source=vanilla_gui_actionPerformed distinctConsent=1");
    }

    /** R668: Anti Debuff F7 policy belongs only to the fifth TEMP trial. */
    boolean r665FifthEffectsEnabled(){return r665Fifth;}

    SprintObservationProbe.ControlState r665AntiNativeMenuState(
            ForgeR556CombinedNativeMenu screen,
            Object sourceWorld,Object sourcePlayer,Object sourceInput,
            long sourceGeneration) {
        assertOwner();
        if(!r665Fifth)
            throw new IllegalStateException(
                "R668 fifth original effects source not consented");
        r556NativeMenuState(screen,sourceWorld,sourcePlayer,
            sourceInput,sourceGeneration,SprintObservationProbe.NO_SLOW);
        final SprintObservationProbe.ControlState state=
            nativeOwner.moduleState(SprintObservationProbe.ANTI_DEBUFF);
        if(state.worldGeneration!=generation ||
           (state.activeInWorld && !state.requestedEnabled))
            throw new IllegalStateException(
                "R668 native Anti Debuff source epoch split");
        return state;
    }

    /** R670: one genuine local GuiScreen click -> native effects ACK. */
    void r665AntiRequestFromMenu(
            ForgeR556CombinedNativeMenu screen,
            dev.slinkywinky.R534JumpGuiRequestGate gate,
            Object sourceWorld,Object sourcePlayer,Object sourceInput,
            long sourceGeneration) {
        assertOwner();
        if(!r665Fifth || gate==null)
            throw new IllegalStateException(
                "R670 unauthorized original effects GUI");
        final SprintObservationProbe.ControlState before=
            r665AntiNativeMenuState(screen,sourceWorld,sourcePlayer,
                sourceInput,sourceGeneration);
        if(!gate.begin(screen,mc.currentScreen,world,player,input,
                generation,mc.isCallingFromMinecraftThread() &&
                           mc.isSingleplayer(),
                before.requestedEnabled,before.activeInWorld,
                before.worldGeneration))
            throw new IllegalStateException("R670 effects GUI source denied");
        nativeOwner.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,
            !before.requestedEnabled);
        final SprintObservationProbe.ControlState after=
            r665AntiNativeMenuState(screen,sourceWorld,sourcePlayer,
                sourceInput,sourceGeneration);
        if(!gate.acknowledge(after.requestedEnabled,after.activeInWorld,
                             after.worldGeneration))
            throw new IllegalStateException(
                "R670 first-party effects native ACK not admitted");
        if(!after.requestedEnabled && r665Actions!=null)
            r665Actions.release();
        System.out.println(
            "R670_REAL_MINECRAFT_GUISCREEN_ANTIDEBUFF_NATIVE_ACK "+
            "generation="+generation+
            " requested="+(after.requestedEnabled?1:0)+
            " active="+(after.activeInWorld?1:0)+
            " clicks="+gate.acknowledgedClicks()+
            " source=vanilla_gui_actionPerformed "+
            "originalEvent18=UNVERIFIED distinctConsent=1");
    }

    /** R557: Minecraft's original GuiScreen click, then independent JNI ACK. */
    void r556RequestFromMenu(ForgeR556CombinedNativeMenu sourceScreen,
            dev.slinkywinky.R534JumpGuiRequestGate gate,
            Object sourceWorld,Object sourcePlayer,Object sourceInput,
            long sourceGeneration,String module) {
        assertOwner();
        if(gate==null || !r546Three)
            throw new IllegalStateException("R557 missing module GUI gate");
        final SprintObservationProbe.ControlState before=
            r556NativeMenuState(sourceScreen,sourceWorld,sourcePlayer,
                sourceInput,sourceGeneration,module);
        if(!gate.begin(sourceScreen,mc.currentScreen,world,player,input,
                generation,mc.isCallingFromMinecraftThread() &&
                           mc.isSingleplayer(),
                before.requestedEnabled,before.activeInWorld,
                before.worldGeneration))
            throw new IllegalStateException("R557 original source callback denied");
        nativeOwner.setModuleEnabled(module,!before.requestedEnabled);
        final SprintObservationProbe.ControlState after=
            r556NativeMenuState(sourceScreen,sourceWorld,sourcePlayer,
                sourceInput,sourceGeneration,module);
        if(!gate.acknowledge(after.requestedEnabled,after.activeInWorld,
                             after.worldGeneration))
            throw new IllegalStateException("R557 native module ACK missing");
        final boolean slow=SprintObservationProbe.NO_SLOW.equals(module);
        if(slow && !after.requestedEnabled && r546SlowActions!=null)
            r546SlowActions.release(
                ForgeModuleActionPort.currentOrNull(mc));
        final String label=slow?
            "R549_REAL_MINECRAFT_GUISCREEN_NO_SLOW_NATIVE_ACK" :
            "R534_REAL_MINECRAFT_GUISCREEN_JUMP_NATIVE_ACK";
        System.out.println(label+" generation="+generation+
            " requested="+(after.requestedEnabled?1:0)+
            " active="+(after.activeInWorld?1:0)+
            " clicks="+gate.acknowledgedClicks()+
            " source=vanilla_gui_actionPerformed");
        System.out.println("R557_THREE_NATIVE_ROW_ACK module="+
            (slow?"NoSlow":"NoJumpDelay")+
            " generation="+generation+
            " requested="+(after.requestedEnabled?1:0));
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
            if(r546Three) {
                r546SlowActions=new OwnedModuleActions();
                r546SlowLease=new R547NoSlowSourceLease();
                nativeOwner.setNoSlowSettings(1.0f,1.0f,1.0f);
            }
            if(r641Fourth) {
                r641Actions=new R642OwnedSprintActions();
                nativeOwner.setSettings(false,true,true,true);
            }
            if(r665Fifth) {
                r665Actions=new R666OwnedAntiDebuffSourceActions();
                nativeOwner.setAntiDebuffSettings(true,true);
            }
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
                if(r546SlowActions!=null)
                    r546SlowActions.release(
                        ForgeModuleActionPort.currentOrNull(mc));
                if(r546SlowLease!=null)r546SlowLease.retireWorld();
                if(r641Actions!=null)r641Actions.release();
                if(r665Actions!=null)r665Actions.release();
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
            if(r546SlowActions!=null)
                r546SlowActions.release(
                    ForgeModuleActionPort.currentOrNull(mc));
            if(r546SlowLease!=null)r546SlowLease.retireWorld();
            if(r641Actions!=null)r641Actions.release();
            if(r665Actions!=null)r665Actions.release();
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
            // The R546 three-module trial is one bounded original-world
            // session. Retire all native/field owners at logout or world swap.
            // Legacy R539 lifecycle remains unchanged.
            if(r546Three && world!=null &&
               (mc.theWorld!=world || mc.thePlayer!=player ||
                !mc.isSingleplayer())) {
                closeOwner();
                return;
            }
            reconcileWorld();
            if(world==null || mc.currentScreen!=null)return;
            beginOwner();
            if(r546Three && combinedMenuToggle.isPressed()) {
                final ForgeR537NoHitDelayTrial hit=
                    ForgeR537NoHitDelayTrial.r556SharedOwner(
                        mc,world,player,generation);
                final SprintObservationProbe.ControlState j=
                    nativeOwner.moduleState(SprintObservationProbe.NO_JUMP_DELAY);
                final SprintObservationProbe.ControlState s=
                    nativeOwner.moduleState(SprintObservationProbe.NO_SLOW);
                if(hit==null || j.worldGeneration!=generation ||
                   s.worldGeneration!=generation) {
                    System.out.println(
                        "R556_THREE_NATIVE_GUI_WAIT_FOR_SAME_SOURCE_WORLD");
                    return;
                }
                mc.displayGuiScreen(new ForgeR556CombinedNativeMenu(
                    this,hit,mc,world,player,input,generation));
                System.out.println("R556_REAL_THREE_NATIVE_GUI_OPENED "+
                    "generation="+generation+" modules=3");
                // R553 log acceptance treats this combined source GuiScreen
                // as the same original No Slow GUI admission surface.
                System.out.println(
                    "R549_REAL_NO_SLOW_GUI_OPENED generation="+generation);
                return;
            }
            if(r546Three && noSlowToggle.isPressed()) {
                final SprintObservationProbe.ControlState observed=
                    nativeOwner.moduleState(SprintObservationProbe.NO_SLOW);
                if(observed.worldGeneration!=generation) {
                    System.out.println("R546_NO_SLOW_GUI_WAIT_FOR_NATIVE_WORLD");
                    return;
                }
                mc.displayGuiScreen(new ForgeR546NoSlowControlScreen(
                    this,world,player,input,generation));
                System.out.println("R549_REAL_NO_SLOW_GUI_OPENED generation="+generation);
                return;
            }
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
            // R669: exact same real Forge game tick for all native modules.
            // Source event18 in the first-party C++ effects contract is
            // explicitly a Forge PlayerTick surrogate, not original hook18.
            final SprintObservationProbe.FourModuleDecision effects=r665Fifth?
                nativeOwner.observeFourModules(
                    new long[]{current,generation},flags,
                    new double[]{eye.xCoord,eye.yCoord,eye.zCoord,0,0,0},
                    new float[]{local.rotationYaw,local.rotationPitch},
                    movement,moduleContext,new float[]{1f,1f,1f},
                    new int[]{18,1,1,1,
                        local.getActivePotionEffect(Potion.blindness)!=null?1:0})
                :null;
            final SprintObservationProbe.ModuleDecision decision=
                effects==null?nativeOwner.observeModules(
                    new long[]{current,generation},flags,
                    new double[]{eye.xCoord,eye.yCoord,eye.zCoord,0,0,0},
                    new float[]{local.rotationYaw,local.rotationPitch},
                    movement,moduleContext,new float[]{1f,1f,1f}):
                    effects.existing;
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

            // R645: only a fourth, separately consented R641 GUI click
            // may turn the same real C++ Sprint policy into one source
            // setSprinting(true) write. This NEVER injects a key or speed.
            if(r641Fourth && r641Actions!=null) {
                final SprintObservationProbe.ControlState sprint=
                    nativeOwner.moduleState(SprintObservationProbe.MODULE_NAME);
                final R642OwnedSprintActions.Receipt sprintWritten=
                    r641Actions.apply(new R642OwnedSprintActions.Input(
                        generation,current,sprint.worldGeneration,
                        R641FourthNativeSprintProfile.current(
                            mc.getSession().getUsername(),mc.mcDataDir),
                        sprint.requestedEnabled,guiClosed,
                        mc.isCallingFromMinecraftThread(),
                        mc.isSingleplayer(),sprint.requestedEnabled,
                        sprint.activeInWorld,decision.sprint.admitted,
                        decision.sprint.worldReady,
                        decision.sprint.proposeSetSprinting,
                        decision.sprint.proposeSetSprinting),
                    new R642OwnedSprintActions.Port() {
                        public Object worldIdentity(){return mc.theWorld;}
                        public Object playerIdentity(){return mc.thePlayer;}
                        public Object movementIdentity(){
                            return mc.thePlayer==null?null:
                                mc.thePlayer.movementInput;
                        }
                        public boolean readSprinting(){
                            return local.isSprinting();
                        }
                        public void writeSprinting(boolean enabled){
                            if(!enabled)throw new IllegalStateException(
                                "R645 unsourced Sprint OFF action");
                            local.setSprinting(true);
                        }
                    });
                if(sprintWritten.wroteSprinting) {
                    ++r641FieldWrites;
                    System.out.println(
                        "R645_REAL_FORGE_NATIVE_SPRINT_SOURCE_WRITE "+
                        "generation="+generation+
                        " sourceMs="+current+
                        " nativeActive=1 requested=1 "+
                        " beforeSprinting=0 afterSprinting=1 "+
                        " source=Forge_PlayerTick_END "+
                        "keyInjected=0 distinctConsent=1");
                }
            }

            // R671: actual potion/portal fields are writable ONLY when
            // fifth local consent + a genuine GUI click + acknowledged
            // first-party C++ effects policy agree. This Forge source
            // does NOT attest the private original event18 dispatcher.
            if(r665Fifth && r665Actions!=null) {
                final SprintObservationProbe.ControlState anti=
                    nativeOwner.moduleState(SprintObservationProbe.ANTI_DEBUFF);
                if(anti.requestedEnabled && anti.activeInWorld &&
                   guiClosed) {
                    final R666OwnedAntiDebuffSourceActions.Receipt applied=
                        r665Actions.apply(
                            new R666OwnedAntiDebuffSourceActions.Input(
                                generation,current,anti.worldGeneration,
                                R665FifthNativeAntiDebuffProfile.current(
                                    mc.getSession().getUsername(),mc.mcDataDir),
                                anti.requestedEnabled,true,
                                mc.isCallingFromMinecraftThread(),
                                mc.isSingleplayer(),
                                anti.requestedEnabled,anti.activeInWorld,
                                effects.existing.sprint.admitted,
                                effects.existing.sprint.worldReady,
                                effects.clearBlindnessDuration,
                                effects.clearPortalFields),
                            new ForgeAntiDebuffFieldPort(mc),
                            local.movementInput);
                    if(applied.blindnessWritten || applied.portalWritten) {
                        if(applied.blindnessWritten)++r665BlindnessWrites;
                        if(applied.portalWritten)++r665PortalWrites;
                        System.out.println(
                            "R671_REAL_FORGE_NATIVE_ANTIDEBUFF_FIELD_WRITE "+
                            "generation="+generation+" sourceMs="+current+
                            " nativeActive=1 requested=1 "+
                            " blindnessWritten="+(applied.blindnessWritten?1:0)+
                            " portalWritten="+(applied.portalWritten?1:0)+
                            " source=FML_PlayerTick_END "+
                            "originalEvent18=UNVERIFIED distinctConsent=1");
                    }
                }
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
