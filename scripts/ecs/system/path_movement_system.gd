extends System

const STEERING_RATE := 5.0
const SPACE_WAYPOINT_DISTANCE := 5.0
const SPACE_ARRIVAL_DISTANCE := 2.0
const FORMATION_RADIUS := 3
const FORMATION_SPACING := 32.0
const DEFAULT_TILE_SIZE := Vector2(32, 32)
const TILE_DISTANCE_EPSILON := 0.00001
const ROUTE_BUDGET_USEC := 2500

@export var map: Node2D
@export var floor_layer: TileMapLayer
@export var wall_layer: TileMapLayer

var _orders: Dictionary[SquadUnit, Vector2] = {}
var _pathfinder := GridPathfinder.new()
var _route_unit: SquadUnit
var _route_frame := -1
var _route_deadline := 0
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

static func _tile_size(layer: TileMapLayer) -> Vector2:
	return Vector2(layer.tile_set.tile_size) if layer.tile_set != null else DEFAULT_TILE_SIZE

static func get_tile_width(layer: TileMapLayer) -> float:
	return layer.global_transform.basis_xform(Vector2(_tile_size(layer).x, 0.0)).length()

func physics_update(delta: float, entities: EntityContainer) -> void:
	if delta <= 0.0:
		return
	_apply_orders(entities)
	var space := map.get_world_2d().direct_space_state
	var tile_size := _tile_size(floor_layer)
	var tile_width := get_tile_width(floor_layer)
	var world_to_tiles := floor_layer.global_transform.affine_inverse()
	world_to_tiles = world_to_tiles.scaled(Vector2.ONE / tile_size)
	for entity in entities.get_simulated_entities_with(PathMovementComponent):
		var unit := entity as CharacterUnit
		if unit == null or (unit is SquadUnit and (unit == _route_unit or _orders.has(unit))):
			continue
		var movement := unit.get_component(PathMovementComponent) as PathMovementComponent
		_update_motion(unit, movement, delta, space, world_to_tiles, tile_width)

func _apply_orders(entities: EntityContainer) -> void:
	if not _can_route(_route_unit, entities) or _orders.has(_route_unit):
		_route_unit = null
		_pathfinder.cancel_path()
	if _route_unit == null and _orders.is_empty():
		return
	var frame := Engine.get_physics_frames()
	if frame != _route_frame:
		_route_frame = frame
		_route_deadline = Time.get_ticks_usec() + ROUTE_BUDGET_USEC
	while Time.get_ticks_usec() < _route_deadline:
		if _route_unit == null:
			if _orders.is_empty():
				return
			var unit: SquadUnit = _orders.keys()[0]
			var target := _orders[unit]
			_orders.erase(unit)
			if not _can_route(unit, entities):
				continue
			var movement := unit.get_component(PathMovementComponent) as PathMovementComponent
			if movement == null:
				continue
			_route_unit = unit
			_pathfinder.start_path(map, unit.global_position, target, movement.radius, movement.collision_mask, floor_layer)
		if not _pathfinder.advance_path(_route_deadline):
			return
		var movement := _route_unit.get_component(PathMovementComponent) as PathMovementComponent
		if movement != null and not _pathfinder.route.is_empty():
			movement.follow_path(_pathfinder.route)
		_route_unit = null

func _can_route(unit: SquadUnit, entities: EntityContainer) -> bool:
	return is_instance_valid(unit) and unit.get_parent() == entities and not unit.is_queued_for_deletion()

func _update_motion(unit: CharacterUnit, movement: PathMovementComponent, delta: float,
		space: PhysicsDirectSpaceState2D, world_to_tiles: Transform2D, tile_width: float) -> void:
	var start := unit.global_position
	var on_floor := GridPathfinder.has_floor_at(floor_layer, start)
	var perks := unit.perks
	_advance_waypoints(movement, perks, start, on_floor)
	var following_path := movement.is_moving()
	var stats := unit.stats
	var speed := stats.get_movement_speed(perks, on_floor, tile_width)
	var destination := start
	if on_floor:
		movement.velocity = Vector2.ZERO
		if following_path:
			var target := movement.path[movement.next_point]
			destination = start.move_toward(target, speed * delta)
	else:
		_steer_in_space(movement, start, speed, delta)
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
	var landed := GridPathfinder.has_floor_at(floor_layer, destination)
	if following_path:
		var distance := world_to_tiles.basis_xform(destination - start).length()
		var floor_fraction := _floor_fraction(start, destination, on_floor, landed)
		movement.athletics_distance += distance * floor_fraction
		movement.eva_distance += distance * (1.0 - floor_fraction)
	unit.face_motion(destination - start)
	if landed:
		movement.velocity = Vector2.ZERO
	elif on_floor:
		movement.velocity = start.direction_to(destination) * stats.get_movement_speed(perks, false, tile_width)
	_advance_waypoints(movement, perks, destination, landed)

func _floor_fraction(start: Vector2, destination: Vector2, starts_on_floor: bool, ends_on_floor: bool) -> float:
	if starts_on_floor == ends_on_floor:
		return 1.0 if starts_on_floor else 0.0
	var lower := 0.0
	var upper := 1.0
	for step in range(20):
		var middle := (lower + upper) * 0.5
		if GridPathfinder.has_floor_at(floor_layer, start.lerp(destination, middle)) == starts_on_floor:
			lower = middle
		else:
			upper = middle
	var boundary := (lower + upper) * 0.5
	return boundary if starts_on_floor else 1.0 - boundary

func _steer_in_space(movement: PathMovementComponent, position: Vector2, travel_speed: float, delta: float) -> void:
	if not movement.is_moving():
		return
	var offset := movement.path[movement.next_point] - position
	var acceleration := travel_speed * STEERING_RATE
	var speed := minf(travel_speed, sqrt(2.0 * acceleration * offset.length()))
	movement.velocity = movement.velocity.move_toward(offset.normalized() * speed, acceleration * delta)

func _advance_waypoints(movement: PathMovementComponent, perks: PerksComponent, position: Vector2, on_floor: bool) -> void:
	while movement.is_moving():
		var target := movement.path[movement.next_point]
		var reached := position.is_equal_approx(target)
		if not on_floor and not GridPathfinder.has_floor_at(floor_layer, target):
			var radius := SPACE_ARRIVAL_DISTANCE if movement.next_point == movement.path.size() - 1 else SPACE_WAYPOINT_DISTANCE
			reached = position.distance_squared_to(target) <= radius * radius
		if not reached:
			return
		movement.next_point += 1
		movement.athletics_distance = _credit_distance(perks, UnitStatsComponent.GROUND_PERK, movement.athletics_distance)
		movement.eva_distance = _credit_distance(perks, UnitStatsComponent.SPACE_PERK, movement.eva_distance)

func _credit_distance(perks: PerksComponent, perk: StringName, distance: float) -> float:
	var whole_tiles := floori(distance + TILE_DISTANCE_EPSILON)
	perks.add_experience(perk, whole_tiles)
	return maxf(0.0, distance - whole_tiles)
