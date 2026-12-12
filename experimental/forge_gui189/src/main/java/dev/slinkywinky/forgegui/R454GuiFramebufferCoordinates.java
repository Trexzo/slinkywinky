package dev.slinkywinky.forgegui;

/**
 * R454. Minecraft GuiScreen callbacks receive scaled TOP-LEFT GUI pixels,
 * while the R419 source WGL menu hit-tests TOP-LEFT physical framebuffer
 * pixels. This deterministic, side-effect-free mapper is the ONLY boundary
 * between those coordinate spaces in the isolated Forge 1.8.9 harness.
 *
 * It does not collect input, synthesize mouse events or authorize modules.
 * Inverse mapping selects the GUI cell containing a source-painted physical
 * point; forward mapping selects that cell's center. This prevents a click
 * on the left/top border being systematically remapped outside its target.
 */
public final class R454GuiFramebufferCoordinates {
    private R454GuiFramebufferCoordinates() {}
    private static boolean dimensions(int guiWidth,int guiHeight,
                                      int framebufferWidth,int framebufferHeight) {
        return guiWidth>0 && guiHeight>0 &&
            framebufferWidth>=320 && framebufferWidth<=8192 &&
            framebufferHeight>=240 && framebufferHeight<=8192 &&
            guiWidth<=framebufferWidth && guiHeight<=framebufferHeight;
    }
    /** A Minecraft GuiScreen callback pixel -> center of its WGL pixel cell. */
    public static int[] guiToFramebuffer(
            int x,int y,int guiWidth,int guiHeight,
            int framebufferWidth,int framebufferHeight) {
        if(!dimensions(guiWidth,guiHeight,framebufferWidth,framebufferHeight) ||
           x<0 || y<0 || x>=guiWidth || y>=guiHeight)
            return null;
        final int fx=(int)(((2L*x+1L)*framebufferWidth)/(2L*guiWidth));
        final int fy=(int)(((2L*y+1L)*framebufferHeight)/(2L*guiHeight));
        if(fx<0 || fy<0 || fx>=framebufferWidth || fy>=framebufferHeight)
            return null;
        return new int[]{fx,fy};
    }
    /** A first-party WGL source hit -> Minecraft callback GUI cell. */
    public static int[] framebufferToGui(
            int x,int y,int guiWidth,int guiHeight,
            int framebufferWidth,int framebufferHeight) {
        if(!dimensions(guiWidth,guiHeight,framebufferWidth,framebufferHeight) ||
           x<0 || y<0 || x>=framebufferWidth || y>=framebufferHeight)
            return null;
        final int gx=(int)(((long)x*guiWidth)/framebufferWidth);
        final int gy=(int)(((long)y*guiHeight)/framebufferHeight);
        if(gx<0 || gy<0 || gx>=guiWidth || gy>=guiHeight)
            return null;
        return new int[]{gx,gy};
    }
}
