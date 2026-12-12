package dev.slinkywinky.forge;

import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/**
 * R718: actual Minecraft 1.8.9 GuiScreen.actionPerformed entrypoint.
 *
 * Only a manually clicked button may arm the separate, bounded Forge
 * No Hurt Cam render lease; merely opening F6 never changes fields.
 * This is not a native event dispatcher or an original-client menu.
 */
public final class ForgeR717NoHurtCamGuiScreen extends GuiScreen {
    private final ForgeR717NoHurtCamGuiTrial trial;
    private final Minecraft game;
    private final Object world,player,input;
    private final long generation;
    private GuiButton confirm;
    private boolean closed,clicked;

    ForgeR717NoHurtCamGuiScreen(
            ForgeR717NoHurtCamGuiTrial source,Minecraft mc,
            Object w,Object p,Object movement,long epoch) {
        if(source==null || mc==null || w==null || p==null ||
           movement==null || epoch<=0)
            throw new IllegalArgumentException("R718 no original GUI source");
        trial=source;game=mc;world=w;player=p;
        input=movement;generation=epoch;
    }
    @Override public void initGui(){
        super.initGui();
        if(closed)throw new IllegalStateException("R718 retired menu");
        buttonList.clear();
        confirm=new GuiButton(717,width/2-106,height/2-9,212,22,
            "Run 8-frame No Hurt Cam trial");
        buttonList.add(confirm);
    }
    @Override protected void actionPerformed(GuiButton clickedButton)
            throws IOException {
        if(closed || clicked || clickedButton==null ||
           clickedButton!=confirm || clickedButton.id!=717 ||
           !clickedButton.visible || !clickedButton.enabled ||
           mc!=game || game.currentScreen!=this ||
           !game.isSingleplayer() ||
           !game.isCallingFromMinecraftThread() ||
           game.theWorld!=world || game.thePlayer!=player ||
           game.thePlayer.movementInput!=input)
            throw new IllegalStateException("R718 foreign GUI click rejected");
        trial.armFromRealGui(this,clickedButton,world,player,input,generation);
        if(Boolean.getBoolean("slinkywinky.r738NoHurtCamOsInputCi") &&
           "true".equals(System.getenv("GITHUB_ACTIONS")))
            System.out.println(
                "R738_REAL_FORGE_X11_GUI_BUTTON_CALLBACK_ACK "+
                "source=GuiScreen_actionPerformed physicalClickVerified=0");
        clicked=true;
        game.displayGuiScreen(null);
    }
    /**
     * R733 CI-ONLY: submits a programmatic button to the *actual* vanilla
     * GuiScreen callback. This is not a physical user click or original
     * Slinky GUI attestation, and fails closed outside GitHub TEMP tests.
     */
    void r733CiSimulatedClick() {
        if(!Boolean.getBoolean("slinkywinky.r733NoHurtCamCi") ||
           !"true".equals(System.getenv("GITHUB_ACTIONS")) ||
           game.getSession()==null ||
           !"R717Offline".equals(game.getSession().getUsername()) ||
           mc!=game || game.currentScreen!=this || confirm==null)
            throw new IllegalStateException(
                "R733 simulated GUI call unavailable outside CI");
        try {actionPerformed(confirm);}
        catch(IOException failure) {
            throw new IllegalStateException(
                "R733 actual Minecraft GuiScreen action failed",failure);
        }
    }

    @Override public void drawScreen(int mouseX,int mouseY,float partialTicks){
        drawDefaultBackground();
        drawCenteredString(fontRendererObj,
            "No Hurt Cam | local source-action trial",
            width/2,height/2-55,0xffffff);
        drawCenteredString(fontRendererObj,
            "Manual click only | 8 render frames | restores original field",
            width/2,height/2+27,0xb0b0b0);
        drawCenteredString(fontRendererObj,
            "Not an original Slinky native module or multiplayer feature",
            width/2,height/2+41,0x999999);
        super.drawScreen(mouseX,mouseY,partialTicks);
    }
    @Override public void onGuiClosed(){
        closed=true;
        System.out.println("R718_REAL_FORGE_GUI_CLOSED click="+(clicked?1:0));
    }
}
