package dev.slinkywinky.instrument;

/**
 * R473: dormant original-renderer-to-action bridge. No production code
 * calls admit(): even a SHA-verified offline weave cannot enable gameplay.
 */
public final class OriginalNoHurtCam189RenderHooks {
    private static final class Lease {
        final Thread owner=Thread.currentThread();
        final OriginalNoHurtCam189RenderTransaction transaction;
        final long generation;
        boolean inFrame;
        Lease(OriginalNoHurtCam189RenderTransaction transaction,long generation){
            this.transaction=transaction;
            this.generation=generation;
        }
    }
    private static volatile Lease active;

    /** Future original renderer and native-owner admission must both agree. */
    static synchronized boolean admit(OriginalNoHurtCam189RenderTransaction txn,
                                      long generation,boolean sourcePinned,
                                      boolean actionPermission,
                                      boolean nativeOwnerSelected){
        if(!sourcePinned || !actionPermission || !nativeOwnerSelected ||
           generation<=0 || txn==null || active!=null)
            return false;
        txn.entered(); // fail if caller does not own the original transaction
        if(txn.isClosed())return false;
        active=new Lease(txn,generation);
        return true;
    }

    /** R473 codegen places this INSIDE the protected bfk method region. */
    public static void onEnter(){
        Lease lease=active;
        if(lease==null)return;
        if(Thread.currentThread()!=lease.owner)
            throw new IllegalStateException("Foreign original renderer entry");
        if(lease.inFrame)throw new IllegalStateException("Reentrant renderer");
        final boolean admitted=lease.transaction.preFrame(
            lease.generation,true,true);
        lease.inFrame=admitted;
        if(!admitted && lease.transaction.isClosed())
            active=null;
    }

    public static void onExit(){
        Lease lease=active;
        if(lease==null || !lease.inFrame)return;
        if(Thread.currentThread()!=lease.owner)
            throw new IllegalStateException("Foreign original renderer exit");
        if(!lease.transaction.postFrame(lease.generation))
            throw new IllegalStateException("Unpaired original renderer exit");
        lease.inFrame=false;
        if(lease.transaction.isClosed())active=null;
    }

    /** Never replace the original Java Throwable, even on restore failure. */
    public static void onThrowable(Throwable original){
        if(original==null)return;
        Lease lease=active;
        if(lease==null)return;
        if(Thread.currentThread()!=lease.owner){
            original.addSuppressed(new IllegalStateException(
                "Foreign renderer restoration owner"));
            return;
        }
        try {
            if(lease.inFrame){
                int previous=original.getSuppressed().length;
                if(!lease.transaction.exceptionalExit(
                        lease.generation,original) &&
                   original.getSuppressed().length==previous)
                    original.addSuppressed(new IllegalStateException(
                        "Original renderer exception restoration unverified"));
            } else if(lease.transaction.hasPendingRestore()){
                // Covers an entry callback which wrote MAX but threw
                // before it could return an admitted in-frame receipt.
                lease.transaction.close();
            }
            if(lease.transaction.isClosed())active=null;
        }catch(Throwable restorationFailure){
            if(restorationFailure!=original)
                original.addSuppressed(restorationFailure);
        }finally{lease.inFrame=false;}
    }

    /** May only be called by the previously admitted render owner. */
    static synchronized void retire(){
        Lease lease=active;
        if(lease==null)return;
        if(Thread.currentThread()!=lease.owner)
            throw new IllegalStateException("Foreign renderer retirement");
        lease.transaction.close();
        active=null;
    }
    private OriginalNoHurtCam189RenderHooks(){}
}
