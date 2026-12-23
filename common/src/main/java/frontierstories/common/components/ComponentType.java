package frontierstories.common.components;

import frontierstories.common.ecs.Component;
import frontierstories.common.ecs.Entity;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public record ComponentType<T extends Component>(Class<T> type, Definition<T> definition,
        BiConsumer<Entity, ComponentForm.Context> remove, String confirmation) {
    @FunctionalInterface
    public interface Definition<T> {
        Consumer<Entity> define(ComponentForm form, T initial);
    }

    public ComponentType(Class<T> type, Definition<T> definition) {
        this(type, definition, (entity, context) -> entity.remove(type), "editor.confirm");
    }

    public static final List<ComponentType<?>> TYPES = List.of(
        new ComponentType<>(NameComponent.class, NameComponent::define),
        new ComponentType<>(FactionComponent.class, FactionComponent::define),
        new ComponentType<>(TransformComponent.class, TransformComponent::define),
        new ComponentType<>(GridPlacementComponent.class, GridPlacementComponent::define),
        new ComponentType<>(PlayerSpawnPointComponent.class, PlayerSpawnPointComponent::define),
        new ComponentType<>(NpcSpawnPointComponent.class, NpcSpawnPointComponent::define),
        new ComponentType<>(OpenOnPassageComponent.class, OpenOnPassageComponent::define),
        new ComponentType<>(DoorComponent.class, DoorComponent::define),
        new ComponentType<>(CollisionComponent.class, CollisionComponent::define),
        new ComponentType<>(MineableComponent.class, MineableComponent::define),
        new ComponentType<>(LightComponent.class, LightComponent::define),
        new ComponentType<>(ShadowComponent.class, ShadowComponent::define),
        new ComponentType<>(AmbientOcclusionComponent.class, AmbientOcclusionComponent::define),
        new ComponentType<>(BedComponent.class, BedComponent::define),
        new ComponentType<>(GardenBedComponent.class, GardenBedComponent::define),
        new ComponentType<>(GrowthComponent.class, GrowthComponent::define),
        new ComponentType<>(AppearanceComponent.class, AppearanceComponent::define),
        new ComponentType<>(MarkingsComponent.class, MarkingsComponent::define),
        new ComponentType<>(BodyComponent.class, BodyComponent::define),
        new ComponentType<>(BodyPartComponent.class, BodyPartComponent::define),
        new ComponentType<>(MovementComponent.class, MovementComponent::define),
        new ComponentType<>(StatsComponent.class, StatsComponent::define),
        new ComponentType<>(NeedsComponent.class, NeedsComponent::define),
        new ComponentType<>(PrioritiesComponent.class, PrioritiesComponent::define),
        new ComponentType<>(WorkComponent.class, WorkComponent::define),
        new ComponentType<>(WanderingComponent.class, WanderingComponent::define),
        new ComponentType<>(EquipmentComponent.class, EquipmentComponent::define,
            EquipmentComponent::remove, "editor.confirm"),
        new ComponentType<>(EquippableComponent.class, EquippableComponent::define),
        new ComponentType<>(InventoryComponent.class, InventoryComponent::define,
            InventoryComponent::remove, "editor.confirm"),
        new ComponentType<>(RandomItemComponent.class, RandomItemComponent::define),
        new ComponentType<>(ItemComponent.class, ItemComponent::define),
        new ComponentType<>(SpriteComponent.class, SpriteComponent::define),
        new ComponentType<>(OwnerComponent.class, OwnerComponent::define, OwnerComponent::remove, "editor.removeOwner"),
        new ComponentType<>(SquadComponent.class, SquadComponent::define, SquadComponent::remove, "editor.removeSquad")
    );

    public boolean present(Entity entity) { return entity.get(type) != null; }

    public Runnable bind(Entity entity, ComponentForm form) {
        var initial = entity.get(type);
        var apply = definition.define(form, initial);
        return () -> {
            if (present(entity) != (initial != null)) throw new IllegalArgumentException("editor.stale");
            apply.accept(entity);
        };
    }
}
