class_name PathMovementSystem
extends System

const Movement = preload("res://scripts/components/path_movement_component.gd")
const Transform = preload("res://scripts/components/transform_component.gd")
const Sprite = preload("res://scripts/components/sprite_component.gd")

signal entity_moved(entity: Entity, start: Vector2, finish: Vector2)

var _root: Node2D
var _shape := CircleShape2D.new()
var _query := PhysicsShapeQueryParameters2D.new()

func _init(manager: EntityManager, render_root: Node2D) -> void:
	super(manager)
	_root = render_root
	_query.shape = _shape
	_query.collide_with_areas = false

func physics_update(delta: float) -> void:
	if delta <= 0 or not is_instance_valid(_root) or not _root.is_inside_tree():
		return
	var space := _root.get_world_2d().direct_space_state
	for entity in entities.get_entities_with(Movement):
		var movement := entity.get_component(Movement) as Movement
		if not movement.is_moving():
			continue
		var transform := entity.get_component(Transform) as Transform
		if transform == null:
			movement.stop()
			continue
		if not transform.position.is_equal_approx(movement.expected_position):
			_block(movement)
			continue
		while movement.is_moving() and transform.position.is_equal_approx(movement.path[movement.next_point]):
			movement.next_point += 1
		if not movement.is_moving():
			movement.arrived = true
			continue
		var target := movement.path[movement.next_point]
		var direction := target - transform.position
		var next := transform.position.move_toward(target, transform.speed * delta)
		var global_start := _root.to_global(transform.position)
		var global_next := _root.to_global(next)
		_shape.radius = movement.radius * maxf(_root.global_transform.x.length(), _root.global_transform.y.length())
		_query.collision_mask = movement.collision_mask
		_query.transform = Transform2D(0, global_start)
		_query.motion = Vector2.ZERO
		if not space.intersect_shape(_query, 1).is_empty():
			_block(movement)
			continue
		_query.motion = global_next - global_start
		var sweep := space.cast_motion(_query)
		if sweep.size() != 2 or sweep[0] < 1.0:
			_block(movement)
			continue
		transform.position = next
		movement.expected_position = next
		entity_moved.emit(entity, global_start, global_next)
		var appearance := entity.get_component(Sprite) as Sprite
		if appearance != null:
			var facing := direction.rotated(-transform.rotation)
			if absf(facing.x) > absf(facing.y):
				appearance.direction = "east" if facing.x > 0 else "west"
			else:
				appearance.direction = "south" if facing.y > 0 else "north"
		if next.is_equal_approx(target):
			transform.position = target
			movement.expected_position = target
			movement.next_point += 1
			movement.arrived = not movement.is_moving()

func _block(movement: Movement) -> void:
	GameLog.warning("PathMovementSystem", "Movement blocked at %s" % movement.expected_position)
	movement.stop()
	movement.blocked = true
