package frontierstories.common.components;

import frontierstories.common.Identifier;
import frontierstories.common.prototypes.PrototypeRegistry;
import frontierstories.common.simulation.SquadRoster;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class ComponentForm {
    public record Context(PrototypeRegistry prototypes, List<Identifier> sprites, SquadRoster roster) { }

    public enum Kind { TEXT, NUMBER, COLOR, SELECT, ITEM_RATE }

    public static final class Field<T> {
        private final String name;

        private final Kind kind;

        private final String initial;

        private final List<String> options;

        private final Function<String, T> parse;

        private String input;

        private Field(String name, Kind kind, String initial, List<String> options, Function<String, T> parse) {
            this.name = name;
            this.kind = kind;
            this.initial = input = initial;
            this.options = options;
            this.parse = parse;
        }

        public String name() { return name; }

        public Kind kind() { return kind; }

        public String initial() { return initial; }

        public List<String> options() { return options; }

        public void set(String input) { this.input = input; }

        public T value() { return parse.apply(input); }

        public T orCurrent(T current) { return java.util.Objects.equals(initial, input) ? current : value(); }
    }

    private final List<Field<?>> fields = new ArrayList<>();

    private final Context context;

    public ComponentForm(Context context) { this.context = context; }

    public Context context() { return context; }

    public List<Field<?>> fields() { return List.copyOf(fields); }

    private <T> Field<T> add(Field<T> field) {
        fields.add(field);
        return field;
    }

    public Field<String> text(String name, String value) {
        return add(new Field<>(name, Kind.TEXT, value, List.of(), String::strip));
    }

    public Field<Float> number(String name, float value) {
        return add(new Field<>(name, Kind.NUMBER, Float.toString(value), List.of(), ComponentForm::parseNumber));
    }

    public Field<Float> itemRate(String name, float rate, boolean enabled) {
        return add(new Field<>(name, Kind.ITEM_RATE, enabled ? Float.toString(rate) : null, List.of(),
            input -> input == null ? null : parseNumber(input)));
    }

    public Field<Integer> color(String name, int rgb) {
        return add(new Field<>(name, Kind.COLOR, "#%06X".formatted(rgb), List.of(), ComponentForm::parseColor));
    }

    public <T> Field<T> select(String name, T value, List<T> choices, Function<T, String> label) {
        var values = new ArrayList<>(choices);
        var options = values.stream().map(label).toList();
        return add(new Field<>(name, Kind.SELECT, label.apply(value), options, input -> {
            int index = options.indexOf(input);
            if (index < 0) throw new IllegalArgumentException("editor.stale");
            return values.get(index);
        }));
    }

    public Field<Identifier> optionalId(String name, Identifier initial, List<Identifier> choices) {
        var values = new ArrayList<>(choices);
        values.add(null);
        return select(name, initial, values, id -> id == null ? "-" : id.toString());
    }

    public static float parseNumber(String input) {
        try {
            float value = Float.parseFloat(input.strip());
            if (Float.isFinite(value)) return value;
        } catch (NumberFormatException ignored) {
            // Non-finite and malformed values use the same validation message.
        }
        throw new IllegalArgumentException("editor.invalidNumber");
    }

    public static int parseColor(String input) {
        String value = input.strip();
        if (!value.matches("#[0-9a-fA-F]{6}")) throw new IllegalArgumentException("editor.invalidColor");
        return Integer.parseInt(value.substring(1), 16);
    }
}
