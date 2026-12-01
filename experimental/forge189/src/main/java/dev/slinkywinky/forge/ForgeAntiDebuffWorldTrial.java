package dev.slinkywinky.forge;

import dev.slinkywinky.AntiDebuffFieldActions;
import java.io.File;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * R386 isolated, opt-in REAL Minecraft 1.8.9 singleplayer acceptance
 * for the Java 8 Anti Debuff field actions. The event-18 admission in this
 * trial is an explicitly simulated source event, NOT proof of the original
 * native event-18 dispatcher timing or production module integration.
 */
public final class ForgeAntiDebuffWorldTrial {
    private static final String PROPERTY="slinkywinky.r386AntiDebuffForgeTrial";
    private final Minecraft mc;
    private final Thread owner;
    private final AntiDebuffFieldActions actions=new AntiDebuffFieldActions();
    private Object world,player;
    private int menuTicks,phase;
    private boolean worldRequested,finished;

    public ForgeAntiDebuffWorldTrial(Minecraft minecraft) {
        if(!Boolean.getBoolean(PROPERTY) || minecraft==null ||
           minecraft.mcDataDir==null || minecraft.getSession()==null)
            throw new IllegalStateException("R386 needs explicit isolated trial");
        try {
            final File home=minecraft.mcDataDir.getCanonicalFile();
            final File temp=new File(System.getProperty("java.io.tmpdir"))
                .getCanonicalFile();
            if(!temp.equals(home.getParentFile()) ||
               !home.getName().matches("slinkywinky-r386-independent-forge-[A-Za-z0-9._-]+") ||
               !"R386Offline".equals(minecraft.getSession().getUsername()))
                throw new IllegalStateException(
                    "R386 requires exact TEMP directory and dummy offline session");
        } catch(IOException e) {
            throw new IllegalStateException("R386 TEMP path verification failed",e);
        }
        owner=Thread.currentThread();
        mc=minecraft;
        System.out.println("[SlinkyWinkyPreview] R386_ANTI_DEBUFF_TEMP_GATE_PASS");
    }

    private void checkOwner() {
        if(Thread.currentThread()!=owner || !mc.isCallingFromMinecraftThread())
            throw new IllegalStateException("R386 wrong client thread");
    }

    private static void must(boolean condition,String reason) {
        if(!condition)throw new IllegalStateException("R386 "+reason);
    }

    private ForgeAntiDebuffFieldPort port() {
        checkOwner();
        must(mc.isSingleplayer() && mc.theWorld!=null &&
             mc.theWorld.isRemote && mc.thePlayer!=null,
             "singleplayer client world/player absent");
        if(world==null) {
            world=mc.theWorld;
            player=mc.thePlayer;
            System.out.println("[SlinkyWinkyPreview] R386_LOCAL_WORLD_READY");
        }
        must(world==mc.theWorld && player==mc.thePlayer,
             "world/player changed during bounded trial");
        return new ForgeAntiDebuffFieldPort(mc);
    }

    private void seedBlindness(int ticks) {
        mc.thePlayer.removePotionEffect(Potion.blindness.getId());
        mc.thePlayer.addPotionEffect(
            new PotionEffect(Potion.blindness.getId(),ticks,0));
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if(finished || event.phase!=TickEvent.Phase.END)return;
        checkOwner();
        try {
            if(!worldRequested) {
                if(mc.theWorld==null && mc.currentScreen instanceof GuiMainMenu &&
                   ++menuTicks>=30) {
                    worldRequested=true;
                    System.out.println("[SlinkyWinkyPreview] R386_LOCAL_WORLD_REQUESTED");
                    mc.launchIntegratedServer("R386-local-only",
                        "Anti Debuff isolated source field trial",
                        new WorldSettings(386L,WorldSettings.GameType.CREATIVE,
                            false,false,WorldType.FLAT));
                }
                return;
            }
            if(mc.theWorld==null || mc.thePlayer==null)return;
            final ForgeAntiDebuffFieldPort p=port();
            AntiDebuffFieldActions.Result got;
            switch(phase) {
            case 0:
                seedBlindness(100);
                mc.thePlayer.timeInPortal=0.625F;
                mc.thePlayer.prevTimeInPortal=0.375F;
                must(p.blindnessEffectPresent() && p.blindnessDuration()>0,
                    "real blindness effect could not be seeded");
                got=actions.apply(p,1,18,true,true,true,true);
                must(got.admitted && got.blindnessDurationCleared &&
                     got.portalFieldsCleared && p.blindnessDuration()==0 &&
                     p.timeInPortal()==0.0F && p.prevTimeInPortal()==0.0F,
                     "both original source field actions failed");
                System.out.println("[SlinkyWinkyPreview] R386_REAL_BOTH_FIELD_WRITES_PASS");
                break;
            case 1:
                seedBlindness(90);
                mc.thePlayer.timeInPortal=0.75F;
                mc.thePlayer.prevTimeInPortal=0.5F;
                got=actions.apply(p,1,18,true,true,true,false);
                must(got.admitted && got.blindnessDurationCleared &&
                     !got.portalFieldsCleared && p.blindnessDuration()==0 &&
                     p.timeInPortal()==0.75F && p.prevTimeInPortal()==0.5F,
                     "blindness-only setting mutated portal fields");
                System.out.println("[SlinkyWinkyPreview] R386_REAL_BLINDNESS_ONLY_PASS");
                break;
            case 2:
                mc.thePlayer.removePotionEffect(Potion.blindness.getId());
                mc.thePlayer.timeInPortal=0.25F;
                mc.thePlayer.prevTimeInPortal=0.125F;
                got=actions.apply(p,1,18,true,true,false,true);
                must(got.admitted && !got.blindnessDurationCleared &&
                     got.portalFieldsCleared &&
                     p.timeInPortal()==0.0F && p.prevTimeInPortal()==0.0F,
                     "nausea-only setting failed real portal fields");
                System.out.println("[SlinkyWinkyPreview] R386_REAL_NAUSEA_ONLY_PASS");
                break;
            case 3:
                seedBlindness(80);
                mc.thePlayer.timeInPortal=0.5F;
                mc.thePlayer.prevTimeInPortal=0.25F;
                must(!actions.apply(p,1,18,true,false,true,true).admitted &&
                     !actions.apply(p,1,17,true,true,true,true).admitted &&
                     !actions.apply(p,1,18,false,true,true,true).admitted,
                     "unselected/unverified/wrong event was accepted");
                must(p.blindnessDuration()==80 &&
                     p.timeInPortal()==0.5F && p.prevTimeInPortal()==0.25F,
                     "unauthorized trial altered real player fields");
                actions.retire();
                finished=true;
                System.out.println("[SlinkyWinkyPreview] "+
                    "R386_REAL_REFUSAL_AND_RETIRE_PASS phases=4 "+
                    "sourceEvent18=SIMULATED nativeInjector=NOT_TESTED");
                if(Boolean.getBoolean("slinkywinky.r386ExitAfterProof")) {
                    System.out.println("[SlinkyWinkyPreview] "+
                        "R386_DEV_CLIENT_CLEAN_EXIT_AFTER_PROOF_PASS");
                    mc.shutdown();
                }
                return;
            default:
                throw new IllegalStateException("R386 unexpected phase");
            }
            ++phase;
        }catch(RuntimeException | LinkageError error) {
            finished=true;
            System.err.println("[SlinkyWinkyPreview] R386_ANTI_DEBUFF_TRIAL_FAIL "+error);
            throw error;
        }
    }
}
