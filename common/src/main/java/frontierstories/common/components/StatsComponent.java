package frontierstories.common.components;

import frontierstories.common.config.MovementSettings;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.function.Consumer;

import static frontierstories.common.config.StatDefinition.GROUND;
import static frontierstories.common.config.StatDefinition.SPACE;

public record StatsComponent(int groundSpeedLevel, int spaceSpeedLevel, BigDecimal groundSpeedXp,
                             BigDecimal spaceSpeedXp) implements Component {
    public static final StatsComponent DEFAULT = new StatsComponent(GROUND.initialLevel(), SPACE.initialLevel());

    public StatsComponent(int groundSpeedLevel, int spaceSpeedLevel) {
        this(groundSpeedLevel, spaceSpeedLevel, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public StatsComponent {
        if (groundSpeedLevel < 0 || groundSpeedLevel > GROUND.maxLevel() || spaceSpeedLevel < 0 || spaceSpeedLevel > SPACE.maxLevel()) {
            throw new IllegalArgumentException("editor.invalidLevel");
        }
        if (groundSpeedXp == null) groundSpeedXp = BigDecimal.ZERO;
        if (spaceSpeedXp == null) spaceSpeedXp = BigDecimal.ZERO;
        if (groundSpeedXp.signum() < 0 || spaceSpeedXp.signum() < 0) {
            throw new IllegalArgumentException("editor.invalidXp");
        }
        while (groundSpeedLevel < GROUND.maxLevel() && groundSpeedXp.compareTo(GROUND.requiredXp(groundSpeedLevel)) >= 0) {
            groundSpeedXp = groundSpeedXp.subtract(GROUND.requiredXp(groundSpeedLevel++));
        }
        while (spaceSpeedLevel < SPACE.maxLevel() && spaceSpeedXp.compareTo(SPACE.requiredXp(spaceSpeedLevel)) >= 0) {
            spaceSpeedXp = spaceSpeedXp.subtract(SPACE.requiredXp(spaceSpeedLevel++));
        }
        if (groundSpeedLevel == GROUND.maxLevel()) groundSpeedXp = BigDecimal.ZERO;
        if (spaceSpeedLevel == SPACE.maxLevel()) spaceSpeedXp = BigDecimal.ZERO;
    }

    public static StatsComponent of(Entity entity) {
        var stats = entity.get(StatsComponent.class);
        return stats == null ? DEFAULT : stats;
    }

    public static float statMultiplier(Entity entity) {
        var needs = entity.get(NeedsComponent.class);
        return needs == null ? 1 : needs.statMultiplier();
    }

    public static int effectiveLevel(int level, float statMultiplier) {
        return Math.round(level * statMultiplier);
    }

    public float groundSpeed(MovementComponent movement, float statMultiplier) {
        return MovementSettings.GROUND.speed(movement.groundSpeed(), effectiveLevel(groundSpeedLevel, statMultiplier));
    }

    public float spaceSpeed(MovementComponent movement, float statMultiplier) {
        return MovementSettings.SPACE.speed(movement.spaceSpeed(), effectiveLevel(spaceSpeedLevel, statMultiplier));
    }

    public StatsComponent earn(double ground, double space) {
        if (ground < 0 || space < 0) throw new IllegalArgumentException("editor.invalidXp");
        if ((ground == 0 || groundSpeedLevel == GROUND.maxLevel()) && (space == 0 || spaceSpeedLevel == SPACE.maxLevel())) return this;
        return new StatsComponent(groundSpeedLevel, spaceSpeedLevel,
            ground == 0 ? groundSpeedXp : groundSpeedXp.add(BigDecimal.valueOf(ground)),
            space == 0 ? spaceSpeedXp : spaceSpeedXp.add(BigDecimal.valueOf(space)));
    }

    static Consumer<Entity> define(ComponentForm form, StatsComponent initial) {
        var start = initial == null ? DEFAULT : initial;
        var ground = form.number("groundSpeedLevel", start.groundSpeedLevel());
        var space = form.number("spaceSpeedLevel", start.spaceSpeedLevel());
        var groundXp = form.text("groundSpeedXp", start.groundSpeedXp().toBigInteger().toString());
        var spaceXp = form.text("spaceSpeedXp", start.spaceSpeedXp().toBigInteger().toString());
        return entity -> {
            var current = of(entity);
            entity.add(new StatsComponent(level(ground, current.groundSpeedLevel()),
                level(space, current.spaceSpeedLevel()),
                experience(groundXp, current.groundSpeedXp()), experience(spaceXp, current.spaceSpeedXp())));
        };
    }

    private static BigDecimal experience(ComponentForm.Field<String> field, BigDecimal current) {
        if (field.initial().equals(field.value())) return current;
        try {
            return new BigDecimal(new BigInteger(field.value()));
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("editor.invalidXp", error);
        }
    }

    private static int level(ComponentForm.Field<Float> field, int current) {
        float value = field.orCurrent((float) current);
        if (value != (int) value) throw new IllegalArgumentException("editor.invalidLevel");
        return (int) value;
    }
}
