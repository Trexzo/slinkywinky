package dev.slinkywinky;

/**
 * R586: bounded evidence sampler for real Forge 1.8.9 world/player input
 * sources, usable by multiple NOT-YET-RECONSTRUCTED module families.
 *
 * It neither enables a native module nor writes game/input/packet state.
 * A local source tick grants only permission to store one read-only frame.
 * This Java8 class has no Minecraft imports, hooks, networking or I/O.
 */
public final class R586WorldSourceTimeline {
    public static final int CAPACITY=128;
    public static final int NO_TARGET=0,BLOCK_TARGET=1,ENTITY_TARGET=2;
    public static final class Frame {
        public final Object world,player,input;
        public final long generation,tick;
        public final boolean clientThread,singleplayer,gameScreenClosed,
            onGround,usingItem,holdingItem;
        public final float forward,strafe,health,portal,prevPortal;
        public final double x,y,z,targetDistance;
        public final int jumpCooldown,heldItemId,blindnessTicks,targetKind;
        public Frame(Object world,Object player,Object input,long generation,
                long tick,boolean clientThread,boolean singleplayer,
                boolean gameScreenClosed,boolean onGround,boolean usingItem,
                boolean holdingItem,float forward,float strafe,float health,
                float portal,float prevPortal,double x,double y,double z,
                double targetDistance,int jumpCooldown,int heldItemId,
                int blindnessTicks,int targetKind) {
            this.world=world;this.player=player;this.input=input;
            this.generation=generation;this.tick=tick;
            this.clientThread=clientThread;this.singleplayer=singleplayer;
            this.gameScreenClosed=gameScreenClosed;
            this.onGround=onGround;this.usingItem=usingItem;
            this.holdingItem=holdingItem;this.forward=forward;
            this.strafe=strafe;this.health=health;
            this.portal=portal;this.prevPortal=prevPortal;
            this.x=x;this.y=y;this.z=z;this.targetDistance=targetDistance;
            this.jumpCooldown=jumpCooldown;this.heldItemId=heldItemId;
            this.blindnessTicks=blindnessTicks;this.targetKind=targetKind;
        }
    }

    private final Thread owner=Thread.currentThread();
    private Object world,player,input;
    private long epoch,lastTick,digest=0xcbf29ce484222325L;
    private int frames,denials,motionSamples,itemUseSamples,
        entityTargets,blockTargets,blindnessSamples,jumpCooldownSamples,
        groundedSamples;
    private boolean closed;
    // R612: 128 read-only frame *flags*, never raw coordinates,
    // usernames, world object identity, inventory contents or keys.
    // 2 bytes of lowercase hex per frame: 2 bits target category,
    // motion bit 2, usingItem bit 3, blindness bit 4, cooldown bit 5,
    // grounded bit 6. The audit independently recomputes counters.
    private final StringBuilder compactTrace=new StringBuilder(2*CAPACITY);
    private long compactHash=0xcbf29ce484222325L;
    private static final char[] HEX=
        "0123456789abcdef".toCharArray();

    public boolean accept(Frame frame) {
        ownerOnly();
        if(closed || frame==null || frame.world==null ||
           frame.player==null || frame.input==null ||
           frame.world==frame.player || frame.player==frame.input ||
           frame.generation<=0 || frame.tick<=lastTick ||
           frame.tick<=0 || !frame.clientThread ||
           !frame.singleplayer || !frame.gameScreenClosed ||
           (epoch!=0 && (frame.generation!=epoch ||
              frame.world!=world || frame.player!=player ||
              frame.input!=input)) ||
           !range(frame.forward,-1f,1f) ||
           !range(frame.strafe,-1f,1f) ||
           !range(frame.health,0f,1024f) ||
           !range(frame.portal,-1f,1f) ||
           !range(frame.prevPortal,-1f,1f) ||
           !finite(frame.x) || !finite(frame.y) || !finite(frame.z) ||
           Math.abs(frame.x)>30000000 || Math.abs(frame.z)>30000000 ||
           frame.y < -1024 || frame.y>2048 ||
           !finite(frame.targetDistance) ||
           frame.targetDistance<0 || frame.targetDistance>128 ||
           frame.jumpCooldown<0 || frame.jumpCooldown>100 ||
           frame.heldItemId< -1 || frame.heldItemId>65535 ||
           frame.blindnessTicks<0 || frame.blindnessTicks>1000000 ||
           frame.targetKind<NO_TARGET || frame.targetKind>ENTITY_TARGET ||
           (!frame.holdingItem && frame.heldItemId!=-1) ||
           (frame.usingItem && !frame.holdingItem) ||
           (frame.targetKind==NO_TARGET && frame.targetDistance!=0) ||
           (frame.targetKind!=NO_TARGET && frame.targetDistance<=0)) {
            ++denials;return false;
        }
        if(epoch==0) {
            world=frame.world;player=frame.player;input=frame.input;
            epoch=frame.generation;
        }
        lastTick=frame.tick;
        if(++frames>CAPACITY)
            throw new IllegalStateException("R586 read-only capture unbounded");
        if(frame.forward!=0f || frame.strafe!=0f)++motionSamples;
        if(frame.usingItem)++itemUseSamples;
        if(frame.targetKind==ENTITY_TARGET)++entityTargets;
        if(frame.targetKind==BLOCK_TARGET)++blockTargets;
        if(frame.blindnessTicks>0)++blindnessSamples;
        if(frame.jumpCooldown>0)++jumpCooldownSamples;
        if(frame.onGround)++groundedSamples;
        int mask=frame.targetKind |
            ((frame.forward!=0f || frame.strafe!=0f)?4:0) |
            (frame.usingItem?8:0) |
            (frame.blindnessTicks>0?16:0) |
            (frame.jumpCooldown>0?32:0) |
            (frame.onGround?64:0);
        compactTrace.append(HEX[(mask>>>4)&15]);
        compactTrace.append(HEX[mask&15]);
        compactHash=(compactHash^mask)*0x100000001b3L;
        // A non-cryptographic, deterministic counter digest, NOT game
        // attestation. Do not mix usernames/world names/credentials.
        digest=mix(digest,frame.tick);
        digest=mix(digest,Float.floatToIntBits(frame.forward));
        digest=mix(digest,Float.floatToIntBits(frame.strafe));
        digest=mix(digest,frame.targetKind);
        digest=mix(digest,frame.heldItemId);
        digest=mix(digest,frame.blindnessTicks);
        digest=mix(digest,frame.jumpCooldown);
        if(frames==CAPACITY)close();
        return true;
    }
    private static long mix(long base,long input) {
        return (base^input)*0x100000001b3L;
    }
    private static boolean range(float value,float min,float max) {
        return !Float.isNaN(value) && !Float.isInfinite(value) &&
               value>=min && value<=max;
    }
    private static boolean finite(double x) {
        return !Double.isNaN(x) && !Double.isInfinite(x);
    }
    private void ownerOnly() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R586 foreign source owner");
    }
    public void close() {
        ownerOnly();
        closed=true;
        world=player=input=null;
    }
    public boolean closed(){ownerOnly();return closed;}
    public int frames(){ownerOnly();return frames;}
    public int denials(){ownerOnly();return denials;}
    public int motionSamples(){ownerOnly();return motionSamples;}
    public int itemUseSamples(){ownerOnly();return itemUseSamples;}
    public int entityTargets(){ownerOnly();return entityTargets;}
    public int blockTargets(){ownerOnly();return blockTargets;}
    public int blindnessSamples(){ownerOnly();return blindnessSamples;}
    public int jumpCooldownSamples(){ownerOnly();return jumpCooldownSamples;}
    public int groundedSamples(){ownerOnly();return groundedSamples;}
    public long generation(){ownerOnly();return epoch;}
    public String compactTrace(){ownerOnly();return compactTrace.toString();}
    public String compactHash(){ownerOnly();return Long.toHexString(compactHash);}
    public String summary() {
        ownerOnly();
        return "generation="+epoch+" frames="+frames+
            " motion="+motionSamples+" itemUse="+itemUseSamples+
            " entityTarget="+entityTargets+" blockTarget="+blockTargets+
            " blindness="+blindnessSamples+
            " jumpCooldown="+jumpCooldownSamples+
            " grounded="+groundedSamples+" denied="+denials+
            " digest="+Long.toHexString(digest)+
            " maskTrace="+compactTrace.toString()+
            " maskHash="+Long.toHexString(compactHash);
    }
}
