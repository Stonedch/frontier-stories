package com.stonedch.frontierstories.ecs.system;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.stonedch.frontierstories.data.prototype.RacePrototype;
import com.stonedch.frontierstories.ecs.Entity;
import com.stonedch.frontierstories.ecs.component.Appearance;
import com.stonedch.frontierstories.ecs.component.Position;
import com.stonedch.frontierstories.ecs.component.Species;
import com.stonedch.frontierstories.render.unit.UnitPortrait;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SpriteRenderSystem implements Disposable {
    public static final float UNIT_SIZE = 48f;

    private final SpriteBatch batch;
    private final UnitPortrait portrait = new UnitPortrait();
    private final Map<RacePrototype, PortraitData> portraits = new HashMap<>();

    public SpriteRenderSystem() {
        batch = new SpriteBatch();
    }

    public void render(List<Entity> members, Matrix4 projection) {
        batch.setProjectionMatrix(projection);
        batch.begin();
        for (var entity : members) {
            var position = entity.get(Position.class);
            if (position != null) {
                drawPortrait(batch, entity, position.x() - UNIT_SIZE / 2f, -position.y() - UNIT_SIZE / 2f,
                    UNIT_SIZE, UNIT_SIZE, 1f, false);
            }
        }
        batch.end();
    }

    public void drawFittedPortrait(Batch batch, Entity member, float x, float y, float width, float height, float alpha) {
        drawPortrait(batch, member, x, y, width, height, alpha, true);
    }

    private void drawPortrait(Batch batch, Entity member, float x, float y, float width, float height, float alpha,
                              boolean fitted) {
        var species = member.get(Species.class);
        var appearance = member.get(Appearance.class);
        if (species == null || appearance == null) {
            return;
        }
        var race = species.race();
        var data = portraits.computeIfAbsent(race, key -> {
            var pixels = UnitPortrait.loadPixels(key);
            return new PortraitData(pixels, UnitPortrait.Bounds.of(pixels));
        });
        if (fitted) {
            portrait.drawFitted(batch, data.pixels(), data.bounds(), race, appearance.skin(), appearance.eyes(),
                appearance.width(), appearance.height(), x, y, width, height, alpha);
        } else {
            portrait.draw(batch, data.pixels(), race, appearance.skin(), appearance.eyes(),
                appearance.width(), appearance.height(), x, y, width, height, alpha);
        }
    }

    @Override
    public void dispose() {
        batch.dispose();
    }

    private record PortraitData(List<UnitPortrait.Pixel> pixels, UnitPortrait.Bounds bounds) {
    }
}
