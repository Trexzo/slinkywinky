package dev.slinkywinky.forgegui;

// Standalone Java8 acceptance: this compiles without Minecraft/Forge,
// GLFW, JNI or an injected game client.
public final class R454GuiFramebufferCoordinatesTest {
    private static long cases;
    private static void yes(boolean condition,String message) {
        ++cases;
        if(!condition)throw new AssertionError("R454 "+message);
    }
    private static void scale(int framebufferWidth,int framebufferHeight,
                              int factor) {
        final int guiWidth=(framebufferWidth+factor-1)/factor;
        final int guiHeight=(framebufferHeight+factor-1)/factor;
        final int[][] pixels={
            {0,0},{framebufferWidth-1,0},{0,framebufferHeight-1},
            {framebufferWidth-1,framebufferHeight-1},
            {framebufferWidth/2,framebufferHeight/2},
            {framebufferWidth/4,framebufferHeight/3},
            {framebufferWidth*3/4,framebufferHeight*2/3}
        };
        final int maxScaleX=(framebufferWidth+guiWidth-1)/guiWidth;
        final int maxScaleY=(framebufferHeight+guiHeight-1)/guiHeight;
        for(int[] p:pixels) {
            final int[] gui=R454GuiFramebufferCoordinates.framebufferToGui(
                p[0],p[1],guiWidth,guiHeight,
                framebufferWidth,framebufferHeight);
            yes(gui!=null,"missing source -> GUI pixel");
            final int[] physical=R454GuiFramebufferCoordinates.guiToFramebuffer(
                gui[0],gui[1],guiWidth,guiHeight,
                framebufferWidth,framebufferHeight);
            yes(physical!=null,"missing callback -> WGL pixel");
            yes(Math.abs(physical[0]-p[0])<=maxScaleX &&
                Math.abs(physical[1]-p[1])<=maxScaleY,
                "framebuffer source hit moved outside its GUI cell");
            final int[] recovered=R454GuiFramebufferCoordinates.framebufferToGui(
                physical[0],physical[1],guiWidth,guiHeight,
                framebufferWidth,framebufferHeight);
            yes(recovered!=null && recovered[0]==gui[0] &&
                recovered[1]==gui[1],"callback cell changed after WGL round trip");
        }
        // Every sampled GUI cell round-trips exactly, even when ScaledResolution
        // rounds the framebuffer/GUI factor non-integrally.
        final int strideX=Math.max(1,guiWidth/23);
        final int strideY=Math.max(1,guiHeight/19);
        for(int y=0;y<guiHeight;y+=strideY)
            for(int x=0;x<guiWidth;x+=strideX) {
                final int[] physical=R454GuiFramebufferCoordinates.guiToFramebuffer(
                    x,y,guiWidth,guiHeight,
                    framebufferWidth,framebufferHeight);
                yes(physical!=null,"valid GUI callback refused");
                final int[] gui=R454GuiFramebufferCoordinates.framebufferToGui(
                    physical[0],physical[1],guiWidth,guiHeight,
                    framebufferWidth,framebufferHeight);
                yes(gui!=null && gui[0]==x && gui[1]==y,
                    "scaled GUI coordinate did not round-trip");
            }
        yes(R454GuiFramebufferCoordinates.guiToFramebuffer(
                -1,0,guiWidth,guiHeight,
                framebufferWidth,framebufferHeight)==null,
            "off-screen negative mouse X accepted");
        yes(R454GuiFramebufferCoordinates.guiToFramebuffer(
                guiWidth,0,guiWidth,guiHeight,
                framebufferWidth,framebufferHeight)==null,
            "off-screen GUI mouse X accepted");
        yes(R454GuiFramebufferCoordinates.guiToFramebuffer(
                0,guiHeight,guiWidth,guiHeight,
                framebufferWidth,framebufferHeight)==null,
            "off-screen GUI mouse Y accepted");
        yes(R454GuiFramebufferCoordinates.framebufferToGui(
                framebufferWidth,0,guiWidth,guiHeight,
                framebufferWidth,framebufferHeight)==null,
            "off-screen native WGL X accepted");
        yes(R454GuiFramebufferCoordinates.framebufferToGui(
                0,framebufferHeight,guiWidth,guiHeight,
                framebufferWidth,framebufferHeight)==null,
            "off-screen native WGL Y accepted");
    }
    public static void main(String[] args) {
        final int[][] frames={{676,630},{1280,720},{1920,1080},
                              {2560,1440},{3440,1440},{801,601}};
        for(int[] resolution:frames)for(int scale=1;scale<=4;++scale)
            scale(resolution[0],resolution[1],scale);
        yes(R454GuiFramebufferCoordinates.guiToFramebuffer(
                0,0,0,500,676,630)==null,"zero GUI width accepted");
        yes(R454GuiFramebufferCoordinates.guiToFramebuffer(
                0,0,900,500,676,630)==null,"GUI wider than WGL accepted");
        yes(R454GuiFramebufferCoordinates.guiToFramebuffer(
                0,0,200,100,9000,630)==null,"oversize WGL accepted");
        yes(R454GuiFramebufferCoordinates.framebufferToGui(
                -1,0,338,315,676,630)==null,"negative native source accepted");
        System.out.println("R454_JAVA8_SCALED_GUI_TO_WGL_PIXEL_CONTRACT_PASS "+
            "resolutions="+frames.length+" scales=4 checked="+cases+
            " no_game_actions=true");
    }
}
