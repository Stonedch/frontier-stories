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
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.stonedch.frontierstories.audio.UserInterfaceAudio;
import com.stonedch.frontierstories.config.SettingsLoader;
import com.stonedch.frontierstories.localization.Localization;
import com.stonedch.frontierstories.render.font.UiFonts;
import com.stonedch.frontierstories.ui.kit.drawable.FramedDrawable;
import com.stonedch.frontierstories.ui.kit.drawable.UiDrawables;

public class FloatingWindow extends Dialog {
    private static final float RESIZE_EDGE = 6f;
    private static final float RESIZE_CORNER = 10f;
    private static final float HEADER_HEIGHT = 38f;
    private static final float HORIZONTAL_PADDING = 20f;
    private static final float MODAL_SCROLL_PADDING = 12f;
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
            window.requestClose();
            var next = topWindow(stage);
            if (next != null) {
                stage.setKeyboardFocus(next);
            }
            return true;
        }
    };
    private String language;

    protected FloatingWindow(String caption) {
        super(caption, windowStyle());
        setModal(false);
        setMovable(true);
        pad(HEADER_HEIGHT + 12f, HORIZONTAL_PADDING, 20f, HORIZONTAL_PADDING);
        getContentTable().top();
        addCaptureListener(new ResizeListener());

        var palette = SettingsLoader.getInstance().palette;
        var drawables = UiDrawables.getInstance();
        var closeStyle = new TextButton.TextButtonStyle(null,
            new FramedDrawable(drawables, palette.surface, palette.border), null, UiFonts.getInstance().primary());
        closeStyle.fontColor = new Color(palette.mutedText);
        closeStyle.overFontColor = new Color(palette.text);
        var close = new TextButton("×", closeStyle);
        UserInterfaceAudio.bind(close);
        getTitleLabel().setEllipsis(true);
        getTitleTable().padBottom(getPadTop() - HEADER_HEIGHT);
        getTitleTable().add(close).size(32f, 28f).padLeft(16f);
        close.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                requestClose();
            }
        });
    }

    protected ScrollPane verticalScrollPane(Actor content) {
        var palette = SettingsLoader.getInstance().palette;
        var drawables = UiDrawables.getInstance();
        var track = new FramedDrawable(drawables, palette.background, palette.background);
        var thumb = new FramedDrawable(drawables, palette.border, palette.border);
        thumb.setMinWidth(6f);
        thumb.setMinHeight(24f);
        var style = new ScrollPane.ScrollPaneStyle();
        style.vScroll = track;
        style.vScrollKnob = thumb;
        if (isModal()) {
            var paddedContent = new Table();
            paddedContent.top();
            paddedContent.add(content).growX().padRight(MODAL_SCROLL_PADDING);
            content = paddedContent;
        }
        var scrollPane = new ScrollPane(content, style);
        scrollPane.setFadeScrollBars(false);
        scrollPane.setScrollingDisabled(true, false);
        scrollPane.setOverscroll(false, false);
        return scrollPane;
    }

    protected void requestClose() {
        hide(null);
    }

    public void open(Stage stage) {
        refreshLanguage();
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
        float width = Math.min(stage.getWidth(), Math.max(getMinWidth(), getPrefWidth()));
        float height = Math.min(stage.getHeight(), getMinHeight());
        setBounds(Math.round((stage.getWidth() - width) / 2f),
            Math.round((stage.getHeight() - height) / 2f), width, height);
        validate();
    }

    public final void refreshLanguage() {
        String selected = Localization.getInstance().language();
        if (!selected.equals(language)) {
            updateLanguage();
            language = selected;
        }
    }

    protected void updateLanguage() {}

    public void fitToStage() {
        var stage = getStage();
        if (stage == null) {
            return;
        }
        float width = Math.min(stage.getWidth(), Math.max(getWidth(), getMinWidth()));
        float height = Math.min(stage.getHeight(), Math.max(getHeight(), getMinHeight()));
        float x = MathUtils.clamp(getX(), 0f, stage.getWidth() - width);
        float y = MathUtils.clamp(getY() + getHeight() - height, 0f, stage.getHeight() - height);
        setBounds(x, y, width, height);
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
        var background = new FramedDrawable(drawables, palette.background, palette.border) {
            private final Color header = new Color(palette.tint(palette.background, palette.accent, 0.10f));
            private final Color divider = new Color(palette.border);

            @Override
            protected void drawInterior(Batch batch, float x, float y, float width, float height, float strokeY, float alpha) {
                float headerHeight = Math.min(height, (Math.round(HEADER_HEIGHT / strokeY) - 1) * strokeY);
                if (height + 2f * strokeY <= HEADER_HEIGHT || headerHeight <= strokeY) {
                    super.drawInterior(batch, x, y, width, height, strokeY, alpha);
                    return;
                }
                float bodyHeight = height - headerHeight;
                float headerBottom = y + bodyHeight;
                super.drawInterior(batch, x, y, width, bodyHeight, strokeY, alpha);
                drawables.rectangle(batch, x, headerBottom, width, strokeY, divider, alpha);
                drawables.rectangle(batch, x, headerBottom + strokeY, width, headerHeight - strokeY, header, alpha);
            }
        };
        var style = new WindowStyle(UiFonts.getInstance().primary(), new Color(palette.text), background);
        style.stageBackground = new BaseDrawable() {
            private final Color shade = new Color(0f, 0f, 0f, 0.62f);

            @Override
            public void draw(Batch batch, float x, float y, float width, float height) {
                drawables.rectangle(batch, x, y, width, height, shade, batch.getColor().a);
            }
        };
        return style;
    }
}
