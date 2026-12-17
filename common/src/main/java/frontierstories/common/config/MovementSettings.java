package frontierstories.common.config;

public final class MovementSettings {
    private record Speed(float baseSpeed, double speedBonusPerLevel) { }

    private record Settings(Speed ground, Speed space, float spaceAcceleration) { }

    public static final MovementSettings GROUND;

    public static final MovementSettings SPACE;

    public static final float SPACE_ACCELERATION;

    static {
        var settings = JsonSettings.load("/data/movement.json", Settings.class);
        GROUND = new MovementSettings("ground", settings.ground(), StatDefinition.GROUND.maxLevel());
        SPACE = new MovementSettings("space", settings.space(), StatDefinition.SPACE.maxLevel());
        SPACE_ACCELERATION = settings.spaceAcceleration();
        if (!(SPACE_ACCELERATION > 0) || !Float.isFinite(SPACE_ACCELERATION)) {
            throw new IllegalArgumentException("Invalid spaceAcceleration in data/movement.json");
        }
    }

    private final float baseSpeed;

    private final double speedBonusPerLevel;

    private MovementSettings(String name, Speed speed, int maxLevel) {
        if (speed == null || !(speed.baseSpeed >= 1 && speed.baseSpeed <= 512)
                || !(speed.speedBonusPerLevel >= 0) || 1 + speed.speedBonusPerLevel * maxLevel > Float.MAX_VALUE / 512) {
            throw new IllegalArgumentException("Invalid " + name + " in data/movement.json");
        }
        baseSpeed = speed.baseSpeed;
        speedBonusPerLevel = speed.speedBonusPerLevel;
    }

    public float baseSpeed() { return baseSpeed; }

    public float speed(float base, int level) { return (float) (base * (1 + level * speedBonusPerLevel)); }
}
