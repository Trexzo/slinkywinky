package dev.slinkywinky.instrument;

/**
 * R508: deterministic Minecraft GUI-pixel -> top-left physical
 * framebuffer-pixel mapping, using the existing R454 Forge contract.
 * No GL calls, JNI, module actions or inferred framebuffer dimensions.
 */
public final class OriginalVanillaGuiFramebufferMapper {
    private OriginalVanillaGuiFramebufferMapper(){}

    private static boolean valid(int guiW,int guiH,int fbW,int fbH) {
        return guiW>0 && guiH>0 && fbW>=320 && fbW<=8192 &&
            fbH>=240 && fbH<=8192 && guiW<=fbW && guiH<=fbH;
    }

    static int[] toFramebuffer(int x,int y,int guiW,int guiH,
                               int fbW,int fbH) {
        if(!valid(guiW,guiH,fbW,fbH) ||
           x<0 || y<0 || x>=guiW || y>=guiH)return null;
        final int px=(int)(((2L*x+1L)*fbW)/(2L*guiW));
        final int py=(int)(((2L*y+1L)*fbH)/(2L*guiH));
        return px>=0 && px<fbW && py>=0 && py<fbH ?
               new int[]{px,py}:null;
    }

    static int[] toGui(int x,int y,int guiW,int guiH,
                       int fbW,int fbH) {
        if(!valid(guiW,guiH,fbW,fbH) ||
           x<0 || y<0 || x>=fbW || y>=fbH)return null;
        final int px=(int)(((long)x*guiW)/fbW);
        final int py=(int)(((long)y*guiH)/fbH);
        return px>=0 && px<guiW && py>=0 && py<guiH ?
               new int[]{px,py}:null;
    }
}
