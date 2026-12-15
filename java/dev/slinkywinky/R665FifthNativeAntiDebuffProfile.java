package dev.slinkywinky;
import java.io.File;

/**
 * R665 isolated Forge-only Anti Debuff native action, NOT the original
 * SlinkyWinky event18 hook. No default activation. A separate fifth
 * consent does not imply enabling the fourth Sprint trial.
 */
public final class R665FifthNativeAntiDebuffProfile {
    public static final String PROPERTY=
        "slinkywinky.r665FifthNativeAntiDebuffTrial";
    public static final String CONSENT=
        "SLINKYWINKY_R665_FIFTH_NATIVE_ANTIDEBUFF_ACTION";
    public static boolean approved(boolean requested,String consent,
            boolean threeNativeSource) {
        return requested && "1".equals(consent) && threeNativeSource;
    }
    public static boolean current(String username,File directory) {
        return approved(Boolean.getBoolean(PROPERTY),System.getenv(CONSENT),
            R546ThreeNativeProfile.current(username,directory));
    }
    private R665FifthNativeAntiDebuffProfile(){}
}
