package dev.slinkywinky.forge;

import dev.slinkywinky.R538NoHitGuiRequestGate;
import dev.slinkywinky.R536NoHitDelayNative;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/**
 * R538: genuine Minecraft GuiScreen input callback for the SAME R536
 * native No Hit Delay owner whose decision later reaches R537 field port.
 * A screen click alone cannot authorize an attack or cooldown write.
 */
public final class ForgeR538NoHitDelayScreen extends GuiScreen {
    private final ForgeR537NoHitDelayTrial host;
    private final Object world,player,game;
    private final long generation;
    private final R538NoHitGuiRequestGate gate;
    private GuiButton control;
    private boolean closed;

    ForgeR538NoHitDelayScreen(ForgeR537NoHitDelayTrial host,
            Object world,Object player,Object game,long generation) {
        if(host==null || world==null || player==null ||
           game==null || generation<=0)
            throw new IllegalStateException(
                "R538 original No Hit GUI owner context missing");
        this.host=host;this.world=world;this.player=player;
        this.game=game;this.generation=generation;
        gate=new R538NoHitGuiRequestGate(
            this,world,player,game,generation);
    }

    private void requireScreen() {
        final Minecraft current=Minecraft.getMinecraft();
        if(closed || gate.closed() || mc==null || current!=mc ||
           current!=game || current.currentScreen!=this ||
           !current.isCallingFromMinecraftThread() ||
           !current.isSingleplayer() ||
           current.theWorld!=world || current.thePlayer!=player)
            throw new IllegalStateException(
                "R538 stale/foreign native No Hit Delay GUI");
    }

    @Override public void initGui() {
        super.initGui();
        if(closed || gate.closed() ||
           Minecraft.getMinecraft().theWorld!=world ||
           Minecraft.getMinecraft().thePlayer!=player)
            throw new IllegalStateException(
                "R538 source world vanished during GUI initialization");
        buttonList.clear();
        control=new GuiButton(
            538,width/2-110,height/2-12,220,24,
            "No Hit Delay | source state loading");
        buttonList.add(control);
    }

    @Override protected void actionPerformed(GuiButton clicked)
            throws IOException {
        requireScreen();
        if(clicked!=control || clicked.id!=538 ||
           !clicked.visible || !clicked.enabled)
            throw new IllegalStateException(
                "R538 foreign original source GUI button");
        try {
            // Actual vanilla GuiScreen.actionPerformed, not a scripted
            // or forged input event. JNI requested-state is read again
            // AFTER the native setter, never copied from button label.
            host.r538RequestFromGui(this,gate,world,player,game,
                                    generation);
            updateState();
        }catch(RuntimeException refused) {
            System.err.println(
                "R538_NATIVE_GUI_SOURCE_DENIED "+
                refused.getClass().getSimpleName()+": "+
                refused.getMessage());
            host.r538AbortOnClientThread();
            mc.displayGuiScreen(null);
        }
    }

    private void updateState() {
        requireScreen();
        R536NoHitDelayNative.State snapshot=
            host.r538NativeGuiState(world,player,game,generation);
        if(snapshot.generation!=0 && snapshot.generation!=generation)
            throw new IllegalStateException(
                "R538 native owner source world generation stale");
        control.displayString="No Hit Delay | "+
            (snapshot.requested?"Requested ON":"OFF")+
            (snapshot.active?" | Active":" | Inactive");
    }

    @Override public void drawScreen(int mouseX,int mouseY,
                                      float partialTicks) {
        requireScreen();
        drawDefaultBackground();
        updateState();
        drawCenteredString(fontRendererObj,
            "SlinkyWinky | isolated No Hit Delay native owner",
            width/2,height/2-48,0xffffff);
        drawCenteredString(fontRendererObj,
            "Real GuiScreen click -> JNI ACK -> later native attack proposal",
            width/2,height/2+27,0xa0a0a0);
        drawCenteredString(fontRendererObj,
            "Escape to game; left-click with vanilla attack binding",
            width/2,height/2+41,0xa0a0a0);
        super.drawScreen(mouseX,mouseY,partialTicks);
    }
    @Override public void onGuiClosed() {
        closed=true;
        if(!gate.closed())gate.close();
        System.out.println(
            "R538_NATIVE_NO_HIT_GUISCREEN_RETIRED "+
            "nativeAcknowledgedClicks="+gate.acknowledgedClicks());
        super.onGuiClosed();
    }
    @Override public boolean doesGuiPauseGame() {
        return false;
    }
}
