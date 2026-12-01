package dev.slinkywinky.forge;

import dev.slinkywinky.NoHurtCamFieldActions;
import dev.slinkywinky.NoHurtCamRenderLease;
import java.io.File;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * R379: deliberately isolated Minecraft 1.8.9 No Hurt Cam field trial.
 *
 * FML's Minecraft.runGameLoop patch posts RenderTickEvent.START before
 * EntityRenderer.updateCameraAndRender and END after it. The restored
 * Java reference's pre-render field action is therefore tested at a
 * real pre-camera render boundary, not a late overlay or player tick.
 *
 * The trial is wholly INERT unless the ForgePreview initializer
 * explicitly opts in through -Dslinkywinky.r379NoHurtCamForgeTrial=true
 * AND a named temporary gameDir and dummy session R379Offline are present.
 * It caps field mutation to six render frames in a local integrated world,
 * automatically restores the original field, and never enables a module
 * or connects to a multiplayer server.
 */
public final class ForgeNoHurtCamRenderTrial {
    private static final String PROPERTY="slinkywinky.r379NoHurtCamForgeTrial";
    private static final String PREFIX="slinkywinky-r379-independent-forge-";
    private final Minecraft mc;
    private final Thread owner;
    private final NoHurtCamRenderLease lease=new NoHurtCamRenderLease(6);
    private Object lastWorld,lastPlayer;
    private long generation;
    private int menuTicks, admittedStarts, verifiedEnds, expectedRestored;
    private boolean worldRequested,frameOpen,finished,loggedStart;
    private ForgeNoHurtCamFieldPort activeFrame;

    public ForgeNoHurtCamRenderTrial(Minecraft minecraft) {
        if (!Boolean.getBoolean(PROPERTY) || minecraft==null ||
            minecraft.mcDataDir==null || minecraft.getSession()==null)
            throw new IllegalStateException("R379 local trial requires opt-in");
        try {
            final File home=minecraft.mcDataDir.getCanonicalFile();
            final File temp=new File(System.getProperty("java.io.tmpdir"))
                .getCanonicalFile();
            final String name=home.getName();
            if (!temp.equals(home.getParentFile()) ||
                !name.matches("slinkywinky-r379-independent-forge-[A-Za-z0-9._-]+") ||
                !"R379Offline".equals(minecraft.getSession().getUsername()))
                throw new IllegalStateException(
                    "R379 requires exact TEMP gameDir and offline dummy identity");
        } catch (IOException error) {
            throw new IllegalStateException("R379 invalid TEMP gameDir",error);
        }
        owner=Thread.currentThread();
        mc=minecraft;
        System.out.println("[SlinkyWinkyPreview] R379_NO_HURT_CAM_TEMP_GATE_PASS");
    }

    private void ownerOnly() {
        if (Thread.currentThread()!=owner ||
            !mc.isCallingFromMinecraftThread())
            throw new IllegalStateException("R379 wrong Minecraft render owner");
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase!=TickEvent.Phase.END || finished)return;
        ownerOnly();
        if (!worldRequested && mc.theWorld==null &&
            mc.currentScreen instanceof GuiMainMenu &&
            ++menuTicks>=30) {
            worldRequested=true;
            System.out.println("[SlinkyWinkyPreview] R379_LOCAL_WORLD_REQUESTED");
            mc.launchIntegratedServer("R379-local-only",
                "No Hurt Cam isolated source trial",
                new WorldSettings(379L,WorldSettings.GameType.CREATIVE,
                    false,false,WorldType.FLAT));
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (finished)return;
        ownerOnly();
        try {
            if (event.phase==TickEvent.Phase.END) {
                if (!frameOpen)return;
                // R380: the real vanilla renderer has just returned.
                // A mere START write is not evidence that the sentinel
                // survived the camera render. Verify the SAME player.
                if (activeFrame==null ||
                    activeFrame.readMaxHurtTime()!=Integer.MAX_VALUE)
                    throw new IllegalStateException(
                        "R380 sentinel missing after vanilla camera render");
                ++verifiedEnds;
                frameOpen=false;
                if (!lease.end(true))
                    throw new IllegalStateException("R380 render END unacknowledged");
                if (lease.closed()) {
                    finished=true;
                    if (admittedStarts!=6 || lease.ends()!=6 ||
                        verifiedEnds!=6 || lease.hasPendingRestore() ||
                        activeFrame.readMaxHurtTime()!=expectedRestored)
                        throw new IllegalStateException(
                            "R380 original field not restored after renderer");
                    System.out.println("[SlinkyWinkyPreview] "+
                        "R380_REAL_FORGE_RENDER_FIELD_RESTORE_PASS "+
                        "starts="+admittedStarts+" verifiedEnds="+verifiedEnds+
                        " restoredValue="+expectedRestored+
                        " modulePacketWrites=0");
                    // R381: exit the *isolated ForgeGradle client* only
                    // after six real renderer END readbacks and restoration.
                    // Ordinary preview and the independent R379 launcher
                    // never request automatic application shutdown.
                    if (Boolean.getBoolean("slinkywinky.r381ExitAfterProof")) {
                        System.out.println("[SlinkyWinkyPreview] "+
                            "R381_DEV_CLIENT_CLEAN_EXIT_AFTER_FIELD_RESTORE_PASS");
                        mc.shutdown();
                    }
                }
                activeFrame=null;
                return;
            }
            if (event.phase!=TickEvent.Phase.START)return;
            if (mc.theWorld==null || mc.thePlayer==null) {
                // A switched-out world can still own the old maxHurtTime.
                // The cleanup-only Port is held by the lease; no new
                // world/player reference is needed to restore the old one.
                if (admittedStarts>0) {
                    lease.close();
                    if (lease.hasPendingRestore())
                        throw new IllegalStateException(
                            "R380 world-loss cleanup unconfirmed");
                    finished=true;
                    System.out.println("[SlinkyWinkyPreview] "+
                        "R380_WORLD_LOSS_OLD_FIELD_RESTORE_PASS");
                }
                return;
            }
            if (!mc.isSingleplayer() || !mc.theWorld.isRemote)
                throw new IllegalStateException(
                    "R379 refuses multiplayer/world server owner");
            final ForgeNoHurtCamFieldPort current=
                new ForgeNoHurtCamFieldPort(mc);
            if (mc.theWorld!=lastWorld || mc.thePlayer!=lastPlayer) {
                lastWorld=mc.theWorld;
                lastPlayer=mc.thePlayer;
                ++generation;
            }
            final int before=current.readMaxHurtTime();
            // The first trial frame must have a real non-sentinel value
            // to restore. Never misattribute another module's MAX lease.
            if (!loggedStart && before==Integer.MAX_VALUE)
                throw new IllegalStateException(
                    "R380 cannot attribute pre-existing MAX sentinel");
            if (before!=Integer.MAX_VALUE)
                expectedRestored=before;
            final NoHurtCamFieldActions.Port cleanup=current.restorationOnly();
            if (!lease.start(current,cleanup,generation,true,true))
                throw new IllegalStateException("R380 source START refused");
            if (current.readMaxHurtTime()!=Integer.MAX_VALUE)
                throw new IllegalStateException(
                    "R380 MAX write not observed before renderer");
            activeFrame=current;
            frameOpen=true;
            ++admittedStarts;
            if (!loggedStart) {
                loggedStart=true;
                System.out.println("[SlinkyWinkyPreview] "+
                    "R380_REAL_FORGE_RENDER_START_FIELD_APPLIED");
            }
        } catch (RuntimeException | LinkageError error) {
            finished=true;
            try {lease.close();}
            catch(RuntimeException cleanup) {
                error.addSuppressed(cleanup);
            }
            System.err.println("[SlinkyWinkyPreview] "+
                "R380_NO_HURT_CAM_SOURCE_TRIAL_FAIL "+error);
            throw error;
        }
    }
}
