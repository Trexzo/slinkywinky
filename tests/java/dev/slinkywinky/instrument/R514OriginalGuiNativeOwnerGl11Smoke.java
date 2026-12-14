package dev.slinkywinky.instrument;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/** R514 Java 8 source-shaped original GUI/native-owner-to-GL11 fixture.
 * Injected native/paint backends: NOT a live original Minecraft test. */
public final class R514OriginalGuiNativeOwnerGl11Smoke {
    private static void check(boolean yes,String why) {
        if(!yes)throw new AssertionError("R514 "+why);
    }
    private static final class FakeReader
            implements OriginalVanillaGuiWglFrameEvidence.SnapshotReader {
        long context=11L;
        int reads;
        @Override public long[] read() {
            ++reads;
            return new long[]{context,22L,0L,0L,1280L,720L};
        }
    }
    private static final class FakeSource
            implements OriginalVanillaGuiNativeOwnerProbe.Source {
        int calls;
        @Override public ObservedState.Frame sample() {
            ++calls;
            return new ObservedState.Frame(
                1000L+50L*calls,2L,3,new double[6],new float[2],
                true,false,false,0);
        }
    }
    private static final class FakeBackend
            implements OriginalVanillaGuiNativeOwnerProbe.NativeBackend {
        int opened,observed,reads,closed;
        boolean forgedSelection;
        @Override public long open() {
            ++opened;
            return 514L;
        }
        @Override public int observe(long h,ObservedState.Frame f) {
            check(h==514L && f.generation==2L,
                  "fake native owner did not receive source frame");
            ++observed;
            return 1;
        }
        @Override public long[] read(long h) {
            check(h==514L,"unexpected native handle");
            ++reads;
            return new long[]{observed,2,1,1,0,
                forgedSelection?1:0,0,1};
        }
        @Override public boolean close(long h) {
            check(h==514L,"wrong native handle on close");
            ++closed;
            return true;
        }
    }
    private static final class FakePainter
            implements OriginalVanillaGuiWglFrameEvidence.NativeOwnerPainter {
        final OriginalVanillaGuiNativeOwnerProbe source;
        int draws;
        boolean forged,stale,missing;
        FakePainter(OriginalVanillaGuiNativeOwnerProbe source) {
            this.source=source;
        }
        @Override public boolean paint(long gl,long dc,int w,int h) {
            throw new AssertionError("R514 scalar GL11 bypass");
        }
        @Override public int[] paintRows(long gl,long dc,int w,int h) {
            throw new AssertionError("R514 v1 GL11 bypass");
        }
        @Override public int[] paintToggles(long gl,long dc,int w,int h) {
            throw new AssertionError("R514 v2 GL11 bypass");
        }
        @Override public long[] currentNativeOwner() {
            return source.ownerSnapshot();
        }
        @Override public long[] paintNativeOwner(long gl,long dc,int w,int h) {
            check(gl==11L && dc==22L && w==1280 && h==720,
                  "JNI GL11 context differs from source snapshot");
            check(source.nativeHandleForReadOnlyPaint()==514L,
                  "paint used an unadmitted native observation handle");
            ++draws;
            if(missing)return null;
            final long[] v=new long[93];
            v[0]=3;v[1]=2;v[2]=0;v[3]=1280;v[4]=720;
            v[5]=0;v[6]=200;v[7]=110;v[8]=400;v[9]=170;
            v[10]=1;v[11]=600;v[12]=110;v[13]=800;v[14]=170;
            // A real native Sprint owner source is separate from the
            // R512 preview-only GL11 switch. Origin cannot become 2.
            v[45]=210;v[46]=115;v[47]=260;v[48]=150;v[49]=1;
            final long[] o=source.ownerSnapshot();
            check(o!=null && o.length==8,"no native owner state");
            System.arraycopy(o,0,v,85,8);
            if(forged)v[90]=1;  // Falsified selected Sprint bit.
            if(stale)v[85]=o[0]-1; // Replayed owner source epoch.
            return v;
        }
    }

    private static void draw(Method m,Object screen)throws Exception {
        m.invoke(screen,Integer.valueOf(50),Integer.valueOf(60),
                 Float.valueOf(.5f));
    }
    private static void click(Method m,Method n,Object screen,int x,int y)
            throws Exception {
        m.invoke(screen,Integer.valueOf(x),Integer.valueOf(y),0);
        n.invoke(screen,Integer.valueOf(x+1),Integer.valueOf(y+1),0);
    }
    public static void main(String[] args)throws Exception {
        final String mode=args.length==0?"ok":
            (args.length==1?args[0]:"unknown");
        check(mode.equals("ok") || mode.equals("forged") ||
              mode.equals("stale") || mode.equals("missing") ||
              mode.equals("context") || mode.equals("selected") ||
              mode.equals("supervisor") || mode.equals("foreignTick") ||
              mode.equals("closeRetry") || mode.equals("successor"),
              "unknown fixture scenario");
        final FakeSource source=new FakeSource();
        final FakeBackend nativeBackend=new FakeBackend();
        final OriginalVanillaGuiNativeOwnerProbe owner=
            OriginalVanillaGuiNativeOwnerProbe.fixture(
                source,nativeBackend);
        final FakeReader nativeWgl=new FakeReader();
        final FakePainter painter=new FakePainter(owner);
        R469OriginalNoHurtCamPortSmoke.Fixture f=
            new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true,true);
        final Class<?> axu=Class.forName("axu",true,f.loader);
        final Class<?> gui=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(axu,f.gameClass);
        OriginalVanillaGuiMountedTrial.fixtureBegin(
            f.gameClass,gui,nativeWgl,painter,owner);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        check(OriginalVanillaGuiMountedTrial.fixtureOpened() &&
              owner.acceptedTicks()==1 && nativeBackend.opened==1 &&
              owner.ownerSnapshot()!=null,"actual source owner not opened");
        final Object screen=f.gui.get(f.game);
        final Method draw=gui.getMethod("a",int.class,int.class,float.class);
        final Method down=gui.getMethod("a",int.class,int.class,int.class);
        final Method up=gui.getMethod("b",int.class,int.class,int.class);
        final OriginalVanillaScreenOwnerPort port=
            OriginalVanillaGuiMountedTrial.fixtureOwner();
        if(mode.equals("closeRetry") || mode.equals("successor")) {
            if(mode.equals("closeRetry")) {
                // R489 no-op vanilla displayGuiScreen(null): keep both
                // source hook and native owner available for later close.
                f.gameClass.getField("r489BlockClose").setBoolean(f.game,true);
            }
            // The original axu base is abstract: use the existing
            // concrete r486 extends axu sibling as a vanilla successor.
            final Object successor=mode.equals("successor") ?
                f.loader.loadClass("r486").newInstance():null;
            check(successor==null ||
                  (axu.isInstance(successor) &&
                   successor.getClass()!=gui &&
                   successor.getClass()!=screen.getClass()),
                  "successor fixture is not a separate concrete screen");
            if(successor!=null)f.gui.set(f.game,successor);
            OriginalVanillaGuiMountedTrial.requestOwnerStop();
            OriginalVanillaGuiMountedTrial.onOriginalTick();
            if(mode.equals("closeRetry")) {
                check(!OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                      OriginalVanillaGuiMountedTrial.fixtureRefused() &&
                      f.gui.get(f.game)==screen &&
                      owner.acceptedTicks()==1 &&
                      nativeBackend.closed==0 &&
                      !port.retired() && port.ownsScreen() &&
                      owner.ownerSnapshot()!=null,
                      "vanilla no-op close prematurely retired owner JNI");
                f.gameClass.getField("r489BlockClose")
                    .setBoolean(f.game,false);
                OriginalVanillaGuiMountedTrial.onOriginalTick();
            }
            check(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                  OriginalVanillaGuiMountedTrial.fixtureNativeOwnerClosed() &&
                  (successor==null ? f.gui.get(f.game)!=screen :
                      f.gui.get(f.game)==successor) &&
                  port.retired() && !port.actionSourceValid() &&
                  nativeBackend.opened==1 && nativeBackend.closed==1 &&
                  owner.acceptedTicks()==1 &&
                  OriginalVanillaGuiEventBridge.snapshot()==null,
                  "screen retry/successor did not retire JNI and GUI");
            OriginalVanillaGuiMountedTrial.onOriginalTick();
            check(nativeBackend.closed==1 && owner.acceptedTicks()==1,
                  "screen teardown replayed native close or source tick");
            System.out.println("R514_ORIGINAL_GL11_GENUINE_NATIVE_SPRINT_OWNER_PASS "+
                "mode="+mode+" screenRetired=1 nativeClosed=1 "+
                "noFurtherGameActions=1 noRealMinecraft=1");
            return;
        }
        if(mode.equals("supervisor") || mode.equals("foreignTick")) {
            final AtomicBoolean requested=new AtomicBoolean(false);
            Thread wrongOwner=new Thread(new Runnable() {
                @Override public void run() {
                    if(mode.equals("supervisor"))
                        OriginalVanillaGuiMountedTrial.requestOwnerStop();
                    else OriginalVanillaGuiMountedTrial.onOriginalTick();
                    requested.set(true);
                }
            },"r514-foreign-gui-stop");
            wrongOwner.start();wrongOwner.join(3000L);
            check(!wrongOwner.isAlive() && requested.get() &&
                  !OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                  f.gui.get(f.game)==screen && nativeBackend.closed==0 &&
                  owner.acceptedTicks()==1,
                  "foreign/supervisor thread performed game-owner cleanup");
            // Only the admitted real source tick can retire both owners.
            OriginalVanillaGuiMountedTrial.onOriginalTick();
            check(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                  OriginalVanillaGuiMountedTrial.fixtureNativeOwnerClosed() &&
                  OriginalVanillaGuiMountedTrial.fixtureRefused()==
                      mode.equals("foreignTick") &&
                  f.gui.get(f.game)!=screen &&
                  nativeBackend.opened==1 && nativeBackend.closed==1 &&
                  owner.ownerSnapshot()==null &&
                  OriginalVanillaGuiEventBridge.snapshot()==null,
                  "source-owner deferred close failed or resurrected GUI");
            OriginalVanillaGuiMountedTrial.onOriginalTick();
            check(nativeBackend.closed==1 && owner.acceptedTicks()==1,
                  "retired native owner accepted a late source callback");
            System.out.println("R514_ORIGINAL_GL11_GENUINE_NATIVE_SPRINT_OWNER_PASS "+
                "mode="+mode+" ownerClose=1 foreignClose=0 "+
                "nativeTickAfterStop=0 noRealMinecraft=1");
            return;
        }
        final AtomicBoolean foreign=new AtomicBoolean();
        Thread wrong=new Thread(new Runnable() {
            @Override public void run() {
                try {draw(draw,screen);foreign.set(true);}
                catch(Exception ignored){foreign.set(false);}
            }
        },"r514-foreign-game-gl11");
        wrong.start();wrong.join(3000L);
        check(!wrong.isAlive() && foreign.get() &&
              nativeWgl.reads==0 && painter.draws==0,
              "foreign renderer called original native owner paint");

        draw(draw,screen);
        final long[] painted=OriginalVanillaGuiWglFrameEvidence
            .paintedNativeOwnerSnapshot(port,screen);
        check(painted!=null && painted.length==8 &&
              painted[0]==1 && painted[1]==2 &&
              painted[5]==0 && painted[6]==0 &&
              painted[7]==1 && painter.draws==1,
              "no read-only native owner bound to actual GL11 frame");
        painted[5]=1;
        check(OriginalVanillaGuiWglFrameEvidence
              .paintedNativeOwnerSnapshot(port,screen)[5]==0,
              "caller modified native-painted owner receipt");

        click(down,up,screen,150,80);
        if(mode.equals("selected"))nativeBackend.forgedSelection=true;
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        if(mode.equals("selected")) {
            check(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                  owner.refused() && nativeBackend.closed==1,
                  "source selection forgery did not close the native owner");
        } else {
            check(OriginalVanillaGuiMountedTrial.fixturePreviewSwitchHits()==1 &&
                  OriginalVanillaGuiMountedTrial.fixtureLastPreviewSwitch()==0 &&
                  owner.acceptedTicks()==2,
                  "native-owner frame disrupted original preview input");
            if(mode.equals("forged"))painter.forged=true;
            if(mode.equals("stale"))painter.stale=true;
            if(mode.equals("missing"))painter.missing=true;
            if(mode.equals("context"))nativeWgl.context=33L;
            draw(draw,screen);
            final boolean poisoned=!mode.equals("ok");
            check(OriginalVanillaGuiWglFrameEvidence.fixturePoisoned(port)==
                      poisoned,
                  "native owner/GL11 changed but painted frame remained valid");
            if(poisoned) {
                check(OriginalVanillaGuiWglFrameEvidence
                      .paintedNativeOwnerSnapshot(port,screen)==null &&
                      OriginalVanillaGuiWglFrameEvidence
                          .fixturePaintedDraws(port)==1,
                      "invalid real-native-owner GL11 draw reused old state");
            } else {
                final long[] second=OriginalVanillaGuiWglFrameEvidence
                    .paintedNativeOwnerSnapshot(port,screen);
                check(second!=null && second[0]==2 &&
                      second[5]==0 && second[6]==0,
                      "new native owner epoch was not bound to new GL11 frame");
            }
            final Object successor=gui.newInstance();
            f.gui.set(f.game,successor);
            OriginalVanillaGuiMountedTrial.onOriginalTick();
            check(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                  f.gui.get(f.game)==successor &&
                  nativeBackend.closed==1 &&
                  OriginalVanillaGuiEventBridge.snapshot()==null,
                  "vanilla GUI successor or native owner cleanup failed");
        }
        // Native C++ source remains disabled, regardless of UI clicks.
        check(nativeBackend.opened==1 && nativeBackend.closed==1,
              "native owner session leaked");
        final long[] malformed=new long[93];
        malformed[0]=3;malformed[1]=1;malformed[2]=0;
        malformed[3]=1280;malformed[4]=720;
        malformed[5]=0;malformed[6]=200;malformed[7]=110;
        malformed[8]=400;malformed[9]=170;
        malformed[45]=210;malformed[46]=115;
        malformed[47]=260;malformed[48]=150;malformed[49]=2;
        long[] actual=new long[]{1,2,1,1,0,0,0,1};
        System.arraycopy(actual,0,malformed,85,8);
        check(!OriginalVanillaGuiWglFrameEvidence.validNativeOwnerPaint(
            malformed,1280,720,actual,actual),
            "preview switch claimed authoritative native module ownership");
        System.out.println("R514_ORIGINAL_GL11_GENUINE_NATIVE_SPRINT_OWNER_PASS "+
            "mode="+mode+" readOnly=1 nativeOwner=actual "+
            "paintedFrame=bound sourceSequence=checked "+
            "previewSwitchOrigin=1 moduleRequests=0 "+
            "gameActions=0 noRealMinecraft=1");
    }
}
