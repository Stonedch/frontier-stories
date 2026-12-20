package frontierstories.client.localization;

import frontierstories.client.config.LocalizationSettings;

import java.util.Locale;
import java.util.ResourceBundle;

public final class Localization {
    private static final ResourceBundle english = load(Locale.ENGLISH);

    private static Locale locale = new LocalizationSettings().locale();

    private static ResourceBundle bundle = load(locale);

    private Localization() { }

    private static ResourceBundle load(Locale language) {
        return ResourceBundle.getBundle("i18n.localize", language,
            ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
    }

    public static void setLanguage(String language) {
        locale = Locale.forLanguageTag(language);
        bundle = load(locale);
    }

    public static String languageName(String language) {
        return load(Locale.forLanguageTag(language)).getString("language.name");
    }

    public static String englishText(String key) {
        return english.getString(key);
    }

    public static String text(String key) {
        return (bundle.containsKey(key) ? bundle : english).getString(key);
    }

    public static String textOrDefault(String key, String fallback) {
        return bundle.containsKey(key) || english.containsKey(key) ? text(key) : fallback;
    }

    public static String displayName(String name) {
        return "Unnamed".equals(name) ? textOrDefault("name.unnamed", name) : name;
    }

    public static String itemName(String name) {
        return textOrDefault("item." + name, name);
    }

    public static String editorLabel(String name) {
        if (name.startsWith("sprite ")) {
            return textOrDefault("field.sprite", "sprite") + name.substring(6);
        }
        return textOrDefault("field." + name, name);
    }

    public static String format(String key, Object... args) {
        return String.format(locale, text(key), args);
    }

    public static String seasonName(String season) {
        String key = "season." + season.toLowerCase(Locale.ROOT).replace(' ', '_');
        return textOrDefault(key, season.toUpperCase(locale));
    }

    public static String speedLabel(float speed) {
        return format("time.multiplier", Float.toString(speed).replaceFirst("\\.0$", ""));
    }
}
