package frontierstories.client.config;

import frontierstories.common.config.Settings;

import java.util.List;
import java.util.Locale;

public final class InterfaceSettings extends Settings {
    public static final List<String> LANGUAGES = List.of("en", "ru");

    public static final List<String> PALETTE = List.of(
        "background", "surface", "raised", "border", "shadow",
        "text", "muted", "accent", "highlight", "danger"
    );

    private final int scalePercent;

    private final boolean showFps;

    private final int maxWindowSizePercent;

    private final int interfaceOpacityPercent;

    private final int textOpacityPercent;

    private final int windowOpacityPercent;

    private final boolean rememberWindowPositions;

    private final boolean rememberWindowSizes;

    public InterfaceSettings() {
        this(java.util.Map.of());
    }

    public InterfaceSettings(java.util.Map<String, String> overrides) {
        super("/config/interface.properties", overrides);
        if (!hasProperty("language") || !LANGUAGES.contains(language())) {
            setProperty("language", new LocalizationSettings().locale().getLanguage());
        }
        scalePercent = readInt("scale.default", 50, 150);
        showFps = readBoolean("showFps");
        maxWindowSizePercent = readInt("maxWindowSizePercent", 1, 100);
        interfaceOpacityPercent = readInt("interfaceOpacityPercent", 1, 100);
        textOpacityPercent = readInt("textOpacityPercent", 1, 100);
        windowOpacityPercent = readInt("windowOpacityPercent", 1, 100);
        rememberWindowPositions = readBoolean("rememberWindowPositions");
        rememberWindowSizes = readBoolean("rememberWindowSizes");
        for (String name : PALETTE) {
            if (!color(name).matches("#[0-9A-F]{6}")) {
                throw new IllegalArgumentException("Expected #RRGGBB for palette." + name);
            }
        }
    }

    public boolean sameTheme(InterfaceSettings other) {
        return scalePercent == other.scalePercent
            && language().equals(other.language())
            && interfaceOpacityPercent == other.interfaceOpacityPercent
            && windowOpacityPercent == other.windowOpacityPercent
            && textOpacityPercent == other.textOpacityPercent
            && PALETTE.stream().allMatch(key -> color(key).equals(other.color(key)));
    }

    public String color(String name) {
        return readString("palette." + name).toUpperCase(Locale.ROOT);
    }

    public String language() {
        return readString("language");
    }

    public boolean showFps() {
        return showFps;
    }

    public int maxWindowSizePercent() {
        return maxWindowSizePercent;
    }

    public int interfaceOpacityPercent() {
        return interfaceOpacityPercent;
    }

    public int textOpacityPercent() {
        return textOpacityPercent;
    }

    public int windowOpacityPercent() {
        return windowOpacityPercent;
    }

    public boolean rememberWindowPositions() {
        return rememberWindowPositions;
    }

    public boolean rememberWindowSizes() {
        return rememberWindowSizes;
    }

    public int scalePercent() {
        return scalePercent;
    }
}
