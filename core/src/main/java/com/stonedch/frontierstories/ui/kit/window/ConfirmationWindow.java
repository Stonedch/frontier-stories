package com.stonedch.frontierstories.ui.kit.window;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.DangerButton;
import com.stonedch.frontierstories.ui.kit.button.UiButton;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;
import com.stonedch.frontierstories.ui.kit.text.UiLabel;

public class ConfirmationWindow extends FloatingWindow {
    private final Runnable onCancel;

    public ConfirmationWindow(String title, String prompt, String confirmText, Runnable onConfirm) {
        this(title, prompt, confirmText, onConfirm, null);
    }

    public ConfirmationWindow(String title, String prompt, String confirmText, Runnable onConfirm, Runnable onCancel) {
        super(title);
        this.onCancel = onCancel;
        setModal(true);

        var localization = Localization.getInstance();
        var palette = SettingsLoader.getInstance().palette;
        var font = UiFonts.getInstance().primary();
        var drawables = UiDrawables.getInstance();
        var cancel = new UiButton(localization.get("ui.cancel"), font, palette, drawables);
        var confirm = new DangerButton(confirmText, font, palette, drawables);
        cancel.pad(0f, 18f, 0f, 18f);
        confirm.pad(0f, 18f, 0f, 18f);
        cancel.getLabel().setAlignment(Align.center);
        confirm.getLabel().setAlignment(Align.center);

        cancel.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                requestClose();
            }
        });
        confirm.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                hide(null);
                onConfirm.run();
            }
        });

        var content = getContentTable();
        content.add(new UiLabel(prompt, font, palette.text)).growX().padBottom(18f).row();
        content.add(cancel).growX().height(38f).padBottom(8f).row();
        content.add(confirm).growX().height(38f);
    }

    @Override
    protected void requestClose() {
        super.requestClose();
        if (onCancel != null) {
            onCancel.run();
        }
    }
}
