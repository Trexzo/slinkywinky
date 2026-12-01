package dev.slinkywinky.forge;

import dev.slinkywinky.AntiDebuffFieldActions;
import dev.slinkywinky.NativeAntiDebuffFieldBridge;
import dev.slinkywinky.SprintObservationProbe;
import dev.slinkywinky.SourceRuntimePreview;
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
 * R391: opt-in real Minecraft 1.8.9 -> first-party Java8/JNI/C++ native
 * owner -> acknowledged R390 field action -> actual Forge player fields.
 * This is a TEMP-only isolated Forge development world. The event 18
 * assertion is intentionally SIMULATED; no original Slinky dispatcher
 * hook, production loader or GUI input pathway is installed.
 */
public final class ForgeR391NativeAntiDebuffWorldTrial {
    private static final String PROPERTY="slinkywinky.r391NativeAntiDebuffForgeTrial";
    private final Minecraft mc;
    private final Thread owner;
    private Object world,player;
    private SprintObservationProbe nativeOwner;
    private SourceRuntimePreview sourceOwner;
    private NativeAntiDebuffFieldBridge handoff;
    private int menuTicks, phase;
    private boolean worldRequested, finished;
    private long clock=39100L, sourceTick=1L;

    public ForgeR391NativeAntiDebuffWorldTrial(Minecraft minecraft) {
        if(!Boolean.getBoolean(PROPERTY) || minecraft==null ||
           minecraft.mcDataDir==null || minecraft.getSession()==null)
            throw new IllegalStateException("R391 explicit local CI gate absent");
        try {
            final File home=minecraft.mcDataDir.getCanonicalFile();
            final File temp=new File(System.getProperty("java.io.tmpdir"))
                .getCanonicalFile();
            if(!temp.equals(home.getParentFile()) ||
               !home.getName().matches(
                   "slinkywinky-r391-independent-forge-[A-Za-z0-9._-]+") ||
               !"R391Offline".equals(minecraft.getSession().getUsername()))
                throw new IllegalStateException(
                    "R391 requires fresh TEMP game dir and dummy account");
        } catch(IOException e) {
            throw new IllegalStateException("R391 invalid TEMP path",e);
        }
        owner=Thread.currentThread();
        mc=minecraft;
        System.out.println("[SlinkyWinkyPreview] R391_NATIVE_TEMP_GATE_PASS");
    }

    private void require(boolean value,String why) {
        if(!value)throw new IllegalStateException("R391 "+why);
    }

    private ForgeAntiDebuffFieldPort fields(){
        require(Thread.currentThread()==owner &&
                mc.isCallingFromMinecraftThread(),
                "foreign client thread");
        require(mc.isSingleplayer() && mc.theWorld!=null &&
                mc.theWorld.isRemote && mc.thePlayer!=null,
                "no real local player/world");
        if(world==null) {
            world=mc.theWorld;player=mc.thePlayer;
            System.out.println("[SlinkyWinkyPreview] R391_NATIVE_WORLD_READY");
        }
        require(world==mc.theWorld && player==mc.thePlayer,
                "stale world/player identity");
        return new ForgeAntiDebuffFieldPort(mc);
    }

    private void seedBlindness(int ticks) {
        mc.thePlayer.removePotionEffect(Potion.blindness.getId());
        mc.thePlayer.addPotionEffect(
            new PotionEffect(Potion.blindness.getId(),ticks,0));
    }

    private AntiDebuffFieldActions.Result run(
            ForgeAntiDebuffFieldPort fieldPort,
            boolean blind,boolean nausea,boolean sourceVerified,
            boolean localPermitted) {
        final int[] context={18,1,blind?1:0,nausea?1:0,
                             fieldPort.blindnessEffectPresent()?1:0};
        // Native source e18 is the SAME first-party C++ bridge as R358.
        // Its test identities are deliberately synthetic: this Forge tick
        // does NOT attest the private original Slinky dispatcher.
        final SourceRuntimePreview.Receipt nativeTick=sourceVerified?
            sourceOwner.observe(501,502,1,sourceTick++,
                SourceRuntimePreview.LAG_RANGE_TICK,
                new int[]{1,0,0,0,0,0,0,0,0,0,0,0},
                new double[]{0,10,0,0,0,150}):null;
        return handoff.applyNativeSourceReceipt(
            nativeTick,new long[]{clock++,1},
            new int[]{3,0,0,0,0,0,0,0},
            new double[6],new float[2],new float[3],
            new int[]{1,0,0,0,-1},new float[]{1,1,1},
            context,fieldPort,localPermitted);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if(finished || event.phase!=TickEvent.Phase.END)return;
        require(Thread.currentThread()==owner &&
                mc.isCallingFromMinecraftThread(),"wrong tick owner");
        try {
            if(!worldRequested) {
                if(mc.theWorld==null &&
                   mc.currentScreen instanceof GuiMainMenu &&
                   ++menuTicks>=30) {
                    worldRequested=true;
                    System.out.println("[SlinkyWinkyPreview] R391_NATIVE_WORLD_REQUESTED");
                    mc.launchIntegratedServer("R391-local-only",
                        "Native owner local Anti Debuff field trial",
                        new WorldSettings(391L,WorldSettings.GameType.CREATIVE,
                            false,false,WorldType.FLAT));
                }
                return;
            }
            if(mc.theWorld==null||mc.thePlayer==null)return;
            final ForgeAntiDebuffFieldPort p=fields();
            if(nativeOwner==null) {
                nativeOwner=new SprintObservationProbe();
                sourceOwner=new SourceRuntimePreview();
                handoff=new NativeAntiDebuffFieldBridge(nativeOwner);
                nativeOwner.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,true);
                System.out.println("[SlinkyWinkyPreview] R391_NATIVE_JNI_SESSION_READY");
            }
            AntiDebuffFieldActions.Result result;
            switch(phase) {
            case 0:
                nativeOwner.setAntiDebuffSettings(true,true);
                seedBlindness(100);
                mc.thePlayer.timeInPortal=0.625F;
                mc.thePlayer.prevTimeInPortal=0.375F;
                result=run(p,true,true,true,true);
                require(result.admitted && result.blindnessDurationCleared &&
                        result.portalFieldsCleared && p.blindnessDuration()==0 &&
                        p.timeInPortal()==0F && p.prevTimeInPortal()==0F &&
                        nativeOwner.moduleState(SprintObservationProbe.ANTI_DEBUFF)
                                   .activeInWorld,
                        "real native-both field writes not acknowledged");
                System.out.println("[SlinkyWinkyPreview] R391_REAL_NATIVE_BOTH_WRITES_PASS");
                break;
            case 1:
                nativeOwner.setAntiDebuffSettings(true,false);
                seedBlindness(90);
                mc.thePlayer.timeInPortal=0.75F;
                mc.thePlayer.prevTimeInPortal=0.5F;
                result=run(p,true,false,true,true);
                require(result.admitted && result.blindnessDurationCleared &&
                        !result.portalFieldsCleared && p.blindnessDuration()==0 &&
                        p.timeInPortal()==0.75F && p.prevTimeInPortal()==0.5F,
                        "native blindness-only settings were not independent");
                System.out.println("[SlinkyWinkyPreview] R391_REAL_NATIVE_BLINDNESS_ONLY_PASS");
                break;
            case 2:
                nativeOwner.setAntiDebuffSettings(false,true);
                mc.thePlayer.removePotionEffect(Potion.blindness.getId());
                mc.thePlayer.timeInPortal=0.25F;
                mc.thePlayer.prevTimeInPortal=0.125F;
                result=run(p,false,true,true,true);
                require(result.admitted && !result.blindnessDurationCleared &&
                        result.portalFieldsCleared && p.timeInPortal()==0F &&
                        p.prevTimeInPortal()==0F,
                        "native nausea-only setting did not clear real fields");
                System.out.println("[SlinkyWinkyPreview] R391_REAL_NATIVE_NAUSEA_ONLY_PASS");
                break;
            case 3:
                nativeOwner.setAntiDebuffSettings(true,true);
                seedBlindness(80);
                mc.thePlayer.timeInPortal=0.5F;
                mc.thePlayer.prevTimeInPortal=0.25F;
                boolean unverified=false,nonLocal=false,disabled=false;
                try{run(p,true,true,false,true);}
                catch(IllegalStateException expected){unverified=true;}
                try{run(p,true,true,true,false);}
                catch(IllegalStateException expected){nonLocal=true;}
                nativeOwner.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,false);
                try{run(p,true,true,true,true);}
                catch(IllegalStateException expected){disabled=true;}
                require(unverified && nonLocal && disabled &&
                        p.blindnessDuration()==80 &&
                        p.timeInPortal()==0.5F &&
                        p.prevTimeInPortal()==0.25F &&
                        !nativeOwner.moduleState(
                            SprintObservationProbe.ANTI_DEBUFF).activeInWorld,
                        "refused native admission mutated real Minecraft fields");
                handoff.close();
                sourceOwner.close();
                nativeOwner.close();
                finished=true;
                System.out.println("[SlinkyWinkyPreview] R391_REAL_NATIVE_REFUSALS_PASS " +
                    "event18=SIMULATED nativeJNI=REAL sourceJNIE18=REAL originalInjector=NOT_TESTED");
                if(Boolean.getBoolean("slinkywinky.r391ExitAfterProof")){
                    System.out.println("[SlinkyWinkyPreview] R391_NATIVE_CLEAN_EXIT_PASS");
                    mc.shutdown();
                }
                return;
            default:
                throw new IllegalStateException("R391 unexpected trial phase");
            }
            ++phase;
        }catch(RuntimeException | LinkageError error){
            finished=true;
            System.err.println("[SlinkyWinkyPreview] R391_NATIVE_FIELD_TRIAL_FAIL "+error);
            throw error;
        }
    }
}
