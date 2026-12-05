// R462: an exact Lave; / s()V method in a disposable JVM,
// NOT Mojang's Minecraft class and NOT an original game launch.
// Only a private CI process executes this synthetic tick method.
public final class R462NativeTickTarget {
    public static void main(String[] args) throws Exception {
        if(!"1".equals(System.getenv("SLINKYWINKY_R462_TICK_FIXTURE")))
            throw new IllegalStateException("R462 isolated fixture opt-in absent");
        final ave game=new ave();
        game.s(); // the exact obfuscated signature exists before attach
        System.out.println("R462_DISPOSABLE_AVE_READY");
        System.out.flush();
        for(int i=0;i<1600;++i) {
            game.s();
            Thread.sleep(20L);
        }
        System.out.println("R462_DISPOSABLE_AVE_EXIT ticks="+ave.ticks);
    }
}
final class ave {
    static volatile long ticks;
    public void s() {
        ++ticks;
    }
}
