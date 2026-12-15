package dev.slinkywinky;

/**
 * R717: one real GUI-click -> eight original Forge render phase pairs.
 *
 * The source adapter supplies real Minecraft 1.8.9 world/player/input,
 * owner-thread and local-singleplayer witnesses. This admission gate
 * never invokes Minecraft, JNI, hooks or writes game fields by itself.
 *
 * It is NOT the commercial SlinkyWinky event dispatcher, and does not
 * grant a native module-control flag. This is a finite manual trial only.
 */
public final class R717NoHurtCamGuiAdmission {
    public static final int FRAME_LIMIT=8;
    private final Thread owner=Thread.currentThread();
    private Object world,player,input;
    private long generation;
    private boolean armed,between,closed,completed;
    private int starts,ends,denied;
    private void ownerOnly(){
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R717 foreign render/GUI owner");
    }
    private static boolean identities(Object w,Object p,Object input){
        return w!=null && p!=null && input!=null &&
            w!=p && w!=input && p!=input;
    }
    public boolean arm(Object clickedScreen,Object currentScreen,
            Object gameWorld,Object gamePlayer,Object movementInput,
            long epoch,boolean clientThread,boolean local,
            boolean genuineButtonClick){
        ownerOnly();
        if(armed || closed || clickedScreen==null ||
           currentScreen!=clickedScreen ||
           !identities(gameWorld,gamePlayer,movementInput) ||
           epoch<=0 || !clientThread || !local || !genuineButtonClick){
            ++denied;return false;
        }
        world=gameWorld;player=gamePlayer;input=movementInput;
        generation=epoch;armed=true;
        return true;
    }
    private boolean same(Object gameWorld,Object gamePlayer,Object movementInput,
            long epoch,boolean clientThread,boolean local,boolean screenClosed){
        return identities(gameWorld,gamePlayer,movementInput) &&
            gameWorld==world && gamePlayer==player &&
            movementInput==input && epoch==generation &&
            clientThread && local && screenClosed;
    }
    /** Called at Forge RenderTick.START, before camera rendering. */
    public boolean start(Object gameWorld,Object gamePlayer,Object movementInput,
            long epoch,boolean clientThread,boolean local,
            boolean screenClosed){
        ownerOnly();
        if(!armed || closed){++denied;return false;}
        if(between || starts!=ends ||
           !same(gameWorld,gamePlayer,movementInput,epoch,clientThread,
                 local,screenClosed)){
            ++denied;abort();return false;
        }
        between=true;++starts;
        return true;
    }
    /** Called only after Forge RenderTick.END and MAX-sentinel witness. */
    public boolean end(Object gameWorld,Object gamePlayer,Object movementInput,
            long epoch,boolean clientThread,boolean local,
            boolean screenClosed,boolean sentinelVerified){
        ownerOnly();
        if(!armed || closed || !between ||
           starts!=ends+1 || !sentinelVerified ||
           !same(gameWorld,gamePlayer,movementInput,epoch,clientThread,
                 local,screenClosed)){
            ++denied;abort();return false;
        }
        between=false;++ends;
        if(ends==FRAME_LIMIT){
            completed=true;closed=true;armed=false;
            world=player=input=null;
        }
        return true;
    }
    public void abort(){
        ownerOnly();
        closed=true;armed=false;between=false;
        world=player=input=null;
    }
    public boolean armed(){ownerOnly();return armed&&!closed;}
    public boolean between(){ownerOnly();return between;}
    public boolean closed(){ownerOnly();return closed;}
    public boolean completed(){ownerOnly();return completed;}
    public int starts(){ownerOnly();return starts;}
    public int ends(){ownerOnly();return ends;}
    public int denied(){ownerOnly();return denied;}
}
