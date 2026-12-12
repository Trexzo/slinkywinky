package dev.slinkywinky.forgegui;

import dev.slinkywinky.SprintObservationProbe;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * R213 / R397: opt-in real Java8/JNI native owner control adapter.
 *
 * The original R213 Sprint-only surface is preserved for the real GL11
 * receipt fixture. R397 adds the SAME owner's canonical four-module request
 * and acknowledgement path, rather than inventing UI-side enabled flags.
 * This owner has no attached game world. No Minecraft fields are mutated.
 */
public final class R213NativeSprintBridge implements AutoCloseable {
    private static final String PROPERTY="slinkywinky.r213NativeSprintBridge";
    private static final String SPRINT="Sprint";
    private static final String[] MODULES={
        "No Jump Delay","No Slow",SPRINT,"Anti Debuff"
    };

    public static String[] controlledNames(){return MODULES.clone();}

    public static final class Ack {
        public final long id, generation;
        public final boolean requested, active, settingsOverride;
        public final String module;
        private Ack(long id,String module,boolean requested,
                    boolean active,boolean settingsOverride,long generation) {
            this.id=id;this.module=module;this.requested=requested;
            this.active=active;this.settingsOverride=settingsOverride;
            this.generation=generation;
        }
    }

    private final Thread owner=Thread.currentThread();
    private final Object source;
    private final Method enable,state,enableModule,stateModule,close;
    private final Map<String,Ack> acknowledgedByModule=
        new LinkedHashMap<String,Ack>();
    private boolean closed;
    private long lastId;
    private Ack acknowledged;

    private static boolean isCanonical(String name) {
        if(name==null)return false;
        for(String candidate:MODULES)
            if(candidate.equals(name))return true;
        return false;
    }

    public R213NativeSprintBridge() {
        if(!Boolean.getBoolean(PROPERTY))
            throw new IllegalStateException("R397 native owner is opt-in only");
        Object loaded=null;
        Method closer=null;
        try {
            Class<?> clazz=Class.forName("dev.slinkywinky.SprintObservationProbe");
            loaded=clazz.newInstance();
            closer=clazz.getMethod("close");
            final Method sprintEnable=clazz.getMethod("setEnabled",boolean.class);
            final Method sprintState=clazz.getMethod("state");
            final Method namedEnable=clazz.getMethod(
                "setModuleEnabled",String.class,boolean.class);
            final Method namedState=clazz.getMethod("moduleState",String.class);
            source=loaded;enable=sprintEnable;state=sprintState;
            enableModule=namedEnable;stateModule=namedState;close=closer;

            // Normalize all four genuine JNI controls to a known OFF
            // baseline. Never infer one from a painted preview flag.
            for(String canonical:MODULES)
                enableModule.invoke(source,canonical,false);
            for(String canonical:MODULES) {
                final Ack off=read(0,canonical);
                if(off.requested || off.active || off.generation!=0)
                    throw new IllegalStateException(
                        "R397 no-world initial JNI state not off: "+canonical);
                acknowledgedByModule.put(canonical,off);
            }
            acknowledged=acknowledgedByModule.get(SPRINT);
            if(acknowledged==null)
                throw new IllegalStateException("R397 Sprint owner not registered");
        } catch(ReflectiveOperationException failure) {
            if(loaded!=null && closer!=null)
                try{closer.invoke(loaded);}
                catch(ReflectiveOperationException ignored){}
            throw new IllegalStateException(
                "Real four-module Java8/JNI owner unavailable",failure);
        } catch(RuntimeException failure) {
            if(loaded!=null && closer!=null)
                try{closer.invoke(loaded);}
                catch(ReflectiveOperationException ignored){}
            throw failure;
        }
    }

    private void checkOwner() {
        if(closed || Thread.currentThread()!=owner)
            throw new IllegalStateException("Invalid R397 native module owner");
    }
    private static Object field(Object data,String name)
            throws ReflectiveOperationException {
        Field found=data.getClass().getField(name);
        return found.get(data);
    }
    private Ack read(long id,String name) {
        try {
            Object data=SPRINT.equals(name)?
                state.invoke(source):stateModule.invoke(source,name);
            String actual=(String)field(data,"moduleName");
            boolean requested=(Boolean)field(data,"requestedEnabled");
            boolean active=(Boolean)field(data,"activeInWorld");
            boolean settings=(Boolean)field(data,"settingsOverride");
            long generation=(Long)field(data,"worldGeneration");
            if(!name.equals(actual)||generation!=0||active)
                throw new IllegalStateException(
                    "R397 native title-screen state mismatched: "+name);
            return new Ack(id,name,requested,active,settings,generation);
        } catch(InvocationTargetException failure) {
            throw new IllegalStateException(
                "R397 native module manager refused state",failure.getCause());
        } catch(ReflectiveOperationException failure) {
            throw new IllegalStateException(
                "R397 malformed JNI module acknowledgement",failure);
        }
    }

    /** Single globally ordered GUI request stream; requests cannot be
     * repeated, reordered, silently accepted or switched by a preview.
     * This is a JNI owner *request*; it is not original game action proof. */
    public synchronized Ack request(long id,String canonical,boolean target) {
        checkOwner();
        if(!isCanonical(canonical)||id<=0||lastId==Long.MAX_VALUE||
           id!=lastId+1)
            throw new IllegalArgumentException("Invalid R397 GUI request identity");
        Ack previous=acknowledgedByModule.get(canonical);
        if(previous==null || previous.requested==target)
            throw new IllegalArgumentException("Duplicate R397 module toggle");
        try {
            if(SPRINT.equals(canonical))
                enable.invoke(source,target);
            else
                enableModule.invoke(source,canonical,target);
        } catch(InvocationTargetException failure) {
            throw new IllegalStateException(
                "R397 first-party native owner refused request",failure.getCause());
        } catch(ReflectiveOperationException failure) {
            throw new IllegalStateException(
                "R397 native request ABI invalid",failure);
        }
        final Ack next=read(id,canonical);
        if(next.requested!=target ||
           next.generation<previous.generation)
            throw new IllegalStateException("R397 native request not acknowledged");
        lastId=id;
        acknowledgedByModule.put(canonical,next);
        if(SPRINT.equals(canonical))acknowledged=next;
        return next;
    }

    public synchronized Ack snapshot(String canonical) {
        checkOwner();
        if(!isCanonical(canonical))
            throw new IllegalArgumentException("Unsupported native GUI name");
        final Ack previous=acknowledgedByModule.get(canonical);
        final Ack next=read(previous.id,canonical);
        if(next.requested!=previous.requested ||
           next.generation!=previous.generation)
            throw new IllegalStateException("R397 native owner state drift");
        acknowledgedByModule.put(canonical,next);
        if(SPRINT.equals(canonical))acknowledged=next;
        return next;
    }

    // R418: the first genuinely in-world GuiScreen control request.
    // The title-screen request ABI intentionally keeps its generation=0
    // rule. This separate CI-only entry uses that SAME SprintObservationProbe
    // JNI session, and native state is read back with a positive world epoch.
    private Ack readWorld(long id,String canonical,long generation) {
        final SprintObservationProbe.ControlState nativeState=
            ((SprintObservationProbe)source).moduleState(canonical);
        if(nativeState==null || !canonical.equals(nativeState.moduleName) ||
           nativeState.worldGeneration!=generation ||
           nativeState.activeInWorld!=nativeState.requestedEnabled)
            throw new IllegalStateException(
                "R418 stale or unacknowledged world owner generation");
        return new Ack(id,canonical,nativeState.requestedEnabled,
            nativeState.activeInWorld,nativeState.settingsOverride,
            nativeState.worldGeneration);
    }

    public synchronized Ack requestWorld(
            long id,String canonical,boolean target,long generation) {
        checkOwner();
        if(!"true".equals(System.getenv("GITHUB_ACTIONS")) ||
           !Boolean.getBoolean("slinkywinky.r416GuiWorldAntiDebuffTrial") ||
           !Boolean.getBoolean("slinkywinky.r418InWorldGuiTrial") ||
           ! "Anti Debuff".equals(canonical) || generation<=0 ||
           id<=0 || lastId==Long.MAX_VALUE || id!=lastId+1 ||
           !(source instanceof SprintObservationProbe))
            throw new IllegalStateException(
                "R418 rejected foreign or out-of-order in-world GUI request");
        final Ack acknowledgedPreviously=acknowledgedByModule.get(canonical);
        final Ack before=readWorld(lastId,canonical,generation);
        if(acknowledgedPreviously==null ||
           acknowledgedPreviously.requested!=before.requested ||
           before.requested==target)
            throw new IllegalStateException("R418 unowned/duplicate world GUI state");
        ((SprintObservationProbe)source).setModuleEnabled(canonical,target);
        final Ack after=readWorld(id,canonical,generation);
        if(after.requested!=target || after.active!=target)
            throw new IllegalStateException("R418 native world toggle not acknowledged");
        lastId=id;
        acknowledgedByModule.put(canonical,after);
        return after;
    }

    /** Preserve legacy R213 Sprint-only GL11 JNI compatibility. */
    public synchronized Ack snapshot() {return snapshot(SPRINT);}

    // R416: exclusively for the TEMP-only actual Forge world trial.
    // Return the SAME underlying first-party JNI session selected by a
    // real painted GuiScreen toggle. Never create a second owner/probe.
    // Once world observation begins, R213's title-screen-only snapshot()
    // methods MUST NOT be called (they require generation=0).
    public synchronized SprintObservationProbe retainedLocalWorldSession() {
        checkOwner();
        if(!Boolean.getBoolean("slinkywinky.r416GuiWorldAntiDebuffTrial") ||
           !"true".equals(System.getenv("GITHUB_ACTIONS")) ||
           // R418 keeps the same owner lease after an explicitly
           // acknowledged in-world OFF request, so the subsequent
           // refused event can be checked without reopening JNI.
           (!acknowledgedByModule.get("Anti Debuff").requested &&
            !Boolean.getBoolean("slinkywinky.r418InWorldGuiTrial")) ||
           ! (source instanceof SprintObservationProbe))
            throw new IllegalStateException("R416 same-session world lease refused");
        return (SprintObservationProbe)source;
    }

    // R443: the same retained native JNI owner that acknowledges title
    // GUI module requests also owns the original two Anti Debuff settings.
    public synchronized SprintObservationProbe.AntiDebuffSettingsSnapshot
    antiDebuffSettings() {
        checkOwner();
        if(!(source instanceof SprintObservationProbe))
            throw new IllegalStateException("R443 source native settings owner missing");
        return ((SprintObservationProbe)source).antiDebuffSettings();
    }
    public synchronized SprintObservationProbe.AntiDebuffSettingsSnapshot
    configureAntiDebuffSettings(boolean blindness,boolean nausea) {
        checkOwner();
        if(!"true".equals(System.getenv("GITHUB_ACTIONS")) ||
           !Boolean.getBoolean("slinkywinky.r416GuiWorldAntiDebuffTrial") ||
           !(source instanceof SprintObservationProbe))
            throw new IllegalStateException(
                "R443 Anti Debuff GUI setting owner not admitted");
        ((SprintObservationProbe)source).setAntiDebuffSettings(
            blindness,nausea);
        final SprintObservationProbe.AntiDebuffSettingsSnapshot receipt=
            antiDebuffSettings();
        if(!receipt.overridden || receipt.blindness!=blindness ||
           receipt.nausea!=nausea)
            throw new IllegalStateException(
                "R443 native GUI-settings acknowledgement differs");
        return receipt;
    }

    public synchronized Ack[] expandedSnapshot() {
        checkOwner();
        final Ack[] result=new Ack[MODULES.length];
        for(int i=0;i<result.length;i++)result[i]=snapshot(MODULES[i]);
        return result;
    }

    @Override public synchronized void close() {
        checkOwner();
        try {close.invoke(source);}
        catch(InvocationTargetException failure) {
            throw new IllegalStateException(
                "R397 native module session cleanup failed",failure.getCause());
        } catch(ReflectiveOperationException failure) {
            throw new IllegalStateException(
                "R397 native module close ABI invalid",failure);
        } finally {closed=true;}
    }
}
