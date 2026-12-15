package dev.slinkywinky.instrument;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R1136: real Windows Java8 -> actual first-party C++ R536 JNI symbols,
 * called by the same production InstrumentationProbe native bridge.
 * No Minecraft class is loaded, no game state is written, no VM is attached.
 */
public final class R1136OriginalNativeNoHitShadowBridgeSmoke {
    private static void must(boolean yes,String message) {
        if(!yes)throw new AssertionError("R1136 "+message);
    }
    private static Method method(String name,Class<?>... args)throws Exception {
        final Method selected=InstrumentationProbe.class.getDeclaredMethod(name,args);
        must(java.lang.reflect.Modifier.isNative(selected.getModifiers()),
            "actual production JNI symbol required: "+name);
        selected.setAccessible(true);
        return selected;
    }
    private static Object invoke(Method method,Object... args)throws Exception {
        try{return method.invoke(null,args);}
        catch(InvocationTargetException failure) {
            Throwable cause=failure.getCause();
            if(cause instanceof Exception)throw (Exception)cause;
            if(cause instanceof Error)throw (Error)cause;
            throw new IllegalStateException(cause);
        }
    }
    private static void rejected(Method call,Object... args)throws Exception {
        boolean denied=false;
        try{invoke(call,args);}
        catch(IllegalStateException expected){denied=true;}
        catch(IllegalArgumentException expected){denied=true;}
        must(denied,"native bridge admitted stale/closed/foreign or malformed state");
    }
    private static long[] evaluate(Method action,long h,long generation,
            long sequence,int[] values)throws Exception {
        return (long[])invoke(action,h,new long[]{generation,sequence},values);
    }
    private static void check(long[] raw,long generation,int admitted,
            int requested,int active,int clear,int swing,String label) {
        must(raw!=null && raw.length==7 && raw[0]==1 &&
             raw[1]==admitted && raw[2]==requested &&
             raw[3]==active && raw[4]==clear && raw[5]==swing &&
             raw[6]==generation,label);
    }

    public static void main(String[] args)throws Exception {
        must(args.length==1 && args[0].endsWith("slinkywinky_jni.dll"),
            "explicit built first-party JNI library required");
        // Production InstrumentationProbe is loaded by the same application
        // classloader; no alternate policy implementation is linked.
        System.load(args[0]);
        final Method create=method("nativeR1130NoHitCreate");
        final Method request=method("nativeR1130NoHitRequest",
            Long.TYPE,Boolean.TYPE);
        final Method state=method("nativeR1130NoHitState",Long.TYPE);
        final Method action=method("nativeR1130NoHitEvaluate",
            Long.TYPE,long[].class,int[].class);
        final Method close=method("nativeR1130NoHitClose",Long.TYPE);
        final long h=((Long)invoke(create)).longValue();
        must(h>0,"native C++ owner not allocated");
        try {
            long[] initial=(long[])invoke(state,h);
            must(initial!=null && initial.length==4 &&
                 initial[0]==1 && initial[1]==0 &&
                 initial[2]==0 && initial[3]==0,
                 "new first-party R536 JNI owner not OFF");
            must((Boolean)invoke(request,h,true),
                 "shadow request not acknowledged by C++");
            long[] enabled=(long[])invoke(state,h);
            must(enabled!=null && enabled.length==4 &&
                 enabled[0]==1 && enabled[1]==1 &&
                 enabled[2]==0 && enabled[3]==0,
                 "native shadow request should not be world-active yet");

            check(evaluate(action,h,1,1,new int[]{1,1,3,0,0,0,0}),
                  1,1,1,1,1,0,
                  "real native mode0 clear proposal");
            check(evaluate(action,h,1,2,new int[]{1,1,0,0,0,0,0}),
                  1,1,1,1,0,0,
                  "zero cooldown generated native clear proposal");
            check(evaluate(action,h,1,3,new int[]{1,0,3,0,0,0,0}),
                  1,0,1,1,0,0,
                  "no observed click caused action");
            check(evaluate(action,h,1,4,new int[]{1,1,3,1,0,0,0}),
                  1,1,1,1,0,1,
                  "selective mode miss JNI proposal");
            rejected(action,h,new long[]{1,4},new int[]{1,1,3,0,0,0,0});
            rejected(action,h,new long[]{1,5},new int[]{1,1,-1,0,0,0,0});
            rejected(action,h,new long[]{1,5},new int[]{0,1,3,0,0,0,0});

            final AtomicBoolean foreignRejected=new AtomicBoolean();
            Thread foreign=new Thread(new Runnable() {
                @Override public void run() {
                    try {
                        invoke(state,h);
                    }catch(IllegalStateException expected){
                        foreignRejected.set(true);
                    }catch(Exception exception){
                        throw new AssertionError(exception);
                    }
                }
            },"r1136-foreign-jni-owner");
            foreign.start();
            foreign.join(5000L);
            must(!foreign.isAlive() && foreignRejected.get(),
                 "native shadow admitted foreign Java8 thread");
            must((Boolean)invoke(request,h,false),
                 "shadow native disable not acknowledged");
            check(evaluate(action,h,1,5,new int[]{1,1,3,0,0,0,0}),
                  1,0,0,0,0,0,
                  "disabled C++ native shadow returned an action");

            System.out.println(
                "R1136_REAL_FIRST_PARTY_CPP_EVENT14_SHADOW_JAVA8_PASS "+
                "nativeR536=REAL originalAve=NOT_RUNNING "+
                "sourceClick=SIMULATED nativeClearProposals=1 "+
                "staleReplayDenied=1 invalidFlagsDenied=1 "+
                "foreignThreadDenied=1 shadowDisabled=1 "+
                "gameWrites=0 gameplayModule=OFF");
        } finally {
            invoke(close,h);
        }
        rejected(state,h);
        System.out.println(
            "R1136_REAL_CPP_SHADOW_JNI_OWNER_RETIRED_PASS "+
            "nativeClose=1 postCloseStateDenied=1 gameWrites=0");
    }
}
