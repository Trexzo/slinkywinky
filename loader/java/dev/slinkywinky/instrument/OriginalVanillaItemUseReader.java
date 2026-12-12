package dev.slinkywinky.instrument;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * R520: read-only actual original Mojang 1.8.9 EntityPlayer item-use phase.
 *
 * SHA-pinned original joined.srg + original ClassFile audit:
 *   wn = net.minecraft.entity.player.EntityPlayer
 *   wn.bS()Z = func_71039_bw / isUsingItem()
 *   wn.g:Lzx; = field_71074_e / itemInUse
 *   zx = net.minecraft.item.ItemStack
 *
 * The original client's exact bew player inherits from wn through bet.
 * All real world/player/GUI ownership is admitted by the caller port;
 * no source action, synthesized value, or player field write occurs.
 */
final class OriginalVanillaItemUseReader {
    static final class Snapshot {
        final long sourceTick,worldGeneration;
        final boolean itemUseKnown=true,usingItem;
        // A state bit is not physical mouse/key input authority.
        final boolean physicalInputOwned=false,moduleEnabled=false;
        Snapshot(long tick,long generation,boolean inUse) {
            sourceTick=tick;worldGeneration=generation;usingItem=inUse;
        }
    }
    private final Thread owner=Thread.currentThread();
    private final Class<?> playerClass,basePlayer;
    private final Method usingItem;
    private long lastTick,lastGeneration;
    private boolean retired;

    private OriginalVanillaItemUseReader(Class<?> player,
            Class<?> inheritedOwner,Method originalMethod) {
        playerClass=player;basePlayer=inheritedOwner;usingItem=originalMethod;
    }

    static OriginalVanillaItemUseReader admit(Class<?> exactGame)
            throws ReflectiveOperationException {
        if(exactGame==null || !"ave".equals(exactGame.getName()) ||
           exactGame.getClassLoader()==null)
            throw new IllegalArgumentException("R520 original ave required");
        final ClassLoader loader=exactGame.getClassLoader();
        final Class<?> player=Class.forName("bew",false,loader);
        final Class<?> base=Class.forName("wn",false,loader);
        final Class<?> stack=Class.forName("zx",false,loader);
        if(player.getClassLoader()!=loader ||
           base.getClassLoader()!=loader || stack.getClassLoader()!=loader ||
           !base.isAssignableFrom(player))
            throw new IllegalStateException("R520 player inheritance refused");
        final Method source=base.getDeclaredMethod("bS");
        if(source.getReturnType()!=Boolean.TYPE ||
           source.getParameterTypes().length!=0 ||
           !Modifier.isPublic(source.getModifiers()) ||
           Modifier.isStatic(source.getModifiers()) ||
           Modifier.isAbstract(source.getModifiers()) ||
           Modifier.isNative(source.getModifiers()) ||
           base.getDeclaredField("g").getType()!=stack)
            throw new IllegalStateException("R520 exact original item-use ABI mismatch");
        return new OriginalVanillaItemUseReader(player,base,source);
    }
    Snapshot read(Object exactPlayer,long tick,long generation) {
        if(retired || Thread.currentThread()!=owner ||
           exactPlayer==null || exactPlayer.getClass()!=playerClass ||
           !basePlayer.isInstance(exactPlayer) ||
           tick<=0 || generation<=0 ||
           (lastTick!=0 && (tick<=lastTick ||
               generation<lastGeneration)))
            return null;
        try {
            // Call the actual original EntityPlayer isUsingItem method.
            // Never infer "not using" from a missing source or exception.
            final Object result=usingItem.invoke(exactPlayer);
            if(!(result instanceof Boolean))return null;
            lastTick=tick;lastGeneration=generation;
            return new Snapshot(
                tick,generation,((Boolean)result).booleanValue());
        }catch(ReflectiveOperationException | SecurityException invalid) {
            return null;
        }
    }
    void retire() {
        if(Thread.currentThread()==owner)retired=true;
    }
}
