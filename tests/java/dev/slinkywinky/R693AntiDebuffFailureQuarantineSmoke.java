package dev.slinkywinky;

/**
 * R693: executable Java 8 field-failure/lifecycle quarantine.
 * All Ports are disposable in-memory tests, never a Minecraft game source.
 */
public final class R693AntiDebuffFailureQuarantineSmoke {
    static final class Port implements AntiDebuffFieldActions.Port {
        Object world=new Object(),player=new Object(),movement=new Object();
        int blind=45,blindWrites,portalWrites;
        float portal=0.25f,prev=0.5f;
        boolean failWorldRead,failBlindRead,lieBlindWrite,failPrevWrite;
        public Object worldIdentity() {
            if(failWorldRead)throw new IllegalStateException("R693 world read");
            return world;
        }
        public Object playerIdentity(){return player;}
        public boolean blindnessEffectPresent(){return blind>0;}
        public int blindnessDuration() {
            if(failBlindRead)throw new IllegalStateException("R693 blindness read");
            return blind;
        }
        public void setBlindnessDuration(int ticks) {
            require(ticks==0,"unsourced blindness duration");
            ++blindWrites;
            if(!lieBlindWrite)blind=0;
        }
        public float timeInPortal(){return portal;}
        public float prevTimeInPortal(){return prev;}
        public void setTimeInPortal(float value) {
            require(value==0f,"unsourced portal value");
            portal=0f;
        }
        public void setPrevTimeInPortal(float value) {
            require(value==0f,"unsourced previous portal value");
            if(failPrevWrite)throw new IllegalStateException("R693 partial portal write");
            prev=0f;++portalWrites;
        }
    }
    static void require(boolean yes,String message) {
        if(!yes)throw new AssertionError("R693 "+message);
    }
    static R666OwnedAntiDebuffSourceActions.Input frame(
            long tick,boolean consent,boolean selected,boolean sourceReady,
            boolean nativeActive) {
        return new R666OwnedAntiDebuffSourceActions.Input(
            7,tick,7,consent,selected,sourceReady,true,true,
            selected,nativeActive,true,true,true,true);
    }
    static R666OwnedAntiDebuffSourceActions.Receipt apply(
            R666OwnedAntiDebuffSourceActions gate,Port port,long tick) {
        return gate.apply(frame(tick,true,true,true,true),port,port.movement);
    }
    static void expectFault(R666OwnedAntiDebuffSourceActions gate,
            Port port,long tick,String caseName) {
        boolean threw=false;
        try {apply(gate,port,tick);}
        catch(IllegalStateException expected){threw=true;}
        require(threw,caseName+" must throw");
        require(gate.closed() && gate.writeFailures()==1,
            caseName+" did not retire the owner");
        final int blinded=port.blindWrites,portals=port.portalWrites;
        threw=false;
        try {apply(gate,port,tick+1);}
        catch(IllegalStateException expected){threw=true;}
        require(threw && blinded==port.blindWrites &&
            portals==port.portalWrites,
            caseName+" allowed a second field write after failure");
    }
    static void partialPortalWrite() {
        Port port=new Port();port.failPrevWrite=true;
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        expectFault(gate,port,1,"partial portal write");
        require(port.blind==0 && port.portal==0f &&
            port.prev==0.5f && port.blindWrites==1 &&
            port.portalWrites==0,
            "invented field rollback or acknowledged failed portal write");
    }
    static void falseBlindAck() {
        Port port=new Port();port.lieBlindWrite=true;
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        expectFault(gate,port,1,"lying field ACK");
        require(port.blind==45 && port.blindWrites==1 &&
            port.portalWrites==0,"continued after unconfirmed blindness write");
    }
    static void failedSourceRead() {
        Port port=new Port();port.failWorldRead=true;
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        expectFault(gate,port,1,"world identity read");
        require(port.blindWrites==0 && port.portalWrites==0,
            "read failure must not write fields");
    }
    static void failedBlindRead() {
        Port port=new Port();port.failBlindRead=true;
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        expectFault(gate,port,1,"blindness duration read");
        require(port.blindWrites==0 && port.portalWrites==0,
            "blindness read failure wrote fields");
    }
    static void invalidPortalValue() {
        Port port=new Port();port.portal=Float.NaN;
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        expectFault(gate,port,1,"NaN portal state");
        require(port.blindWrites==0 && port.portalWrites==0 &&
            port.blind==45 && Float.isNaN(port.portal),
            "invalid portal value caused a partial field write");
    }
    static void rejectedAdmissionCanRecover() {
        Port port=new Port();
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        require(!gate.apply(frame(1,false,true,true,true),
            port,port.movement).admitted,"unconsented frame admitted");
        require(!gate.apply(frame(1,true,false,true,false),
            port,port.movement).admitted,"unselected frame admitted");
        require(!gate.apply(frame(1,true,true,false,true),
            port,port.movement).admitted,"untrusted source admitted");
        require(port.blindWrites==0 && port.portalWrites==0 &&
            !gate.closed(),"refused admission wrote or retired owner");
        require(apply(gate,port,1).admitted,"authorized recovery denied");
        require(!apply(gate,port,1).admitted,
            "already-accepted source tick replayed");
        require(port.blindWrites==1 && port.portalWrites==1 &&
            gate.writeFailures()==0,"authorized source wrote wrong count");
        gate.close();
    }
    static void releaseAndReenableWithoutRollback() {
        Port port=new Port();
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        require(apply(gate,port,1).admitted,"first enabled action denied");
        gate.release();
        require(port.blind==0 && port.portal==0f && port.prev==0f,
            "release restored an original source field");
        port.blind=55;port.portal=0.75f;port.prev=0.125f;
        require(apply(gate,port,2).admitted &&
            gate.blindnessWrites()==2 && gate.portalWrites()==2,
            "independently reenabled same-world action was lost");
        gate.close();
    }
    static void worldDriftRetires() {
        Port port=new Port();
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        require(apply(gate,port,1).admitted,"first native world denied");
        port.world=new Object();port.blind=35;
        require(!apply(gate,port,2).admitted && gate.closed() &&
            port.blind==35 && gate.writeFailures()==0,
            "world swap wrote field or kept old native owner");
    }
    static void foreignThreadRefused() throws InterruptedException {
        Port port=new Port();
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        final boolean[] denied={false};
        Thread wrong=new Thread(() -> {
            try {apply(gate,port,1);}
            catch(IllegalStateException expected){denied[0]=true;}
        });
        wrong.start();wrong.join(2000L);
        require(!wrong.isAlive() && denied[0] &&
            !gate.closed() && port.blindWrites==0,
            "foreign thread acquired game source authority");
        require(apply(gate,port,1).admitted,
            "owner-thread recovery after foreign attempt denied");
        gate.close();
    }
    public static void main(String[] args) throws Exception {
        require(args.length==0,"host arguments forbidden");
        partialPortalWrite();
        falseBlindAck();
        failedSourceRead();
        failedBlindRead();
        invalidPortalValue();
        rejectedAdmissionCanRecover();
        releaseAndReenableWithoutRollback();
        worldDriftRetires();
        foreignThreadRefused();
        System.out.println("R693_JAVA8_ANTIDEBUFF_FIELD_FAILURE_QUARANTINE_PASS "+
            "cases=9 source=Forge_surrogate originalEvent18=UNVERIFIED");
    }
}
