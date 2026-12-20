package frontierstories.client.config;

import com.badlogic.gdx.utils.Disposable;
import frontierstories.client.audio.AudioService;
import frontierstories.client.localization.Localization;

public final class SessionSettings {
    public interface Display extends Disposable {
        int maxSamples();

        void apply(GraphicsSettings next);

        void beginFrame();

        void endFrame();
    }

    private final Display display;

    private final AudioService audioService;

    private UserSettings settings;

    private final DeveloperSettings defaults = DeveloperSettings.defaults();

    private DeveloperSettings developer = defaults;

    public DeveloperSettings developer() { return general().developerMode() ? developer : defaults; }

    public void setDeveloper(DeveloperSettings developer) { this.developer = developer; }

    public SessionSettings(Display display, AudioService audioService, UserSettings settings) {
        this.settings = settings;
        Localization.setLanguage(settings.ui().language());
        this.display = display;
        this.audioService = audioService;
    }

    public ControlSettings controls() { return settings.controls(); }

    public InterfaceSettings ui() { return settings.ui(); }

    public GeneralSettings general() { return settings.general(); }

    public AudioSettings audio() { return settings.audio(); }

    public GraphicsSettings graphics() { return settings.graphics(); }

    public int maxSamples() { return display.maxSamples(); }

    public UserSettings apply(GeneralSettings general, InterfaceSettings ui, GraphicsSettings graphics, AudioSettings audio,
                              ControlSettings controls) {
        if (!graphics().sameValues(graphics)) display.apply(graphics);
        if (!audio().sameValues(audio)) audioService.apply(audio);
        if (!ui().language().equals(ui.language())) Localization.setLanguage(ui.language());
        settings = new UserSettings(general, ui().sameValues(ui) ? ui() : ui, graphics, audio, new ControlSettings(controls));
        return settings;
    }
}
