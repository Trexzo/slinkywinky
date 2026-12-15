package dev.slinkywinky.forge;

import dev.slinkywinky.R546ThreeNativeProfile;
import dev.slinkywinky.R620NativeSprintSourceLease;
import dev.slinkywinky.SprintObservationProbe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * R623: genuine Minecraft PlayerTick.END -> real C++ Sprint JNI decision.
 * The native owner is PRIVATE to this read-only diagnostic, not the
 * movement/action owner's Sprint bit. Native selection does not grant
 * Minecraft key, player, motion or network write authority.
 */
public final class ForgeR623RealSprintNativeReadOnlyTrial {
    private final Minecraft mc;
    private final Thread owner=Thread.currentThread();
    private final R620NativeSprintSourceLease lease=
        new R620NativeSprintSourceLease();
    private SprintObservationProbe nativeProbe;
    private Object world,player,input;
    private long epoch=1,sourceTicks,lastMs;
    private boolean closed;

    ForgeR623RealSprintNativeReadOnlyTrial(Minecraft game) {
        if(game==null || game.mcDataDir==null ||
           game.getSession()==null ||
           !R546ThreeNativeProfile.current(
               game.getSession().getUsername(),game.mcDataDir))
            throw new IllegalStateException(
                "R623 independent native Sprint read-only source denied");
        mc=game;
        nativeProbe=new SprintObservationProbe();
        try {
            for(String name:SprintObservationProbe.expandedControlledModuleNames())
                nativeProbe.setModuleEnabled(name,false);
            nativeProbe.setSettings(false,false,false,false);
            nativeProbe.setModuleEnabled(
                SprintObservationProbe.MODULE_NAME,true);
            if(!nativeProbe.moduleState(
                SprintObservationProbe.MODULE_NAME).requestedEnabled)
                throw new IllegalStateException(
                    "R623 private native Sprint policy not selected");
            for(String name:new String[]{
                    SprintObservationProbe.NO_JUMP_DELAY,
                    SprintObservationProbe.NO_SLOW,
                    SprintObservationProbe.ANTI_DEBUFF}) {
                if(nativeProbe.moduleState(name).requestedEnabled)
                    throw new IllegalStateException(
                        "R623 read-only policy cross-enabled action module");
            }
        }catch(Throwable failed) {
            nativeProbe.close();nativeProbe=null;
            throw new IllegalStateException(
                "R623 failed to initialize read-only native owner",failed);
        }
        FMLCommonHandler.instance().bus().register(this);
        System.out.println("R620_SPRINT_NATIVE_READONLY_ARMED "+
            "nativePolicyRequested=1 gameWrites=0 "+
            "source=Forge_PlayerTick_END");
    }

    private void retire(String why) {
        if(closed)return;
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException(
                "R623 foreign source retirement");
        closed=true;
        lease.close();
        FMLCommonHandler.instance().bus().unregister(this);
        if(nativeProbe!=null) {
            nativeProbe.close();nativeProbe=null;
        }
        System.out.println("R623_REAL_FORGE_SPRINT_NATIVE_READONLY_RETIRED "+
            lease.summary()+" reason="+why+
            " nativeOwnerClosed=1 gameWrites=0");
    }

    @SubscribeEvent public void onPlayerTick(
            TickEvent.PlayerTickEvent event) {
        if(closed || event.phase!=TickEvent.Phase.END ||
           mc.thePlayer==null || event.player!=mc.thePlayer)return;
        try {
            if(Thread.currentThread()!=owner ||
               !mc.isCallingFromMinecraftThread())
                throw new IllegalStateException("R623 foreign source owner");
            if(mc.theWorld==null || !mc.theWorld.isRemote ||
               !mc.isSingleplayer())return;
            final EntityPlayerSP current=mc.thePlayer;
            if(mc.currentScreen!=null || current.movementInput==null)return;
            if(world==null) {
                world=mc.theWorld;player=current;
                input=current.movementInput;
            }
            if(world!=mc.theWorld || player!=current ||
               input!=current.movementInput) {
                retire("world_player_or_input_changed");
                return;
            }
            final ItemStack held=current.getHeldItem();
            final boolean using=current.isUsingItem();
            final int itemId=held==null?-1:
                Item.getIdFromItem(held.getItem());
            final Vec3 eye=current.getPositionEyes(1.0F);
            final boolean sprintKeyMemory=
                mc.gameSettings.keyBindSprint.isKeyDown();
            final long now=Math.max(
                System.nanoTime()/1000000L,lastMs+1L);
            lastMs=now;
            final SprintObservationProbe.ModuleDecision d=
                nativeProbe.observeModules(
                    new long[]{now,epoch},
                    new int[]{3,0,current.isSprinting()?1:0,
                              using?1:0,0,0,0,0},
                    new double[]{eye.xCoord,eye.yCoord,eye.zCoord,
                                 0,0,0},
                    new float[]{current.rotationYaw,
                                current.rotationPitch},
                    new float[]{current.movementInput.moveForward,
                                current.movementInput.moveStrafe,
                                current.capabilities.getWalkSpeed()},
                    new int[]{1,0,using?1:0,held!=null?1:0,itemId},
                    new float[]{1f,1f,1f});
            final SprintObservationProbe.ControlState state=
                nativeProbe.moduleState(SprintObservationProbe.MODULE_NAME);
            if(d.hasJumpTicks || d.noSlowEvaluated ||
               d.replaceInput || !lease.observe(
                    world,player,input,epoch,++sourceTicks,
                    true,true,true,
                    state.requestedEnabled,state.activeInWorld,
                    state.worldGeneration,d.sprint.admitted,
                    d.sprint.worldReady,sprintKeyMemory,
                    d.sprint.proposedKeyPressed,
                    current.movementInput.moveForward!=0f ||
                    current.movementInput.moveStrafe!=0f,
                    using))
                throw new IllegalStateException(
                    "R623 read-only native Sprint owner source rejected");
            if(lease.closed()) {
                System.out.println(
                    "R623_REAL_FORGE_SPRINT_NATIVE_READONLY_PASS "+
                    lease.summary()+
                    " readOnly=1 gameAction=0 "+
                    "originalSprintParity=UNVERIFIED "+
                    "source=Forge_PlayerTick_END");
                retire("bounded_128_native_sources");
            }
        }catch(RuntimeException | LinkageError rejected) {
            System.err.println("R623_SPRINT_NATIVE_READONLY_ABORT "+rejected);
            try {retire("rejected_native_source");}
            catch(Throwable cleanup) {
                System.err.println("R623_SPRINT_NATIVE_CLEANUP_UNCERTAIN");
            }
        }
    }
}
