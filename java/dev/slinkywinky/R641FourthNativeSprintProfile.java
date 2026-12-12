package dev.slinkywinky;
import java.io.File;

/**
 * R641: separately consented, experimental 4th Forge-source action.
 * The existing three-native R546 profile NEVER implicitly enables it.
 * Only one fresh TEMP dummy/local singleplayer world can be authorized.
 */
public final class R641FourthNativeSprintProfile {
    public static final String PROPERTY="slinkywinky.r641FourthNativeSprintTrial";
    public static final String CONSENT="SLINKYWINKY_R641_FOURTH_NATIVE_SPRINT_ACTION";
    public static boolean approved(boolean fourth,
            String sprintConsent,boolean baseApproved) {
        return fourth && "1".equals(sprintConsent) && baseApproved;
    }
    public static boolean current(String username,File directory) {
        return approved(Boolean.getBoolean(PROPERTY),System.getenv(CONSENT),
            R546ThreeNativeProfile.current(username,directory));
    }
    private R641FourthNativeSprintProfile(){}
}
