package dev.slinkywinky.forge;

import com.mojang.authlib.GameProfile;
import java.io.File;
import java.io.IOException;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * R1027: a single synthetic offline EntityOtherPlayerMP placed ahead of the
 * REAL Minecraft 1.8.9 WorldClient in a disposable CI-only profile.
 * The fixture writes client-world state exactly once; the actual R300
 * sampler, R299 first-party C++ JNI and R307 event-7 renderer remain read-only.
 *
 * The fixture is NOT a real network-connected player, an original
 * commercial SlinkyWorld event, or a released Player ESP feature.
 */
public final class ForgeR1027RealPlayerScreenFixture {
    private static final String PROPERTY="slinkywinky.r1027RealPlayerScreenCi";
    private static final UUID FIXTURE_UUID=UUID.fromString(
        "bc748516-34b8-4d01-a2fe-34106d2ab5fc");
    private static final int ENTITY_ID=-1027;
    private final Minecraft mc;
    private final Thread owner=Thread.currentThread();
    private Object sourceWorld,sourcePlayer;
    private EntityOtherPlayerMP fixture;
    private boolean inserted,finished;
    private int ticks;
    // R1050 exact CI-only second world: client dummy belongs to the
    // WorldClient and must not survive its first unload.
    private int r1050UnloadedWorlds;
    /** CI-only real WorldClient change, never a network player's health. */
    public void r1064MutateHealth() {
        if(finished||!inserted||fixture==null||r1050UnloadedWorlds!=1||
           Thread.currentThread()!=owner||!mc.isCallingFromMinecraftThread()||
           mc.theWorld==null||mc.thePlayer==null||
           mc.theWorld!=sourceWorld||mc.thePlayer!=sourcePlayer||
           mc.theWorld.getEntityByID(ENTITY_ID)!=fixture||
           !mc.theWorld.playerEntities.contains(fixture)||
           !"true".equals(System.getenv("GITHUB_ACTIONS"))||
           !"1".equals(System.getenv("SLINKYWINKY_R1064_DYNAMIC_HEALTH_CI"))||
           !Boolean.getBoolean("slinkywinky.r1056TwoPaletteCi")||
           Math.abs(fixture.getHealth()-12.0f)>.001f)
            throw new IllegalStateException("R1064 wrong source/owner/health state");
        fixture.setHealth(8.0f);
        if(Math.abs(fixture.getHealth()-8.0f)>.001f)
            throw new IllegalStateException("R1064 real dummy health write failed");
        System.out.println("R1064_REAL_CLIENT_FIXTURE_HEALTH_CHANGED "+
            "world=2 actualEntityOtherPlayerMP=1 health=8 nativePending=1 "+
            "originalNetworkPlayer=UNVERIFIED");
    }

    public ForgeR1027RealPlayerScreenFixture(Minecraft client) {
        if(client==null || client.getSession()==null ||
           !client.isCallingFromMinecraftThread() ||
           !Boolean.getBoolean(PROPERTY) ||
           !"true".equals(System.getenv("GITHUB_ACTIONS")) ||
           !"1".equals(System.getenv("SLINKYWINKY_R1027_PLAYER_SCREEN_CI")) ||
           !"R307Offline".equals(client.getSession().getUsername()))
            throw new IllegalStateException("R1027 player fixture CI consent denied");
        try {
            File temp=new File(System.getProperty("java.io.tmpdir")).getCanonicalFile();
            File game=client.mcDataDir.getCanonicalFile();
            if(!temp.equals(game.getParentFile()) ||
               !"slinkywinky-r307-independent-forge-R1027CI".equals(game.getName()))
                throw new IllegalStateException("R1027 noncanonical CI gameDir");
        } catch(IOException ex) {
            throw new IllegalStateException("R1027 invalid client path",ex);
        }
        mc=client;
    }
    private void fail(String why) {
        if(finished)return;
        finished=true;
        System.err.println("R1027_REAL_PLAYER_ESP_FIXTURE_ABORT cause="+why+
            " fixtureClientWorldWritesAtMost1=1 originalPlayerNetwork=UNVERIFIED");
        mc.shutdown();
    }
    @SubscribeEvent public void onClientTick(TickEvent.ClientTickEvent event) {
        if(finished || event.phase!=TickEvent.Phase.END)return;
        if(Thread.currentThread()!=owner || !mc.isCallingFromMinecraftThread()) {
            fail("wrongClientThread");return;
        }
        if(inserted && (sourceWorld!=mc.theWorld || sourcePlayer!=mc.thePlayer ||
           mc.theWorld==null || mc.thePlayer==null || mc.theWorld.isRemote==false)) {
            // R1050: strictly separate full second WorldClient test. The
            // first disposable dummy must be re-created in world two; it is
            // never migrated between worlds or treated as a real user.
            if(Boolean.getBoolean("slinkywinky.r1050TwoWorldStyledCi") &&
               "true".equals(System.getenv("GITHUB_ACTIONS")) &&
               "1".equals(System.getenv("SLINKYWINKY_R1050_TWO_WORLD_CI")) &&
               "1".equals(System.getenv("SLINKYWINKY_R1043_STYLED_UNLOAD_CI")) &&
               "1".equals(System.getenv("SLINKYWINKY_R1034_STYLED_SCREEN_CI")) &&
               "1".equals(System.getenv("SLINKYWINKY_R1027_PLAYER_SCREEN_CI")) &&
               mc.theWorld==null && mc.thePlayer==null && fixture!=null) {
                ++r1050UnloadedWorlds;
                if(r1050UnloadedWorlds>2) {
                    fail("unexpectedThirdCIWorld");return;
                }
                System.out.println(
                    "R1050_REAL_PLAYER_FIXTURE_WORLD_RETIRED "+
                    "world="+r1050UnloadedWorlds+
                    " twoDistinctClientWorldFixtures=1 "+
                    "originalNetworkPlayer=UNVERIFIED");
                if(r1050UnloadedWorlds==2) {
                    finished=true;
                } else {
                    sourceWorld=sourcePlayer=null;
                    fixture=null;inserted=false;ticks=0;
                }
                return;
            }
            // R1043 only: the ForgePreview owner deliberately unloads this
            // disposable integrated-server CI world after 64 styled frames.
            // Never authorize an unrelated replacement or live-network world.
            if(Boolean.getBoolean("slinkywinky.r1043StyledUnloadCi") &&
               "true".equals(System.getenv("GITHUB_ACTIONS")) &&
               "1".equals(System.getenv("SLINKYWINKY_R1043_STYLED_UNLOAD_CI")) &&
               "1".equals(System.getenv("SLINKYWINKY_R1034_STYLED_SCREEN_CI")) &&
               "1".equals(System.getenv("SLINKYWINKY_R1027_PLAYER_SCREEN_CI")) &&
               mc.theWorld==null && mc.thePlayer==null && fixture!=null) {
                finished=true;
                System.out.println("R1043_REAL_CLIENT_PLAYER_FIXTURE_OWNER_UNLOADED "+
                    "worldAbsent=1 originalNetworkPlayer=UNVERIFIED");
                return;
            }
            fail("worldOrOwnerChanged");return;
        }
        if(mc.theWorld==null || mc.thePlayer==null || !mc.isSingleplayer() ||
           !mc.theWorld.isRemote || mc.currentScreen instanceof GuiMainMenu)
            return;
        if(inserted) {
            if(mc.theWorld.playerEntities.contains(fixture)) {
                if(ticks++==31)
                    System.out.println("R1027_REAL_CLIENT_PLAYER_FIXTURE_VISIBLE "+
                        "source=WorldClient playerPresent=1 clientFixtureWrites=1");
            } else {
                fail("fixtureMissingFromRealWorld");return;
            }
            if(ticks>1600)fail("nativePlayerAcceptanceTimeout");
            return;
        }
        if(++ticks<30)return;
        sourceWorld=mc.theWorld;sourcePlayer=mc.thePlayer;
        try {
            final EntityOtherPlayerMP candidate=new EntityOtherPlayerMP(
                mc.theWorld,new GameProfile(FIXTURE_UUID,"R1027Dummy"));
            final double yaw=Math.toRadians(mc.thePlayer.rotationYaw);
            final double x=mc.thePlayer.posX-Math.sin(yaw)*5.0+
                Math.cos(yaw)*0.45;
            final double y=mc.thePlayer.posY;
            final double z=mc.thePlayer.posZ+Math.cos(yaw)*5.0+
                Math.sin(yaw)*0.45;
            if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))
                throw new IllegalStateException("nonfinite player fixture");
            candidate.setPosition(x,y,z);
            candidate.prevPosX=x;candidate.prevPosY=y;candidate.prevPosZ=z;
            candidate.lastTickPosX=x;candidate.lastTickPosY=y;
            candidate.lastTickPosZ=z;
            candidate.setHealth(12.0f);
            candidate.setAbsorptionAmount(2.0f);
            candidate.hurtTime=3;
            mc.theWorld.addEntityToWorld(ENTITY_ID,candidate);
            if(!mc.theWorld.playerEntities.contains(candidate) ||
               !mc.theWorld.loadedEntityList.contains(candidate))
                throw new IllegalStateException("missing actual WorldClient fixture");
            fixture=candidate;inserted=true;
            if(Boolean.getBoolean("slinkywinky.r1050TwoWorldStyledCi")) {
                if(r1050UnloadedWorlds>1)
                    throw new IllegalStateException("R1050 fixture third world");
                System.out.println(
                    "R1050_REAL_CLIENT_PLAYER_FIXTURE_INSERTED "+
                    "world="+(r1050UnloadedWorlds+1)+
                    " clientWorldFixtureWritesThisWorld=1 "+
                    "originalNetworkPlayer=UNVERIFIED");
            }
            System.out.println(
                "R1027_REAL_CLIENT_PLAYER_FIXTURE_INSERTED "+
                "source=EntityOtherPlayerMP health=12 maxHealth=20 "+
                "absorption=2 hurtTime=3 clientFixtureWrites=1 "+
                "playerEspWorldWrites=0 syntheticPlayer=1 originalNetworkPlayer=UNVERIFIED");
        } catch(RuntimeException failure) {
            fail("clientFixture_"+failure.getClass().getSimpleName());
        }
    }
}
