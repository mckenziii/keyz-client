package free.minced.addition;

import free.minced.primary.IHolder;

public class ProfileHandler implements IHolder {
    private static final String username = "User";
    private static final String subscribe = "Never";
    private static final String build = "Free";
    /**
     * The jar's own version (mod_version in gradle.properties), e.g. "1.0".
     */
    private static final String version = free.minced.platform.Platform.modVersion();

    public static String getUsername() {
        return ProfileHandler.username;
    }

    public static String getSubscribe() {
        return ProfileHandler.subscribe;
    }

    public static String getBuild() {
        return ProfileHandler.build;
    }

    /**
     * The jar's own version (mod_version in gradle.properties), e.g. "1.0".
     */
    public static String getVersion() {
        return ProfileHandler.version;
    }
}
