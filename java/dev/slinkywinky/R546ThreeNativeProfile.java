package dev.slinkywinky;
import java.io.File;

/** Extra TEMP-only opt-in for No Slow on top of R539's two modules. */
public final class R546ThreeNativeProfile {
    public static final String PROPERTY="slinkywinky.r546ThreeNativeModuleTrial";
    public static final String CONSENT="SLINKYWINKY_R546_THREE_NATIVE_ACTIONS";

    public static boolean approved(boolean triple,boolean agent,
            boolean unified,boolean jump,boolean hit,
            String baseConsent,String extraConsent,
            String user,File directory) {
        return triple && agent && "1".equals(extraConsent) &&
            R539UnifiedLocalProfile.approved(
                unified,jump,hit,baseConsent,user,directory);
    }
    public static boolean current(String user,File directory) {
        return approved(Boolean.getBoolean(PROPERTY),
            Boolean.getBoolean("slinkywinky.r214NoSlowAgent"),
            Boolean.getBoolean(R539UnifiedLocalProfile.PROPERTY),
            Boolean.getBoolean("slinkywinky.r533NaturalJumpTrial"),
            Boolean.getBoolean("slinkywinky.r537NoHitDelayTrial"),
            System.getenv(R539UnifiedLocalProfile.CONSENT),
            System.getenv(CONSENT),user,directory);
    }
    // Premain has no Minecraft session yet; launcher sets user.dir to gameDir.
    public static boolean agentAllowed() {
        return current(R539UnifiedLocalProfile.USER,
            new File(System.getProperty("user.dir")));
    }
    private R546ThreeNativeProfile() {}
}
