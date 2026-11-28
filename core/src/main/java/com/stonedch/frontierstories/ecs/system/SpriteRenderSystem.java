package com.stonedch.frontierstories.ecs.system;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.stonedch.frontierstories.data.prototype.RacePrototype;
import com.stonedch.frontierstories.ecs.World;
import com.stonedch.frontierstories.ecs.component.Appearance;
import com.stonedch.frontierstories.ecs.component.Species;
import com.stonedch.frontierstories.ecs.component.SquadSlot;
import com.stonedch.frontierstories.render.unit.UnitPortrait;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SpriteRenderSystem implements Disposable {
    private static final float UNIT_SIZE = 48f;

    private final SpriteBatch batch;
    private final UnitPortrait portrait = new UnitPortrait();
    private final Map<RacePrototype, List<UnitPortrait.Pixel>> portraits = new HashMap<>();

    public SpriteRenderSystem(World world) {
        for (var entity : world.query(SquadSlot.class, Species.class, Appearance.class)) {
            portraits.computeIfAbsent(entity.get(Species.class).race(), UnitPortrait::loadPixels);
        }
        batch = new SpriteBatch();
    }

    public void render(World world, Matrix4 projection) {
        var activeSquad = world.query(SquadSlot.class, Species.class, Appearance.class);
        batch.setProjectionMatrix(projection);
        batch.begin();
        float left = -activeSquad.size() * UNIT_SIZE / 2f;
        for (var entity : activeSquad) {
            var race = entity.get(Species.class).race();
            var appearance = entity.get(Appearance.class);
            var slot = entity.get(SquadSlot.class);
            portrait.draw(batch, portraits.get(race), race, appearance.skin(), appearance.eyes(),
                appearance.width(), appearance.height(), left + slot.index() * UNIT_SIZE, -UNIT_SIZE / 2f,
                UNIT_SIZE, UNIT_SIZE, 1f);
        }
        batch.end();
    }

    @Override
    public void dispose() {
        batch.dispose();
    }
}
