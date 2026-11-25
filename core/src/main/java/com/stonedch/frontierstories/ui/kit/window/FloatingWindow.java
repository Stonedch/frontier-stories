package com.stonedch.frontierstories.ui.kit.window;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Cursor.SystemCursor;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.button.DangerButton;
import com.stonedch.frontierstories.ui.kit.drawable.FramedDrawable;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

public class FloatingWindow extends Dialog {
    private static final float RESIZE_EDGE = 6f;
    private static final float RESIZE_CORNER = 10f;
    private static final float OPEN_WIDTH_SCALE = 1.5f;
    private static final InputListener CLOSE_TOP_WINDOW = new InputListener() {
        @Override
        public boolean keyDown(InputEvent event, int keycode) {
            if (keycode != Keys.ESCAPE) {
                return false;
            }
            var stage = event.getStage();
            var window = topWindow(stage);
            if (window == null) {
                return false;
            }
            event.stop();
            window.hide(null);
            var next = topWindow(stage);
            if (next != null) {
                stage.setKeyboardFocus(next);
            }
            return true;
        }
    };

    protected FloatingWindow(String caption) {
        super(caption, windowStyle());
        setModal(false);
        setMovable(true);
        pad(40f, 16f, 14f, 16f);
        getContentTable().top();
        addCaptureListener(new ResizeListener());

        var palette = SettingsLoader.getInstance().palette;
        var close = new DangerButton("×", UiFonts.getInstance().primary(), palette, UiDrawables.getInstance());
        close.pad(0f);
        close.getLabel().setAlignment(Align.center);
        getTitleLabel().setEllipsis(true);
        getTitleTable().add(close).size(32f, 26f).padLeft(12f);
        close.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                hide(null);
            }
        });
    }

    public void open(Stage stage) {
        stage.addCaptureListener(CLOSE_TOP_WINDOW);
        if (getStage() == stage) {
            toFront();
            stage.setKeyboardFocus(this);
            return;
        }
        var scrollFocus = stage.getScrollFocus();
        show(stage, null);
        if (!isModal()) {
            stage.setScrollFocus(scrollFocus);
        }
        float width = Math.min(stage.getWidth(), getMinWidth() * OPEN_WIDTH_SCALE);
        float height = Math.min(stage.getHeight(), getMinHeight());
        setBounds(Math.round((stage.getWidth() - width) / 2f),
            Math.round((stage.getHeight() - height) / 2f), width, height);
        validate();
    }

    private static FloatingWindow topWindow(Stage stage) {
        var actors = stage.getActors();
        for (int index = actors.size - 1; index >= 0; index--) {
            if (actors.get(index) instanceof FloatingWindow window && window.isVisible()) {
                return window;
            }
        }
        return null;
    }

    @Override
    protected void drawStageBackground(Batch batch, float parentAlpha, float x, float y, float width, float height) {
        if (isModal()) {
            super.drawStageBackground(batch, parentAlpha, x, y, width, height);
        }
    }

    @Override
    public float getMinWidth() {
        return Math.max(super.getMinWidth(), getTitleTable().getPrefWidth() + getPadX());
    }

    @Override
    public void hide(Action action) {
        Gdx.graphics.setSystemCursor(SystemCursor.Arrow);
        super.hide(action);
    }

    private int resizeEdges(float x, float y) {
        float right = getWidth() - x;
        float top = getHeight() - y;
        if (x < 0f || right < 0f || y < 0f || top < 0f) {
            return 0;
        }
        float horizontalBand = Math.min(y, top) < RESIZE_CORNER ? RESIZE_CORNER : RESIZE_EDGE;
        float verticalBand = Math.min(x, right) < RESIZE_CORNER ? RESIZE_CORNER : RESIZE_EDGE;
        int horizontal = x < horizontalBand ? Align.left : right < horizontalBand ? Align.right : 0;
        int vertical = y < verticalBand ? Align.bottom : top < verticalBand ? Align.top : 0;
        return horizontal | vertical;
    }

    private static SystemCursor cursorFor(int edges) {
        return switch (edges) {
            case Align.left, Align.right -> SystemCursor.HorizontalResize;
            case Align.top, Align.bottom -> SystemCursor.VerticalResize;
            case Align.topLeft, Align.bottomRight -> SystemCursor.NWSEResize;
            case Align.topRight, Align.bottomLeft -> SystemCursor.NESWResize;
            default -> SystemCursor.Arrow;
        };
    }

    private final class ResizeListener extends InputListener {
        private final Rectangle start = new Rectangle();
        private float pointerX;
        private float pointerY;
        private int edges;

        @Override
        public boolean mouseMoved(InputEvent event, float x, float y) {
            Gdx.graphics.setSystemCursor(cursorFor(resizeEdges(x, y)));
            return false;
        }

        @Override
        public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
            if (pointer == -1 && edges == 0 && (toActor == null || !toActor.isDescendantOf(FloatingWindow.this))) {
                Gdx.graphics.setSystemCursor(SystemCursor.Arrow);
            }
        }

        @Override
        public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
            if (button != Buttons.LEFT || edges != 0) {
                return false;
            }
            edges = resizeEdges(x, y);
            if (edges == 0) {
                return false;
            }
            start.set(getX(), getY(), getWidth(), getHeight());
            pointerX = event.getStageX();
            pointerY = event.getStageY();
            event.stop();
            return true;
        }

        @Override
        public void touchDragged(InputEvent event, float x, float y, int pointer) {
            float dx = event.getStageX() - pointerX;
            float dy = event.getStageY() - pointerY;
            float left = start.x;
            float right = start.x + start.width;
            float bottom = start.y;
            float top = start.y + start.height;
            float stageWidth = getStage().getWidth();
            float stageHeight = getStage().getHeight();
            float minWidth = Math.min(stageWidth, getMinWidth());
            float minHeight = Math.min(stageHeight, getMinHeight());
            if ((edges & Align.left) != 0) {
                left = MathUtils.clamp(left + dx, 0f, Math.max(0f, right - minWidth));
            } else if ((edges & Align.right) != 0) {
                right = MathUtils.clamp(right + dx, Math.min(stageWidth, left + minWidth), stageWidth);
            }
            if ((edges & Align.bottom) != 0) {
                bottom = MathUtils.clamp(bottom + dy, 0f, Math.max(0f, top - minHeight));
            } else if ((edges & Align.top) != 0) {
                top = MathUtils.clamp(top + dy, Math.min(stageHeight, bottom + minHeight), stageHeight);
            }
            setBounds(left, bottom, right - left, top - bottom);
        }

        @Override
        public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
            edges = 0;
            Gdx.graphics.setSystemCursor(event.isTouchFocusCancel() ? SystemCursor.Arrow : cursorFor(resizeEdges(x, y)));
        }
    }

    private static WindowStyle windowStyle() {
        var palette = SettingsLoader.getInstance().palette;
        var drawables = UiDrawables.getInstance();
        var style = new WindowStyle(UiFonts.getInstance().primary(), new Color(palette.text),
            new FramedDrawable(drawables, palette.background, palette.border));
        style.stageBackground = new BaseDrawable() {
            private final Color shade = new Color(0f, 0f, 0f, 0.45f);

            @Override
            public void draw(Batch batch, float x, float y, float width, float height) {
                drawables.rectangle(batch, x, y, width, height, shade, batch.getColor().a);
            }
        };
        return style;
    }
}
