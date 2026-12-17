package frontierstories.client.config;

import frontierstories.common.config.Settings;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;

public record UserSettings(GeneralSettings general, InterfaceSettings ui, GraphicsSettings graphics,
                           AudioSettings audio, ControlSettings controls) {
    private static final Path DIRECTORY = Path.of(System.getProperty("user.home"), ".frontier-stories", "settings");

    public static UserSettings initialize() {
        return new UserSettings(initialize("general", GeneralSettings::new), initialize("interface", InterfaceSettings::new),
            initialize("graphics", GraphicsSettings::new), initialize("audio", AudioSettings::new),
            initialize("controls", ControlSettings::new));
    }

    private static <T extends Settings> T initialize(String name, Function<Map<String, String>, T> create) {
        Path file = DIRECTORY.resolve(name + ".properties");
        T settings;
        try (var reader = Files.newBufferedReader(file)) {
            var properties = new Properties();
            properties.load(reader);
            var values = new HashMap<String, String>();
            properties.stringPropertyNames().forEach(key -> values.put(key, properties.getProperty(key)));
            settings = create.apply(values);
        } catch (NoSuchFileException missing) {
            settings = create.apply(Map.of());
        } catch (IOException | IllegalArgumentException error) {
            System.getLogger(UserSettings.class.getName()).log(System.Logger.Level.WARNING, "Using defaults for " + file, error);
            return create.apply(Map.of());
        }
        try {
            write(name, settings);
        } catch (IOException error) {
            System.getLogger(UserSettings.class.getName()).log(System.Logger.Level.WARNING, "Cannot save " + file, error);
        }
        return settings;
    }

    public void save() throws IOException {
        write("general", general);
        write("interface", ui);
        write("graphics", graphics);
        write("audio", audio);
        write("controls", controls);
    }

    private static void write(String name, Settings settings) throws IOException {
        Files.createDirectories(DIRECTORY);
        Path file = DIRECTORY.resolve(name + ".properties");
        Path temp = Files.createTempFile(DIRECTORY, name, ".tmp");
        try {
            var properties = new Properties();
            properties.putAll(settings.values());
            var writer = new StringWriter();
            properties.store(writer, null);
            // Properties.store always prepends a timestamp when no comment is supplied.
            String content = writer.toString();
            Files.writeString(temp, content.substring(content.indexOf('\n') + 1));
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
