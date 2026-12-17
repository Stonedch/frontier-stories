package frontierstories.client.ui.components;

import com.badlogic.gdx.utils.Align;
import frontierstories.client.BuildInfo;
import frontierstories.client.localization.Localization;
import frontierstories.client.ui.kit.UiTheme;
import frontierstories.client.ui.kit.text.UiLabel;

public final class VersionLabel extends UiLabel {
    public VersionLabel(UiTheme theme) {
        super(Localization.format("menu.buildNumber", BuildInfo.BUILD_NUMBER), theme.title, Align.right);
    }
}
