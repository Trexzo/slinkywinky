package dev.slinkywinky;

import java.util.Arrays;

/**
 * R204: a read-only Java 8 host boundary to native Sprint decision proposals.
 * This class never calls Minecraft, presses keys, changes movement or installs
 * JNI/JVMTI hooks. Call only on the admitted game/preview owner thread.
 */
public final class SprintObservationProbe implements AutoCloseable {
    static { System.loadLibrary("slinkywinky_jni"); }

    private static native long nativeCreate();
    // R224: strictly read-only, session-bound same-client-tick Strafe query.
    private static native double[] nativeObserveStrafe(
        long handle,long generation,long tick,
        boolean world,boolean player,boolean sprinting,
        float forward,float strafe,float yaw,boolean onGround,
        boolean jumpPhase,double motionX,double motionY,double motionZ);
    private static native float[] nativeObserve(
        long handle, long[] clocks, int[] flags,
        double[] coordinates, float[] rotation, float[] movement);
    private static native void nativeClose(long handle);
    private static native void nativeSetEnabled(long handle, boolean enabled);
    private static native void nativeSetSettings(long handle, int mask);
    private static native long[] nativeControlState(long handle);
    private static native void nativeSetModuleEnabled(
        long handle, String canonicalName, boolean enabled);
    private static native long[] nativeModuleControlState(
        long handle, String canonicalName);
    private static native void nativeSetNoSlowSettings(
        long handle, float bow, float sword, float consumable);
    private static native float[] nativeObserveModules(
        long handle, long[] clocks, int[] flags,
        double[] coordinates, float[] rotation, float[] movement,
        int[] moduleContext, float[] passiveNoSlowSettings);
    // R389: extended, opt-in typed event-18 policy proposals; legacy ABI stays.
    private static native float[] nativeObserveFourModules(
        long handle, long[] clocks, int[] flags,
        double[] coordinates, float[] rotation, float[] movement,
        int[] moduleContext, float[] passiveNoSlowSettings,
        int[] antiDebuffContext);
    private static native void nativeSetAntiDebuffSettings(
        long handle, boolean blindness, boolean nausea);
    private static native long[] nativeAntiDebuffSettings(long handle);
    // R450: one native lock and one first-party owner snapshot across all
    // four module bits plus both Effects settings, not five JNI reads.
    private static native long[] nativeExpandedOwnerEffects(long handle);

    public static final class Decision {
        public final boolean admitted, worldReady, sessionTransition;
        public final boolean proposedKeyPressed, hasSprinting, proposedSprinting;
        public final boolean hasSpeed, proposeSetSprinting;
        public final float proposedSpeed;

        private Decision(float[] values) {
            if (values == null || values.length != 9)
                throw new IllegalStateException("Invalid Sprint native decision length");
            for (float value : values)
                if (Float.isNaN(value) || Float.isInfinite(value))
                    throw new IllegalStateException("Nonfinite Sprint preview decision");
            for (int i = 0; i < values.length; i++)
                if (i != 7 && values[i] != 0 && values[i] != 1)
                    throw new IllegalStateException("Malformed boolean Sprint decision");
            admitted = values[0] != 0;
            worldReady = values[1] != 0;
            sessionTransition = values[2] != 0;
            proposedKeyPressed = values[3] != 0;
            hasSprinting = values[4] != 0;
            proposedSprinting = values[5] != 0;
            hasSpeed = values[6] != 0;
            proposedSpeed = values[7];
            proposeSetSprinting = values[8] != 0;
        }
    }

    // Canonical name is shared with the native module manager and
    // the first-party module_control_contract.hpp, not the GUI demo flag.
    public static final String MODULE_NAME = "Sprint";
    public static final String NO_JUMP_DELAY = "No Jump Delay";
    public static final String NO_SLOW = "No Slow";
    public static final String ANTI_DEBUFF = "Anti Debuff";
    private static final String[] CONTROLLED_MODULES = {
        NO_JUMP_DELAY, NO_SLOW, MODULE_NAME
    };

    public static String[] controlledModuleNames() {
        return CONTROLLED_MODULES.clone();
    }

    /** R389 four-owner catalogue; older three-module JNI snapshots retained. */
    public static String[] expandedControlledModuleNames() {
        return new String[]{ NO_JUMP_DELAY, NO_SLOW, MODULE_NAME, ANTI_DEBUFF };
    }

    public static final class StrafeDecision {
        public final boolean admitted,hasProposal;
        public final double proposedX,proposedY,proposedZ;
        private StrafeDecision(double[] a) {
            if(a==null || a.length!=5 ||
               (a[0]!=0.0 && a[0]!=1.0) ||
               (a[1]!=0.0 && a[1]!=1.0) ||
               (a[0]==0.0 && a[1]!=0.0))
                throw new IllegalStateException("Invalid R224 Strafe native receipt");
            for(double value:a)
                if(Double.isNaN(value)||Double.isInfinite(value))
                    throw new IllegalStateException("Nonfinite R224 motion");
            admitted=a[0]==1.0;hasProposal=a[1]==1.0;
            proposedX=a[2];proposedY=a[3];proposedZ=a[4];
            if(!hasProposal && (proposedX!=0 || proposedY!=0 || proposedZ!=0))
                throw new IllegalStateException("R224 unowned motion data");
        }
    }

    /**
     * Same native owner/session after an admitted observe() tick.
     * No game writes or JNI callback hooks; the original Slinky event21/22
     * phases have NOT been recovered from this Forge player-tick sample.
     */
    public synchronized StrafeDecision observeStrafe(
            long generation,long tick,boolean world,boolean player,
            boolean sprinting,float forward,float strafe,float yaw,
            boolean onGround,boolean jumpPhase,
            double motionX,double motionY,double motionZ) {
        assertOwner();
        assertOpen();
        if(generation<=0 || tick<=0 ||
           (player && !world))
            throw new IllegalArgumentException("R224 invalid world/tick");
        return new StrafeDecision(nativeObserveStrafe(
            handle,generation,tick,world,player,sprinting,
            forward,strafe,yaw,onGround,jumpPhase,motionX,motionY,motionZ));
    }

    public static final class ControlState {
        public final boolean requestedEnabled, activeInWorld, settingsOverride;
        public final long worldGeneration;
        public final String moduleName;

        private ControlState(long[] values, String name) {
            if (values == null || values.length != 5 || values[0] != 1 ||
                values[4] < 0)
                throw new IllegalStateException("Unsupported native module-control contract");
            for (int i = 1; i <= 3; ++i)
                if (values[i] != 0 && values[i] != 1)
                    throw new IllegalStateException("Malformed native module state");
            moduleName = name;
            requestedEnabled = values[1] == 1;
            activeInWorld = values[2] == 1;
            settingsOverride = values[3] == 1;
            worldGeneration = values[4];
        }
    }

    /**
     * Owner-thread-only request. A GUI must use the state() snapshot,
     * never assume a button click itself enabled a native module.
     */
    public synchronized void setEnabled(boolean enabled) {
        assertOwner();
        assertOpen();
        nativeSetEnabled(handle, enabled);
    }

    /**
     * Canonical Sprint controls: in GUI, using an item, backward,
     * sideways. These replace older passive/preview-only flag values.
     * Neither this method nor any native policy directly changes the game.
     */
    public synchronized void setSettings(
            boolean inGui, boolean usingItem,
            boolean backwards, boolean sideways) {
        assertOwner();
        assertOpen();
        final int mask = (inGui ? 1 : 0) | (usingItem ? 2 : 0) |
                         (backwards ? 4 : 0) | (sideways ? 8 : 0);
        nativeSetSettings(handle, mask);
    }

    public synchronized ControlState state() {
        assertOwner();
        assertOpen();
        return new ControlState(nativeControlState(handle), MODULE_NAME);
    }

    private void assertOpen() {
        if (handle == 0)
            throw new IllegalStateException("Sprint module-control session closed");
    }

    private final Thread owner = Thread.currentThread();
    private long handle;

    public SprintObservationProbe() {
        handle = nativeCreate();
        if (handle == 0) throw new IllegalStateException("Native Sprint preview unavailable");
    }

    /**
     * flags: [observationFlags, guiOpen, alreadySprinting, usingItem,
     *         whileInGui, whileUsingItem, whileBackwards, whileSideways].
     * clocks: [monotonicMs, worldGeneration], coords: eye and ray target XYZ.
     * movement: [forward, strafe, speed]. Output is a decision, never an action.
     */
    public synchronized Decision observe(
            long[] clocks, int[] flags, double[] coordinates,
            float[] rotation, float[] movement) {
        assertOwner();
        if (handle == 0) throw new IllegalStateException("Sprint preview closed");
        if (clocks == null || clocks.length != 2 ||
            flags == null || flags.length != 8 ||
            coordinates == null || coordinates.length != 6 ||
            rotation == null || rotation.length != 2 ||
            movement == null || movement.length != 3)
            throw new IllegalArgumentException("Incorrect read-only Sprint snapshot shape");
        return new Decision(nativeObserve(handle, clocks, flags,
                                          coordinates, rotation, movement));
    }

    /**
     * Canonical module toggle, acknowledged by the owner-thread native
     * event manager; never modifies Minecraft input or motion directly.
     */
    public synchronized void setModuleEnabled(String name, boolean enabled) {
        assertOwner();
        assertOpen();
        requireKnownModule(name);
        nativeSetModuleEnabled(handle, name, enabled);
    }

    public synchronized ControlState moduleState(String name) {
        assertOwner();
        assertOpen();
        requireKnownModule(name);
        return new ControlState(nativeModuleControlState(handle, name), name);
    }

    public synchronized ControlState[] moduleStates() {
        assertOwner();
        assertOpen();
        ControlState[] result = new ControlState[CONTROLLED_MODULES.length];
        for (int i = 0; i < result.length; ++i) {
            String name = CONTROLLED_MODULES[i];
            result[i] = new ControlState(
                nativeModuleControlState(handle, name), name);
        }
        return result;
    }

    // R450: immutable owner-coherent four-module + native settings state.
    // The JNI snapshot is one locked read on the actual native owner
    // thread. This is not a GUI authority or an original event-hook proof.
    public static final class ExpandedOwnerEffectsSnapshot {
        public final long generation;
        public final int requestedMask,activeMask,settingsOverrideMask;
        public final boolean antiDebuffOverridden,blindness,nausea;
        private final ControlState[] states;

        private ExpandedOwnerEffectsSnapshot(long[] values) {
            if(values==null || values.length!=8 || values[0]!=1 ||
               values[1]<0 || values[2]<0 || values[2]>15 ||
               values[3]<0 || values[3]>15 ||
               values[4]<0 || values[4]>15 ||
               (values[3]&~values[2])!=0 ||
               (values[5]!=0 && values[5]!=1) ||
               (values[6]!=0 && values[6]!=1) ||
               (values[7]!=0 && values[7]!=1) ||
               ((values[4]&8)!=0)!=(values[5]==1) ||
               (values[5]==0 && (values[6]!=0 || values[7]!=0)))
                throw new IllegalStateException(
                    "R450 malformed atomic native owner/effects snapshot");
            generation=values[1];
            requestedMask=(int)values[2];
            activeMask=(int)values[3];
            settingsOverrideMask=(int)values[4];
            antiDebuffOverridden=values[5]==1;
            blindness=values[6]==1;
            nausea=values[7]==1;
            final String[] names=expandedControlledModuleNames();
            states=new ControlState[names.length];
            for(int i=0;i<states.length;++i) {
                final int bit=1<<i;
                states[i]=new ControlState(new long[]{
                    1L,
                    (requestedMask&bit)!=0 ? 1L:0L,
                    (activeMask&bit)!=0 ? 1L:0L,
                    (settingsOverrideMask&bit)!=0 ? 1L:0L,
                    generation},names[i]);
            }
        }
        public ControlState[] moduleStates() {
            return states.clone();
        }
        public AntiDebuffSettingsSnapshot antiDebuffSettings() {
            return new AntiDebuffSettingsSnapshot(new long[]{
                1L,antiDebuffOverridden?1L:0L,
                blindness?1L:0L,nausea?1L:0L,generation});
        }
    }

    public synchronized ExpandedOwnerEffectsSnapshot expandedOwnerEffectsSnapshot() {
        assertOwner();
        assertOpen();
        return new ExpandedOwnerEffectsSnapshot(
            nativeExpandedOwnerEffects(handle));
    }

    // R389 compatibility: same four canonical names and ControlState ABI.
    // R450 tightens it to one JNI snapshot instead of four timed reads.
    public synchronized ControlState[] expandedModuleStates() {
        return expandedOwnerEffectsSnapshot().moduleStates();
    }

    /** R443: immutable JNI owner state; GUI preview flags are not authority. */
    public static final class AntiDebuffSettingsSnapshot {
        public final boolean overridden,blindness,nausea;
        public final long generation;
        private AntiDebuffSettingsSnapshot(long[] state) {
            if(state==null || state.length!=5 || state[0]!=1 ||
               state[4]<0 ||
               (state[1]!=0 && state[1]!=1) ||
               (state[2]!=0 && state[2]!=1) ||
               (state[3]!=0 && state[3]!=1) ||
               (state[1]==0 && (state[2]!=0 || state[3]!=0)))
                throw new IllegalStateException(
                    "R443 malformed native Anti Debuff settings snapshot");
            overridden=state[1]==1;
            blindness=state[2]==1;
            nausea=state[3]==1;
            generation=state[4];
        }
    }
    public synchronized AntiDebuffSettingsSnapshot antiDebuffSettings() {
        assertOwner();
        assertOpen();
        return new AntiDebuffSettingsSnapshot(nativeAntiDebuffSettings(handle));
    }
    public synchronized void setAntiDebuffSettings(
            boolean blindness, boolean nausea) {
        assertOwner();
        assertOpen();
        nativeSetAntiDebuffSettings(handle, blindness, nausea);
        final AntiDebuffSettingsSnapshot selected=antiDebuffSettings();
        if(!selected.overridden || selected.blindness!=blindness ||
           selected.nausea!=nausea)
            throw new IllegalStateException("R443 Anti Debuff settings ACK mismatch");
    }

    public synchronized void setNoSlowSettings(
            float bow, float sword, float consumable) {
        assertOwner();
        assertOpen();
        if (Float.isNaN(bow) || Float.isInfinite(bow) || bow < 0 ||
            Float.isNaN(sword) || Float.isInfinite(sword) || sword < 0 ||
            Float.isNaN(consumable) || Float.isInfinite(consumable) ||
            consumable < 0)
            throw new IllegalArgumentException("Invalid No Slow multiplier");
        nativeSetNoSlowSettings(handle, bow, sword, consumable);
    }

    /**
     * The legacy observe() remains the 9-float Sprint-only JNI ABI.
     * The extended typed ABI adds No Jump Delay and No Slow observations
     * to the SAME admitted native event dispatch. moduleContext fields:
     * [inGame, observedJumpTicks, usingItem, heldItemPresent, itemId].
     * In-game/usingItem values must agree with the existing flags.
     */
    public synchronized ModuleDecision observeModules(
            long[] clocks, int[] flags, double[] coordinates,
            float[] rotation, float[] movement,
            int[] moduleContext, float[] passiveNoSlowSettings) {
        assertOwner();
        assertOpen();
        if (clocks == null || clocks.length != 2 ||
            flags == null || flags.length != 8 ||
            coordinates == null || coordinates.length != 6 ||
            rotation == null || rotation.length != 2 ||
            movement == null || movement.length != 3 ||
            moduleContext == null || moduleContext.length != 5 ||
            passiveNoSlowSettings == null || passiveNoSlowSettings.length != 3)
            throw new IllegalArgumentException("Invalid typed module frame dimensions");
        return new ModuleDecision(nativeObserveModules(
            handle, clocks, flags, coordinates, rotation, movement,
            moduleContext, passiveNoSlowSettings));
    }

    /**
     * R389 experimental native event-18 read-only proposals.
     * antiDebuffContext: [sourceEvent, independentlyAuthenticated,
     * blindnessSetting, nauseaSetting, blindnessEffectActive].
     * [0,0,0,0,0] means no event on an absent-world frame.
     * [18,1,...] is a caller assertion, NOT original-source attestation.
     */
    public synchronized FourModuleDecision observeFourModules(
            long[] clocks, int[] flags, double[] coordinates,
            float[] rotation, float[] movement,
            int[] moduleContext, float[] passiveNoSlowSettings,
            int[] antiDebuffContext) {
        assertOwner();
        assertOpen();
        if (clocks == null || clocks.length != 2 ||
            flags == null || flags.length != 8 ||
            coordinates == null || coordinates.length != 6 ||
            rotation == null || rotation.length != 2 ||
            movement == null || movement.length != 3 ||
            moduleContext == null || moduleContext.length != 5 ||
            passiveNoSlowSettings == null || passiveNoSlowSettings.length != 3 ||
            antiDebuffContext == null || antiDebuffContext.length != 5)
            throw new IllegalArgumentException("Invalid R389 typed module frame");
        return new FourModuleDecision(nativeObserveFourModules(
            handle, clocks, flags, coordinates, rotation, movement,
            moduleContext, passiveNoSlowSettings, antiDebuffContext));
    }

    public static final class FourModuleDecision {
        public final ModuleDecision existing;
        public final boolean clearBlindnessDuration, clearPortalFields;
        private FourModuleDecision(float[] values) {
            if (values == null || values.length != 17 ||
                (values[15] != 0 && values[15] != 1) ||
                (values[16] != 0 && values[16] != 1))
                throw new IllegalStateException("R389 invalid native decision ABI");
            existing = new ModuleDecision(Arrays.copyOf(values,15));
            clearBlindnessDuration = values[15] == 1;
            clearPortalFields = values[16] == 1;
            if (!existing.sprint.admitted &&
                (clearBlindnessDuration || clearPortalFields))
                throw new IllegalStateException("Unadmitted Anti Debuff proposal");
        }
    }

    public static final class ModuleDecision {
        public final Decision sprint;
        public final boolean hasJumpTicks, noSlowEvaluated, replaceInput;
        public final int proposedJumpTicks;
        public final float proposedStrafe, proposedForward;

        private ModuleDecision(float[] values) {
            if (values == null || values.length != 15)
                throw new IllegalStateException("Incorrect three-module JNI result length");
            for (float v : values)
                if (Float.isNaN(v) || Float.isInfinite(v))
                    throw new IllegalStateException("Nonfinite native module decision");
            for (int i : new int[]{9,11,12})
                if (values[i] != 0 && values[i] != 1)
                    throw new IllegalStateException("Malformed native module flag");
            sprint = new Decision(Arrays.copyOf(values, 9));
            hasJumpTicks = values[9] == 1;
            if (values[10] < Integer.MIN_VALUE || values[10] > Integer.MAX_VALUE ||
                values[10] != (float)(int)values[10])
                throw new IllegalStateException("Malformed native jump counter");
            proposedJumpTicks = (int)values[10];
            noSlowEvaluated = values[11] == 1;
            replaceInput = values[12] == 1;
            if (replaceInput && !noSlowEvaluated)
                throw new IllegalStateException("No Slow replaced input without callback");
            proposedStrafe = values[13];
            proposedForward = values[14];
        }
    }

    private static void requireKnownModule(String name) {
        if (!MODULE_NAME.equals(name) && !NO_JUMP_DELAY.equals(name) &&
            !NO_SLOW.equals(name) && !ANTI_DEBUFF.equals(name))
            throw new IllegalArgumentException("Unknown canonical module name");
    }

    private void assertOwner() {
        if (Thread.currentThread() != owner)
            throw new IllegalStateException("Sprint preview called from non-owner thread");
    }

    @Override public synchronized void close() {
        assertOwner();
        if (handle != 0) {
            nativeClose(handle);
            handle = 0;
        }
    }
}
