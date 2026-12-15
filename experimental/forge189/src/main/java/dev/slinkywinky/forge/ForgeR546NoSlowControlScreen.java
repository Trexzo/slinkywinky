package dev.slinkywinky.forge;

import dev.slinkywinky.R534JumpGuiRequestGate;
import dev.slinkywinky.SprintObservationProbe;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/** Real original GuiScreen click -> first-party native No Slow state. */
public final class ForgeR546NoSlowControlScreen extends GuiScreen {
    private final ForgeR533NaturalJumpTrial host;
    private final Object world,player,movement;
    private final long generation;
    private final R534JumpGuiRequestGate gate;
    private GuiButton control;
    private boolean closed;

    ForgeR546NoSlowControlScreen(ForgeR533NaturalJumpTrial host,
            Object world,Object player,Object movement,long generation) {
        if(host==null || world==null || player==null ||
           movement==null || generation<=0)
            throw new IllegalArgumentException("R549 GUI owner missing");
        this.host=host;this.world=world;this.player=player;
        this.movement=movement;this.generation=generation;
        gate=new R534JumpGuiRequestGate(
            this,world,player,movement,generation);
    }
    private void requireScreen() {
        Minecraft game=Minecraft.getMinecraft();
        if(closed || gate.isClosed() || mc==null || mc!=game ||
           game.currentScreen!=this || !game.isSingleplayer() ||
           !game.isCallingFromMinecraftThread() ||
           game.theWorld!=world || game.thePlayer!=player ||
           game.thePlayer==null || game.thePlayer.movementInput!=movement)
            throw new IllegalStateException("R549 stale source GUI");
    }
    @Override public void initGui() {
        super.initGui();
        if(closed || gate.isClosed())
            throw new IllegalStateException("R549 closed GUI");
        buttonList.clear();
        control=new GuiButton(546,width/2-110,height/2-12,220,24,
            "No Slow | native state loading");
        buttonList.add(control);
    }
    @Override protected void actionPerformed(GuiButton clicked)
            throws IOException {
        requireScreen();
        if(clicked!=control || clicked.id!=546 ||
           !clicked.visible || !clicked.enabled)
            throw new IllegalStateException("R549 foreign button");
        try {
            host.r546RequestFromGui(this,gate,world,player,movement,generation);
            updateState();
        }catch(RuntimeException refused) {
            System.err.println("R549_NO_SLOW_NATIVE_GUI_DENIED "+refused);
            host.r534AbortOnClientThread();
            mc.displayGuiScreen(null);
        }
    }
    private void updateState() {
        requireScreen();
        SprintObservationProbe.ControlState state=
            host.r546NativeGuiState(world,player,movement,generation);
        if(state.worldGeneration!=generation)
            throw new IllegalStateException("R549 native epoch stale");
        control.displayString="No Slow | "+
            (state.requestedEnabled?"Requested ON":"OFF")+
            (state.activeInWorld?" | Active":" | Inactive");
    }
    @Override public void drawScreen(int mouseX,int mouseY,float partialTicks) {
        requireScreen();
        drawDefaultBackground();
        updateState();
        drawCenteredString(fontRendererObj,
            "SlinkyWinky | isolated No Slow native source trial",
            width/2,height/2-48,0xffffff);
        drawCenteredString(fontRendererObj,
            "F8 source GUI -> native JNI -> pre-consumption input",
            width/2,height/2+27,0xa0a0a0);
        drawCenteredString(fontRendererObj,
            "Hold a usable item while moving; Escape returns to game",
            width/2,height/2+41,0xa0a0a0);
        super.drawScreen(mouseX,mouseY,partialTicks);
    }
    @Override public void onGuiClosed() {
        closed=true;
        if(!gate.isClosed())gate.close();
        System.out.println("R549_NO_SLOW_GUI_RETIRED "+
            "nativeAcknowledgedClicks="+gate.acknowledgedClicks());
        super.onGuiClosed();
    }
    @Override public boolean doesGuiPauseGame() {
        return false;
    }
}
