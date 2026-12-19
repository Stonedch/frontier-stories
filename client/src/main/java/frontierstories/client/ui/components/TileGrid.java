package frontierstories.client.ui.components;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.ui.kit.text.UiLabel;
import frontierstories.common.simulation.TileMap;
import frontierstories.common.simulation.WorldBounds;

public final class TileGrid extends Actor {
    private final PresentationContext context;

    private final UiLabel coordinates;

    private final Drawable line;

    private final Drawable axis;

    private final Vector2 point = new Vector2();

    private TileMap.Cell previous;

    public TileGrid(PresentationContext context, UiLabel coordinates) {
        this.context = context;
        this.coordinates = coordinates;
        line = context.stage().theme().swatch("B0D6FF40");
        axis = context.stage().theme().swatch("72D9FFBB");
        setTouchable(Touchable.disabled);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        context.viewport().unproject(point.set(Gdx.input.getX(), Gdx.input.getY()));
        var cell = TileMap.Cell.at(point.x, point.y);
        if (!cell.equals(previous)) {
            coordinates.setText(WorldBounds.contains(cell) ? "X " + cell.x() + "     Y " + cell.y() : "");
            previous = cell;
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        var camera = (OrthographicCamera) context.viewport().getCamera();
        float width = getStage().getWidth();
        float height = getStage().getHeight();
        float dx = width * TileMap.SIZE / (camera.viewportWidth * camera.zoom);
        float dy = height * TileMap.SIZE / (camera.viewportHeight * camera.zoom);
        float originX = width / 2 - camera.position.x * dx / TileMap.SIZE;
        float originY = height / 2 + camera.position.y * dy / TileMap.SIZE;
        int limit = WorldBounds.CELL_LIMIT;
        float left = Math.max(0, originX - limit * dx);
        float right = Math.min(width, originX + limit * dx);
        float bottom = Math.max(0, originY - limit * dy);
        float top = Math.min(height, originY + limit * dy);
        for (float x = originX % dx; x <= right; x += dx) {
            if (Math.round(x) >= Math.round(left)) line.draw(batch, Math.round(x), bottom, 1, top - bottom);
        }
        for (float y = originY % dy; y <= top; y += dy) {
            if (Math.round(y) >= Math.round(bottom)) line.draw(batch, left, Math.round(y), right - left, 1);
        }
        axis.draw(batch, Math.round(originX), bottom, 2, top - bottom);
        axis.draw(batch, left, Math.round(originY), right - left, 2);
    }
}
