package frontierstories.client.ui.components;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import frontierstories.client.input.DeveloperInput;
import frontierstories.client.presentation.PresentationContext;

import java.util.function.Supplier;

import static frontierstories.common.simulation.TileMap.SIZE;

public final class TileOverlay extends Actor {
    private final PresentationContext context;

    private final Supplier<DeveloperInput> developer;

    private final Drawable danger;

    private final Vector2 origin = new Vector2();

    private final Vector2 end = new Vector2();

    public TileOverlay(PresentationContext context, Supplier<DeveloperInput> developer) {
        this.context = context;
        this.developer = developer;
        danger = context.stage().theme().swatch(context.stage().settings().color("danger"));
        setTouchable(Touchable.disabled);
    }

    private void project(Vector2 point, int x, int y) {
        context.viewport().project(point.set(x * SIZE, y * SIZE));
        point.y = Gdx.graphics.getHeight() - point.y;
        context.stage().screenToStageCoordinates(point);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        var tools = developer.get();
        if (tools == null || !tools.tiling()) return;
        int mx = Gdx.input.getX();
        int my = Gdx.input.getY();
        if (mx < 0 || my < 0 || mx >= Gdx.graphics.getWidth() || my >= Gdx.graphics.getHeight()) return;
        var cell = tools.hoveredCell(mx, my);
        if (cell == null) return;
        project(origin, cell.x(), cell.y() + 1);
        project(end, cell.x() + 1, cell.y());
        float x = origin.x;
        float y = origin.y;
        float width = end.x - x;
        float height = end.y - y;
        float color = batch.getPackedColor();
        if (tools.erasing()) {
            float line = Math.min(2, width / 4);
            batch.setColor(1, 1, 1, parentAlpha * 0.25f);
            danger.draw(batch, x, y, width, height);
            batch.setColor(1, 1, 1, parentAlpha);
            danger.draw(batch, x, y, width, line);
            danger.draw(batch, x, y + height - line, width, line);
            danger.draw(batch, x, y, line, height);
            danger.draw(batch, x + width - line, y, line, height);
        } else {
            batch.setColor(1, 1, 1, parentAlpha * 0.7f);
            batch.draw(tools.preview(tools.tile(), cell), x, y, width, height);
        }
        batch.setPackedColor(color);
    }
}
