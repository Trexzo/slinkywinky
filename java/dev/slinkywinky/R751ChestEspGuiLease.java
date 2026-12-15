package dev.slinkywinky;

/**
 * R751: independently requested Chest ESP diagnostic draw permission.
 *
 * The native C++ R297 Chest draw plan is already observed by the Forge
 * R303 world renderer. This gate authorizes only a bounded 64-frame
 * OpenGL DIAGNOSTIC draw after a real Minecraft GuiScreen button press.
 * It cannot enable another module, write game fields, or grant original
 * commercial SlinkyWinky renderer/ClickGUI parity.
 *
 * Must be called from the same real Minecraft client thread throughout.
 */
public final class R751ChestEspGuiLease {
    public static final int MAX_FRAMES=64;
    private final Thread owner=Thread.currentThread();
    private Object world,player;
    private long worldToken,playerToken,generation,lastTick;
    private boolean armed,closed,completed,inFrame;
    private int frames,refused;

    private void ownerOnly(){
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R751 foreign GUI/render thread");
    }
    private static boolean goodIds(Object w,Object p,long wt,long pt,
                                   long g,long tick){
        return w!=null && p!=null && w!=p && wt>0 && pt>0 &&
            wt!=pt && g>0 && tick>=0;
    }
    /** A real GuiButton.actionPerformed, in one isolated local world. */
    public boolean arm(Object sourceScreen,Object currentScreen,
            Object w,Object p,long wt,long pt,long g,long tick,
            boolean ownerThread,boolean localWorld,
            boolean nativeReady,boolean separatelyConsented,
            boolean genuineButton){
        ownerOnly();
        if(closed || armed || sourceScreen==null ||
           sourceScreen!=currentScreen || !goodIds(w,p,wt,pt,g,tick) ||
           !ownerThread || !localWorld || !nativeReady ||
           !separatelyConsented || !genuineButton) {
            ++refused;return false;
        }
        world=w;player=p;worldToken=wt;playerToken=pt;
        generation=g;lastTick=tick;armed=true;
        return true;
    }
    /** Before C++ native draw-plan query and GL submission. */
    public boolean begin(Object w,Object p,long wt,long pt,long g,long tick,
            boolean ownerThread,boolean localWorld,boolean guiClosed){
        ownerOnly();
        if(!armed || closed){++refused;return false;}
        if(inFrame || !same(w,p,wt,pt,g,tick,ownerThread,localWorld,guiClosed)){
            ++refused;abort();return false;
        }
        inFrame=true;
        return true;
    }
    /** Only after native receipt parity and actual GL call succeed. */
    public boolean finish(Object w,Object p,long wt,long pt,long g,long tick,
            boolean ownerThread,boolean localWorld,boolean guiClosed,
            boolean finitePlan,boolean submittedToGl){
        ownerOnly();
        if(!armed || closed || !inFrame ||
           !same(w,p,wt,pt,g,tick,ownerThread,localWorld,guiClosed) ||
           !finitePlan || !submittedToGl){
            ++refused;abort();return false;
        }
        inFrame=false;lastTick=tick;++frames;
        if(frames==MAX_FRAMES){
            completed=true;
            abort();
        }
        return true;
    }
    private boolean same(Object w,Object p,long wt,long pt,long g,long tick,
            boolean ownerThread,boolean localWorld,boolean guiClosed){
        return goodIds(w,p,wt,pt,g,tick) && world==w && player==p &&
            worldToken==wt && playerToken==pt &&
            generation==g && tick>=lastTick &&
            ownerThread && localWorld && guiClosed;
    }
    /** Logout/GUI change/foreign field owner retires this trial for good. */
    public void abort(){
        ownerOnly();
        closed=true;armed=false;inFrame=false;
        world=player=null;
        worldToken=playerToken=generation=lastTick=0L;
    }
    public boolean armed(){ownerOnly();return armed&&!closed;}
    public boolean completed(){ownerOnly();return completed;}
    public boolean closed(){ownerOnly();return closed;}
    public int frames(){ownerOnly();return frames;}
    public int refusals(){ownerOnly();return refused;}
}
