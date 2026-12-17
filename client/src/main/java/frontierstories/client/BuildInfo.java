package frontierstories.client;

import java.util.ResourceBundle;

public final class BuildInfo {
    public static final String BUILD_NUMBER = ResourceBundle.getBundle("build-info").getString("buildNumber");

    private BuildInfo() { }
}
