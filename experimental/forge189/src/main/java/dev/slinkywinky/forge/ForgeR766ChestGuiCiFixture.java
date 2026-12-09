package dev.slinkywinky.forge;

import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * R766: CI-only single chest fixture in an isolated integrated-world.
 *
 * Server-side placement is one intentional test-fixture GAME WORLD WRITE.
 * It must never occur in a user profile or regular Forge preview.
 * The actual Chest ESP module remains read-only. This is not original
 * SlinkyWinky source event-0 nor external gameplay/world editing.
 */
public final class ForgeR766ChestGuiCiFixture {
    private static final String PROPERTY="slinkywinky.r766ChestEspGuiX11Ci";
    private final Minecraft mc;
    private final Thread owner=Thread.currentThread();
    private Object world,player;
    private boolean requested,staged,failed;
    private int readyTicks;
    private volatile String placementFailure;
    private volatile boolean placementConfirmed;

    ForgeR766ChestGuiCiFixture(Minecraft game){
        if(game==null || !Boolean.getBoolean(PROPERTY) ||
           !"true".equals(System.getenv("GITHUB_ACTIONS")) ||
           !"1".equals(System.getenv("SLINKYWINKY_R751_CHEST_GUI")) ||
           game.getSession()==null ||
           !"R303Offline".equals(game.getSession().getUsername()) ||
           !game.isCallingFromMinecraftThread())
            throw new IllegalStateException("R766 CI fixture admission denied");
        mc=game;
    }
    private void abort(String reason){
        if(failed)return;
        failed=true;
        System.err.println("R766_REAL_CHEST_GUI_CI_FIXTURE_ABORT "+
            "cause="+reason+" ciFixtureWorldWrites=atMost1");
        mc.shutdown();
    }
    @SubscribeEvent public void onClientTick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END || failed || staged)return;
        if(Thread.currentThread()!=owner ||
           !mc.isCallingFromMinecraftThread()){
            abort("wrongClientThread");return;
        }
        if(mc.theWorld==null || mc.thePlayer==null ||
           !mc.theWorld.isRemote || !mc.isSingleplayer())return;
        if(requested){
            if(mc.theWorld!=world || mc.thePlayer!=player){
                abort("changedMinecraftWorld");return;
            }
            if(placementFailure!=null){
                abort("serverFixturePlacementFailed");return;
            }
            if(placementConfirmed){
                staged=true; // server already printed the placement receipt
                System.out.println(
                    "R766_REAL_CHEST_FIXTURE_CLIENT_ACK "+
                    "serverWrite=1 readOnlyChestModule=1");
            }else if(++readyTicks>600)abort("serverPlacementTimeout");
            return;
        }
        final IntegratedServer server=mc.getIntegratedServer();
        if(server==null)return;
        if(++readyTicks<20)return;
        requested=true;world=mc.theWorld;player=mc.thePlayer;
        final BlockPos chestPos=new BlockPos(
            MathHelper.floor_double(mc.thePlayer.posX)+2,
            MathHelper.floor_double(mc.thePlayer.posY),
            MathHelper.floor_double(mc.thePlayer.posZ));
        System.out.println(
            "R766_REAL_INTEGRATED_SERVER_CHEST_FIXTURE_REQUESTED "+
            "ciOnly=1 actionModuleWorldWrites=0");
        server.addScheduledTask(new Runnable(){
            @Override public void run(){
                try{
                    WorldServer dimension=server.worldServerForDimension(0);
                    if(dimension==null ||
                       !dimension.setBlockState(
                           chestPos,Blocks.chest.getDefaultState(),3) ||
                       dimension.getBlockState(chestPos).getBlock()!=Blocks.chest)
                        throw new IllegalStateException(
                            "R766 server-side chest block not placed");
                    placementConfirmed=true;
                    // A server-side placement receipt MUST precede the
                    // client native row observation in the same game log.
                    System.out.println(
                        "R766_REAL_INTEGRATED_SERVER_CHEST_FIXTURE_STAGED "+
                        "serverWrite=1 readOnlyChestModule=1");
                }catch(Throwable failure){
                    placementFailure=failure.getClass().getSimpleName();
                }
            }
        });
    }
}
