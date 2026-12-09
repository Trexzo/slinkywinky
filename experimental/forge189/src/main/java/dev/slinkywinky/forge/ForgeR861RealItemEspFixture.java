package dev.slinkywinky.forge;

import java.io.File;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * R861: one real EntityItem on the integrated Minecraft server for the
 * isolated R304/R298 native Item ESP diagnostic acceptance ONLY.
 *
 * One intentional server-side CI fixture world mutation; the actual
 * first-party Item ESP JNI, GL renderer and module never write world state.
 * This is not the original commercial SlinkyWinky event-18 route.
 */
public final class ForgeR861RealItemEspFixture {
    private static final String PROPERTY="slinkywinky.r861RealItemEspCi";
    private final Minecraft mc;
    private final Thread owner=Thread.currentThread();
    private Object sourceWorld,sourcePlayer;
    private int clientTicks,watchdog;
    private boolean scheduled,finished,stopped;
    private volatile boolean spawned;
    private volatile String serverFailure;

    public ForgeR861RealItemEspFixture(Minecraft client) {
        if(client==null || client.getSession()==null ||
           !client.isCallingFromMinecraftThread() ||
           !Boolean.getBoolean(PROPERTY) ||
           !"true".equals(System.getenv("GITHUB_ACTIONS")) ||
           !"1".equals(System.getenv("SLINKYWINKY_R861_ITEM_CI")) ||
           !"R304Offline".equals(client.getSession().getUsername()))
            throw new IllegalStateException("R861 CI-only item fixture admission denied");
        try {
            File temp=new File(System.getProperty("java.io.tmpdir")).getCanonicalFile();
            File game=client.mcDataDir.getCanonicalFile();
            if(!temp.equals(game.getParentFile()) ||
               !"slinkywinky-r304-independent-forge-R861CI".equals(game.getName()))
                throw new IllegalStateException(
                    "R861 item source requires direct exact JVM TEMP child");
        } catch (IOException ex) {
            throw new IllegalStateException("R861 invalid canonical gameDir",ex);
        }
        mc=client;
    }
    private void fail(String reason){
        if(stopped)return;
        stopped=true;
        System.err.println("R861_REAL_ITEM_SOURCE_ABORT cause="+reason+
            " fixtureWorldWritesAtMost1=1 originalEvent18=UNVERIFIED");
        mc.shutdown();
    }
    @SubscribeEvent public void onClientTick(TickEvent.ClientTickEvent event){
        if(stopped || event.phase!=TickEvent.Phase.END)return;
        if(Thread.currentThread()!=owner ||
           !mc.isCallingFromMinecraftThread()){
            fail("foreignClientThread");return;
        }
        if(mc.theWorld==null || mc.thePlayer==null ||
           !mc.theWorld.isRemote || !mc.isSingleplayer())return;
        if(scheduled){
            if(mc.theWorld!=sourceWorld || mc.thePlayer!=sourcePlayer){
                fail("worldOrPlayerChanged");return;
            }
            if(serverFailure!=null){
                fail("serverItemSpawnFailure_"+serverFailure);return;
            }
            if(spawned && !finished){
                finished=true;
                System.out.println("R861_REAL_INTEGRATED_SERVER_ITEM_CLIENT_ACK "+
                    "serverSpawn=1 itemModuleWorldWrites=0");
            } else if(!spawned && ++watchdog>600)
                fail("itemFixtureServerTimeout");
            return;
        }
        final IntegratedServer server=mc.getIntegratedServer();
        if(server==null || ++clientTicks<20 ||
           mc.currentScreen instanceof GuiMainMenu)return;
        sourceWorld=mc.theWorld;sourcePlayer=mc.thePlayer;scheduled=true;
        final double x=mc.thePlayer.posX+4.0;
        final double y=mc.thePlayer.posY+.25;
        final double z=mc.thePlayer.posZ;
        System.out.println("R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_REQUESTED "+
            "item=diamond stack=3 ciOnly=1 itemModuleWorldWrites=0");
        server.addScheduledTask(new Runnable(){
            @Override public void run(){
                try {
                    final WorldServer world=server.worldServerForDimension(0);
                    if(world==null || !Double.isFinite(x) ||
                       !Double.isFinite(y) || !Double.isFinite(z))
                        throw new IllegalStateException("R861 absent server dimension");
                    EntityItem drop=new EntityItem(world,x,y,z,
                        new ItemStack(Items.diamond,3));
                    drop.motionX=drop.motionY=drop.motionZ=0.0;
                    if(!world.spawnEntityInWorld(drop) || drop.isDead)
                        throw new IllegalStateException("R861 did not spawn item");
                    spawned=true;
                    System.out.println(
                        "R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_SPAWNED "+
                        "item=diamond stack=3 serverWorldWrites=1 "+
                        "itemEspModuleWrites=0");
                } catch (Throwable ex) {
                    serverFailure=ex.getClass().getSimpleName();
                }
            }
        });
    }
}
