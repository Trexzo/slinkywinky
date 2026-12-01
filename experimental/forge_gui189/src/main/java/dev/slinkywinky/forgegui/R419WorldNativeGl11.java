package dev.slinkywinky.forgegui;

import dev.slinkywinky.SprintObservationProbe;

/**
 * R419: TEMP-only, read-only GL11 world-state view of the same JNI manager
 * that received the R405 title-screen request and the R418 world requests.
 *
 * The display has no JNI mouse/keyboard/request interface. Minecraft's
 * own R418 GuiScreen sends controls separately to the authoritative module
 * manager. A renderer cannot mint an ACK or mutate Minecraft fields.
 *
 * This is a first-party isolated acceptance harness, not the original
 * standalone client's injected overlay or a recovered event dispatcher.
 */
public final class R419WorldNativeGl11 implements AutoCloseable {
    private static final String PROPERTY="slinkywinky.r419WorldNativeGl11";
    private static final String[] NAMES=
        SprintObservationProbe.expandedControlledModuleNames();
    private static final int ALL_BITS=(1<<4)-1;
    private static native boolean nativeOpenWorld(
        long sequence,long generation,int requestedMask,int activeMask);
    private static native boolean nativePaintWorld(int width,int height);
    private static native boolean nativePublishWorld(
        long sequence,long generation,int requestedMask,int activeMask);
    private static native long[] nativeWorldView();
    private static native boolean nativeCloseWorld();
    static {
        if(Boolean.getBoolean(PROPERTY))
            System.loadLibrary("slinkywinky_r405_four_gui_overlay");
    }
    private final Thread owner=Thread.currentThread();
    private final SprintObservationProbe nativeOwner;
    private final long generation;
    private long sequence;
    private boolean closed;

    private static final class State {
        final int requestedMask,activeMask;
        State(int requested,int active) {
            requestedMask=requested;activeMask=active;
        }
    }
    public static final class View {
        public final long sequence,generation,frames;
        public final int requestedMask,activeMask;
        private View(long[] values) {
            if(values==null || values.length!=5 ||
               values[0]<2L || values[1]<1L ||
               values[2]<0L || values[2]>ALL_BITS ||
               values[3]<0L || values[3]>ALL_BITS ||
               (values[3]&~values[2])!=0 ||
               values[4]<0L)
                throw new IllegalStateException(
                    "R419 malformed native world snapshot");
            sequence=values[0];generation=values[1];
            requestedMask=(int)values[2];activeMask=(int)values[3];
            frames=values[4];
        }
        public boolean requested(String canonical) {
            for(int i=0;i<NAMES.length;i++)
                if(NAMES[i].equals(canonical))
                    return (requestedMask&(1<<i))!=0;
            throw new IllegalArgumentException("R419 foreign module");
        }
        public boolean active(String canonical) {
            for(int i=0;i<NAMES.length;i++)
                if(NAMES[i].equals(canonical))
                    return (activeMask&(1<<i))!=0;
            throw new IllegalArgumentException("R419 foreign module");
        }
    }
    private static boolean admitted() {
        return "true".equals(System.getenv("GITHUB_ACTIONS")) &&
            Boolean.getBoolean("slinkywinky.r416GuiWorldAntiDebuffTrial") &&
            Boolean.getBoolean("slinkywinky.r418InWorldGuiTrial") &&
            Boolean.getBoolean(PROPERTY);
    }
    private static State ownerCopy(
            SprintObservationProbe owner,long generation) {
        final SprintObservationProbe.ControlState[] states=
            owner.expandedModuleStates();
        if(states==null || states.length!=NAMES.length)
            throw new IllegalStateException("R419 native state roster drift");
        int requested=0,active=0;
        for(int i=0;i<states.length;i++) {
            final SprintObservationProbe.ControlState row=states[i];
            if(row==null || !NAMES[i].equals(row.moduleName) ||
               row.worldGeneration!=generation ||
               (row.activeInWorld && !row.requestedEnabled))
                throw new IllegalStateException(
                    "R419 wrong JNI world generation/row identity");
            if(row.requestedEnabled)requested|=(1<<i);
            if(row.activeInWorld)active|=(1<<i);
        }
        return new State(requested,active);
    }
    private void checkOwner() {
        if(closed || Thread.currentThread()!=owner || !admitted())
            throw new IllegalStateException("R419 expired render owner");
    }
    public R419WorldNativeGl11(
            SprintObservationProbe nativeOwner,
            long initialSourceSequence,long worldGeneration) {
        if(!admitted() || nativeOwner==null || initialSourceSequence<2L ||
           worldGeneration<1L)
            throw new IllegalStateException("R419 world render gate refused");
        this.nativeOwner=nativeOwner;
        generation=worldGeneration;
        sequence=initialSourceSequence;
        final State initial=ownerCopy(nativeOwner,worldGeneration);
        if(!nativeOpenWorld(sequence,generation,
                            initial.requestedMask,initial.activeMask))
            throw new IllegalStateException("R419 GL11 world source open failed");
        verifyView(initial,false);
    }
    private View verifyView(State copy,boolean painted) {
        final View v=new View(nativeWorldView());
        if(v.sequence!=sequence || v.generation!=generation ||
           v.requestedMask!=copy.requestedMask ||
           v.activeMask!=copy.activeMask || (painted && v.frames<1L))
            throw new IllegalStateException(
                "R419 GL11 source state does not match JNI owner");
        return v;
    }
    public View view(){
        checkOwner();
        return verifyView(ownerCopy(nativeOwner,generation),false);
    }
    public View paint(int width,int height) {
        checkOwner();
        if(!nativePaintWorld(width,height))
            throw new IllegalStateException("R419 GL11 real world paint refused");
        return verifyView(ownerCopy(nativeOwner,generation),true);
    }
    // R419: reject replay, wrong generation, and an impossible "active
    // but not requested" source row, without touching the actual JNI owner.
    public void verifyWorldFeedIsolation() {
        checkOwner();
        final State copy=ownerCopy(nativeOwner,generation);
        final View before=verifyView(copy,false);
        if(nativePublishWorld(sequence,generation,
                copy.requestedMask,copy.activeMask) ||
           nativePublishWorld(sequence+1L,generation+1L,
                copy.requestedMask,copy.activeMask) ||
           nativePublishWorld(sequence+1L,generation,0,1<<3))
            throw new IllegalStateException(
                "R419 stale/forged world snapshot was accepted");
        final View after=verifyView(copy,false);
        if(after.sequence!=before.sequence ||
           after.frames!=before.frames ||
           after.requestedMask!=before.requestedMask ||
           after.activeMask!=before.activeMask)
            throw new IllegalStateException(
                "R419 rejected world receipt mutated rendered owner");
    }
    /** Read-only publication AFTER an R418 native world request ACK. */
    public View publishAfterAcknowledgement(
            R213NativeSprintBridge.Ack acknowledged) {
        checkOwner();
        if(acknowledged==null ||
           !"Anti Debuff".equals(acknowledged.module) ||
           acknowledged.generation!=generation ||
           acknowledged.id!=sequence || sequence==Long.MAX_VALUE)
            throw new IllegalStateException(
                "R419 stale, nonnative or out-of-sequence world receipt");
        final State updated=ownerCopy(nativeOwner,generation);
        if(acknowledged.requested!=
                ((updated.requestedMask&(1<<3))!=0) ||
           acknowledged.active!=
                ((updated.activeMask&(1<<3))!=0) ||
           !nativePublishWorld(sequence+1L,generation,
                updated.requestedMask,updated.activeMask))
            throw new IllegalStateException(
                "R419 native world publication refused");
        ++sequence;
        return verifyView(updated,false);
    }
    @Override public void close() {
        checkOwner();
        if(!nativeCloseWorld())
            throw new IllegalStateException("R419 native world UI close refused");
        closed=true;
    }
}
