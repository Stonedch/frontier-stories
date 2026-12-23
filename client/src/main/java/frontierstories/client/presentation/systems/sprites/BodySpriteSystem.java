package frontierstories.client.presentation.systems.sprites;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.JsonReader;
import frontierstories.client.presentation.PresentationContext;
import frontierstories.client.presentation.PresentationSystem;
import frontierstories.common.Identifier;
import frontierstories.common.components.AppearanceComponent;
import frontierstories.common.components.AppearanceComponent.BodyType;
import frontierstories.common.components.BodyComponent;
import frontierstories.common.components.ComponentForm;
import frontierstories.common.components.EquipmentComponent;
import frontierstories.common.components.MarkingsComponent;
import frontierstories.common.components.MarkingsComponent.Slot;
import frontierstories.common.components.SpriteComponent;
import frontierstories.common.components.TransformComponent.Direction;
import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class BodySpriteSystem extends PresentationSystem {
    private static final Identifier VOX_TORSO = Identifier.parse("frontierstories:races/vox/torso");

    private static final List<Slot> OVERLAYS = List.of(Slot.NOSE, Slot.FANGS, Slot.EARS,
        Slot.ANTENNAE, Slot.WINGS, Slot.APPENDAGES);

    private record Rule(Identifier part, Identifier sprite, boolean tinted, int profileOffsetX) { }

    private record Detail(Identifier sprite, BodyComponent.Slot part, Integer rgb) { }

    private final Map<String, List<Detail>> details = new HashMap<>();

    private record Composition(BodyComponent body, AppearanceComponent appearance,
                               MarkingsComponent markings,
                               SpriteComponent base, SpriteComponent held, SpriteComponent footwear,
                               SpriteComponent uniform, SpriteComponent gloves, SpriteComponent headwear,
                               SpriteComponent outerClothing, SpriteComponent result,
                               Map<SpriteComponent.Layer, Integer> handOffsets) implements Component { }

    private final SpriteRegistry sprites;

    private final EnumMap<BodyType, List<Rule>> rules = new EnumMap<>(BodyType.class);

    public BodySpriteSystem(PresentationContext context, SpriteRegistry sprites) {
        super(context);
        this.sprites = sprites;
        var markings = new JsonReader().parse(Gdx.files.classpath("data/sprites/markings.json"));
        for (var entry : markings) {
            var layers = new ArrayList<Detail>();
            for (var layer : entry) {
                var part = BodyComponent.Slot.parse(layer.getString("part"));
                Integer rgb = layer.has("rgb") ? ComponentForm.parseColor(layer.getString("rgb")) : null;
                layers.add(new Detail(Identifier.parse(layer.getString("sprite")), part, rgb));
            }
            details.put(entry.name, List.copyOf(layers));
        }
        var config = new JsonReader().parse(Gdx.files.classpath("data/sprites/body.json"));
        for (var type : BodyType.values()) {
            var layers = new ArrayList<Rule>();
            for (var entry : config) {
                var part = Identifier.parse(entry.getString("part"));
                var key = entry.has("sprite") ? "sprite" : type.name().toLowerCase(Locale.ROOT);
                layers.add(new Rule(part, Identifier.parse(entry.getString(key)), entry.getBoolean("tinted", true),
                    entry.getInt("profileOffsetX", 0)));
            }
            rules.put(type, layers);
        }
    }

    static int handOffset(Entity entity, SpriteComponent.Layer layer, Direction direction) {
        if (direction != Direction.EAST && direction != Direction.WEST) return 0;
        var composition = entity.get(Composition.class);
        if (composition == null) return 0;
        int offset = composition.handOffsets().getOrDefault(layer, 0);
        return direction == Direction.EAST ? Math.min(offset, 0) : Math.max(offset, 0);
    }

    public static SpriteComponent renderedSprite(Entity entity) {
        var composition = entity.get(Composition.class);
        return composition == null ? entity.get(SpriteComponent.class) : composition.result();
    }

    @Override
    public void update(Iterable<Entity> entities, float delta) {
        for (var entity : entities) {
            var body = entity.get(BodyComponent.class);
            var appearance = entity.get(AppearanceComponent.class);
            var previous = entity.get(Composition.class);
            if (body == null || appearance == null) {
                if (previous != null) {
                    entity.remove(Composition.class);
                    entity.remove(PortraitComponent.class);
                }
                continue;
            }
            var base = entity.get(SpriteComponent.class);
            var item = EquipmentComponent.inHands(entity);
            var held = item == null ? null : item.get(SpriteComponent.class);
            var equipment = entity.get(EquipmentComponent.class);
            var footwear = equipment == null || equipment.feet() == null ? null : equipment.feet().get(SpriteComponent.class);
            var uniform = equipment == null || equipment.uniform() == null ? null : equipment.uniform().get(SpriteComponent.class);
            var gloves = equipment == null || equipment.gloves() == null ? null : equipment.gloves().get(SpriteComponent.class);
            var headwear = equipment == null || equipment.head() == null ? null : equipment.head().get(SpriteComponent.class);
            var outer = equipment == null || equipment.outerClothing() == null
                    ? null : equipment.outerClothing().get(SpriteComponent.class);
            var markings = entity.get(MarkingsComponent.class);
            if (previous != null && previous.base() == base && previous.body() == body
                    && previous.markings() == markings && previous.held() == held && previous.footwear() == footwear
                    && previous.uniform() == uniform && previous.gloves() == gloves && previous.headwear() == headwear
                    && previous.outerClothing() == outer && previous.appearance() == appearance) continue;

            var layers = new ArrayList<SpriteComponent.Layer>();
            var hands = new ArrayList<SpriteComponent.Layer>();
            var handOffsets = new HashMap<SpriteComponent.Layer, Integer>();
            var portrait = new ArrayList<SpriteComponent.Layer>();
            var nose = markings == null ? null : markings.marks().get(Slot.NOSE);
            boolean noseCover = nose != null && nose.style().equals("canine");
            for (var rule : rules.get(appearance.bodyType())) {
                var part = rule.part();
                if (!body.parts().containsValue(part)) continue;
                int rgb = rule.tinted() ? appearance.skinRgb() : 0xFFFFFF;
                var layer = new SpriteComponent.Layer(rule.sprite(), rgb);
                boolean hand = part.equals(body.parts().get(BodyComponent.Slot.LEFT_HAND))
                    || part.equals(body.parts().get(BodyComponent.Slot.RIGHT_HAND));
                var target = uniform != null && hand ? hands : layers;
                if (target == hands && gloves == null && rule.profileOffsetX() != 0) {
                    handOffsets.put(layer, rule.profileOffsetX());
                }
                target.add(layer);
                if (part.equals(body.parts().get(BodyComponent.Slot.HEAD))) {
                    portrait.add(layer);
                    if (portrait.size() == 1) {
                        addDetails(Slot.SNOUT, BodyComponent.Slot.HEAD, markings, appearance, layers, portrait);
                        if (!noseCover) addDetails(Slot.NOSE, BodyComponent.Slot.HEAD, markings, appearance, layers, portrait);
                    }
                } else if (markings != null && markings.marks().containsKey(Slot.SCALES)) {
                    for (var limb : BodyComponent.Slot.values()) {
                        if (part.equals(body.parts().get(limb))) {
                            addDetails(Slot.SCALES, limb, markings, appearance, target, portrait);
                        }
                    }
                }
            }
            if (body.parts().containsKey(BodyComponent.Slot.TORSO)) {
                addDetails(Slot.VINES, BodyComponent.Slot.TORSO, markings, appearance, layers, portrait);
            }
            if (base != null) layers.addAll(base.layers());
            boolean vox = VOX_TORSO.equals(body.parts().get(BodyComponent.Slot.TORSO));
            if (uniform != null) {
                for (var layer : uniform.layers()) {
                    var sprite = sprites.uniform(layer.sprite(), vox);
                    if (sprite != null) layers.add(new SpriteComponent.Layer(sprite, layer.rgb()));
                }
                layers.addAll(hands);
            }
            for (var slot : OVERLAYS) {
                if (slot == Slot.NOSE && !noseCover) continue;
                var part = switch (slot) {
                    case NOSE, FANGS, EARS, ANTENNAE -> BodyComponent.Slot.HEAD;
                    default -> BodyComponent.Slot.TORSO;
                };
                if (body.parts().containsKey(part)) addDetails(slot, part, markings, appearance, layers, portrait);
            }
            if (gloves != null) {
                for (var layer : gloves.layers()) {
                    var sprite = sprites.gloves(layer.sprite(), vox);
                    if (sprite != null) layers.add(new SpriteComponent.Layer(sprite, layer.rgb()));
                }
            }
            if (footwear != null) {
                for (var layer : footwear.layers()) {
                    var sprite = sprites.onFeet(layer.sprite());
                    if (sprite != null) layers.add(new SpriteComponent.Layer(sprite, layer.rgb()));
                }
            }
            var torso = body.parts().get(BodyComponent.Slot.TORSO);
            if (outer != null && torso != null) {
                for (var layer : outer.layers()) {
                    var sprite = sprites.outerClothing(layer.sprite(), torso);
                    if (sprite != null) layers.add(new SpriteComponent.Layer(sprite, layer.rgb()));
                }
            }
            var head = body.parts().get(BodyComponent.Slot.HEAD);
            if (headwear != null && head != null) {
                for (var layer : headwear.layers()) {
                    var sprite = sprites.headwear(layer.sprite(), head);
                    if (sprite == null) continue;
                    var equipped = new SpriteComponent.Layer(sprite, layer.rgb());
                    layers.add(equipped);
                    portrait.add(equipped);
                }
            }
            if (body.parts().containsKey(BodyComponent.Slot.TORSO)) {
                addDetails(Slot.TAIL, BodyComponent.Slot.TORSO, markings, appearance, layers, portrait);
            }
            if (held != null) addHeldItem(body, held, layers);
            var result = new SpriteComponent(layers);
            entity.add(new PortraitComponent(new SpriteComponent(portrait)));
            entity.add(new Composition(body, appearance, markings, base, held, footwear, uniform, gloves, headwear,
                outer, result, handOffsets));
        }
    }

    private void addHeldItem(BodyComponent body, SpriteComponent held, List<SpriteComponent.Layer> layers) {
        boolean right = body.parts().containsKey(BodyComponent.Slot.RIGHT_HAND);
        if (!right && !body.parts().containsKey(BodyComponent.Slot.LEFT_HAND)) return;
        for (var layer : held.layers()) {
            var sprite = sprites.inHand(layer.sprite(), right);
            if (sprite != null) layers.add(new SpriteComponent.Layer(sprite, layer.rgb()));
        }
    }

    private void addDetails(Slot slot, BodyComponent.Slot part, MarkingsComponent markings, AppearanceComponent appearance,
                            List<SpriteComponent.Layer> layers, List<SpriteComponent.Layer> portrait) {
        if (markings == null) return;
        var mark = markings.marks().get(slot);
        if (mark == null) return;
        var key = slot.id() + "/" + mark.style();
        var group = details.get(key);
        if (group == null) throw new IllegalArgumentException("Unknown marking: " + key);
        int tint = mark.rgb() == null ? appearance.skinRgb() : mark.rgb();
        for (var detail : group) {
            if (detail.part() != part) continue;
            var layer = new SpriteComponent.Layer(detail.sprite(), detail.rgb() == null ? tint : detail.rgb());
            layers.add(layer);
            if (part == BodyComponent.Slot.HEAD) portrait.add(layer);
        }
    }
}
