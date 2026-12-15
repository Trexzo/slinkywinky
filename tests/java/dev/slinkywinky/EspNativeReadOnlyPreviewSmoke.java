package dev.slinkywinky;
import java.util.*;
/** R301 real JNI to three source controllers, no Forge/game process. */
public final class EspNativeReadOnlyPreviewSmoke {
    static EspWorldSnapshotSampler.Position at(double x,double y,double z){
        return new EspWorldSnapshotSampler.Position(x,y,z);
    }
    static final UUID OWNER=UUID.fromString("00000000-0000-0000-0000-000000000001");
    static final UUID OTHER=UUID.fromString("00000000-0000-0000-0000-000000000002");
    static final class Fixture implements EspWorldSnapshotSampler.Port {
        Object world=new Object(),player=new Object();
        List<EspWorldSnapshotSampler.Tile> tiles=new ArrayList<EspWorldSnapshotSampler.Tile>();
        List<EspWorldSnapshotSampler.Drop> drops=new ArrayList<EspWorldSnapshotSampler.Drop>();
        List<EspWorldSnapshotSampler.Player> players=new ArrayList<EspWorldSnapshotSampler.Player>();
        public boolean onClientThread(){return true;}
        public Object worldIdentity(){return world;}
        public Object playerIdentity(){return player;}
        public EspWorldSnapshotSampler.Position ownerPosition(){return at(0,0,0);}
        public List<EspWorldSnapshotSampler.Tile> tiles(){return tiles;}
        public List<EspWorldSnapshotSampler.Drop> drops(){return drops;}
        public List<EspWorldSnapshotSampler.Player> players(){return players;}
        Fixture(){
            tiles.add(new EspWorldSnapshotSampler.Tile(at(1,0,0),54));
            tiles.add(new EspWorldSnapshotSampler.Tile(at(1,0,1),130));
            tiles.add(new EspWorldSnapshotSampler.Tile(at(30,0,0),138));
            drops.add(new EspWorldSnapshotSampler.Drop(at(1,0,0),at(1,0,0),
                264,3,false,true,true));
            drops.add(new EspWorldSnapshotSampler.Drop(at(50,0,0),at(50,0,0),
                264,3,false,true,true));
            players.add(new EspWorldSnapshotSampler.Player(
                OWNER,at(0,0,0),at(0,0,0),true,false,20,20,0,0));
            players.add(new EspWorldSnapshotSampler.Player(
                OTHER,at(2,0,0),at(2,0,0),false,false,10,20,2,1));
        }
    }
    static void check(boolean x,String what){if(!x)throw new AssertionError(what);}
    static void refuse(Runnable r,String what){
        boolean ok=false;try{r.run();}catch(IllegalStateException expected){ok=true;}
        check(ok,what);
    }
    static void refuseArgument(Runnable r,String what){
        boolean ok=false;
        try{r.run();}catch(IllegalArgumentException expected){ok=true;}
        check(ok,what);
    }
    public static void main(String[] args)throws Exception{
        Fixture f=new Fixture();
        EspWorldSnapshotSampler javaSampler=new EspWorldSnapshotSampler();
        EspNativeReadOnlyPreview nativePreview=new EspNativeReadOnlyPreview();
        EspWorldSnapshotSampler.Receipt one=javaSampler.observe(f,10);
        EspNativeReadOnlyPreview.Result result=nativePreview.observe(one,10,10,10);
        check(result.rawTiles==3&&result.rawDrops==2&&result.rawPlayers==2,
              "native input provenance");
        check(result.chestRows==2&&result.itemRows==1&&result.playerRows==1,
              "three real source controllers");
        EspNativeReadOnlyPreview.ChestPlan draw=
            nativePreview.chestPlan(result,0.25,1.0,2.0);
        check(draw.draws.size()==2&&draw.worldToken==result.worldToken&&
              draw.tick==result.tick&&draw.scale==0.5f,
              "source plan receipt");
        check(draw.draws.get(0).blockId==54&&draw.draws.get(1).blockId==130&&
              Math.abs(draw.draws.get(0).centerX-1.25)<0.00001 &&
              Math.abs(draw.draws.get(0).centerY+0.5)<0.00001 &&
              Math.abs(draw.draws.get(0).centerZ+1.5)<0.00001,
              "R303 JNI camera relative centers");
        // R762: combine the SAME native R297 ChestPlan actually returned
        // by first-party C++ JNI with the new independent Minecraft GUI
        // lease. The objects stand in for source witnesses; no original
        // commercial Minecraft client or GL pixels run in this CTest.
        final Object realGui=new Object();
        final R751ChestEspGuiLease guiLease=new R751ChestEspGuiLease();
        check(!guiLease.arm(realGui,new Object(),f.world,f.player,
                result.worldToken,result.playerToken,
                result.generation,result.tick,
                true,true,true,true,true),
              "R762 fake GUI cannot arm native Chest renderer");
        check(guiLease.arm(realGui,realGui,f.world,f.player,
                result.worldToken,result.playerToken,
                result.generation,result.tick,
                true,true,true,true,true),
              "R762 source-backed GUI admission denied");
        for(int frame=0;frame<64;frame++){
            check(guiLease.begin(f.world,f.player,
                    result.worldToken,result.playerToken,
                    result.generation,result.tick,true,true,true),
                  "R762 source RenderWorldLast lease missing "+frame);
            EspNativeReadOnlyPreview.ChestPlan nativePlan=
                nativePreview.chestPlan(result,0.25,1.0,2.0);
            check(nativePlan.draws.size()==2 &&
                  nativePlan.worldToken==result.worldToken &&
                  nativePlan.playerToken==result.playerToken &&
                  nativePlan.generation==result.generation &&
                  nativePlan.tick==result.tick,
                  "R762 C++ Chest draw-plan lost exact native source");
            check(guiLease.finish(f.world,f.player,
                    nativePlan.worldToken,nativePlan.playerToken,
                    nativePlan.generation,nativePlan.tick,
                    true,true,true,
                    nativePlan.draws.size()==2,true),
                  "R762 real JNI plan not acknowledged as bounded draw");
        }
        check(guiLease.completed() && guiLease.closed() &&
              guiLease.frames()==64 &&
              !guiLease.begin(f.world,f.player,
                  result.worldToken,result.playerToken,
                  result.generation,result.tick,true,true,true),
              "R762 JNI GUI could rearm after sixty-four frames");
        System.out.println(
            "R762_REAL_CPP_JNI_CHEST_GUI_64_PLAN_GATE_PASS "+
            "nativeController=R297 rows=2 originalGui=UNVERIFIED "+
            "glSubmission=NOT_EXECUTED");
        EspNativeReadOnlyPreview.EntityPlan entities=
            nativePreview.entityPlan(result,0.25,0.5,1.0,0.5);
        check(entities.items.size()==1&&entities.players.size()==1&&
              entities.worldToken==result.worldToken&&
              entities.tick==result.tick,
              "R304 source native Item and Player render rows");
        check(entities.items.get(0).itemId==264&&
              entities.items.get(0).quantity==3&&
              Math.abs(entities.items.get(0).x-0.75)<0.00001 &&
              Math.abs(entities.items.get(0).y+0.5)<0.00001 &&
              Math.abs(entities.items.get(0).z+1.0)<0.00001,
              "R304 native item coordinates and source count");
        check(Math.abs(entities.players.get(0).x-1.75)<0.00001&&
              Math.abs(entities.players.get(0).health-(12f/22f))<0.00001&&
              Math.abs(entities.players.get(0).absorption-0.2f)<0.00001&&
              entities.players.get(0).hurtTime==1,
              "R304 native player health, absorption and hurt");
        refuseArgument(new Runnable(){public void run(){
            nativePreview.entityPlan(result,0,0,0,-0.1);
        }},"R304 negative partialTicks");
        refuseArgument(new Runnable(){public void run(){
            nativePreview.entityPlan(result,0,0,0,Double.NaN);
        }},"R304 NaN partialTicks");
        refuse(new Runnable(){public void run(){nativePreview.observe(one,10,10,10);}},
               "replay denied");
        f.drops.add(new EspWorldSnapshotSampler.Drop(at(1.1,0,0),at(1.1,0,0),
            264,4,false,true,true));
        f.players.add(new EspWorldSnapshotSampler.Player(
            UUID.fromString("00000000-0000-0000-0000-000000000003"),
            at(4,0,0),at(4,0,0),false,false,20,20,0,0));
        EspWorldSnapshotSampler.Receipt updated=javaSampler.observe(f,11);
        EspNativeReadOnlyPreview.Result updatedNative=
            nativePreview.observe(updated,10,10,10);
        EspNativeReadOnlyPreview.EntityPlan merged=
            nativePreview.entityPlan(updatedNative,0,0,0,1);
        check(merged.items.size()==2&&merged.items.get(0).quantity==7&&
              merged.items.get(1).quantity==0,
              "R304 source list-order count merge, zeroed contributing row");
        check(merged.players.size()==2&&
              Math.abs(merged.players.get(0).x-4)<0.000001&&
              Math.abs(merged.players.get(1).x-2)<0.000001,
              "R304 farthest-first native PlayerESP source ordering");
        refuse(new Runnable(){public void run(){
            nativePreview.entityPlan(result,0,0,0,1);
        }},"R304 stale tick entity plan");
        f.world=new Object();
        EspWorldSnapshotSampler.Receipt newWorld=javaSampler.observe(f,0);
        EspNativeReadOnlyPreview.Result next=nativePreview.observe(newWorld,10,10,10);
        refuse(new Runnable(){public void run(){
            nativePreview.chestPlan(result,0,0,0);
        }},"R303 old world draw refused");
        refuse(new Runnable(){public void run(){
            nativePreview.entityPlan(updatedNative,0,0,0,1);
        }},"R304 old world entity plan refused");
        refuseArgument(new Runnable(){public void run(){
            nativePreview.chestPlan(next,Double.NaN,0,0);
        }},"R303 nonfinite camera");
        check(next.generation>result.generation&&next.worldToken!=result.worldToken,
              "native world swap");
        final boolean[] offThread={false};
        Thread stranger=new Thread(new Runnable(){
            public void run(){
                try{nativePreview.observe(newWorld,10,10,10);}
                catch(IllegalStateException expected){offThread[0]=true;}
            }
        });
        stranger.start();stranger.join();
        check(offThread[0],"native session thread");
        final boolean[] drawForeign={false};
        Thread drawStranger=new Thread(new Runnable(){
            public void run(){
                try{nativePreview.chestPlan(next,0,0,0);}
                catch(IllegalStateException expected){drawForeign[0]=true;}
            }
        });
        drawStranger.start();drawStranger.join();
        check(drawForeign[0],"R303 draw owner thread");
        final boolean[] entityForeign={false};
        Thread entityStranger=new Thread(new Runnable(){
            public void run(){
                try{nativePreview.entityPlan(next,0,0,0,0.5);}
                catch(IllegalStateException expected){entityForeign[0]=true;}
            }
        });
        entityStranger.start();entityStranger.join();
        check(entityForeign[0],"R304 entity plan owner thread");
        nativePreview.close();javaSampler.close();

        // R305: intentionally separate event 0, 18 and world/screen phase
        // admissions against the actual native C++ R297-R299 controllers.
        final Fixture sourceFixture=new Fixture();
        final EspWorldSnapshotSampler phasedSampler=new EspWorldSnapshotSampler();
        final EspNativeReadOnlyPreview phased=new EspNativeReadOnlyPreview(true);
        final EspWorldSnapshotSampler.Receipt tick0=phasedSampler.observe(sourceFixture,10);
        final EspNativeReadOnlyPreview.Result staged=phased.observe(tick0,10,10,10);
        check(staged.chestRows==-1&&staged.itemRows==-1&&staged.playerRows==-1,
              "R305 native staging does NOT run any controller");
        refuse(new Runnable(){public void run(){
            phased.sourceEvent(staged,18);
        }},"R305 event18-before-event0 rejected");
        refuse(new Runnable(){public void run(){
            phased.chestPlan(staged,0,0,0);
        }},"R305 plan denied before collection");
        final EspNativeReadOnlyPreview.Result chest=phased.sourceEvent(staged,0);
        check(chest.chestRows==2&&chest.itemRows==-1&&chest.playerRows==-1,
              "R305 real Chest event0 only");
        refuse(new Runnable(){public void run(){
            phased.sourceEvent(chest,0);
        }},"R305 duplicate event0 rejected");
        final EspNativeReadOnlyPreview.Result collected=phased.sourceEvent(chest,18);
        check(collected.chestRows==2&&collected.itemRows==1&&
              collected.playerRows==1,"R305 Item/Player event18");
        refuse(new Runnable(){public void run(){
            phased.entityPlan(collected,0,0,0,.5);
        }},"R305 render requires world event6");
        refuse(new Runnable(){public void run(){
            phased.sourceEvent(collected,7);
        }},"R305 event7-before-event6 rejected");
        final EspNativeReadOnlyPreview.Result world6=phased.sourceEvent(collected,6);
        check(phased.chestPlan(world6,0,0,0).draws.size()==2 &&
              phased.entityPlan(world6,0,0,0,.5).players.size()==1,
              "R305 real C++ rows readable after event6");
        refuse(new Runnable(){public void run(){
            phased.playerScreenPlan(world6,0,0,0,1);
        }},"R306 native screen query rejected before event7");
        final EspNativeReadOnlyPreview.Result screen7=phased.sourceEvent(world6,7);
        final EspNativeReadOnlyPreview.ScreenPlan screenRows=
            phased.playerScreenPlan(screen7,0,0,0,1);
        check(screenRows.players.size()==1&&
              Math.abs(screenRows.players.get(0).x-2)<0.000001 &&
              Math.abs(screenRows.players.get(0).health-(12f/22f))<0.00001,
              "R306 source-ordered native event7 screen rows/health");
        final double[] identity={1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1};
        final double[] scale={.2,0,0,0,0,.2,0,0,0,0,.2,0,0,0,0,1};
        final PlayerEspScreenProjection.Frame scene=
            new PlayerEspScreenProjection.Frame(
                screen7.worldToken,screen7.playerToken,
                screen7.generation,screen7.tick,
                identity,scale,new int[]{0,0,200,200},100,100);
        final java.util.List<PlayerEspScreenProjection.Rect> rects=
            scene.project(screenRows);
        check(rects.size()==1&&
              Math.abs(rects.get(0).left-67)<.00001&&
              Math.abs(rects.get(0).right-73)<.00001&&
              Math.abs(rects.get(0).top-32)<.00001&&
              Math.abs(rects.get(0).bottom-50)<.00001,
              "R306 exact column-major projection to scaled GUI rectangle");
        // R307: original eight corners recovered at RenderConstants
        // 1378976..1379168 are +/-.4, vertical 0..2.0, not R306's
        // diagnostic .3/1.8 dimensions. Original projected bounds remain
        // *unclamped* and are admitted by the two-corner rule.
        final java.util.List<PlayerEspScreenProjection.Rect> sourceRects=
            scene.projectSource(screenRows);
        check(sourceRects.size()==1&&
              Math.abs(sourceRects.get(0).left-66)<.0001&&
              Math.abs(sourceRects.get(0).right-74)<.0001&&
              Math.abs(sourceRects.get(0).top-30)<.0001&&
              Math.abs(sourceRects.get(0).bottom-50)<.0001,
              "R307 recovered source eight-corner projected bounds");
        check(PlayerEspScreenProjection.Frame.sourceVisibleBounds(
                -2f,-1f,90f,80f,100f,100f) &&
              !PlayerEspScreenProjection.Frame.sourceVisibleBounds(
                -10f,-10f,110f,110f,100f,100f) &&
              !PlayerEspScreenProjection.Frame.sourceVisibleBounds(
                110f,10f,140f,80f,100f,100f),
              "R307 original top-left OR bottom-right visibility differs from clipping");
        final java.util.List<PlayerEspScreenProjection.Segment> healthSegments=
            PlayerEspScreenProjection.sourceHealthSegments(sourceRects.get(0),1.25f);
        check(healthSegments.size()==3&&
              Math.abs(healthSegments.get(0).x-59.75)<.0001&&
              Math.abs(healthSegments.get(0).y1-30)<.0001&&
              Math.abs(healthSegments.get(0).y2-
                 (50f+(12f/22f)*(30f-50f)))<.0001&&
              healthSegments.get(0).red==0f&&
              healthSegments.get(1).red==1f&&
              Math.abs(healthSegments.get(1).green-.67f)<.00001&&
              Math.abs(healthSegments.get(1).y2-
                (healthSegments.get(0).y2+
                 .2f*(50f-(float)healthSegments.get(0).y2)))<.0001&&
              Math.abs(healthSegments.get(2).red-(1f-12f/22f))<.00001&&
              Math.abs(healthSegments.get(2).green-(12f/22f))<.00001,
              "R307 source black/absorption/health 3-stage bar");
        check(Math.abs(PlayerEspScreenProjection.sourceHurtMix(5,.5f)-.45f)<.00001&&
              PlayerEspScreenProjection.sourceHurtMix(20,0f)==1f&&
              PlayerEspScreenProjection.sourceHurtMix(0,.5f)==0f,
              "R307 source min(10,hurt-partial)*0.1 hurt transition");
        refuseArgument(new Runnable(){public void run(){
            PlayerEspScreenProjection.sourceHealthSegments(sourceRects.get(0),
                                                             Float.NaN);
        }},"R307 source geometry rejects nonfinite line width");

        final PlayerEspScreenProjection.Frame outside=
            new PlayerEspScreenProjection.Frame(
                screen7.worldToken,screen7.playerToken,
                screen7.generation,screen7.tick,
                identity,identity,new int[]{0,0,200,200},100,100);
        check(outside.project(screenRows).isEmpty(),
              "R306 outside viewport geometry conservatively skipped");
        final PlayerEspScreenProjection.Frame wrongWorld=
            new PlayerEspScreenProjection.Frame(
                screen7.worldToken+100,screen7.playerToken,
                screen7.generation,screen7.tick,
                identity,scale,new int[]{0,0,200,200},100,100);
        refuse(new Runnable(){public void run(){
            wrongWorld.project(screenRows);
        }},"R306 stale/foreign world projection denied");
        refuse(new Runnable(){public void run(){
            wrongWorld.projectSource(screenRows);
        }},"R307 source projection also denies foreign world");
        refuseArgument(new Runnable(){public void run(){
            phased.playerScreenPlan(screen7,0,0,0,Double.NaN);
        }},"R306 invalid partial frame denied");
        final double[] nanMatrix=identity.clone();
        nanMatrix[0]=Double.NaN;
        refuseArgument(new Runnable(){public void run(){
            new PlayerEspScreenProjection.Frame(
                screen7.worldToken,screen7.playerToken,
                screen7.generation,screen7.tick,
                nanMatrix,scale,new int[]{0,0,200,200},100,100);
        }},"R306 nonfinite matrix denied");
        final EspNativeReadOnlyPreview.Result another6=phased.sourceEvent(screen7,6);
        check(another6.itemRows==1,"R305 repeat render per physics tick");
        sourceFixture.drops.add(new EspWorldSnapshotSampler.Drop(
            at(1.1,0,0),at(1.1,0,0),264,4,false,true,true));
        final EspNativeReadOnlyPreview.Result nextStage=phased.observe(
            phasedSampler.observe(sourceFixture,11),10,10,10);
        refuse(new Runnable(){public void run(){
            phased.sourceEvent(nextStage,6);
        }},"R305 prior tick cannot authorize new render");
        refuseArgument(new Runnable(){public void run(){
            phased.playerScreenPlan(screen7,0,0,0,1);
        }},"R306 old tick screen rows denied");
        final EspNativeReadOnlyPreview.Result next0=phased.sourceEvent(nextStage,0);
        final EspNativeReadOnlyPreview.Result next18=phased.sourceEvent(next0,18);
        check(next18.itemRows==2,"R305 newly collected source rows");
        final EspNativeReadOnlyPreview.Result cleared=phased.sourceEvent(next18,26);
        check(cleared.chestRows==0&&cleared.itemRows==0&&cleared.playerRows==0,
              "R305 original event26 clears collected rows and policy");
        sourceFixture.world=new Object();
        final EspNativeReadOnlyPreview.Result swapStage=phased.observe(
            phasedSampler.observe(sourceFixture,0),10,10,10);
        refuse(new Runnable(){public void run(){
            phased.sourceEvent(next18,18);
        }},"R305 old world receipt revoked");
        final EspNativeReadOnlyPreview.Result swap0=phased.sourceEvent(swapStage,0);
        final EspNativeReadOnlyPreview.Result swap18=phased.sourceEvent(swap0,18);
        check(swap18.generation>next18.generation &&
              swap18.chestRows==2&&swap18.itemRows==2,
              "R305 new world generation collection");
        final boolean[] phaseForeign={false};
        Thread phaser=new Thread(new Runnable(){public void run(){
            try {phased.sourceEvent(swap18,6);}
            catch(IllegalStateException expected){phaseForeign[0]=true;}
        }});
        phaser.start();phaser.join();
        check(phaseForeign[0],"R305 source phase remains owner-thread bound");
        phased.close();phasedSampler.close();

        // R308: explicit source-provenance style staging before event0, no
        // default relationship/target inference. Actual C++ R299 filtering,
        // source farthest-first sorting and color override must survive JNI.
        final Fixture colorFixture=new Fixture();
        final UUID friendly1=UUID.fromString("00000000-0000-0000-0000-000000000003");
        final UUID friendly4=UUID.fromString("00000000-0000-0000-0000-000000000004");
        final UUID hidden2=UUID.fromString("00000000-0000-0000-0000-000000000005");
        colorFixture.players.add(new EspWorldSnapshotSampler.Player(
            friendly1,at(4,0,0),at(4,0,0),false,false,15,20,0,0));
        colorFixture.players.add(new EspWorldSnapshotSampler.Player(
            friendly4,at(6,0,0),at(6,0,0),false,false,18,20,0,0));
        colorFixture.players.add(new EspWorldSnapshotSampler.Player(
            hidden2,at(8,0,0),at(8,0,0),false,false,18,20,0,0));
        final EspWorldSnapshotSampler colorSampler=new EspWorldSnapshotSampler();
        final EspNativeReadOnlyPreview colorNative=new EspNativeReadOnlyPreview(true);
        final EspWorldSnapshotSampler.Receipt colorTick0=
            colorSampler.observe(colorFixture,50);
        final EspNativeReadOnlyPreview.Result colorStage=
            colorNative.observe(colorTick0,15,15,20);
        final java.util.List<EspNativeReadOnlyPreview.SourcePlayerStyle> facts=
            java.util.Arrays.asList(
                new EspNativeReadOnlyPreview.SourcePlayerStyle(
                    OWNER,0,false,1f,1f,1f),
                new EspNativeReadOnlyPreview.SourcePlayerStyle(
                    OTHER,0,true,.2f,.4f,.6f),
                new EspNativeReadOnlyPreview.SourcePlayerStyle(
                    friendly1,1,false,.7f,.1f,.1f),
                new EspNativeReadOnlyPreview.SourcePlayerStyle(
                    friendly4,4,false,.8f,.2f,.1f),
                new EspNativeReadOnlyPreview.SourcePlayerStyle(
                    hidden2,2,false,.9f,.3f,.2f));
        final float[] yellow={1f,1f,0f};
        final float[] green={0f,1f,0f};
        final float[] red={1f,0f,0f};
        final EspNativeReadOnlyPreview.SourceStyleSettings manual=
            new EspNativeReadOnlyPreview.SourceStyleSettings(
                1,false,true,false,true,false,true,2f,
                yellow,green,red);
        refuseArgument(new Runnable(){public void run(){
            new EspNativeReadOnlyPreview.SourceStyleSettings(
                0,false,false,true,true,true,false,5f,
                yellow,green,red);
        }},"R308 recovered 1..4 line-width bound");
        refuseArgument(new Runnable(){public void run(){
            colorNative.stageScreenStyle(colorStage,colorTick0,manual,
                java.util.Arrays.asList(facts.get(1),facts.get(0),
                    facts.get(2),facts.get(3),facts.get(4)));
        }},"R308 source UUID encounter ordering enforced");
        colorNative.stageScreenStyle(colorStage,colorTick0,manual,facts);
        refuse(new Runnable(){public void run(){
            colorNative.stageScreenStyle(colorStage,colorTick0,manual,facts);
        }},"R308 duplicate stage refused");
        final EspNativeReadOnlyPreview.Result color0=
            colorNative.sourceEvent(colorStage,0);
        final EspNativeReadOnlyPreview.Result color18=
            colorNative.sourceEvent(color0,18);
        check(color18.playerRows==3,
              "R308 original source relationship flag 2 excluded, 1/4 included");
        refuse(new Runnable(){public void run(){
            colorNative.screenStylePlan(color18,null);
        }},"R308 source style rows require event7 geometry receipt");
        final EspNativeReadOnlyPreview.Result color6=
            colorNative.sourceEvent(color18,6);
        refuse(new Runnable(){public void run(){
            colorNative.screenStylePlan(color6,
                colorNative.playerScreenPlan(color6,0,0,0,1));
        }},"R308 style cannot read before event7");
        final EspNativeReadOnlyPreview.Result color7=
            colorNative.sourceEvent(color6,7);
        final EspNativeReadOnlyPreview.ScreenPlan colorGeo=
            colorNative.playerScreenPlan(color7,0,0,0,1);
        final EspNativeReadOnlyPreview.SourceStylePlan colorStyle=
            colorNative.screenStylePlan(color7,colorGeo);
        check(colorGeo.players.size()==3&&colorStyle.rows.size()==3&&
              Math.abs(colorGeo.players.get(0).x-6)<.0001&&
              Math.abs(colorGeo.players.get(1).x-4)<.0001&&
              Math.abs(colorGeo.players.get(2).x-2)<.0001,
              "R308 actual native farthest-first source sort with style rows");
        check(colorStyle.lineWidth==2f&&!colorStyle.showBox&&
              colorStyle.showHealth&&!colorStyle.filled&&
              colorStyle.hurtEffect&&
              !colorStyle.rows.get(0).target&&
              colorStyle.rows.get(0).green==1f&&
              colorStyle.rows.get(1).green==1f&&
              colorStyle.rows.get(2).target&&
              colorStyle.rows.get(2).red==1f&&
              colorStyle.rows.get(2).green==1f&&
              colorStyle.rows.get(2).blue==0f,
              "R308 native first-party target override/manual friendly RGB");
        check(!PlayerEspScreenProjection.sourceDrawBox(
                colorStyle.showBox,colorStyle.rows.get(0).target)&&
              PlayerEspScreenProjection.sourceDrawBox(
                colorStyle.showBox,colorStyle.rows.get(2).target),
              "R308 original showBox OR row.target semantics");
        // R309: x=6 is outside the synthetic camera, while x=4 and x=2
        // survive in the original order. Styles must not shift to row zero.
        final double[] r309Identity={1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1};
        final double[] r309Scale={.25,0,0,0,0,.25,0,0,0,0,1,0,0,0,0,1};
        final PlayerEspScreenProjection.Frame r309Frame=
            new PlayerEspScreenProjection.Frame(colorGeo.worldToken,
                colorGeo.playerToken,colorGeo.generation,colorGeo.tick,
                r309Identity,r309Scale,new int[]{0,0,800,600},800,600);
        final java.util.List<PlayerEspScreenProjection.StyledRect> paired=
            r309Frame.projectStyledSource(colorGeo,colorStyle);
        check(paired.size()==2&&paired.get(0).style==colorStyle.rows.get(1)&&
              paired.get(1).style==colorStyle.rows.get(2)&&
              paired.get(1).style.target&&!paired.get(0).style.target,
              "R309 clipped source row must not shift style provenance");
        final float[] hurtMix=PlayerEspScreenProjection.sourceDrawColor(
            .2f,.4f,.6f,5,.5f,true);
        check(Math.abs(hurtMix[0]-.56f)<.00001&&
              Math.abs(hurtMix[1]-.22f)<.00001&&
              Math.abs(hurtMix[2]-.33f)<.00001,
              "R308 source blend(base,red,min(10,hurt-partial)*.1)");

        colorFixture.drops.add(new EspWorldSnapshotSampler.Drop(
            at(2,0,0),at(2,0,0),264,1,false,true,true));
        final EspWorldSnapshotSampler.Receipt colorTick1=
            colorSampler.observe(colorFixture,51);
        final EspNativeReadOnlyPreview.Result colorStage1=
            colorNative.observe(colorTick1,15,15,20);
        refuse(new Runnable(){public void run(){
            colorNative.screenStylePlan(color7,colorGeo);
        }},"R308 old tick style read rejected");
        final EspNativeReadOnlyPreview.SourceStyleSettings automatic=
            new EspNativeReadOnlyPreview.SourceStyleSettings(
                0,true,false,false,false,true,false,1f,
                yellow,green,red);
        colorNative.stageScreenStyle(colorStage1,colorTick1,automatic,facts);
        final EspNativeReadOnlyPreview.Result a0=
            colorNative.sourceEvent(colorStage1,0);
        final EspNativeReadOnlyPreview.Result a18=
            colorNative.sourceEvent(a0,18);
        check(a18.playerRows==1,"R308 original hide-friendlies mask 7");
        final EspNativeReadOnlyPreview.Result a6=colorNative.sourceEvent(a18,6);
        final EspNativeReadOnlyPreview.Result a7=colorNative.sourceEvent(a6,7);
        final EspNativeReadOnlyPreview.ScreenPlan automaticGeo=
            colorNative.playerScreenPlan(a7,0,0,0,1);
        final EspNativeReadOnlyPreview.SourceStylePlan automaticStyle=
            colorNative.screenStylePlan(a7,automaticGeo);
        check(automaticStyle.rows.size()==1&&
              !automaticStyle.rows.get(0).target&&
              Math.abs(automaticStyle.rows.get(0).red-.2f)<.000001&&
              Math.abs(automaticStyle.rows.get(0).green-.4f)<.000001&&
              Math.abs(automaticStyle.rows.get(0).blue-.6f)<.000001&&
              !automaticStyle.showBox&&!automaticStyle.showHealth,
              "R308 original automatic name RGB and draw gates");
        refuse(new Runnable(){public void run(){
            r309Frame.projectStyledSource(colorGeo,automaticStyle);
        }},"R309 stale style plan must not pair with previous frame");
        final boolean[] wrongThreadStyle={false};
        Thread wrongStyle=new Thread(new Runnable(){public void run(){
            try{colorNative.screenStylePlan(a7,automaticGeo);}
            catch(IllegalStateException expected){wrongThreadStyle[0]=true;}
        }});
        wrongStyle.start();wrongStyle.join();
        check(wrongThreadStyle[0],"R308 owner thread style read denied");
        final EspNativeReadOnlyPreview.Result a26=colorNative.sourceEvent(a7,26);
        check(a26.chestRows==0&&a26.itemRows==0&&a26.playerRows==0,
              "R1047 real R297-R299 native event26 clears all three rows");
        refuse(new Runnable(){public void run(){
            colorNative.screenStylePlan(a7,automaticGeo);
        }},"R308 unload style receipt revoked");
        // R1047: exact live first-party C++ JNI denial after event26,
        // beyond Java's lastSource null pointer. Re-enter on the same
        // native handle, with a different world and player generation.
        colorNative.assertRetiredScreenStyleBlocked(a7,automaticGeo);
        colorFixture.world=new Object();
        colorFixture.player=new Object();
        final EspWorldSnapshotSampler.Receipt rejoinSource=
            colorSampler.observe(colorFixture,0);
        final EspNativeReadOnlyPreview.Result rejoinStage=
            colorNative.observe(rejoinSource,15,15,20);
        check(rejoinStage.generation>a7.generation&&
              rejoinStage.worldToken!=a7.worldToken&&
              rejoinStage.playerToken!=a7.playerToken&&
              rejoinStage.chestRows==-1&&rejoinStage.playerRows==-1,
              "R1047 replaced native world must re-stage new generation");
        colorNative.stageScreenStyle(rejoinStage,rejoinSource,automatic,facts);
        final EspNativeReadOnlyPreview.Result rejoin0=
            colorNative.sourceEvent(rejoinStage,0);
        final EspNativeReadOnlyPreview.Result rejoin18=
            colorNative.sourceEvent(rejoin0,18);
        check(rejoin18.playerRows==1&&rejoin18.itemRows>0,
              "R1047 newly joined owner native first-party event18");
        final EspNativeReadOnlyPreview.Result rejoin6=
            colorNative.sourceEvent(rejoin18,6);
        final EspNativeReadOnlyPreview.Result rejoin7=
            colorNative.sourceEvent(rejoin6,7);
        final EspNativeReadOnlyPreview.ScreenPlan rejoinGeo=
            colorNative.playerScreenPlan(rejoin7,0,0,0,1);
        final EspNativeReadOnlyPreview.SourceStylePlan rejoinStyle=
            colorNative.screenStylePlan(rejoin7,rejoinGeo);
        check(rejoinGeo.players.size()==1&&rejoinStyle.rows.size()==1&&
              Math.abs(rejoinStyle.rows.get(0).red-.2f)<.000001&&
              Math.abs(rejoinStyle.rows.get(0).green-.4f)<.000001&&
              Math.abs(rejoinStyle.rows.get(0).blue-.6f)<.000001,
              "R1047 new owner must run actual C++ R308 style again");
        refuse(new Runnable(){public void run(){
            colorNative.screenStylePlan(a7,automaticGeo);
        }},"R1047 old session style cannot authorize new owner");
        refuse(new Runnable(){public void run(){
            colorNative.sourceEvent(a7,7);
        }},"R1047 old event7 cannot cross world generations");
        final EspNativeReadOnlyPreview.Result rejoin26=
            colorNative.sourceEvent(rejoin7,26);
        check(rejoin26.playerRows==0&&rejoin26.itemRows==0&&
              rejoin26.chestRows==0,
              "R1047 native event26 rejoin rows fully cleared");
        colorNative.assertRetiredScreenStyleBlocked(rejoin7,rejoinGeo);
        colorNative.close();

        // Same-process fresh native handle: previous Java and first-party
        // JNI session identities never authorize the new owner, even
        // when the game-world tokens remain identical and tick advances.
        final EspNativeReadOnlyPreview freshNative=
            new EspNativeReadOnlyPreview(true);
        final EspWorldSnapshotSampler.Receipt freshTick=
            colorSampler.observe(colorFixture,1);
        final EspNativeReadOnlyPreview.Result freshStage=
            freshNative.observe(freshTick,15,15,20);
        freshNative.stageScreenStyle(freshStage,freshTick,automatic,facts);
        final EspNativeReadOnlyPreview.Result fresh0=
            freshNative.sourceEvent(freshStage,0);
        final EspNativeReadOnlyPreview.Result fresh18=
            freshNative.sourceEvent(fresh0,18);
        final EspNativeReadOnlyPreview.Result fresh6=
            freshNative.sourceEvent(fresh18,6);
        final EspNativeReadOnlyPreview.Result fresh7=
            freshNative.sourceEvent(fresh6,7);
        final EspNativeReadOnlyPreview.ScreenPlan freshGeo=
            freshNative.playerScreenPlan(fresh7,0,0,0,1);
        check(freshNative.screenStylePlan(fresh7,freshGeo).rows.size()==1,
              "R1047 fresh C++ session must yield one R308 style");
        freshNative.assertForeignStyleRejected(rejoin7,fresh7);
        freshNative.assertForeignStyleRejected(a7,fresh7);
        refuse(new Runnable(){public void run(){
            freshNative.screenStylePlan(rejoin7,rejoinGeo);
        }},"R1047 previous C++ session receipt cannot read new one");
        refuse(new Runnable(){public void run(){
            freshNative.assertForeignStyleRejected(fresh7,fresh7);
        }},"R1047 current JNI owner cannot be misclassified as foreign");
        final EspNativeReadOnlyPreview.Result fresh26=
            freshNative.sourceEvent(fresh7,26);
        check(fresh26.chestRows==0&&fresh26.itemRows==0&&
              fresh26.playerRows==0,"R1047 fresh native handle world unload");
        freshNative.assertRetiredScreenStyleBlocked(fresh7,freshGeo);
        freshNative.close();colorSampler.close();
        System.out.println("R1047_REAL_NATIVE_R308_STYLE_WORLD_REJOIN_AND_FRESH_SESSION_PASS");
        System.out.println("R309_OFFLINE_CLIPPED_STYLE_PROVENANCE_PASS");
        System.out.println("R308_REAL_NATIVE_PLAYER_SOURCE_STYLE_FILTER_SORT_COLOR_PASS");
        System.out.println("R307_RECOVERED_PLAYER_ESP_SOURCE_GEOMETRY_HEALTH_PASS");
        System.out.println("R306_JAVA8_REAL_NATIVE_EVENT7_SCREEN_PROJECTION_PASS");
        System.out.println("R305_JAVA8_REAL_NATIVE_ESP_PHASE_0_18_6_7_26_PASS");
        System.out.println("R301_JAVA8_REAL_NATIVE_THREE_ESP_CONTROLLERS_PASS");
    }
}
