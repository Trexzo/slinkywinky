package dev.slinkywinky.forge;

import dev.slinkywinky.AntiDebuffFieldActions;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

/**
 * R383: typed Forge 1.8.9 singleplayer field adapter for the archived
 * AntiDebuffModule (native Visual category / source event 18).
 *
 * The recovered Java MinecraftFields class resolves PotionEffect.duration
 * with the exact candidate field names duration and field_76460_b.
 * No guesswork on private field offsets and no source event handler is
 * installed by default. The independently recovered event-18 callsite
 * still needs native/Forge runtime attestation.
 */
public final class ForgeAntiDebuffFieldPort
        implements AntiDebuffFieldActions.Port {
    private static final Field DURATION = resolveDuration();
    private final Minecraft mc;
    private final WorldClient world;
    private final EntityPlayerSP player;
    private final Thread owner;

    public ForgeAntiDebuffFieldPort(Minecraft minecraft) {
        if(minecraft==null || minecraft.theWorld==null ||
           minecraft.thePlayer==null || !minecraft.theWorld.isRemote ||
           !minecraft.isSingleplayer() ||
           !minecraft.isCallingFromMinecraftThread())
            throw new IllegalStateException(
                "R383 Anti Debuff requires isolated current singleplayer client");
        mc=minecraft;world=minecraft.theWorld;player=minecraft.thePlayer;
        owner=Thread.currentThread();
    }

    private static Field resolveDuration(){
        for(final String name:new String[]{"duration","field_76460_b"}) {
            try {
                final Field field=PotionEffect.class.getDeclaredField(name);
                if(field.getType()!=Integer.TYPE)
                    throw new IllegalStateException(
                        "R383 unexpected PotionEffect duration type");
                field.setAccessible(true);
                return field;
            }catch(NoSuchFieldException ignored){
                // Try the exact source's alternative SRG field name.
            }
        }
        throw new IllegalStateException(
            "R383 candidate PotionEffect duration field unavailable");
    }

    private void check(){
        if(Thread.currentThread()!=owner ||
           !mc.isCallingFromMinecraftThread() ||
           !mc.isSingleplayer() || mc.theWorld!=world ||
           mc.thePlayer!=player)
            throw new IllegalStateException(
                "R383 stale player or foreign Minecraft game thread");
    }

    private PotionEffect blindness(){
        check();
        return player.getActivePotionEffect(Potion.blindness);
    }

    @Override public Object worldIdentity(){check();return world;}
    @Override public Object playerIdentity(){check();return player;}
    @Override public boolean blindnessEffectPresent(){
        return blindness()!=null;
    }
    @Override public int blindnessDuration(){
        final PotionEffect effect=blindness();
        if(effect==null)
            throw new IllegalStateException("R383 blindness effect vanished");
        try{return DURATION.getInt(effect);}
        catch(IllegalAccessException error){
            throw new IllegalStateException(
                "R383 blindness duration read denied",error);
        }
    }
    @Override public void setBlindnessDuration(int ticks){
        if(ticks!=0)
            throw new IllegalArgumentException(
                "R383 source permits only blindness duration zero");
        final PotionEffect effect=blindness();
        if(effect==null)
            throw new IllegalStateException("R383 blindness effect vanished");
        try{DURATION.setInt(effect,0);}
        catch(IllegalAccessException error){
            throw new IllegalStateException(
                "R383 blindness duration write denied",error);
        }
    }
    @Override public float timeInPortal(){check();return player.timeInPortal;}
    @Override public float prevTimeInPortal(){check();return player.prevTimeInPortal;}
    @Override public void setTimeInPortal(float value){
        check();
        if(value!=0.0F)
            throw new IllegalArgumentException(
                "R383 source only clears portal distortion");
        player.timeInPortal=0.0F;
    }
    @Override public void setPrevTimeInPortal(float value){
        check();
        if(value!=0.0F)
            throw new IllegalArgumentException(
                "R383 source only clears previous portal distortion");
        player.prevTimeInPortal=0.0F;
    }
}
