package dev.slinkywinky.forgegui;

import dev.slinkywinky.AntiDebuffFieldActions;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

/** R416: real Minecraft 1.8.9 singleplayer fields, CI TEMP-only.
 * The Port never supplies authorization: NativeAntiDebuffFieldBridge first
 * validates the independently owned JNI state and typed native source receipt.
 * No global hook, packet owner, production injection or external world access.
 */
public final class R416LocalAntiDebuffPort implements AntiDebuffFieldActions.Port {
    private static final Field DURATION = getDurationField();
    private final Thread owner=Thread.currentThread();
    private final Minecraft mc;
    private final WorldClient world;
    private final EntityPlayerSP player;

    public R416LocalAntiDebuffPort(Minecraft client) {
        if(client==null || !client.isCallingFromMinecraftThread() ||
           !client.isSingleplayer() || client.theWorld==null ||
           !client.theWorld.isRemote || client.thePlayer==null ||
           !"true".equals(System.getenv("GITHUB_ACTIONS")) ||
           !Boolean.getBoolean("slinkywinky.r416GuiWorldAntiDebuffTrial"))
            throw new IllegalStateException("R416 isolated singleplayer field owner absent");
        mc=client; world=client.theWorld; player=client.thePlayer;
    }
    private static Field getDurationField() {
        for(String name:new String[]{"duration","field_76460_b"}) {
            try {
                Field f=PotionEffect.class.getDeclaredField(name);
                if(f.getType()!=Integer.TYPE)
                    throw new IllegalStateException("R416 duration field type drift");
                f.setAccessible(true);
                return f;
            } catch(NoSuchFieldException ignored) {
                // Both supported names come from the pinned 1.8.9 mappings.
            }
        }
        throw new IllegalStateException("R416 duration field unavailable");
    }
    private void check() {
        if(Thread.currentThread()!=owner ||
           !mc.isCallingFromMinecraftThread() || !mc.isSingleplayer() ||
           mc.theWorld!=world || mc.thePlayer!=player)
            throw new IllegalStateException("R416 world/player/owner drift");
    }
    private PotionEffect blind() {
        check();
        return player.getActivePotionEffect(Potion.blindness);
    }
    @Override public Object worldIdentity() {check();return world;}
    @Override public Object playerIdentity() {check();return player;}
    @Override public boolean blindnessEffectPresent() {return blind()!=null;}
    @Override public int blindnessDuration() {
        PotionEffect e=blind();
        if(e==null)throw new IllegalStateException("R416 blindness absent");
        try{return DURATION.getInt(e);}
        catch(IllegalAccessException ex){throw new IllegalStateException(ex);}
    }
    @Override public void setBlindnessDuration(int ticks) {
        if(ticks!=0)throw new IllegalArgumentException("R416 only clear duration");
        PotionEffect e=blind();
        if(e==null)throw new IllegalStateException("R416 blindness absent");
        try{DURATION.setInt(e,0);}
        catch(IllegalAccessException ex){throw new IllegalStateException(ex);}
    }
    @Override public float timeInPortal(){check();return player.timeInPortal;}
    @Override public float prevTimeInPortal(){check();return player.prevTimeInPortal;}
    @Override public void setTimeInPortal(float value){
        check();
        if(value!=0.0F)throw new IllegalArgumentException("R416 only clear portal");
        player.timeInPortal=0.0F;
    }
    @Override public void setPrevTimeInPortal(float value){
        check();
        if(value!=0.0F)throw new IllegalArgumentException("R416 only clear prior portal");
        player.prevTimeInPortal=0.0F;
    }
}
