package frontierstories.client.ui.kit;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import frontierstories.client.input.BindingCapture;
import frontierstories.client.input.InputActions;
import frontierstories.client.input.InputBinding;
import com.badlogic.gdx.graphics.Cursor.SystemCursor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import frontierstories.client.config.InterfaceSettings;
import frontierstories.client.config.SessionSettings;
import frontierstories.client.ui.kit.window.ModalWindow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import com.badlogic.gdx.math.Rectangle;

public final class UiStage extends Stage {
    private final BindingCapture capture = new BindingCapture();

    private final SessionSettings session;

    private UiTheme theme;

    private Runnable rebuild;

    private Runnable refresh = () -> { };

    private final Map<Class<?>, Rectangle> previousWindows = new HashMap<>();

    public UiStage(SessionSettings session) {
        this(session, new UiTheme(session.ui()));
    }

    private UiStage(SessionSettings session, UiTheme theme) {
        super(viewport(session.ui().scalePercent()), new UiBatch(theme));
        this.session = session;
        this.theme = theme;
    }

    public BindingCapture bindingCapture() { return capture; }

    public boolean isMenuKey(int keycode) {
        if (keycode != Input.Keys.ESCAPE && getKeyboardFocus() instanceof TextField) return false;
        return session.controls().bindings(InputActions.MENU).contains(new InputBinding(InputBinding.Type.KEY, keycode));
    }

    public SessionSettings session() { return session; }

    public void onRebuild(Runnable rebuild) { this.rebuild = rebuild; }

    public void onSettingsChanged(Runnable refresh) { this.refresh = refresh; }

    public void refreshSettings() {
        refresh.run();
        for (var actor : getActors()) {
            if (actor instanceof ModalWindow window) window.fitToStage();
        }
    }

    public boolean wasOpen(Class<? extends ModalWindow> type) {
        return previousWindows.containsKey(type);
    }

    public void rebuild() {
        var old = theme;
        for (var actor : getActors()) {
            if (actor instanceof ModalWindow window) {
                previousWindows.put(window.getClass(), new Rectangle(window.getX(), window.getY(),
                    window.getWidth(), window.getHeight()));
            }
        }
        theme = new UiTheme(settings());
        clear();
        ((UiBatch) getBatch()).setTheme(theme);
        ((ScreenViewport) getViewport()).setUnitsPerPixel(100f / settings().scalePercent());
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        rebuild.run();
        previousWindows.clear();
        old.dispose();
    }

    private static ScreenViewport viewport(int scalePercent) {
        var viewport = new ScreenViewport();
        viewport.setUnitsPerPixel(100f / scalePercent);
        return viewport;
    }

    @Override
    public boolean keyDown(int keycode) {
        boolean editing = getKeyboardFocus() instanceof TextField;
        return super.keyDown(keycode) || editing;
    }

    @Override
    public boolean touchDown(int x, int y, int pointer, int button) {
        if (getKeyboardFocus() instanceof TextField) setKeyboardFocus(null);
        return super.touchDown(x, y, pointer, button);
    }

    public InterfaceSettings settings() {
        return session.ui();
    }

    public UiTheme theme() {
        return theme;
    }

    public boolean hasModal() { return topModal() != null; }

    private ModalWindow topModal() {
        var actors = getActors();
        for (int i = actors.size - 1; i >= 0; i--) {
            if (actors.get(i) instanceof ModalWindow window) return window;
        }
        return null;
    }

    public void showModal(ModalWindow window) {
        if (window.getStage() != this) {
            var anchor = topModal();
            addActor(window);
            boolean centered = window.layoutOnOpen();
            var bounds = previousWindows.get(window.getClass());
            if (bounds != null) {
                if (settings().rememberWindowSizes()) window.setSize(bounds.width, bounds.height);
                if (settings().rememberWindowPositions()) {
                    window.setPosition(bounds.x, bounds.y);
                    centered = false;
                }
                window.fitToStage();
            }
            if (anchor != null) placeBeside(window, anchor, centered);
        }
        window.toFront();
        setKeyboardFocus(window);
    }

    private void placeBeside(ModalWindow window, ModalWindow anchor, boolean centered) {
        float width = window.getWidth();
        float height = window.getHeight();
        float maxX = getWidth() - width;
        float maxY = getHeight() - height;
        float centerX = anchor.getX() + (anchor.getWidth() - width) / 2;
        float centerY = anchor.getY() + (anchor.getHeight() - height) / 2;
        var candidate = new Rectangle(window.getX(), window.getY(), width, height);
        var occupied = new ArrayList<Rectangle>();
        var xs = new ArrayList<Float>();
        var ys = new ArrayList<Float>();
        ys.add(Math.clamp(centerY, 0, maxY));
        for (var actor : getActors()) {
            if (!(actor instanceof ModalWindow other) || other == window || !other.isVisible()) continue;
            occupied.add(new Rectangle(other.getX(), other.getY(), other.getWidth(), other.getHeight()));
            xs.add(other.getRight());
            xs.add(other.getX() - width);
            ys.add(other.getY() - height);
            ys.add(other.getTop());
        }
        if (!centered && occupied.stream().noneMatch(candidate::overlaps)) return;
        double nearest = Double.POSITIVE_INFINITY;
        for (float x : xs) {
            if (x < 0 || x > maxX) continue;
            if (x < anchor.getRight() && x + width > anchor.getX()) continue;
            for (float y : ys) {
                if (y < 0 || y > maxY) continue;
                if (y >= anchor.getTop() || y + height <= anchor.getY()) continue;
                double distance = Math.hypot(x - centerX, y - centerY);
                if (distance >= nearest) continue;
                candidate.setPosition(x, y);
                if (occupied.stream().anyMatch(candidate::overlaps)) continue;
                nearest = distance;
                window.setPosition(x, y);
            }
        }
    }

    public void dismissModal(ModalWindow window) {
        if (window.getStage() != this) return;
        window.remove();
        Gdx.graphics.setSystemCursor(SystemCursor.Arrow);
        if (getKeyboardFocus() == null) setKeyboardFocus(topModal());
    }

    public void resize(int width, int height) {
        getViewport().update(width, height, true);
        for (var actor : getActors()) {
            if (actor instanceof ModalWindow window) window.fitToStage();
        }
    }

    public boolean closeTopModal() {
        var actors = getActors();
        for (int i = actors.size - 1; i >= 0; i--) {
            if (actors.get(i) instanceof SelectBox.SelectBoxScrollPane<?> dropdown
                    && dropdown.getSelectBox().getList().isTouchable()) {
                dropdown.hide();
                return true;
            }
        }
        var window = topModal();
        if (window == null) return false;
        window.requestClose();
        return true;
    }

    @Override
    public void dispose() {
        theme.dispose();
        getBatch().dispose();
        super.dispose();
    }
}
