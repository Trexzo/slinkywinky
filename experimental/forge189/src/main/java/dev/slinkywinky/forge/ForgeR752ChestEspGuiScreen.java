package dev.slinkywinky.forge;

import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/**
 * R752: a real vanilla Minecraft 1.8.9 GUI action for the bounded
 * R297 JNI Chest ESP diagnostic source. Opening it makes NO GL calls.
 * This is not the original client ClickGUI or a persistent module.
 */
public final class ForgeR752ChestEspGuiScreen extends GuiScreen {
    private final ForgePreview observer;
    private final Minecraft game;
    private final Object world,player;
    private final long worldToken,playerToken,generation;
    private GuiButton confirm;
    private boolean closed,clicked;

    ForgeR752ChestEspGuiScreen(ForgePreview preview,Minecraft client,
            Object w,Object p,long wt,long pt,long g) {
        if(preview==null || client==null || w==null || p==null ||
           w==p || wt<=0 || pt<=0 || wt==pt || g<=0)
            throw new IllegalArgumentException(
                "R752 source world/JNI owner absent");
        observer=preview;game=client;world=w;player=p;
        worldToken=wt;playerToken=pt;generation=g;
    }
    @Override public void initGui(){
        super.initGui();
        if(closed)throw new IllegalStateException("R752 retired GUI");
        buttonList.clear();
        confirm=new GuiButton(752,width/2-114,height/2-10,228,22,
            "Draw 64 Chest ESP diagnostic frames");
        buttonList.add(confirm);
    }
    @Override protected void actionPerformed(GuiButton button)
            throws IOException {
        if(closed || clicked || button==null ||
           button!=confirm || button.id!=752 ||
           !button.visible || !button.enabled ||
           mc!=game || game.currentScreen!=this ||
           !game.isSingleplayer() ||
           !game.isCallingFromMinecraftThread() ||
           game.theWorld!=world || game.thePlayer!=player)
            throw new IllegalStateException("R752 foreign GUI callback");
        observer.r751ChestGuiClick(this,world,player,
            worldToken,playerToken,generation);
        clicked=true;
        game.displayGuiScreen(null);
    }
    @Override public void drawScreen(int mouseX,int mouseY,float partialTicks){
        drawDefaultBackground();
        drawCenteredString(fontRendererObj,
            "Chest ESP | real JNI diagnostic source",
            width/2,height/2-53,0xffffff);
        drawCenteredString(fontRendererObj,
            "Manual click | 64 Forge world frames | read-only",
            width/2,height/2+29,0xb0b0b0);
        drawCenteredString(fontRendererObj,
            "Temporary colors, not original SlinkyWinky visuals",
            width/2,height/2+43,0x999999);
        super.drawScreen(mouseX,mouseY,partialTicks);
    }
    @Override public void onGuiClosed(){
        closed=true;
        System.out.println("R752_REAL_MINECRAFT_CHEST_GUI_CLOSED click="+
            (clicked?1:0)+" nativeToggle=0 gameWrites=0");
    }
}
