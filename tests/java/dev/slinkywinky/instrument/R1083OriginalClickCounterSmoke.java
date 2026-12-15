package dev.slinkywinky.instrument;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/** Source-shaped disposable Java 8 fixture, never a live Minecraft client. */
public final class R1083OriginalClickCounterSmoke {
    private static void require(boolean valid,String message) {
        if(!valid)throw new AssertionError(message);
    }
    private static boolean denied(Runnable action) {
        try{action.run();return false;}
        catch(IllegalStateException expected){return true;}
    }

    private static final class Fixture {
        final Class<?> gameType,worldType,playerType,screenType;
        final Object game,world,player;
        final Field worldField,playerField,screenField;
        final Method setCounter,getCounter;
        Fixture()throws Exception{
            ClassLoader loader=R1083OriginalClickCounterSmoke.class.getClassLoader();
            gameType=Class.forName("ave",true,loader);
            worldType=Class.forName("bdb",true,loader);
            playerType=Class.forName("bew",true,loader);
            screenType=Class.forName("axu",true,loader);
            game=gameType.newInstance();
            world=worldType.newInstance();
            player=playerType.newInstance();
            gameType.getField("INSTANCE").set(null,game);
            worldField=gameType.getField("f");
            playerField=gameType.getField("h");
            screenField=gameType.getField("m");
            worldField.set(game,world);
            playerField.set(game,player);
            setCounter=gameType.getMethod("fixtureSetCounter",Integer.TYPE);
            getCounter=gameType.getMethod("fixtureReadCounter");
            set(3);
        }
        void set(int value)throws Exception{setCounter.invoke(game,value);}
        int counter()throws Exception{return (Integer)getCounter.invoke(game);}
        OriginalVanillaClickCounter189Port bind()throws Exception {
            return OriginalVanillaClickCounter189Port.bind(
                gameType,gameType.getClassLoader());
        }
    }

    public static void main(String[] args)throws Exception{
        require(args.length==0,"R1083 no external game process");
        final Fixture initial=new Fixture();
        final OriginalVanillaClickCounter189Port port=initial.bind();
        require(port.read().leftClickCounter==3 && port.read().sequence==2,
            "R1083 read-only original source counter not observed");
        initial.set(5);
        require(port.read().leftClickCounter==5 && initial.counter()==5,
            "R1083 real field readback was fabricated or modified");
        final AtomicBoolean foreignDenied=new AtomicBoolean();
        Thread outsider=new Thread(new Runnable(){
            @Override public void run(){
                foreignDenied.set(denied(new Runnable(){
                    @Override public void run(){port.read();}
                }));
            }
        });
        outsider.start();outsider.join(5000L);
        require(!outsider.isAlive() && foreignDenied.get(),
            "R1083 accepted foreign original game thread");
        require(port.read().sequence==4,
            "Foreign attempted read consumed source sequence");
        initial.screenField.set(initial.game,initial.screenType.newInstance());
        require(denied(new Runnable(){
            @Override public void run(){port.read();}
        }),"R1083 modal GUI did not revoke source sampler");
        initial.screenField.set(initial.game,null);
        require(denied(new Runnable(){
            @Override public void run(){port.read();}
        }),"R1083 revived a previously revoked source");

        final Fixture movedWorld=new Fixture();
        final OriginalVanillaClickCounter189Port worldPort=movedWorld.bind();
        movedWorld.worldField.set(movedWorld.game,movedWorld.worldType.newInstance());
        require(denied(new Runnable(){
            @Override public void run(){worldPort.read();}
        }),"R1083 read after original world transition");

        final Fixture movedPlayer=new Fixture();
        final OriginalVanillaClickCounter189Port playerPort=movedPlayer.bind();
        movedPlayer.playerField.set(movedPlayer.game,movedPlayer.playerType.newInstance());
        require(denied(new Runnable(){
            @Override public void run(){playerPort.read();}
        }),"R1083 read after original player change");

        final Fixture invalid=new Fixture();
        invalid.set(-1);
        boolean deniedValue=false;
        try{invalid.bind();}catch(IllegalStateException expected){deniedValue=true;}
        require(deniedValue,"R1083 negative original cooldown accepted");
        invalid.set(10001);
        deniedValue=false;
        try{invalid.bind();}catch(IllegalStateException expected){deniedValue=true;}
        require(deniedValue,"R1083 unbounded original cooldown accepted");

        final Fixture closed=new Fixture();
        final OriginalVanillaClickCounter189Port closedPort=closed.bind();
        closedPort.retire();
        require(denied(new Runnable(){
            @Override public void run(){closedPort.read();}
        }),"R1083 closed port sampled again");

        boolean foreignLoaderDenied=false;
        try{OriginalVanillaClickCounter189Port.bind(
            closed.gameType,new ClassLoader(closed.gameType.getClassLoader()){});}
        catch(IllegalArgumentException expected){foreignLoaderDenied=true;}
        require(foreignLoaderDenied,"R1083 changed classloader accepted");

        final Fixture bounded=new Fixture();
        final OriginalVanillaClickCounter189Port boundedPort=bounded.bind();
        for(int i=0;i<128;i++){
            require(boundedPort.read().sequence==i+1,
                "R1083 bounded source sequence skipped");
        }
        require(denied(new Runnable(){
            @Override public void run(){boundedPort.read();}
        }),"R1083 unbounded original counter sampler");

        System.out.println("R1083_ORIGINAL_VANILLA_LEFT_CLICK_READONLY_PASS "+
            "ownerThread=1 worldEpoch=1 playerEpoch=1 guiRevocation=1 "+
            "bounded=128 originalJar=UNVERIFIED fieldWrites=0 "+
            "nativeInput=UNVERIFIED modulesActive=0");
    }
}
