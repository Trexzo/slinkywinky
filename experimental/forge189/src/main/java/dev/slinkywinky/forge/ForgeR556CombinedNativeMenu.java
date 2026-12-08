package dev.slinkywinky.forge;

import dev.slinkywinky.R534JumpGuiRequestGate;
import dev.slinkywinky.R538NoHitGuiRequestGate;
import dev.slinkywinky.R556ThreeNativeMenuLease;
import dev.slinkywinky.R536NoHitDelayNative;
import dev.slinkywinky.SprintObservationProbe;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/**
 * R556-R559: real in-world GuiScreen with three independent JNI-owner rows.
 * Every button click is an original Minecraft GuiScreen callback. This is
 * an isolated source trial, NOT original standalone client parity.
 */
public final class ForgeR556CombinedNativeMenu extends GuiScreen {
    private final ForgeR533NaturalJumpTrial movementOwner;
    private final ForgeR537NoHitDelayTrial hitOwner;
    private final Minecraft game;
    private final Object world,player,movement;
    private final long generation;
    private final R556ThreeNativeMenuLease lease;
    private final R534JumpGuiRequestGate jumpGate,slowGate,sprintGate,antiGate;
    private final boolean r641Fourth,r665Fifth;
    private final R538NoHitGuiRequestGate hitGate;
    private GuiButton jumpButton,hitButton,slowButton,sprintButton,antiButton;
    private boolean closed;
    private String dormantSprint="Sprint | native OFF (not wired)";
    private String dormantAnti="Anti Debuff | native OFF (event18 unverified)";

    ForgeR556CombinedNativeMenu(ForgeR533NaturalJumpTrial movementOwner,
            ForgeR537NoHitDelayTrial hitOwner,Minecraft game,
            Object world,Object player,Object movement,long generation) {
        if(movementOwner==null || hitOwner==null || game==null ||
           world==null || player==null || movement==null || generation<=0)
            throw new IllegalArgumentException("R556 native menu source missing");
        this.movementOwner=movementOwner;this.hitOwner=hitOwner;
        this.game=game;this.world=world;this.player=player;
        this.movement=movement;this.generation=generation;
        r641Fourth=movementOwner.r641FourthSprintEnabled();
        r665Fifth=movementOwner.r665FifthEffectsEnabled();
        lease=new R556ThreeNativeMenuLease(
            this,game,world,player,movement,generation);
        jumpGate=new R534JumpGuiRequestGate(
            this,world,player,movement,generation);
        slowGate=new R534JumpGuiRequestGate(
            this,world,player,movement,generation);
        sprintGate=r641Fourth?new R534JumpGuiRequestGate(
            this,world,player,movement,generation):null;
        antiGate=r665Fifth?new R534JumpGuiRequestGate(
            this,world,player,movement,generation):null;
        hitGate=new R538NoHitGuiRequestGate(
            this,world,player,game,generation);
    }
    private void checkScreen() {
        Minecraft now=Minecraft.getMinecraft();
        if(closed || lease.closed() || now!=game || mc==null || mc!=now ||
           !game.isSingleplayer() ||
           !game.isCallingFromMinecraftThread() ||
           game.currentScreen!=this || game.theWorld!=world ||
           game.thePlayer!=player || game.thePlayer==null ||
           game.thePlayer.movementInput!=movement)
            throw new IllegalStateException("R556 stale/foreign menu source");
    }
    private void updateRows() {
        checkScreen();
        SprintObservationProbe.ControlState jump=
            movementOwner.r556NativeMenuState(
                this,world,player,movement,generation,
                SprintObservationProbe.NO_JUMP_DELAY);
        SprintObservationProbe.ControlState slow=
            movementOwner.r556NativeMenuState(
                this,world,player,movement,generation,
                SprintObservationProbe.NO_SLOW);
        R536NoHitDelayNative.State hit=
            hitOwner.r556NativeMenuState(
                this,world,player,game,generation);
        if(!lease.admit(this,game.currentScreen,game,world,player,movement,
                generation,true,game.isSingleplayer(),
                jump.worldGeneration,slow.worldGeneration,hit.generation,
                jump.requestedEnabled,jump.activeInWorld,
                slow.requestedEnabled,slow.activeInWorld,
                hit.requested,hit.active))
            throw new IllegalStateException("R556 three-module epoch/state split");
        final SprintObservationProbe.ControlState sprint=r641Fourth?
            movementOwner.r641SprintNativeMenuState(
                this,world,player,movement,generation):
            movementOwner.r569DormantNativeMenuState(
                this,world,player,movement,generation,
                SprintObservationProbe.MODULE_NAME);
        final SprintObservationProbe.ControlState anti=r665Fifth?
            movementOwner.r665AntiNativeMenuState(
                this,world,player,movement,generation):
            movementOwner.r569DormantNativeMenuState(
                this,world,player,movement,generation,
                SprintObservationProbe.ANTI_DEBUFF);
        if(r665Fifth) {
            if(!lease.admitOptionalFifthRows(
                    sprint.worldGeneration,anti.worldGeneration,
                    r641Fourth,true,
                    sprint.requestedEnabled,sprint.activeInWorld,
                    anti.requestedEnabled,anti.activeInWorld))
                throw new IllegalStateException(
                    "R672 fifth Anti Debuff source/epoch not acknowledged");
            if(antiButton==null)
                throw new IllegalStateException(
                    "R672 native Anti Debuff GuiScreen button absent");
            antiButton.displayString="Anti Debuff | "+
                (anti.requestedEnabled?"ON":"OFF")+
                (anti.activeInWorld?"  Active":"")+
                " (Fifth trial)";
            if(r641Fourth) {
                if(sprintButton==null)
                    throw new IllegalStateException(
                        "R672 fourth Sprint button absent");
                sprintButton.displayString="Sprint | "+
                    (sprint.requestedEnabled?"ON":"OFF")+
                    (sprint.activeInWorld?"  Active":"")+
                    " (Fourth trial)";
            }
        }else if(r641Fourth) {
            if(!lease.admitOptionalSprintRow(
                    sprint.worldGeneration,anti.worldGeneration,
                    true,sprint.requestedEnabled,sprint.activeInWorld,
                    anti.requestedEnabled,anti.activeInWorld))
                throw new IllegalStateException(
                    "R646 independently consented Sprint row not coherent");
            if(sprintButton==null)
                throw new IllegalStateException(
                    "R646 native Sprint GUI source not initialized");
            sprintButton.displayString="Sprint | "+
                (sprint.requestedEnabled?"ON":"OFF")+
                (sprint.activeInWorld?"  Active":"")+
                " (Fourth trial)";
        }else if(!lease.admitDormantRows(
                sprint.worldGeneration,anti.worldGeneration,
                sprint.requestedEnabled,sprint.activeInWorld,
                anti.requestedEnabled,anti.activeInWorld))
            throw new IllegalStateException(
                "R569 read-only native modules unexpectedly active");
        dormantSprint="Sprint | native OFF (not wired)";
        dormantAnti="Anti Debuff | native OFF (event18 unverified)";
        jumpButton.displayString="No Jump Delay | "+
            (jump.requestedEnabled?"ON":"OFF")+
            (jump.activeInWorld?"  Active":"");
        hitButton.displayString="No Hit Delay | "+
            (hit.requested?"ON":"OFF")+
            (hit.active?"  Active":"");
        slowButton.displayString="No Slow | "+
            (slow.requestedEnabled?"ON":"OFF")+
            (slow.activeInWorld?"  Active":"");
    }
    @Override public void initGui() {
        super.initGui();
        if(closed)throw new IllegalStateException("R556 retired menu");
        buttonList.clear();
        jumpButton=new GuiButton(556,width/2-110,height/2-55,220,23,
            "No Jump Delay | OFF");
        hitButton=new GuiButton(557,width/2-110,height/2-24,220,23,
            "No Hit Delay | OFF");
        slowButton=new GuiButton(558,width/2-110,height/2+7,220,23,
            "No Slow | OFF");
        buttonList.add(jumpButton);
        buttonList.add(hitButton);
        buttonList.add(slowButton);
        if(r641Fourth) {
            sprintButton=new GuiButton(559,width/2-110,height/2+38,220,23,
                "Sprint | OFF (Fourth trial)");
            buttonList.add(sprintButton);
        }
        if(r665Fifth) {
            antiButton=new GuiButton(560,width/2-110,
                height/2+(r641Fourth?69:38),220,23,
                "Anti Debuff | OFF (Fifth trial)");
            buttonList.add(antiButton);
        }
    }
    @Override protected void actionPerformed(GuiButton clicked)
            throws IOException {
        try {
            updateRows();
            if(clicked==null || !clicked.visible || !clicked.enabled)
                throw new IllegalStateException("R557 disabled GUI control");
            if(clicked==jumpButton && clicked.id==556) {
                movementOwner.r556RequestFromMenu(this,jumpGate,
                    world,player,movement,generation,
                    SprintObservationProbe.NO_JUMP_DELAY);
            }else if(clicked==hitButton && clicked.id==557) {
                hitOwner.r556RequestFromMenu(this,hitGate,
                    world,player,game,generation);
            }else if(clicked==slowButton && clicked.id==558) {
                movementOwner.r556RequestFromMenu(this,slowGate,
                    world,player,movement,generation,
                    SprintObservationProbe.NO_SLOW);
            }else if(r641Fourth && clicked==sprintButton &&
                     clicked.id==559 && sprintGate!=null) {
                movementOwner.r641SprintRequestFromMenu(this,sprintGate,
                    world,player,movement,generation);
            }else if(r665Fifth && clicked==antiButton &&
                     clicked.id==560 && antiGate!=null) {
                movementOwner.r665AntiRequestFromMenu(this,antiGate,
                    world,player,movement,generation);
            }else{
                throw new IllegalStateException("R557 unknown GUI button");
            }
            updateRows();
        }catch(RuntimeException refused) {
            System.err.println("R557_THREE_NATIVE_MENU_SOURCE_ABORT "+refused);
            try {movementOwner.r534AbortOnClientThread();}
            finally {hitOwner.r538AbortOnClientThread();}
            mc.displayGuiScreen(null);
        }
    }
    @Override public void drawScreen(int mouseX,int mouseY,float partialTicks) {
        updateRows();
        drawDefaultBackground();
        drawCenteredString(fontRendererObj,
            r665Fifth?
                "SlinkyWinky | isolated Effects JNI source trial":
            r641Fourth?
                "SlinkyWinky | 4 consented native controls + Anti OFF":
                "SlinkyWinky | 3 native controls + 2 verified OFF",
            width/2,height/2-91,0xffffff);
        if(!r641Fourth)
            drawCenteredString(fontRendererObj,
                dormantSprint,width/2,height/2+44,0x999999);
        if(!r665Fifth)
            drawCenteredString(fontRendererObj,
                dormantAnti,width/2,r641Fourth?height/2+73:height/2+57,
                0x999999);
        drawCenteredString(fontRendererObj,
            r665Fifth?"Effects requires extra TEMP consent; event18 unverified":
            r641Fourth?"Sprint requires separate TEMP consent + GUI click":
                "Only the three buttons have real source action authority",
            width/2,r665Fifth?height/2+110:
                r641Fourth?height/2+92:height/2+82,0xb0b0b0);
        drawCenteredString(fontRendererObj,
            "F7 menu | F8 Slow | F9 Hit | F10 Jump | Esc close",
            width/2,height/2+95,0xb0b0b0);
        super.drawScreen(mouseX,mouseY,partialTicks);
    }
    @Override public void onGuiClosed() {
        closed=true;
        if(!lease.closed())lease.close();
        if(!jumpGate.isClosed())jumpGate.close();
        if(!slowGate.isClosed())slowGate.close();
        if(sprintGate!=null && !sprintGate.isClosed())sprintGate.close();
        if(antiGate!=null && !antiGate.isClosed())antiGate.close();
        if(!hitGate.closed())hitGate.close();
        System.out.println("R559_THREE_NATIVE_COMBINED_GUI_RETIRED "+
            "jumpClicks="+jumpGate.acknowledgedClicks()+
            " hitClicks="+hitGate.acknowledgedClicks()+
            " noSlowClicks="+slowGate.acknowledgedClicks()+
            " sprintClicks="+(sprintGate==null?0:
                 sprintGate.acknowledgedClicks())+
            " antiClicks="+(antiGate==null?0:
                 antiGate.acknowledgedClicks()));
        super.onGuiClosed();
    }
    @Override public boolean doesGuiPauseGame() {
        return false;
    }
}
