package dev.slinkywinky;

import java.io.File;
import java.io.IOException;

/**
 * R539: explicit shared local profile for two separate already-existing
 * genuine native-module/game-field paths:
 * No Jump Delay (R533/R534) and No Hit Delay (R536/R537/R538).
 *
 * This does NOT enable any module or relax original-client admission.
 * It authenticates an isolated, named disposable game directory only.
 */
public final class R539UnifiedLocalProfile {
    public static final String PROPERTY="slinkywinky.r539UnifiedNativeProfile";
    public static final String CONSENT="SLINKYWINKY_R539_UNIFIED_NATIVE_ACTIONS";
    public static final String USER="R539Offline";
    private static final String PREFIX=
        "slinkywinky-r539-independent-forge-";

    public static boolean approved(boolean unifiedFlag,
            boolean jumpOptIn,boolean hitOptIn,
            String consent,String username,File gameDirectory) {
        if(!unifiedFlag || !jumpOptIn || !hitOptIn ||
           !"1".equals(consent) || !USER.equals(username) ||
           gameDirectory==null)
            return false;
        try {
            File tmp=new File(System.getProperty("java.io.tmpdir"))
                .getCanonicalFile();
            File game=gameDirectory.getCanonicalFile();
            File parent=game.getParentFile();
            String name=game.getName();
            if(parent==null || !parent.equals(tmp) ||
               !name.startsWith(PREFIX))
                return false;
            String suffix=name.substring(PREFIX.length());
            if(suffix.length()<8 || suffix.length()>80)
                return false;
            for(int i=0;i<suffix.length();i++) {
                char c=suffix.charAt(i);
                if(!((c>='0'&&c<='9') ||
                     (c>='A'&&c<='Z') ||
                     (c>='a'&&c<='z') ||
                     c=='-' || c=='_'))
                    return false;
            }
            return true;
        }catch(IOException unavailable) {
            return false;
        }catch(SecurityException unavailable) {
            return false;
        }
    }

    /** Caller passes exact Forge/Minecraft runtime flags and context. */
    public static boolean current(String username,File gameDirectory) {
        return approved(Boolean.getBoolean(PROPERTY),
            Boolean.getBoolean("slinkywinky.r533NaturalJumpTrial"),
            Boolean.getBoolean("slinkywinky.r537NoHitDelayTrial"),
            System.getenv(CONSENT),username,gameDirectory);
    }
    private R539UnifiedLocalProfile(){}
}
