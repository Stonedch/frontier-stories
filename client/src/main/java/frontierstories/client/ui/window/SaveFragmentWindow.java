package frontierstories.client.ui.window;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.text.UiLabel;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import frontierstories.common.ecs.EntityRegistry;
import frontierstories.client.ui.kit.window.ModalWindow;
import frontierstories.client.ui.window.FragmentWindow.FragmentFile;
import frontierstories.common.simulation.TileFragment;
import frontierstories.common.simulation.TileMap;

import java.io.IOException;

import static frontierstories.client.localization.Localization.text;

public final class SaveFragmentWindow extends ModalWindow {
    private final TileMap map;

    private final TextField key;

    private final TextField name;

    private final UiLabel status;

    private final UiLabel title;

    private FragmentFile current;

    private final EntityRegistry entities;

    private final Table blocker = new Table();

    private final Table actions = new Table();

    private final Runnable back;

    private Runnable exit;

    public SaveFragmentWindow(UiStage stage, TileMap map, EntityRegistry entities, FragmentFile selected, UiLabel title, Runnable back) {
        super(stage, 350, text("menu.fragmentEditor"));
        this.entities = entities;
        blocker.setFillParent(true);
        blocker.setTouchable(Touchable.enabled);
        blocker.setBackground(stage.theme().swatch("00000088"));
        this.map = map;
        this.back = back;
        this.title = title;
        current = selected;
        var theme = stage.theme();
        key = new TextField(selected == null ? "" : selected.fragment().key(), theme.textField);
        name = new TextField(savedName(), theme.textField);
        status = new UiLabel("", theme.label, Align.left);
        status.setWrap(true);
        content.top().defaults().growX().space(6);
        content.add(new UiLabel(text("editor.key"), theme.label, Align.left)).row();
        content.add(key).height(34).row();
        content.add(new UiLabel(text("editor.name"), theme.label, Align.left)).row();
        content.add(name).height(34).row();
        content.add(status).width(340).height(0).space(0).row();
        content.add(actions).height(120);
        updateTitle();
    }

    private String savedName() {
        return current == null || current.fragment().name() == null ? "" : current.fragment().name();
    }

    private void updateTitle() {
        title.setText(current == null ? text("editor.new") : current.fragment().key()
            + (savedName().isEmpty() ? "" : " / " + savedName()));
    }

    @Override
    public void open() {
        configure(null);
    }

    private void showStatus(String message) {
        float previous = getPrefHeight();
        status.setText(message);
        content.getCell(status).height(message.isEmpty() ? 0 : 48);
        invalidateHierarchy();
        if (getStage() != null) {
            setHeight(getHeight() + getPrefHeight() - previous);
            fitToStage();
        }
    }

    private void configure(Runnable leave) {
        exit = leave;
        var theme = stage.theme();
        showStatus(leave == null ? "" : text("fragment.unsaved"));
        actions.clear();
        actions.defaults().growX().height(36).space(6);
        if (blocker.getStage() == null) stage.addActor(blocker);
        if (leave == null) {
            actions.add(new UiButton(text("editor.save"), theme.primary, () -> save(false))).row();
            actions.add(new UiButton(text("editor.copy"), theme.primary, () -> save(true))).row();
            actions.add(new UiButton(text("menu.mainMenu"), theme.danger, () -> guard(back)));
        } else {
            actions.add(new UiButton(text("fragment.saveExit"), theme.primary, () -> save(false))).row();
            actions.add(new UiButton(text("fragment.discard"), theme.danger, () -> {
                requestClose();
                leave.run();
            })).row();
            actions.add(new UiButton(text("ui.cancel"), theme.primary, this::requestClose));
        }
        invalidateHierarchy();
        super.open();
    }

    @Override
    public void requestClose() {
        exit = null;
        showStatus("");
        blocker.remove();
        super.requestClose();
    }

    private void guard(Runnable action) {
        if (changed()) configure(action);
        else action.run();
    }

    private boolean changed() {
        if (current == null) {
            return !map.tiles().isEmpty() || entities.entities().iterator().hasNext()
                || !key.getText().isBlank() || !name.getText().isBlank();
        }
        var saved = current.fragment();
        if (!key.getText().equals(saved.key()) || !name.getText().equals(savedName())) return true;
        if (!saved.matches(entities)) return true;
        if (saved.tiles().size() != map.tiles().size()) return true;
        for (var entry : saved.tiles()) {
            var tile = map.get(new TileMap.Cell(entry.x(), entry.y()));
            if (tile == null || !tile.id().toString().equals(entry.id())) return true;
        }
        return false;
    }

    private void save(boolean copy) {
        if (key.getText().isBlank()) {
            showStatus(text("editor.invalid"));
            return;
        }
        var fragment = TileFragment.from(key.getText(), name.getText(), map, entities);
        var target = copy || current == null ? FragmentFile.create(fragment) : new FragmentFile(current.file(), fragment);
        try {
            fragment.write(target.file());
            current = target;
            key.setText(fragment.key());
            name.setText(savedName());
            updateTitle();
            showStatus(text("editor.saved"));
            if (exit != null) {
                var leave = exit;
                requestClose();
                leave.run();
            }
        } catch (IOException error) {
            Gdx.app.error("FragmentEditor", target.file().toString(), error);
            showStatus(text("editor.error"));
        }
    }
}
