package dev.slinkywinky.instrument;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * R518 — authentic original Minecraft 1.8.9 movement-input source.
 *
 * The exact, admitted original game/player class is ave/bew. The
 * source-pinned Minecraft 1.8.9 MovementInput is beu:
 * bew.b:Lbeu; (field_71158_b)
 * beu.a:F (moveStrafe/field_78902_a)
 * beu.b:F (moveForward/field_78900_b).
 *
 * A caller may READ these values on the original owning tick only,
 * after source screen/world/player authentication. This never reads
 * a key state from an arbitrary UI or synthesizes missing item-use
 * or sprint-key evidence. It does NOT enable any Sprint module.
 */
final class OriginalVanillaSprintMovementReader {
    static final class Snapshot {
        final long sourceTick,worldGeneration;
        final float forward,strafe;
        final boolean sprintKeyKnown=false,itemUseKnown=false;
        Snapshot(long tick,long generation,float forward,float strafe) {
            sourceTick=tick;worldGeneration=generation;
            this.forward=forward;this.strafe=strafe;
        }
    }
    private final Thread owner=Thread.currentThread();
    private final Class<?> playerType,inputType;
    private final Field movement,forward,strafe;
    private long lastTick,lastGeneration;
    private boolean retired;

    private OriginalVanillaSprintMovementReader(Class<?> player,
            Class<?> input,Field movement,Field forward,Field strafe) {
        playerType=player;inputType=input;
        this.movement=movement;this.forward=forward;this.strafe=strafe;
    }
    static OriginalVanillaSprintMovementReader admit(Class<?> game)
            throws ReflectiveOperationException {
        if(game==null || !"ave".equals(game.getName()) ||
           game.getClassLoader()==null)
            throw new IllegalArgumentException("R518 original ave required");
        final ClassLoader loader=game.getClassLoader();
        final Class<?> player=Class.forName("bew",false,loader);
        final Class<?> input=Class.forName("beu",false,loader);
        if(player.getClassLoader()!=loader || input.getClassLoader()!=loader ||
           Modifier.isInterface(input.getModifiers()) ||
           Modifier.isAbstract(player.getModifiers()))
            throw new IllegalArgumentException("R518 foreign owner class");
        // No name-only fallback or inherited-field guessing. A bad class
        // shape must abort rather than equate unknown movement to zero.
        final Field movement=player.getDeclaredField("b");
        final Field strafe=input.getDeclaredField("a");
        final Field forward=input.getDeclaredField("b");
        if(movement.getType()!=input ||
           forward.getType()!=Float.TYPE ||
           strafe.getType()!=Float.TYPE ||
           !Modifier.isPublic(movement.getModifiers()) ||
           !Modifier.isPublic(strafe.getModifiers()) ||
           !Modifier.isPublic(forward.getModifiers()) ||
           Modifier.isStatic(movement.getModifiers()) ||
           Modifier.isStatic(strafe.getModifiers()) ||
           Modifier.isStatic(forward.getModifiers()))
            throw new IllegalStateException("R518 source movement ABI mismatch");
        return new OriginalVanillaSprintMovementReader(
            player,input,movement,forward,strafe);
    }
    Snapshot read(Object exactPlayer,long sourceTick,long generation) {
        if(retired || Thread.currentThread()!=owner ||
           sourceTick<=0 || generation<=0 ||
           exactPlayer==null || exactPlayer.getClass()!=playerType ||
           (lastTick!=0 && (sourceTick<=lastTick ||
               generation<lastGeneration)))
            return null;
        try {
            final Object input=movement.get(exactPlayer);
            if(input==null || !inputType.isInstance(input) ||
               input.getClass().getClassLoader()!=playerType.getClassLoader())
                return null;
            final float forwardValue=forward.getFloat(input);
            final float strafeValue=strafe.getFloat(input);
            if(!Float.isFinite(forwardValue) ||
               !Float.isFinite(strafeValue) ||
               forwardValue< -1.0f || forwardValue>1.0f ||
               strafeValue< -1.0f || strafeValue>1.0f)
                return null;
            lastTick=sourceTick;lastGeneration=generation;
            return new Snapshot(
                sourceTick,generation,forwardValue,strafeValue);
        }catch(ReflectiveOperationException | SecurityException bad) {
            return null;
        }
    }
    void retire() {
        if(Thread.currentThread()==owner)retired=true;
    }
    private OriginalVanillaSprintMovementReader(){}
}
