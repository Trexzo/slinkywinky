package dev.slinkywinky.forgegui;

import dev.slinkywinky.SprintObservationProbe;

/**
 * R419: TEMP-only, read-only GL11 world-state view of the same JNI manager
 * that received the R405 title-screen request and the R418 world requests.
 *
 * The R419 display has no JNI mouse/keyboard/request interface. An
 * independently opted-in R420 source mode authenticates paired click edges
 * against the actual GL11-painted menu, but STILL cannot mint a native
 * module acknowledgement or write any Minecraft game field.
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
    // R451: copy-only R450 Java8 owner state into the isolated WGL DLL.
    // These exports can paint Effects but NEVER change native modules,
    // settings, Minecraft fields, or grant an input/ACK capability.
    private static native boolean nativePublishWorldEffects(
        long sourceSequence,long generation,int requestedMask,int activeMask,
        int settingsOverrideMask,long revision,
        boolean overridden,boolean blindness,boolean nausea);
    private static native long[] nativeWorldEffectsView();
    private static native boolean nativeCloseWorld();
    // R420: separate source-only native GL11 mouse edge admission. None
    // of these entrypoints loads in the ordinary R419 read-only profile.
    private static native boolean nativeEnableWorldSourceInput();
    private static native int[] nativeWorldSourcePoint(
        int width,int height);
    private static native boolean nativeWorldMouseDown(
        int width,int height,int x,int y,long clock);
    private static native long[] nativeWorldMouseUp(
        int width,int height,int x,int y,long clock);
    private static native boolean nativeWorldAck(
        long sourceId,long observedSequence,long generation,
        boolean requested,boolean active);
    private static native boolean nativeWorldCancel();
    // R453: synthetic locator is a test fixture, NOT a pointer.
    private static native int[] nativeWorldEffectPoint(
        int width,int height,int settingIndex,
        int guiWidth,int guiHeight);
    // Original Minecraft mouse callbacks generate a paired source candidate.
    // These functions never call the native gameplay/settings owner.
    private static native boolean nativeWorldEffectMouseDown(
        int width,int height,int x,int y,long clock);
    private static native long[] nativeWorldEffectMouseUp(
        int width,int height,int x,int y,long clock);
    static {
        if(Boolean.getBoolean(PROPERTY))
            System.loadLibrary("slinkywinky_r405_four_gui_overlay");
    }
    private final Thread owner=Thread.currentThread();
    private final SprintObservationProbe nativeOwner;
    private final long generation;
    private long sequence;
    private final boolean sourceControlEnabled;
    private boolean closed;
    private long pointerClock=42000L;
    // R453: Effects events use genuine monotonic elapsed milliseconds.
    // R420's original scripted test clock remains unchanged.
    private final long effectClockStartNanos=System.nanoTime();
    private long effectsRevision=0L,effectsSourceSequence=-1L;
    private boolean effectsBlindness,effectsNausea;
    private EffectSourceRequest pendingEffectRequest;

    private static final class State {
        final int requestedMask,activeMask;
        State(int requested,int active) {
            requestedMask=requested;activeMask=active;
        }
    }
    // R453: a proposed GUI option edit is not itself a settings ACK.
    // Source identity and both original old settings are mandatory; the
    // Java8 native owner must independently verify every member.
    public static final class EffectSourceRequest {
        public final long observedSequence,generation,revision;
        public final int settingIndex;
        public final boolean oldBlindness,oldNausea,desired;
        private EffectSourceRequest(long[] v) {
            if(v==null || v.length!=7 || v[0]<2L || v[1]<1L ||
               v[2]<1L || (v[3]!=0 && v[3]!=1) ||
               (v[4]!=0 && v[4]!=1) ||
               (v[5]!=0 && v[5]!=1) ||
               (v[6]!=0 && v[6]!=1) ||
               (v[6]==v[3+1+(int)v[3]]))
                throw new IllegalStateException(
                    "R453 malformed original Effects WGL request candidate");
            observedSequence=v[0];generation=v[1];revision=v[2];
            settingIndex=(int)v[3];
            oldBlindness=v[4]==1L;oldNausea=v[5]==1L;
            desired=v[6]==1L;
        }
    }

    public static final class SourceRequest {
        public final long id,observedSequence,generation;
        public final boolean enable;
        public final String canonical;
        public final int catalogIndex;
        private SourceRequest(long[] fields) {
            if(fields==null || fields.length!=5 ||
               fields[0]<=0L || fields[0]!=1L ||
               fields[1]<0L || fields[1]>1L ||
               fields[2]<2L || fields[3]<1L ||
               fields[4]!=27L)
                throw new IllegalStateException(
                    "R420 malformed source-origin world GL11 request");
            id=fields[0];enable=fields[1]==1L;
            observedSequence=fields[2];
            generation=fields[3];
            catalogIndex=(int)fields[4];
            canonical="Anti Debuff";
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
    private static boolean r420Enabled() {
        return "true".equals(System.getenv("GITHUB_ACTIONS")) &&
            Boolean.getBoolean("slinkywinky.r420SourceWorldInput");
    }
    private static boolean r453Enabled() {
        return r420Enabled() &&
            Boolean.getBoolean("slinkywinky.r453EffectsWorldInput");
    }
    private static boolean admitted() {
        return "true".equals(System.getenv("GITHUB_ACTIONS")) &&
            Boolean.getBoolean("slinkywinky.r416GuiWorldAntiDebuffTrial") &&
            Boolean.getBoolean("slinkywinky.r418InWorldGuiTrial") &&
            Boolean.getBoolean(PROPERTY);
    }
    private static State ownerCopy(
            SprintObservationProbe owner,long generation) {
        // R450: one JNI acquisition for all module requested/active bits
        // and both independent Anti Debuff settings. A multi-call read
        // could observe a different owner generation between modules.
        final SprintObservationProbe.ExpandedOwnerEffectsSnapshot receipt=
            owner.expandedOwnerEffectsSnapshot();
        if(receipt.generation!=generation ||
           ((receipt.settingsOverrideMask&8)!=0)!=
               receipt.antiDebuffOverridden)
            throw new IllegalStateException(
                "R450 incoherent native world/effects generation");
        final SprintObservationProbe.ControlState[] states=
            receipt.moduleStates();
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
        if(receipt.requestedMask!=requested ||
           receipt.activeMask!=active)
            throw new IllegalStateException(
                "R450 four native world module bitmask drift");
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
        sourceControlEnabled=r420Enabled();
        if(sourceControlEnabled && !nativeEnableWorldSourceInput()) {
            nativeCloseWorld();
            throw new IllegalStateException(
                "R420 native source-controlled menu admission refused");
        }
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
        // One JNI owner read for four switches and both original Effects.
        // The GL11 DLL is separate: all copied values remain strictly
        // read-only and have no input or game-field-write entitlement.
        final SprintObservationProbe.ExpandedOwnerEffectsSnapshot nativeState=
            nativeOwner.expandedOwnerEffectsSnapshot();
        if(nativeState.generation!=generation ||
           (nativeState.activeMask&~nativeState.requestedMask)!=0)
            throw new IllegalStateException(
                "R451 world native settings source epoch drift");
        if(nativeState.antiDebuffOverridden) {
            final boolean changed=effectsRevision==0L ||
                effectsSourceSequence!=sequence ||
                effectsBlindness!=nativeState.blindness ||
                effectsNausea!=nativeState.nausea;
            if(changed && effectsRevision==Long.MAX_VALUE)
                throw new IllegalStateException("R451 Effects receipt overflow");
            final long candidate=changed?effectsRevision+1L:effectsRevision;
            if(!nativePublishWorldEffects(
                    sequence,generation,nativeState.requestedMask,
                    nativeState.activeMask,nativeState.settingsOverrideMask,
                    candidate,true,nativeState.blindness,nativeState.nausea))
                throw new IllegalStateException(
                    "R451 source-matched WGL Effects publication refused");
            // Commit Java serial only AFTER the isolated renderer accepts
            // the entire copy. An input source cannot mint this revision.
            effectsRevision=candidate;
            effectsSourceSequence=sequence;
            effectsBlindness=nativeState.blindness;
            effectsNausea=nativeState.nausea;
        } else if(effectsRevision!=0L) {
            throw new IllegalStateException(
                "R451 native Effects owner unexpectedly lost override");
        }
        if(!nativePaintWorld(width,height))
            throw new IllegalStateException("R419 GL11 real world paint refused");
        if(nativeState.antiDebuffOverridden) {
            final long[] shown=nativeWorldEffectsView();
            if(shown==null || shown.length!=6 ||
               shown[0]!=sequence || shown[1]!=generation ||
               shown[2]!=effectsRevision || shown[3]!=1L ||
               shown[4]!=(nativeState.blindness?1L:0L) ||
               shown[5]!=(nativeState.nausea?1L:0L))
                throw new IllegalStateException(
                    "R451 real WGL Effects display diverged from native owner");
        }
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
    // R420: the source of the request is a paired mouse click against
    // the actual native GL11 painted switch, not the vanilla button.
    // These functions are run from a Minecraft GuiScreen callback. The
    // fixture explicitly simulates that callback; no physical mouse is
    // claimed, and this renderer alone may NEVER approve an action.
    public int[] fixturePoint(int width,int height) {
        checkOwner();
        if(!sourceControlEnabled)
            throw new IllegalStateException("R420 source input not enabled");
        final int[] point=nativeWorldSourcePoint(width,height);
        if(point==null || point.length!=2 ||
           point[0]<0 || point[0]>=width ||
           point[1]<0 || point[1]>=height)
            throw new IllegalStateException(
                "R420 source-painted world switch absent");
        return point;
    }
    public void verifySourceInputRefusals(int width,int height) {
        checkOwner();
        if(!sourceControlEnabled)
            throw new IllegalStateException("R420 source input not enabled");
        final View before=view();
        final int[] pixel=fixturePoint(width,height);
        // Release without paired down and a press outside the actual
        // GL11-painted switch MUST produce no native source request.
        if(nativeWorldMouseUp(width,height,pixel[0],pixel[1],
                              ++pointerClock)!=null ||
           nativeWorldMouseDown(width,height,-1,-1,++pointerClock))
            throw new IllegalStateException(
                "R420 orphan release or off-surface press admitted");
        final View after=view();
        if(before.sequence!=after.sequence ||
           before.generation!=after.generation ||
           before.requestedMask!=after.requestedMask ||
           before.activeMask!=after.activeMask ||
           before.frames!=after.frames)
            throw new IllegalStateException(
                "R420 rejected mouse changed native GL11 owner");
    }
    // R453: explicitly opted-in Minecraft-owned click route. The
    // legacy R420 switch still receives all non-Effects pointer edges.
    private long effectEventClock() {
        final long elapsed=System.nanoTime()-effectClockStartNanos;
        if(elapsed<0L || pointerClock==Long.MAX_VALUE)
            throw new IllegalStateException("R453 elapsed clock invalid");
        final long elapsedMs=elapsed/1000000L;
        if(elapsedMs>Long.MAX_VALUE-42000L)
            throw new IllegalStateException("R453 elapsed clock overflow");
        final long natural=42000L+elapsedMs;
        pointerClock=Math.max(natural,pointerClock+1L);
        return pointerClock;
    }
    public boolean effectMouseDown(int width,int height,int x,int y) {
        checkOwner();
        return r453Enabled() && sourceControlEnabled &&
            nativeWorldEffectMouseDown(width,height,x,y,effectEventClock());
    }
    public EffectSourceRequest effectMouseUp(
            int width,int height,int x,int y) {
        checkOwner();
        if(!r453Enabled() || !sourceControlEnabled ||
           pendingEffectRequest!=null)
            throw new IllegalStateException(
                "R453 unowned or outstanding Effects mouse release");
        final EffectSourceRequest candidate=new EffectSourceRequest(
            nativeWorldEffectMouseUp(width,height,x,y,effectEventClock()));
        // A WGL hit and read-only receipt are *not* gameplay authority.
        // This checks a separate, same-thread owner before returning an
        // untrusted proposal to the actual in-world GuiScreen callback.
        validateEffectRequest(candidate);
        pendingEffectRequest=candidate;
        return candidate;
    }
    private void validateEffectRequest(EffectSourceRequest candidate) {
        if(candidate==null ||
           candidate.observedSequence!=sequence ||
           candidate.generation!=generation ||
           candidate.revision!=effectsRevision ||
           effectsSourceSequence!=sequence ||
           candidate.oldBlindness!=effectsBlindness ||
           candidate.oldNausea!=effectsNausea)
            throw new IllegalStateException(
                "R453 source Effects epoch/provenance mismatch");
        final SprintObservationProbe.ExpandedOwnerEffectsSnapshot nativeState=
            nativeOwner.expandedOwnerEffectsSnapshot();
        if(nativeState.generation!=generation ||
           !nativeState.antiDebuffOverridden ||
           (nativeState.settingsOverrideMask&8)==0 ||
           nativeState.blindness!=candidate.oldBlindness ||
           nativeState.nausea!=candidate.oldNausea)
            throw new IllegalStateException(
                "R453 original Java8 native settings owner changed");
        final boolean selected=candidate.settingIndex==0?
            candidate.oldBlindness:candidate.oldNausea;
        if(candidate.desired==selected)
            throw new IllegalStateException("R453 duplicate Effects setting edit");
    }
    public SprintObservationProbe.AntiDebuffSettingsSnapshot
    acknowledgeEffectSourceRequest(
            EffectSourceRequest candidate,R213NativeSprintBridge bridge) {
        checkOwner();
        if(!r453Enabled() || candidate==null ||
           candidate!=pendingEffectRequest || bridge==null ||
           bridge.retainedLocalWorldSession()!=nativeOwner)
            throw new IllegalStateException(
                "R453 missing original-game owner or paired Effects request");
        validateEffectRequest(candidate);
        // Consume once BEFORE calling the independent native JNI owner.
        // A copied WGL source can NEVER directly reach this setter.
        pendingEffectRequest=null;
        final boolean nextBlindness=candidate.settingIndex==0?
            candidate.desired:candidate.oldBlindness;
        final boolean nextNausea=candidate.settingIndex==1?
            candidate.desired:candidate.oldNausea;
        final SprintObservationProbe.AntiDebuffSettingsSnapshot ack=
            bridge.configureAntiDebuffSettings(nextBlindness,nextNausea);
        final SprintObservationProbe.ExpandedOwnerEffectsSnapshot after=
            nativeOwner.expandedOwnerEffectsSnapshot();
        if(ack.generation!=generation || !ack.overridden ||
           ack.blindness!=nextBlindness || ack.nausea!=nextNausea ||
           after.generation!=generation || !after.antiDebuffOverridden ||
           after.blindness!=nextBlindness ||
           after.nausea!=nextNausea)
            throw new IllegalStateException(
                "R453 original Java8 JNI Effects owner ACK inconsistent");
        // New owner settings are copied to the WGL renderer only on its
        // next real Minecraft drawScreen, under a strictly new revision.
        return ack;
    }
    public int[] fixtureEffectPoint(
            int width,int height,int settingIndex,
            int guiWidth,int guiHeight) {
        checkOwner();
        if(!r453Enabled() || !sourceControlEnabled)
            throw new IllegalStateException("R453 disabled Effects fixture");
        final int[] pixel=nativeWorldEffectPoint(
            width,height,settingIndex,guiWidth,guiHeight);
        if(pixel==null || pixel.length!=2 ||
           pixel[0]<0 || pixel[0]>=width ||
           pixel[1]<0 || pixel[1]>=height)
            throw new IllegalStateException(
                "R453 source-painted Effects fixture point absent");
        return pixel;
    }
    public void mouseDown(int width,int height,int x,int y) {
        checkOwner();
        if(!sourceControlEnabled ||
           !nativeWorldMouseDown(width,height,x,y,++pointerClock))
            throw new IllegalStateException(
                "R420 real GL11 source mouse down refused");
    }
    public SourceRequest mouseUp(int width,int height,int x,int y) {
        checkOwner();
        if(!sourceControlEnabled)
            throw new IllegalStateException("R420 source input not enabled");
        final SourceRequest request=
            new SourceRequest(nativeWorldMouseUp(
                width,height,x,y,++pointerClock));
        if(request.observedSequence!=sequence ||
           request.generation!=generation ||
           request.enable==view().requested("Anti Debuff"))
            throw new IllegalStateException(
                "R420 unmatched source click world epoch");
        return request;
    }
    public void cancelPointer() {
        checkOwner();
        pendingEffectRequest=null;
        if(sourceControlEnabled && !nativeWorldCancel())
            throw new IllegalStateException(
                "R420 native held source pointer cannot cancel");
    }
    public View acknowledgeSourceRequest(
            SourceRequest source,R213NativeSprintBridge.Ack acknowledged) {
        checkOwner();
        if(!sourceControlEnabled || source==null ||
           acknowledged==null ||
           source.observedSequence!=sequence ||
           source.generation!=generation ||
           acknowledged.id!=sequence ||
           acknowledged.generation!=generation ||
           !source.canonical.equals(acknowledged.module) ||
           source.enable!=acknowledged.requested ||
           source.enable!=acknowledged.active ||
           sequence==Long.MAX_VALUE)
            throw new IllegalStateException(
                "R420 native GL11 source/game owner receipt identity mismatch");
        final State ownerCopy=ownerCopy(nativeOwner,generation);
        if(((ownerCopy.requestedMask&(1<<3))!=0)!=source.enable ||
           ((ownerCopy.activeMask&(1<<3))!=0)!=source.enable ||
           !nativeWorldAck(source.id,source.observedSequence,
               source.generation,acknowledged.requested,
               acknowledged.active))
            throw new IllegalStateException(
                "R420 native source owner acknowledgement refused");
        ++sequence;
        return verifyView(ownerCopy,false);
    }

    /** Read-only publication AFTER an R418 native world request ACK. */
    public View publishAfterAcknowledgement(
            R213NativeSprintBridge.Ack acknowledged) {
        checkOwner();
        if(sourceControlEnabled)
            throw new IllegalStateException(
                "R420 source-controls forbid unsourced world publication");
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
        if(pendingEffectRequest!=null)
            throw new IllegalStateException(
                "R453 cannot retire a pending Effects owner proposal");
        if(!nativeCloseWorld())
            throw new IllegalStateException("R419 native world UI close refused");
        closed=true;
    }
}
