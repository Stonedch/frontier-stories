class_name WanderingSystem
extends System

const Wandering = preload("res://scripts/components/wandering_component.gd")
const Movement = preload("res://scripts/components/path_movement_component.gd")
const Transform = preload("res://scripts/components/transform_component.gd")
const Pathfinder = preload("res://scripts/navigation/grid_pathfinder.gd")

const MIN_STEPS := 4
const MAX_STEPS := 8

var floor_layer: TileMapLayer
var _root: Node2D
var _pathfinder := Pathfinder.new()

func _init(manager: EntityManager, render_root: Node2D) -> void:
	super(manager)
	_root = render_root

func physics_update(delta: float) -> void:
	if not is_instance_valid(_root) or not _root.is_inside_tree():
		return
	for entity in entities.get_entities_with(Wandering):
		var wandering := entity.get_component(Wandering) as Wandering
		var movement := entity.get_component(Movement) as Movement
		var transform := entity.get_component(Transform) as Transform
		if movement == null or transform == null:
			continue
		if movement.combat_enabled or movement.manual_path_pending:
			wandering.wait_remaining = -1.0
			continue
		if movement.is_moving():
			wandering.wait_remaining = -1.0
			if movement.is_wandering and (
					not _has_floor(transform.position) or not _has_floor(movement.path[movement.next_point])):
				movement.stop()
			continue
		if wandering.wait_remaining < 0.0:
			wandering.wait_remaining = randf_range(2.0, 5.0)
		wandering.wait_remaining -= delta
		if wandering.wait_remaining > 0.0:
			continue
		wandering.wait_remaining = randf_range(2.0, 5.0)
		if not _has_floor(transform.position):
			continue
		var radius := movement.radius * maxf(_root.global_transform.x.length(), _root.global_transform.y.length())
		var path := _pathfinder.find_wander_path(floor_layer, _root.to_global(transform.position),
			radius, movement.collision_mask, MIN_STEPS, MAX_STEPS)
		if path.is_empty():
			continue
		for index in range(path.size()):
			path[index] = _root.to_local(path[index])
		movement.follow_path(path, true)

func _has_floor(position: Vector2) -> bool:
	if not is_instance_valid(floor_layer) or not floor_layer.enabled or floor_layer.tile_set == null:
		return false
	var cell := floor_layer.local_to_map(floor_layer.to_local(_root.to_global(position)))
	return floor_layer.get_cell_source_id(cell) >= 0
