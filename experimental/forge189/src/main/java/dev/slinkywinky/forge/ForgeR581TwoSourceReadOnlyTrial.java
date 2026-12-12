package dev.slinkywinky.forge;

import dev.slinkywinky.R546ThreeNativeProfile;
import dev.slinkywinky.R581TwoSourceReadOnlyLease;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * R581/R582 first-party Forge source observations in the SAME optional R546
 * three-action world. No new gameplay module is enabled. In particular
 * this does NOT synthesize the original source event18.
 */
public final class ForgeR581TwoSourceReadOnlyTrial {
    private final Minecraft mc;
    private final Thread owner=Thread.currentThread();
    private final R581TwoSourceReadOnlyLease lease=
        new R581TwoSourceReadOnlyLease();
    private Object world,player;
    private long generation=1,frameSequence,playerSequence;
    private boolean openFrame,closed,reportedRender,reportedEffects;

    ForgeR581TwoSourceReadOnlyTrial(Minecraft game) {
        if(game==null || game.mcDataDir==null ||
           game.getSession()==null ||
           !R546ThreeNativeProfile.current(
               game.getSession().getUsername(),game.mcDataDir))
            throw new IllegalStateException(
                "R581 read-only source denied outside extra-consented TEMP");
        mc=game;
        FMLCommonHandler.instance().bus().register(this);
        System.out.println("R581_TWO_SOURCE_FORGE_READ_ONLY_ARMED "+
            "noHurtCamWrites=0 antiDebuffWrites=0");
    }
    private void requireOwner() {
        if(closed || Thread.currentThread()!=owner ||
           !mc.isCallingFromMinecraftThread())
            throw new IllegalStateException("R581 foreign/closed source");
    }
    private boolean currentWorld() {
        return mc.theWorld!=null && mc.thePlayer!=null &&
            mc.theWorld.isRemote && mc.isSingleplayer() &&
            mc.currentScreen==null;
    }
    private boolean bind() {
        if(!currentWorld())return false;
        if(world==null) {
            world=mc.theWorld;player=mc.thePlayer;
            return true;
        }
        if(world!=mc.theWorld || player!=mc.thePlayer)
            throw new IllegalStateException(
                "R581 read-only world epoch unexpectedly replaced");
        return true;
    }
    private void retire() {
        if(closed)return;
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R581 foreign source retirement");
        lease.retire();closed=true;
        FMLCommonHandler.instance().bus().unregister(this);
        System.out.println("R581_TWO_SOURCE_READ_ONLY_RETIRED "+
            "renderPairs="+lease.renderPairs()+
            " playerSamples="+lease.playerSamples()+
            " gameFieldWrites=0");
    }

    @SubscribeEvent public void onRenderTick(
            TickEvent.RenderTickEvent event) {
        if(closed)return;
        try {
            requireOwner();
            if(event.phase==TickEvent.Phase.START) {
                if(!bind())return;
                final ForgeNoHurtCamFieldPort port=
                    ForgeNoHurtCamFieldPort.currentOrNull(mc);
                if(port==null)return;
                ++frameSequence;
                if(!lease.renderStart(world,player,generation,
                        frameSequence,true,true,port.readMaxHurtTime()))
                    throw new IllegalStateException(
                        "R581 renderer START source refused");
                openFrame=true;
            }else if(event.phase==TickEvent.Phase.END && openFrame) {
                if(!bind())throw new IllegalStateException(
                    "R581 render player lost before END");
                final ForgeNoHurtCamFieldPort port=
                    ForgeNoHurtCamFieldPort.currentOrNull(mc);
                if(port==null || !lease.renderEnd(world,player,
                        generation,frameSequence,true,true,
                        port.readMaxHurtTime()))
                    throw new IllegalStateException(
                        "R581 renderer END owner mismatch");
                openFrame=false;
                if(!reportedRender && lease.renderPairs()>=8) {
                    reportedRender=true;
                    System.out.println(
                        "R581_NO_HURT_CAM_FORGE_RENDER_READ_ONLY_PASS "+
                        "renderPairs="+lease.renderPairs()+
                        " source=FML_RenderTick_START_END originalHook=UNVERIFIED "+
                        "gameplayWrites=0");
                }
            }
            if(reportedRender && reportedEffects)retire();
        }catch(RuntimeException | LinkageError failure) {
            System.err.println("R581_TWO_SOURCE_OBSERVATION_ABORT "+failure);
            try {retire();}catch(Throwable cleanup) {
                System.err.println("R581_TWO_SOURCE_CLEANUP_UNCERTAIN");
            }
        }
    }

    @SubscribeEvent public void onPlayerTick(
            TickEvent.PlayerTickEvent event) {
        if(closed || event.phase!=TickEvent.Phase.END)return;
        try {
            requireOwner();
            // PlayerTick may precede the very first camera render in a
            // newly entered Forge world. Do not condemn a valid world
            // until the first genuine START/END pair has been admitted.
            if(!bind() || event.player!=mc.thePlayer ||
               lease.renderPairs()==0)return;
            final EntityPlayerSP current=mc.thePlayer;
            final PotionEffect blind=current.getActivePotionEffect(Potion.blindness);
            final int duration=blind==null?0:blind.getDuration();
            ++playerSequence;
            if(!lease.observedPlayer(world,player,generation,playerSequence,
                    true,true,duration,current.timeInPortal,
                    current.prevTimeInPortal))
                throw new IllegalStateException(
                    "R581 player source potion receipt refused");
            if(!reportedEffects && lease.playerSamples()>=8) {
                reportedEffects=true;
                System.out.println(
                    "R581_ANTI_DEBUFF_PLAYER_FIELDS_READ_ONLY_PASS "+
                    "playerTicks="+lease.playerSamples()+
                    " source=FML_PlayerTick_END originalEvent18=UNVERIFIED "+
                    "gameplayWrites=0");
            }
            if(reportedRender && reportedEffects)retire();
        }catch(RuntimeException | LinkageError failure) {
            System.err.println("R581_TWO_SOURCE_OBSERVATION_ABORT "+failure);
            try {retire();}catch(Throwable cleanup) {
                System.err.println("R581_TWO_SOURCE_CLEANUP_UNCERTAIN");
            }
        }
    }
}
