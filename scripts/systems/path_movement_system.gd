class_name PathMovementSystem
extends System

const Movement = preload("res://scripts/components/path_movement_component.gd")
const Transform = preload("res://scripts/components/transform_component.gd")
const Sprite = preload("res://scripts/components/sprite_component.gd")
const Pathfinder = preload("res://scripts/navigation/grid_pathfinder.gd")
const STEERING_RATE := 5.0
const FLOATING_WAYPOINT_DISTANCE := 5.0

signal entity_moved(entity: Entity, start: Vector2, finish: Vector2)

var floor_layer: TileMapLayer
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
		var transform := entity.get_component(Transform) as Transform
		if transform == null:
			movement.stop()
			movement.velocity = Vector2.ZERO
			movement.is_floating = false
			continue
		var start := transform.position
		var global_start := _root.to_global(start)
		movement.is_floating = not Pathfinder.has_floor_at(floor_layer, global_start)
		if movement.is_moving() and not start.is_equal_approx(movement.expected_position):
			_block(movement)
			continue
		var next := start
		var departure_velocity := Vector2.ZERO
		if movement.is_floating:
			_steer_in_space(movement, start, transform.speed, delta)
			next += movement.velocity * delta
		else:
			movement.velocity = Vector2.ZERO
			while movement.is_moving() and start.is_equal_approx(movement.path[movement.next_point]):
				_reach_waypoint(movement)
			if movement.is_moving():
				var target := movement.path[movement.next_point]
				next = start.move_toward(target, transform.speed * delta)
				departure_velocity = start.direction_to(target) * transform.speed
		if next == start:
			continue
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
		var next_is_floating := not Pathfinder.has_floor_at(floor_layer, global_next)
		if not next_is_floating:
			movement.velocity = Vector2.ZERO
		elif not movement.is_floating:
			movement.velocity = departure_velocity
		movement.is_floating = next_is_floating
		entity_moved.emit(entity, global_start, global_next)
		var appearance := entity.get_component(Sprite) as Sprite
		if appearance != null:
			var facing := (next - start).rotated(-transform.rotation)
			if absf(facing.x) > absf(facing.y):
				appearance.direction = "east" if facing.x > 0 else "west"
			else:
				appearance.direction = "south" if facing.y > 0 else "north"
		if movement.is_moving() and _reached_target(movement, next):
			_reach_waypoint(movement)

func _steer_in_space(movement: Movement, position: Vector2, speed: float, delta: float) -> void:
	if not movement.is_moving():
		return
	if _reached_target(movement, position):
		_reach_waypoint(movement)
		if not movement.is_moving():
			return
	var offset := movement.path[movement.next_point] - position
	var acceleration := speed * STEERING_RATE
	var desired_speed := minf(speed, sqrt(2.0 * acceleration * offset.length()))
	var desired_velocity := offset.normalized() * desired_speed
	movement.velocity = movement.velocity.move_toward(desired_velocity, acceleration * delta)

func _reached_target(movement: Movement, position: Vector2) -> bool:
	var target := movement.path[movement.next_point]
	if movement.is_floating and not Pathfinder.has_floor_at(floor_layer, _root.to_global(target)):
		var distance := Movement.FLOATING_ARRIVAL_DISTANCE if movement.next_point == movement.path.size() - 1 else FLOATING_WAYPOINT_DISTANCE
		return position.distance_squared_to(target) <= distance * distance
	return position.is_equal_approx(target)

func _reach_waypoint(movement: Movement) -> void:
	movement.next_point += 1
	movement.arrived = not movement.is_moving()

func _block(movement: Movement) -> void:
	movement.velocity = Vector2.ZERO
	if not movement.is_moving():
		return
	GameLog.warning("PathMovementSystem", "Movement blocked at %s" % movement.expected_position)
	movement.stop()
	movement.blocked = true
