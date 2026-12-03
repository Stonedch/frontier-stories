package com.stonedch.frontierstories.ui.kit;

import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.stonedch.frontierstories.config.palette.PaletteSettings;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

import java.util.function.Consumer;

public record UiStyle(PaletteSettings palette, UiFonts fonts, UiDrawables drawables, Consumer<Button> buttonSounds) {
    public void bindSound(Button button) {
        buttonSounds.accept(button);
    }
}
