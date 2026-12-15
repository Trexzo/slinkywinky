package dev.slinkywinky.forge;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;

/**
 * R537: exact Minecraft 1.8.9 left-click cooldown field action.
 * The field is resolved ONLY from Minecraft.class with verified int
 * identity; no guessed offset, client bytecode patch or packet call.
 */
final class ForgeR537ClickCooldownPort {
    private static final String[] NAMES={
        "leftClickCounter","field_71429_W"
    };
    private static final Field COOLDOWN=findField();

    private static Field findField() {
        for(String name:NAMES) {
            try {
                Field field=Minecraft.class.getDeclaredField(name);
                if(field.getType()!=Integer.TYPE ||
                   field.getDeclaringClass()!=Minecraft.class)
                    continue;
                field.setAccessible(true);
                return field;
            }catch(NoSuchFieldException unavailable) {
                // Dev MCP versus 1.8.9 SRG mapping.
            }catch(SecurityException unavailable) {
                throw new IllegalStateException(
                    "R537 exact Minecraft click cooldown inaccessible",
                    unavailable);
            }
        }
        throw new IllegalStateException(
            "R537 exact 1.8.9 leftClickCounter int field unresolved");
    }

    private final Minecraft game;
    private final Object world,player;
    private final Thread owner=Thread.currentThread();

    ForgeR537ClickCooldownPort(Minecraft game) {
        if(game==null || game.theWorld==null || game.thePlayer==null ||
           !game.isSingleplayer() || !game.theWorld.isRemote)
            throw new IllegalStateException(
                "R537 source game/player owner unavailable");
        this.game=game;
        world=game.theWorld;
        player=game.thePlayer;
    }

    private void valid() {
        if(Thread.currentThread()!=owner ||
           !game.isCallingFromMinecraftThread() ||
           game.currentScreen!=null ||
           game.theWorld!=world || game.thePlayer!=player ||
           !game.isSingleplayer() || !game.theWorld.isRemote)
            throw new IllegalStateException(
                "R537 stale or foreign Minecraft left-click owner");
    }
    int read() {
        valid();
        try{return COOLDOWN.getInt(game);}
        catch(IllegalAccessException failed) {
            throw new IllegalStateException(
                "R537 cooldown read refused",failed);
        }
    }
    void clearExact(int before) {
        valid();
        if(before<=0 || before>10000 || read()!=before)
            throw new IllegalStateException(
                "R537 source click counter changed before native action");
        try {
            COOLDOWN.setInt(game,0);
        }catch(IllegalAccessException failed) {
            throw new IllegalStateException(
                "R537 exact cooldown write refused",failed);
        }
        if(read()!=0)
            throw new IllegalStateException(
                "R537 Minecraft did not acknowledge cooldown=0");
    }
}
