package dev.slinkywinky.forge;

import dev.slinkywinky.R546ThreeNativeProfile;
import dev.slinkywinky.R586WorldSourceTimeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * R587: one genuine Minecraft 1.8.9 client PlayerTick.END source event
 * sampling nine native module families READ ONLY. Not native gameplay
 * activation, not physical input, not original injected runtime parity.
 */
public final class ForgeR586WorldSourceObserver {
    private final Minecraft mc;
    private final Thread owner=Thread.currentThread();
    private final R586WorldSourceTimeline timeline=
        new R586WorldSourceTimeline();
    private Object world,player,input;
    private long epoch=1,sourceTicks;
    private boolean closed,reported;
    ForgeR586WorldSourceObserver(Minecraft game) {
        if(game==null || game.mcDataDir==null || game.getSession()==null ||
           !R546ThreeNativeProfile.current(
               game.getSession().getUsername(),game.mcDataDir))
            throw new IllegalStateException(
                "R586 world source requires separately consented TEMP");
        mc=game;
        FMLCommonHandler.instance().bus().register(this);
        System.out.println("R586_WORLD_INPUT_READONLY_ARMED "+
            "nativeModuleWrites=0 source=Forge_PlayerTick_END");
    }
    private void retire(String why) {
        if(closed)return;
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R586 foreign source retire");
        closed=true;
        timeline.close();
        FMLCommonHandler.instance().bus().unregister(this);
        System.out.println("R590_SOURCE_WORLD_FAMILY_READONLY_RETIRED "+
            timeline.summary()+" reason="+why+
            " gameFieldWrites=0 originalNativeModuleParity=UNVERIFIED");
    }
    @SubscribeEvent public void onPlayerTick(
            TickEvent.PlayerTickEvent event) {
        if(closed || event.phase!=TickEvent.Phase.END)return;
        // A Forge integrated server may have its own tick; skip it before
        // requiring the original *client* owner thread.
        if(mc.thePlayer==null || event.player!=mc.thePlayer)return;
        try {
            if(Thread.currentThread()!=owner ||
               !mc.isCallingFromMinecraftThread())
                throw new IllegalStateException("R586 foreign source thread");
            if(mc.theWorld==null || !mc.theWorld.isRemote ||
               !mc.isSingleplayer())return;
            final EntityPlayerSP current=mc.thePlayer;
            if(current.movementInput==null || mc.currentScreen!=null)return;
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
            final int itemId=(held==null || held.getItem()==null)?
                -1:Item.getIdFromItem(held.getItem());
            final MovingObjectPosition mouse=mc.objectMouseOver;
            int kind=R586WorldSourceTimeline.NO_TARGET;
            double distance=0d;
            if(mouse!=null && mouse.hitVec!=null) {
                final Vec3 eye=current.getPositionEyes(1.0F);
                if(mouse.typeOfHit==MovingObjectPosition.MovingObjectType.ENTITY
                        && mouse.entityHit!=null) {
                    kind=R586WorldSourceTimeline.ENTITY_TARGET;
                    distance=current.getDistanceToEntity(mouse.entityHit);
                } else if(mouse.typeOfHit==MovingObjectPosition.MovingObjectType.BLOCK) {
                    kind=R586WorldSourceTimeline.BLOCK_TARGET;
                    distance=eye.distanceTo(mouse.hitVec);
                }
            }
            if(kind!=R586WorldSourceTimeline.NO_TARGET &&
               (distance<=0 || distance>128 ||
                Double.isNaN(distance) || Double.isInfinite(distance))) {
                // Out-of-phase renderer target is not an authoritative ray.
                kind=R586WorldSourceTimeline.NO_TARGET;
                distance=0;
            }
            final PotionEffect blind=current.getActivePotionEffect(
                Potion.blindness);
            final int duration=blind==null?0:blind.getDuration();
            final int jumpCooldown=new ForgeModuleActionPort(mc)
                .readJumpTicks();
            final R586WorldSourceTimeline.Frame frame=
                new R586WorldSourceTimeline.Frame(
                    world,player,input,epoch,++sourceTicks,
                    true,true,true,current.onGround,current.isUsingItem(),
                    held!=null,current.movementInput.moveForward,
                    current.movementInput.moveStrafe,current.getHealth(),
                    current.timeInPortal,current.prevTimeInPortal,
                    current.posX,current.posY,current.posZ,
                    distance,jumpCooldown,itemId,duration,kind);
            if(!timeline.accept(frame))
                throw new IllegalStateException(
                    "R586 real-world source frame refused");
            if(timeline.frames()==32 || timeline.frames()==64 ||
               timeline.frames()==96 || timeline.frames()==128) {
                System.out.println(
                    "R589_WORLD_INPUT_NATIVE_FAMILY_READONLY_RECEIPT "+
                    timeline.summary()+" source=Forge_PlayerTick_END "+
                    "gameplayWrites=0 physicalKeysAttested=0");
            }
            if(timeline.closed()) {
                reported=true;
                retire("bounded_128_source_ticks");
            }
        }catch(RuntimeException | LinkageError failure) {
            System.err.println("R586_WORLD_INPUT_READONLY_ABORT "+failure);
            try {retire("read_only_source_rejected");}
            catch(Throwable cleanup) {
                System.err.println("R586_WORLD_INPUT_READONLY_CLEANUP_UNCERTAIN");
            }
        }
    }
}
