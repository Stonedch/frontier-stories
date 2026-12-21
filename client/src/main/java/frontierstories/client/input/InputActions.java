package frontierstories.client.input;

import frontierstories.client.config.ControlSettings;

import java.util.List;
import java.util.stream.IntStream;

public final class InputActions {
    public static final InputAction CAMERA_UP = new InputAction("frontier:camera.up");

    public static final InputAction CAMERA_DOWN = new InputAction("frontier:camera.down");

    public static final InputAction CAMERA_LEFT = new InputAction("frontier:camera.left");

    public static final InputAction CAMERA_RIGHT = new InputAction("frontier:camera.right");

    public static final InputAction CAMERA_BOOST = new InputAction("frontier:camera.boost");

    public static final InputAction CAMERA_DRAG = new InputAction("frontier:camera.drag");

    public static final InputAction CAMERA_ZOOM_IN = new InputAction("frontier:camera.zoomIn");

    public static final InputAction CAMERA_ZOOM_OUT = new InputAction("frontier:camera.zoomOut");

    public static final InputAction MENU = new InputAction("frontier:interface.menu");

    public static final InputAction ARCHITECT = new InputAction("frontier:interface.architect");

    public static final InputAction STATS = new InputAction("frontier:interface.stats");

    public static final InputAction INVENTORY = new InputAction("frontier:interface.inventory");

    public static final InputAction TIME_PAUSE = new InputAction("frontier:time.pause");

    public static final InputAction QUICK_SAVE = new InputAction("frontier:game.quickSave");

    public static final InputAction QUICK_LOAD = new InputAction("frontier:game.quickLoad");

    public static final InputAction ROTATE_ENTITY = new InputAction("frontier:game.rotateEntity");

    public static final InputAction SQUAD_SELECT = new InputAction("frontier:squad.select");

    public static final InputAction SQUAD_MOVE = new InputAction("frontier:squad.move");

    public static final InputAction SQUAD_SWITCH = new InputAction("frontier:squad.switchModifier");

    public static final InputAction SQUAD_PREVIOUS = new InputAction("frontier:squad.previous");

    public static final InputAction SQUAD_NEXT = new InputAction("frontier:squad.next");

    public static final InputAction SQUAD_ALL = new InputAction("frontier:squad.all");

    public static final InputAction SQUAD_MULTI = new InputAction("frontier:squad.multi");

    public static final List<InputAction> SQUAD_MEMBERS = IntStream.rangeClosed(1, 16)
        .mapToObj(index -> new InputAction("frontier:squad.member" + index)).toList();

    private InputActions() { }

    static void registerDefaults(InputService input, ControlSettings settings) {
        for (var action : List.of(CAMERA_UP, CAMERA_DOWN, CAMERA_LEFT, CAMERA_RIGHT,
                CAMERA_BOOST, CAMERA_DRAG, CAMERA_ZOOM_IN, CAMERA_ZOOM_OUT, ARCHITECT, STATS, INVENTORY,
                TIME_PAUSE, QUICK_SAVE, QUICK_LOAD, ROTATE_ENTITY,
                SQUAD_SELECT, SQUAD_MOVE, SQUAD_PREVIOUS, SQUAD_NEXT, SQUAD_SWITCH, SQUAD_ALL, SQUAD_MULTI)) {
            input.register(action, settings.bindings(action));
        }
        for (var action : SQUAD_MEMBERS) {
            input.register(action, settings.bindings(action));
        }
    }

    public static InputAction timeSpeed(float multiplier) {
        return new InputAction("frontier:time.speed" + Float.toString(multiplier).replaceFirst("\\.0$", ""));
    }
}
