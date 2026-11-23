extends System

const STEERING_RATE := 5.0
const SPACE_WAYPOINT_DISTANCE := 5.0
const SPACE_ARRIVAL_DISTANCE := 2.0
const FORMATION_RADIUS := 3
const FORMATION_SPACING := 32.0

@export var map: Node2D
@export var floor_layer: TileMapLayer
@export var wall_layer: TileMapLayer

var _orders: Dictionary[SquadUnit, Vector2] = {}
var _pathfinder := GridPathfinder.new()
var _shape := CircleShape2D.new()
var _query := PhysicsShapeQueryParameters2D.new()

func _ready() -> void:
	_query.shape = _shape
	_query.collide_with_areas = false

func order_members(members: Array[SquadUnit], target: Vector2) -> void:
	if members.is_empty() or not target.is_finite():
		return
	var points := _formation_points(target, members.size())
	for index in range(mini(members.size(), points.size())):
		var member := members[index]
		if is_instance_valid(member) and not member.is_queued_for_deletion():
			_orders[member] = points[index]

func line_formation(members: Array[SquadUnit], start: Vector2, end: Vector2) -> Dictionary[SquadUnit, Vector2]:
	var formation: Dictionary[SquadUnit, Vector2] = {}
	var ordered: Array[SquadUnit] = []
	for unit in members:
		if is_instance_valid(unit) and unit.is_inside_tree() and not unit.is_queued_for_deletion():
			ordered.append(unit)
	if ordered.is_empty() or not start.is_finite() or not end.is_finite():
		return formation
	var direction := start.direction_to(end)
	if direction.is_zero_approx():
		direction = Vector2.RIGHT
	var axis := direction
	ordered.sort_custom(func(a: SquadUnit, b: SquadUnit) -> bool:
		return a.global_position.dot(axis) < b.global_position.dot(axis))
	var spacing := maxf(FORMATION_SPACING, start.distance_to(end) / maxi(1, ordered.size() - 1))
	var anchor := end if ordered.size() == 1 else start
	for index in range(ordered.size()):
		var point := anchor + direction * spacing * index
		var movement := ordered[index].get_component(PathMovementComponent) as PathMovementComponent
		if movement != null and _formation_slot_clear(point, movement.radius):
			formation[ordered[index]] = point
	return formation

func order_formation(formation: Dictionary[SquadUnit, Vector2]) -> void:
	_orders.merge(formation, true)

func _formation_slot_clear(point: Vector2, radius: float) -> bool:
	if _has_wall(point):
		return false
	for corner in [Vector2(-1, -1), Vector2(1, -1), Vector2(-1, 1), Vector2(1, 1)]:
		if _has_wall(point + corner * radius):
			return false
	return true

func _formation_points(target: Vector2, count: int) -> PackedVector2Array:
	var points := PackedVector2Array()
	if floor_layer.tile_set == null or _has_wall(target):
		return points
	var origin := floor_layer.local_to_map(floor_layer.to_local(target))
	var origin_center := floor_layer.to_global(floor_layer.map_to_local(origin))
	var on_floor := GridPathfinder.has_floor_at(floor_layer, target)
	var cells: Array[Vector2i] = []
	for y in range(-FORMATION_RADIUS, FORMATION_RADIUS + 1):
		for x in range(-FORMATION_RADIUS, FORMATION_RADIUS + 1):
			cells.append(Vector2i(x, y))
	cells.sort_custom(func(a: Vector2i, b: Vector2i) -> bool: return a.length_squared() < b.length_squared())
	for offset in cells:
		var center := floor_layer.to_global(floor_layer.map_to_local(origin + offset))
		var point := center if on_floor else target + center - origin_center
		if not _has_wall(point) and GridPathfinder.has_floor_at(floor_layer, point) == on_floor:
			points.append(point)
			if points.size() == count:
				break
	return points

func _has_wall(point: Vector2) -> bool:
	return GridPathfinder.has_floor_at(wall_layer, point)

func physics_update(delta: float, entities: EntityContainer) -> void:
	if delta <= 0.0:
		return
	_apply_orders(entities)
	var space := map.get_world_2d().direct_space_state
	for entity in entities.get_entities_with(PathMovementComponent):
		var unit := entity as CharacterUnit
		if unit == null:
			continue
		var movement := unit.get_component(PathMovementComponent) as PathMovementComponent
		_update_motion(unit, movement, delta, space)

func _apply_orders(entities: EntityContainer) -> void:
	for unit in _orders:
		if not is_instance_valid(unit) or unit.get_parent() != entities or unit.is_queued_for_deletion():
			continue
		var movement := unit.get_component(PathMovementComponent) as PathMovementComponent
		if movement != null:
			var path := _pathfinder.find_path(map, unit.global_position, _orders[unit], movement.radius,
				movement.collision_mask, floor_layer)
			if not path.is_empty():
				movement.follow_path(path)
	_orders.clear()

func _update_motion(unit: CharacterUnit, movement: PathMovementComponent, delta: float,
		space: PhysicsDirectSpaceState2D) -> void:
	var start := unit.global_position
	var on_floor := GridPathfinder.has_floor_at(floor_layer, start)
	_advance_waypoints(movement, start, on_floor)
	var destination := start
	var departure_velocity := Vector2.ZERO
	if on_floor:
		movement.velocity = Vector2.ZERO
		if movement.is_moving():
			var target := movement.path[movement.next_point]
			destination = start.move_toward(target, movement.speed * delta)
			departure_velocity = start.direction_to(target) * movement.speed
	else:
		_steer_in_space(movement, start, delta)
		destination += movement.velocity * delta
	if destination == start:
		return

	_shape.radius = movement.radius
	_query.collision_mask = movement.collision_mask
	_query.transform = Transform2D(0.0, start)
	_query.motion = Vector2.ZERO
	if not space.intersect_shape(_query, 1).is_empty():
		movement.stop()
		return
	_query.motion = destination - start
	var sweep := space.cast_motion(_query)
	if sweep.size() != 2 or sweep[0] < 1.0:
		movement.stop()
		return

	unit.global_position = destination
	unit.face_motion(destination - start)
	var landed := GridPathfinder.has_floor_at(floor_layer, destination)
	if landed:
		movement.velocity = Vector2.ZERO
	elif on_floor:
		movement.velocity = departure_velocity
	_advance_waypoints(movement, destination, landed)

func _steer_in_space(movement: PathMovementComponent, position: Vector2, delta: float) -> void:
	if not movement.is_moving():
		return
	var offset := movement.path[movement.next_point] - position
	var acceleration := movement.speed * STEERING_RATE
	var speed := minf(movement.speed, sqrt(2.0 * acceleration * offset.length()))
	movement.velocity = movement.velocity.move_toward(offset.normalized() * speed, acceleration * delta)

func _advance_waypoints(movement: PathMovementComponent, position: Vector2, on_floor: bool) -> void:
	while movement.is_moving():
		var target := movement.path[movement.next_point]
		var reached := position.is_equal_approx(target)
		if not on_floor and not GridPathfinder.has_floor_at(floor_layer, target):
			var radius := SPACE_ARRIVAL_DISTANCE if movement.next_point == movement.path.size() - 1 else SPACE_WAYPOINT_DISTANCE
			reached = position.distance_squared_to(target) <= radius * radius
		if not reached:
			return
		movement.next_point += 1
