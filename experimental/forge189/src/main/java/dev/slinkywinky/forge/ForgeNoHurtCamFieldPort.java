package dev.slinkywinky.forge;

import dev.slinkywinky.NoHurtCamFieldActions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;

/**
 * R376: typed Forge 1.8.9 adapter for the recovered No Hurt Cam
 * EntityLivingBase.maxHurtTime field.
 *
 * The archived Java reference uses direct maxHurtTime access. No reflection,
 * guessed obfuscated offsets, JNI or active render hook is required to
 * compile this development-only adapter.
 *
 * This class does NOT register an event handler or enable No Hurt Cam.
 * A future source-attested client pre-render owner must supply permission,
 * generation, and release the old target before world/player replacement.
 */
public final class ForgeNoHurtCamFieldPort implements NoHurtCamFieldActions.Port {
    private final Minecraft minecraft;
    private final WorldClient world;
    private final EntityPlayerSP player;
    private final Thread owner;

    public ForgeNoHurtCamFieldPort(Minecraft current) {
        if (current == null || current.theWorld == null ||
            current.thePlayer == null || !current.theWorld.isRemote ||
            !current.isCallingFromMinecraftThread())
            throw new IllegalStateException("R376 requires current Minecraft client owner");
        minecraft=current;
        world=current.theWorld;
        player=current.thePlayer;
        owner=Thread.currentThread();
    }

    /** Null rather than a fabricated identity if the client world is absent. */
    public static ForgeNoHurtCamFieldPort currentOrNull(Minecraft current) {
        if (current == null || current.theWorld == null ||
            current.thePlayer == null || !current.theWorld.isRemote ||
            !current.isCallingFromMinecraftThread())
            return null;
        return new ForgeNoHurtCamFieldPort(current);
    }

    /**
     * R377: capture an old-player cleanup lease WHILE the player is still
     * current. Once the world swaps, this separate Port can only restore
     * an outstanding MAX sentinel on that exact old EntityPlayerSP.
     * It cannot write MAX or touch an unrelated newer player.
     */
    public NoHurtCamFieldActions.Port restorationOnly() {
        assertCurrent();
        return new RestorationOnlyPort(world,player,owner);
    }

    private static final class RestorationOnlyPort
            implements NoHurtCamFieldActions.Port {
        private final WorldClient oldWorld;
        private final EntityPlayerSP oldPlayer;
        private final Thread owner;

        private RestorationOnlyPort(WorldClient world,
                EntityPlayerSP player,Thread ownerThread) {
            oldWorld=world;
            oldPlayer=player;
            owner=ownerThread;
        }

        private void assertOwner() {
            if (Thread.currentThread()!=owner)
                throw new IllegalStateException(
                    "R377 stale-player cleanup on a foreign thread");
        }

        @Override public Object worldIdentity() {
            assertOwner();
            return oldWorld;
        }
        @Override public Object playerIdentity() {
            assertOwner();
            return oldPlayer;
        }
        @Override public int readMaxHurtTime() {
            assertOwner();
            return oldPlayer.maxHurtTime;
        }
        @Override public void writeMaxHurtTime(int value) {
            assertOwner();
            // Cannot be repurposed as an old-world active pre-render Port.
            // If another component changed the field, its value wins.
            if (value<0 || value==NoHurtCamFieldActions.SENTINEL ||
                oldPlayer.maxHurtTime!=NoHurtCamFieldActions.SENTINEL)
                throw new IllegalStateException(
                    "R377 cleanup-only Port cannot apply a stale sentinel");
            oldPlayer.maxHurtTime=value;
        }
    }

    private void assertCurrent() {
        if (Thread.currentThread() != owner ||
            !minecraft.isCallingFromMinecraftThread() ||
            minecraft.theWorld != world ||
            minecraft.thePlayer != player)
            throw new IllegalStateException(
                "R376 wrong thread or stale Minecraft player field");
    }

    @Override public Object worldIdentity() {
        assertCurrent();
        return world;
    }

    @Override public Object playerIdentity() {
        assertCurrent();
        return player;
    }

    @Override public int readMaxHurtTime() {
        assertCurrent();
        return player.maxHurtTime;
    }

    @Override public void writeMaxHurtTime(int value) {
        assertCurrent();
        if (value < 0)
            throw new IllegalArgumentException("Invalid No Hurt Cam restore value");
        player.maxHurtTime=value;
    }
}
