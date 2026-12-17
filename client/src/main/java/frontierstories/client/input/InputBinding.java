package frontierstories.client.input;

import com.badlogic.gdx.Input;

public record InputBinding(Type type, int code) {
    public enum Type { KEY, BUTTON, SCROLL }

    public static final InputBinding SCROLL_UP = new InputBinding(Type.SCROLL, -1);

    public static final InputBinding SCROLL_DOWN = new InputBinding(Type.SCROLL, 1);

    public String token() {
        String name = label();
        if (type == Type.KEY && (name.contains(",") || Input.Keys.valueOf(name) != code)) return "Key:" + code;
        return name;
    }

    public String label() {
        return switch (type) {
            case KEY -> code == Input.Keys.GRAVE ? "~" : Input.Keys.toString(code);
            case SCROLL -> code < 0 ? "Scroll:Up" : "Scroll:Down";
            case BUTTON -> "Mouse:" + switch (code) {
                case Input.Buttons.LEFT -> "Left";
                case Input.Buttons.RIGHT -> "Right";
                case Input.Buttons.MIDDLE -> "Middle";
                case Input.Buttons.BACK -> "Back";
                case Input.Buttons.FORWARD -> "Forward";
                default -> Integer.toString(code + 1);
            };
        };
    }
}
