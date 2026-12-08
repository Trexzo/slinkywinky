package dev.slinkywinky.forge;

import dev.slinkywinky.R534JumpGuiRequestGate;
import dev.slinkywinky.SprintObservationProbe;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/**
 * R534: a real, user-clicked Minecraft GuiScreen surface for one native
 * No Jump Delay module. No simulated callbacks, no preview-only toggles,
 * no original-client bytecode edits and no input interception.
 *
 * The same R533 native owner applies the game cooldown on later client
 * player ticks. This screen can REQUEST state only; it cannot grant it.
 */
public final class ForgeR534JumpControlScreen extends GuiScreen {
    private final ForgeR533NaturalJumpTrial host;
    private final Object world,player,movement;
    private final long generation;
    private final R534JumpGuiRequestGate gate;
    private GuiButton moduleButton;
    private boolean closed;

    ForgeR534JumpControlScreen(ForgeR533NaturalJumpTrial host,
            Object world,Object player,Object movement,long generation) {
        if(host==null || world==null || player==null ||
           movement==null || generation<=0)
            throw new IllegalArgumentException("R534 GUI owner unavailable");
        this.host=host;this.world=world;this.player=player;
        this.movement=movement;this.generation=generation;
        gate=new R534JumpGuiRequestGate(
            this,world,player,movement,generation);
    }

    private void requireScreen() {
        final Minecraft game=Minecraft.getMinecraft();
        if(closed || gate.isClosed() || mc==null || game!=mc ||
           !game.isCallingFromMinecraftThread() ||
           game.currentScreen!=this || !game.isSingleplayer() ||
           game.theWorld!=world || game.thePlayer!=player ||
           game.thePlayer==null ||
           game.thePlayer.movementInput!=movement)
            throw new IllegalStateException(
                "R534 stale/foreign native module GUI");
    }

    @Override public void initGui() {
        super.initGui();
        if(closed || gate.isClosed() ||
           Minecraft.getMinecraft().theWorld!=world ||
           Minecraft.getMinecraft().thePlayer!=player)
            throw new IllegalStateException(
                "R534 cannot initialize outside original GUI world");
        buttonList.clear();
        moduleButton=new GuiButton(
            534,width/2-110,height/2-12,220,24,
            "No Jump Delay | source state loading");
        buttonList.add(moduleButton);
    }

    @Override protected void actionPerformed(GuiButton clicked)
            throws IOException {
        requireScreen();
        if(clicked!=moduleButton || clicked.id!=534 ||
           !clicked.visible || !clicked.enabled)
            throw new IllegalStateException(
                "R534 unrecognized or disabled GuiScreen button");
        try {
            // This actionPerformed is Minecraft's actual source callback.
            // No fake mouse up/down or scripted click is used.
            host.r534RequestFromGui(this,gate,world,player,
                movement,generation);
            updateButton();
        }catch(RuntimeException refused) {
            System.err.println(
                "R534_NATIVE_GUI_CLICK_DENIED "+
                refused.getClass().getSimpleName()+": "+
                refused.getMessage());
            host.r534AbortOnClientThread();
            mc.displayGuiScreen(null);
        }
    }

    private void updateButton() {
        requireScreen();
        final SprintObservationProbe.ControlState current=
            host.r534NativeGuiState(world,player,movement,generation);
        if(current.worldGeneration!=generation)
            throw new IllegalStateException("R534 native world epoch stale");
        moduleButton.displayString="No Jump Delay | "+
            (current.requestedEnabled?"Requested ON":"OFF")+
            (current.activeInWorld?" | Active":" | Inactive");
    }

    @Override public void drawScreen(int mouseX,int mouseY,
                                      float partialTicks) {
        requireScreen();
        drawDefaultBackground();
        updateButton();
        drawCenteredString(fontRendererObj,
            "SlinkyWinky | isolated native gameplay trial",
            width/2,height/2-48,0xffffff);
        drawCenteredString(fontRendererObj,
            "Vanilla mouse click -> native JNI ACK -> in-world jumpTicks",
            width/2,height/2+27,0xa0a0a0);
        drawCenteredString(fontRendererObj,
            "Close with Escape; hold Space to test on flat ground",
            width/2,height/2+41,0xa0a0a0);
        super.drawScreen(mouseX,mouseY,partialTicks);
    }

    @Override public void onGuiClosed() {
        closed=true;
        if(!gate.isClosed())gate.close();
        System.out.println(
            "R534_NATIVE_JUMP_GUISCREEN_RETIRED "+
            "nativeAcknowledgedClicks="+gate.acknowledgedClicks());
        super.onGuiClosed();
    }

    @Override public boolean doesGuiPauseGame() {
        return false; // Independent trial continues observing native world.
    }
}
