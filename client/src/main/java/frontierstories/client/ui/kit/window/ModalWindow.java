package frontierstories.client.ui.kit.window;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.graphics.Cursor.SystemCursor;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Value;
import com.badlogic.gdx.utils.Align;
import frontierstories.client.ui.kit.UiStage;
import frontierstories.client.ui.kit.button.UiButton;
import frontierstories.client.ui.kit.panel.Divider;
import frontierstories.client.ui.kit.text.UiLabel;

public abstract class ModalWindow extends Table {
    private static final float CONTENT_INSET = 20f;

    private static final float SCROLL_INSET = 7f;

    private static final float RESIZE_EDGE = 6f;

    private static final float RESIZE_CORNER = 10f;

    protected final UiStage stage;

    protected final Table content = new Table();

    protected final ScrollPane body;

    private final Table header = new Table();

    private final float contentWidth;

    private boolean positioned;

    protected ModalWindow(UiStage stage, float contentWidth) {
        this(stage, contentWidth, "");
    }

    protected ModalWindow(UiStage stage, float contentWidth, String title) {
        this(stage, contentWidth, title, null);
    }

    protected ModalWindow(UiStage stage, float contentWidth, String title, Table toolbar) {
        this.stage = stage;
        this.contentWidth = contentWidth;
        var theme = stage.theme();
        setTouchable(Touchable.enabled);
        header.setTouchable(Touchable.enabled);
        header.setBackground(theme.header);
        header.padLeft(CONTENT_INSET).padRight(CONTENT_INSET);
        var caption = new UiLabel(title, theme.title, Align.left);
        caption.setEllipsis(true);
        caption.setTouchable(Touchable.disabled);
        header.add(caption).minWidth(0).growX();
        header.add(new UiButton("", theme.restore, this::restoreSize)).size(22, 28);
        header.add(new UiButton("", theme.close, this::requestClose)).size(22, 28);

        var padded = new Table();
        padded.add(content).prefWidth(Value.minWidth).grow().padRight(CONTENT_INSET - SCROLL_INSET);
        body = new ScrollPane(padded, theme.scrollPane);
        body.setFadeScrollBars(false);
        body.setScrollbarsOnTop(true);
        body.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                if (pointer == -1) stage.setScrollFocus(body);
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                if (pointer == -1 && stage.getScrollFocus() == body
                        && (toActor == null || !toActor.isDescendantOf(body))) {
                    stage.setScrollFocus(null);
                }
            }
        });
        body.setScrollingDisabled(false, false);
        body.setOverscroll(false, false);
        setBackground(theme.windowPanel);
        pad(3);
        add(header).growX().height(28).row();
        add(new Divider(theme)).growX().height(1).row();
        if (toolbar != null) add(toolbar).growX().pad(16, CONTENT_INSET, 0, CONTENT_INSET).row();
        add(body).grow().pad(toolbar == null ? 16 : 8, CONTENT_INSET, 16, SCROLL_INSET);
        addCaptureListener(new DragListener());
        addListener(event -> event instanceof InputEvent input
            && input.getType() == InputEvent.Type.touchDown);
    }

    public void open() {
        stage.showModal(this);
    }

    public void requestClose() {
        stage.dismissModal(this);
    }

    @Override
    public float getMinWidth() {
        float innerWidth = Math.max(contentWidth, content.getMinWidth()) + 2 * CONTENT_INSET;
        float required = Math.max(header.getPrefWidth(), innerWidth) + getPadX();
        return Math.max(super.getMinWidth(), MathUtils.ceil(required));
    }

    @Override
    public void layout() {
        float minimum = Math.min(getMinWidth(), getMaxWidth());
        if (getWidth() < minimum) {
            setWidth(minimum);
            setX(Math.min(getX(), stage.getWidth() - minimum));
        }
        super.layout();
    }

    @Override
    public float getMinHeight() {
        return Math.max(super.getMinHeight(), Math.min(180, getPrefHeight()));
    }

    @Override
    public float getMaxWidth() {
        return MathUtils.floor(stage.getWidth() * stage.settings().maxWindowSizePercent() / 100f);
    }

    @Override
    public float getMaxHeight() {
        return MathUtils.floor(stage.getHeight() * stage.settings().maxWindowSizePercent() / 100f);
    }

    public boolean layoutOnOpen() {
        var settings = stage.settings();
        boolean restoreSize = !positioned || !settings.rememberWindowSizes();
        boolean center = !positioned || !settings.rememberWindowPositions();
        fitToStage(restoreSize, center);
        return center;
    }

    public void fitToStage() {
        fitToStage(false, false);
    }

    private void restoreSize() {
        invalidateHierarchy();
        fitToStage(true, false);
    }

    private void fitToStage(boolean restore, boolean center) {
        float width = Math.min(getMaxWidth(), restore ? getMinWidth() : Math.max(getMinWidth(), getWidth()));
        float height = Math.min(getMaxHeight(), restore ? getPrefHeight() : Math.max(getMinHeight(), getHeight()));
        float maxX = stage.getWidth() - width;
        float maxY = stage.getHeight() - height;
        float x = center ? Math.round(maxX / 2) : MathUtils.clamp(getX(), 0, maxX);
        float y = center ? Math.round(maxY / 2) : MathUtils.clamp(getTop() - height, 0, maxY);
        setBounds(x, y, width, height);
        positioned = true;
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

    private final class DragListener extends InputListener {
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
            if (pointer == -1 && edges == 0 && (toActor == null || !toActor.isDescendantOf(ModalWindow.this))) {
                Gdx.graphics.setSystemCursor(SystemCursor.Arrow);
            }
        }

        @Override
        public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
            if (button != Buttons.LEFT || edges != 0) {
                return false;
            }
            stage.showModal(ModalWindow.this);
            edges = resizeEdges(x, y);
            if (edges == 0 && event.getTarget() == header) edges = Align.center;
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
            float dx = Math.round(event.getStageX() - pointerX);
            float dy = Math.round(event.getStageY() - pointerY);
            float left = start.x;
            float right = start.x + start.width;
            float bottom = start.y;
            float top = start.y + start.height;
            float stageWidth = getStage().getWidth();
            float stageHeight = getStage().getHeight();
            if (edges == Align.center) {
                setPosition(MathUtils.clamp(left + dx, 0, Math.max(0, stageWidth - start.width)),
                    MathUtils.clamp(bottom + dy, 0, Math.max(0, stageHeight - start.height)));
                return;
            }
            float maxWidth = getMaxWidth();
            float maxHeight = getMaxHeight();
            float minWidth = Math.min(maxWidth, getMinWidth());
            float minHeight = Math.min(maxHeight, getMinHeight());
            if ((edges & Align.left) != 0) {
                left = MathUtils.clamp(left + dx, Math.max(0, right - maxWidth), right - minWidth);
            } else if ((edges & Align.right) != 0) {
                right = MathUtils.clamp(right + dx, left + minWidth, Math.min(stageWidth, left + maxWidth));
            }
            if ((edges & Align.bottom) != 0) {
                bottom = MathUtils.clamp(bottom + dy, Math.max(0, top - maxHeight), top - minHeight);
            } else if ((edges & Align.top) != 0) {
                top = MathUtils.clamp(top + dy, bottom + minHeight, Math.min(stageHeight, bottom + maxHeight));
            }
            setBounds(left, bottom, right - left, top - bottom);
        }

        @Override
        public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
            edges = 0;
            Gdx.graphics.setSystemCursor(event.isTouchFocusCancel() ? SystemCursor.Arrow : cursorFor(resizeEdges(x, y)));
        }
    }
}
