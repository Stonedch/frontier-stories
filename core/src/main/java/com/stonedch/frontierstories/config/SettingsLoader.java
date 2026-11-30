package com.stonedch.frontierstories.config;

import com.stonedch.frontierstories.config.audio.AudioSettings;
import com.stonedch.frontierstories.config.camera.CameraSettings;
import com.stonedch.frontierstories.config.controls.ControlSettings;
import com.stonedch.frontierstories.config.display.DisplaySettings;
import com.stonedch.frontierstories.config.fonts.FontSettings;
import com.stonedch.frontierstories.config.general.GeneralSettings;
import com.stonedch.frontierstories.config.graphics.GraphicsSettings;
import com.stonedch.frontierstories.config.loading.LoadingSettings;
import com.stonedch.frontierstories.config.localization.LocalizationSettings;
import com.stonedch.frontierstories.config.palette.PaletteSettings;
import com.stonedch.frontierstories.config.skills.UnitStatsSettings;
import com.stonedch.frontierstories.config.time.GameClockSettings;
import com.stonedch.frontierstories.config.ui.InterfaceSettings;

public final class SettingsLoader {
    private static final SettingsLoader INSTANCE = new SettingsLoader();

    public final AudioSettings audio = new AudioSettings();
    public final DisplaySettings display = new DisplaySettings();
    public final CameraSettings camera = new CameraSettings();
    public final ControlSettings controls = new ControlSettings();
    public final GameClockSettings gameClock = new GameClockSettings();
    public final LoadingSettings loading = new LoadingSettings();
    public final LocalizationSettings localization = new LocalizationSettings();
    public final FontSettings fonts = new FontSettings();
    public final PaletteSettings palette = new PaletteSettings();
    public final UnitStatsSettings unitStats = new UnitStatsSettings();
    public final GeneralSettings general = new GeneralSettings();
    public final GraphicsSettings graphics = new GraphicsSettings();
    public final InterfaceSettings userInterface = new InterfaceSettings();

    private SettingsLoader() {
    }

    public static SettingsLoader getInstance() {
        return INSTANCE;
    }
}
