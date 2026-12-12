package dev.slinkywinky.instrument;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * R519 authentic original Minecraft 1.8.9 KEY BINDING observation.
 *
 * The official Mojang 1.8.9 obfuscated class shape, verified by a
 * separate SHA-pinned static ClassFile audit:
 * ave.t:Lavh; original GameSettings;
 * avh.ae:Lavb; original sprint binding;
 * avb.d:Ljava/lang/String; must equal "key.sprint";
 * avb.h:Z original KeyBinding.pressed memory state.
 *
 * This field observes the game's key-binding state, NOT proof of a
 * physical keypress, exclusive keyboard ownership, or a request to
 * mutate Sprint. The item-use phase is still UNKNOWN.
 */
final class OriginalVanillaSprintKeyReader {
    static final class Snapshot {
        final long sourceTick,worldGeneration;
        final boolean sprintBindingKnown=true,pressed;
        final boolean itemUseKnown=false;
        Snapshot(long tick,long generation,boolean pressed) {
            sourceTick=tick;worldGeneration=generation;
            this.pressed=pressed;
        }
    }

    private final Thread owner=Thread.currentThread();
    private final Class<?> gameType,settingsType,keyType;
    private final Field settings,sprintKey,pressed,label;
    private Object pinnedSettings,pinnedKey;
    private long lastTick,lastGeneration;
    private boolean retired;

    private OriginalVanillaSprintKeyReader(Class<?> game,Class<?> settingsType,
            Class<?> key,Field settings,Field sprintKey,Field pressed,
            Field label) {
        gameType=game;this.settingsType=settingsType;keyType=key;
        this.settings=settings;this.sprintKey=sprintKey;
        this.pressed=pressed;this.label=label;
    }
    static OriginalVanillaSprintKeyReader admit(Class<?> game)
            throws ReflectiveOperationException {
        if(game==null || !"ave".equals(game.getName()) ||
           game.getClassLoader()==null)
            throw new IllegalArgumentException("R519 authentic ave required");
        final ClassLoader loader=game.getClassLoader();
        final Class<?> settingsClass=Class.forName("avh",false,loader);
        final Class<?> bindingClass=Class.forName("avb",false,loader);
        if(settingsClass.getClassLoader()!=loader ||
           bindingClass.getClassLoader()!=loader)
            throw new IllegalArgumentException("R519 foreign keybinding loader");
        final Field options=game.getDeclaredField("t");
        final Field sprint=settingsClass.getDeclaredField("ae");
        final Field pressed=bindingClass.getDeclaredField("h");
        final Field label=bindingClass.getDeclaredField("d");
        if(options.getType()!=settingsClass ||
           sprint.getType()!=bindingClass ||
           pressed.getType()!=Boolean.TYPE ||
           label.getType()!=String.class ||
           !publicInstance(options) || !publicInstance(sprint) ||
           Modifier.isStatic(pressed.getModifiers()) ||
           Modifier.isStatic(label.getModifiers()))
            throw new IllegalStateException("R519 original key ABI mismatch");
        // Original 1.8.9 KeyBinding.pressed and translation-key fields
        // may be private. Bind ONLY SHA-audited avb.h:Z / avb.d:String,
        // never search for similarly named members in other classes.
        pressed.setAccessible(true);
        label.setAccessible(true);
        return new OriginalVanillaSprintKeyReader(
            game,settingsClass,bindingClass,options,sprint,pressed,label);
    }
    private static boolean publicInstance(Field f) {
        return Modifier.isPublic(f.getModifiers()) &&
               !Modifier.isStatic(f.getModifiers());
    }
    Snapshot read(Object exactGame,long tick,long generation) {
        if(retired || Thread.currentThread()!=owner ||
           exactGame==null || exactGame.getClass()!=gameType ||
           tick<=0 || generation<=0 ||
           (lastTick!=0 && (tick<=lastTick ||
               generation<lastGeneration)))
            return null;
        try {
            final Object settingsValue=settings.get(exactGame);
            if(settingsValue==null ||
               settingsValue.getClass()!=settingsType ||
               (pinnedSettings!=null && pinnedSettings!=settingsValue))
                return null;
            final Object binding=sprintKey.get(settingsValue);
            if(binding==null || binding.getClass()!=keyType ||
               (pinnedKey!=null && pinnedKey!=binding) ||
               !"key.sprint".equals(label.get(binding)))
                return null;
            final boolean memoryPressed=pressed.getBoolean(binding);
            if(pinnedSettings==null)pinnedSettings=settingsValue;
            if(pinnedKey==null)pinnedKey=binding;
            lastTick=tick;lastGeneration=generation;
            return new Snapshot(tick,generation,memoryPressed);
        }catch(ReflectiveOperationException | SecurityException invalid) {
            return null;
        }
    }
    void retire() {
        if(Thread.currentThread()==owner) {
            retired=true;pinnedSettings=null;pinnedKey=null;
        }
    }
}
