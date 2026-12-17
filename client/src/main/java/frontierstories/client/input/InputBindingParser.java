package frontierstories.client.input;

import com.badlogic.gdx.Input;

public final class InputBindingParser {
    public static InputBinding parse(String property, String token) {
        String name = token.trim();
        if (name.startsWith("Key:")) {
            int code = Integer.parseInt(name.substring(4));
            if (code > 0 && code <= Input.Keys.MAX_KEYCODE && Input.Keys.toString(code) != null) {
                return new InputBinding(InputBinding.Type.KEY, code);
            }
        } else if (name.startsWith("Scroll:")) {
            if (name.equals("Scroll:Up")) return InputBinding.SCROLL_UP;
            if (name.equals("Scroll:Down")) return InputBinding.SCROLL_DOWN;
        } else if (name.startsWith("Mouse:")) {
            int button = switch (name.substring("Mouse:".length())) {
                case "Left" -> Input.Buttons.LEFT;
                case "Right" -> Input.Buttons.RIGHT;
                case "Middle" -> Input.Buttons.MIDDLE;
                case "Back" -> Input.Buttons.BACK;
                case "Forward" -> Input.Buttons.FORWARD;
                default -> Integer.parseInt(name.substring("Mouse:".length())) - 1;
            };
            if (button >= 0 && button < 20) {
                return new InputBinding(InputBinding.Type.BUTTON, button);
            }
        } else {
            int code = name.equals("~") ? Input.Keys.GRAVE : Input.Keys.valueOf(name);
            if (code >= 0 && code != Input.Keys.UNKNOWN) {
                return new InputBinding(InputBinding.Type.KEY, code);
            }
        }
        throw new IllegalArgumentException("Invalid binding for " + property + ": " + token);
    }
}
