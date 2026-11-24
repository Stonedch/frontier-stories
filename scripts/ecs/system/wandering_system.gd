extends System

@export var floor_layer: TileMapLayer

const MIN_STEPS := 4
const MAX_STEPS := 8

var _pathfinder := GridPathfinder.new()

func physics_update(delta: float, entities: EntityContainer) -> void:
	for entity in entities.get_simulated_entities_with(WanderingComponent):
		var wandering := entity.get_component(WanderingComponent) as WanderingComponent
		var movement := entity.get_component(PathMovementComponent) as PathMovementComponent
		if movement == null:
			continue
		if movement.is_moving():
			wandering.wait_remaining = -1.0
			if not GridPathfinder.has_floor_at(floor_layer, entity.global_position) or (
					not GridPathfinder.has_floor_at(floor_layer, movement.path[movement.next_point])):
				movement.stop()
			continue
		if wandering.wait_remaining < 0.0:
			wandering.wait_remaining = randf_range(2.0, 5.0)
		wandering.wait_remaining -= delta
		if wandering.wait_remaining > 0.0:
			continue
		wandering.wait_remaining = randf_range(2.0, 5.0)
		if GridPathfinder.has_floor_at(floor_layer, entity.global_position):
			var path := _pathfinder.find_wander_path(floor_layer, entity.global_position, movement.radius,
				movement.collision_mask, MIN_STEPS, MAX_STEPS)
			if not path.is_empty():
				movement.follow_path(path)
