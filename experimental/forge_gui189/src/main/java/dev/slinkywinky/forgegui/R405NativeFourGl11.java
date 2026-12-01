package dev.slinkywinky.forgegui;

/**
 * R405: exclusively opted-in, Minecraft-1.8.9-title-screen GL11 module
 * overlay. The native DLL is a SEPARATE test-only binary, not the injector.
 * Every painted switch, paired click, and acknowledgement is checked against
 * an independently published four-module source-state epoch.
 *
 * The original 66-module runtime, event dispatcher, and game actions are
 * not authenticated by this source-shaped GUI proof.
 */
public final class R405NativeFourGl11 implements AutoCloseable {
    private static final String PROPERTY="slinkywinky.r405FourNativeGl11";
    private static final String[] NAMES=R213NativeSprintBridge.controlledNames();
    private static final int[] INDEX={21,22,25,27};
    private final Thread owner=Thread.currentThread();
    private boolean closed;
    private static native boolean nativeOpen();
    private static native boolean nativePaint(int width,int height);
    private static native boolean nativeFocus(String canonical,int width,int height);
    private static native int[] nativeSourcePoint(
        String canonical,int width,int height);
    private static native boolean nativeMouseDown(
        int width,int height,int x,int y,long ms);
    private static native long[] nativeMouseUp(
        int width,int height,int x,int y,long ms);
    private static native boolean nativeAck(
        long id,long observedSequence,int catalogIndex,
        boolean enabled,boolean active);
    private static native long[] nativeView();
    private static native boolean nativeMouseCancel();
    private static native boolean nativeClose();
    static {
        if(Boolean.getBoolean(PROPERTY))
            System.loadLibrary("slinkywinky_r405_four_gui_overlay");
    }
    private void checkOwner() {
        if(closed || Thread.currentThread()!=owner)
            throw new IllegalStateException("R405 unowned native GL11 menu");
    }
    private static String nameFor(int index) {
        for(int i=0;i<INDEX.length;i++)
            if(INDEX[i]==index)return NAMES[i];
        throw new IllegalStateException("R405 foreign source module index");
    }
    public static final class Request {
        public final long id,observedSequence,generation;
        public final boolean enable;
        public final String canonical;
        public final int catalogIndex;
        private Request(long[] parts) {
            if(parts==null || parts.length!=5 ||
               parts[0]<=0 || parts[1]<0 || parts[1]>1 ||
               parts[2]<=0 || parts[3]!=0 ||
               parts[4]<0 || parts[4]>66)
                throw new IllegalStateException("R405 malformed native click receipt");
            id=parts[0];enable=parts[1]==1;
            observedSequence=parts[2];generation=parts[3];
            catalogIndex=(int)parts[4];
            canonical=nameFor(catalogIndex);
        }
    }
    public static final class View {
        public final long sequence,frames;
        public final int requestedMask,tab;
        private View(long[] values) {
            if(values==null || values.length!=5 ||
               values[0]<=0 || values[1]<0 || values[1]>15 ||
               values[2]!=0 || values[3]<=0 ||
               values[4]<0 || values[4]>6)
                throw new IllegalStateException("R405 invalid native source state");
            sequence=values[0];requestedMask=(int)values[1];
            frames=values[3];tab=(int)values[4];
        }
        public boolean requested(String canonical) {
            for(int i=0;i<NAMES.length;i++)
                if(NAMES[i].equals(canonical))
                    return (requestedMask&(1<<i))!=0;
            throw new IllegalArgumentException("R405 unsupported module");
        }
    }
    public R405NativeFourGl11(R213NativeSprintBridge genuineOwner) {
        if(!Boolean.getBoolean(PROPERTY) || genuineOwner==null)
            throw new IllegalStateException("R405 isolated native GUI not admitted");
        for(R213NativeSprintBridge.Ack state:genuineOwner.expandedSnapshot())
            if(state.id!=0 || state.generation!=0 ||
               state.requested || state.active)
                throw new IllegalStateException("R405 native owner not initially OFF");
        if(!nativeOpen())
            throw new IllegalStateException("R405 native owner source open refused");
    }
    public boolean paint(int width,int height) {
        checkOwner();
        return nativePaint(width,height);
    }
    public void focus(String canonical,int width,int height) {
        checkOwner();
        if(nameFor(indexOf(canonical)).equals(canonical) &&
           nativeFocus(canonical,width,height))return;
        throw new IllegalStateException("R405 source focus refused: "+canonical);
    }
    private static int indexOf(String canonical) {
        for(int i=0;i<NAMES.length;i++)
            if(NAMES[i].equals(canonical))return INDEX[i];
        throw new IllegalArgumentException("R405 unknown native control");
    }
    public int[] fixturePoint(String canonical,int width,int height) {
        checkOwner();
        if(!Boolean.getBoolean("slinkywinky.r401FourNativeGuiAutoProof"))
            throw new IllegalStateException("R405 source fixture point disabled");
        int[] point=nativeSourcePoint(canonical,width,height);
        if(point==null || point.length!=2 || point[0]<0 || point[0]>=width ||
           point[1]<0 || point[1]>=height)
            throw new IllegalStateException("R405 native GL11 source point absent");
        return point;
    }
    public boolean mouseDown(int width,int height,int x,int y,long ms) {
        checkOwner();
        return nativeMouseDown(width,height,x,y,ms);
    }
    public Request mouseUp(int width,int height,int x,int y,long ms) {
        checkOwner();
        long[] parts=nativeMouseUp(width,height,x,y,ms);
        return parts==null?null:new Request(parts);
    }
    public void cancelMouse() {
        checkOwner();
        if(!nativeMouseCancel())
            throw new IllegalStateException("R405 native held mouse not canceled");
    }
    public void acknowledge(Request request,R213NativeSprintBridge.Ack realAck) {
        checkOwner();
        if(request==null || realAck==null ||
           request.id!=realAck.id ||
           !request.canonical.equals(realAck.module) ||
           request.enable!=realAck.requested ||
           realAck.active || realAck.generation!=0 ||
           !nativeAck(request.id,request.observedSequence,
               request.catalogIndex,realAck.requested,realAck.active))
            throw new IllegalStateException("R405 unowned native acknowledgement");
    }
    public View view(){checkOwner();return new View(nativeView());}
    @Override public void close() {
        checkOwner();
        if(!nativeClose())
            throw new IllegalStateException("R405 native GL11 owner close refused");
        closed=true;
    }
}
