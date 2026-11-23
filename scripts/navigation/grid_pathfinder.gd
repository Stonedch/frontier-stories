class_name GridPathfinder
extends RefCounted

const MAX_SEARCH_CELLS := 65536
const CARDINAL_DIRECTIONS: Array[Vector2i] = [
	Vector2i.LEFT, Vector2i.RIGHT, Vector2i.UP, Vector2i.DOWN,
]

var last_error: String = ""
var _reference: TileMapLayer
var _walkable: Dictionary[Vector2i, bool] = {}
var _space: PhysicsDirectSpaceState2D
var _query: PhysicsShapeQueryParameters2D
var _collision_mask: int

static func has_floor_at(layer: TileMapLayer, global_point: Vector2) -> bool:
	if not is_instance_valid(layer) or not layer.enabled or layer.tile_set == null:
		return false
	return layer.get_cell_source_id(layer.local_to_map(layer.to_local(global_point))) >= 0

# Points are in global coordinates. Run physics queries during the physics step.
func find_path(map: Node2D, start: Vector2, goal: Vector2, radius: float, collision_mask: int,
		floor_layer: TileMapLayer) -> PackedVector2Array:
	last_error = ""
	_walkable.clear()
	_reference = null
	if not is_instance_valid(map) or not start.is_finite() or not goal.is_finite():
		return _fail("Map or route endpoints are invalid")
	_prepare_collision_query(map, radius, collision_mask)
	var layers: Array[TileMapLayer] = []
	_collect_layers(map, layers)
	for layer in layers:
		if not layer.enabled or layer.tile_set == null:
			continue
		_reference = layer
		break
	if _reference == null:
		return _fail("The map has no navigation grid")
	if _space_connection(floor_layer, start, goal):
		return PackedVector2Array([start]) if start.is_equal_approx(goal) else PackedVector2Array([start, goal])
	var start_cell := _reference.local_to_map(_reference.to_local(start))
	var goal_cell := _reference.local_to_map(_reference.to_local(goal))
	var bounds := Rect2i(start_cell, Vector2i.ONE).expand(goal_cell)
	var blocked: Dictionary[Vector2i, bool] = {}
	for layer in layers:
		if not layer.enabled or layer.tile_set == null:
			continue
		layer.update_internals()
		for cell in layer.get_used_cells():
			var data := layer.get_cell_tile_data(cell)
			if data == null:
				continue
			var point := layer.to_global(layer.map_to_local(cell))
			var grid_cell := _reference.local_to_map(_reference.to_local(point))
			# Support aligned layers, including translated/rotated map scenes.
			if not point.is_equal_approx(_center(grid_cell)):
				continue
			bounds = bounds.expand(grid_cell)
			if _has_collision(layer, data):
				blocked[grid_cell] = true
	# Include open space around the station and both endpoints. Padding gives
	# agents room to pass around exterior walls without an unbounded graph.
	var tile_size := Vector2(_reference.tile_set.tile_size)
	var cell_width := (_reference.global_transform.x * tile_size.x).length()
	var cell_height := (_reference.global_transform.y * tile_size.y).length()
	var padding := maxi(2, ceili(radius / maxf(0.01, minf(cell_width, cell_height))) + 1)
	bounds = bounds.grow(padding)
	if float(bounds.size.x) * float(bounds.size.y) > MAX_SEARCH_CELLS:
		return _fail("The route exceeds the navigation search limit")
	for y in range(bounds.position.y, bounds.end.y):
		for x in range(bounds.position.x, bounds.end.x):
			var cell := Vector2i(x, y)
			if not blocked.has(cell) and _point_clear(_center(cell)):
				_walkable[cell] = true
	if not _walkable.has(start_cell) or not _walkable.has(goal_cell):
		return _fail("The origin or destination is blocked")
	if not _point_clear(start) or not _point_clear(goal):
		return _fail("The origin or destination overlaps a collision shape")
	var graph := AStar2D.new()
	var ids: Dictionary[Vector2i, int] = {}
	for cell in _walkable:
		var id := graph.get_available_point_id()
		ids[cell] = id
		graph.add_point(id, _center(cell))
	for cell in _walkable:
		# Movement is restricted to the four cardinal neighbors.
		for offset in [Vector2i.RIGHT, Vector2i.DOWN]:
			var neighbor: Vector2i = cell + offset
			if ids.has(neighbor) and _motion_clear(_center(cell), _center(neighbor)):
				graph.connect_points(ids[cell], ids[neighbor])
	var centers := graph.get_point_path(ids[start_cell], ids[goal_cell])
	if centers.is_empty():
		return _fail("The destination is unreachable")
	var raw := _endpoint_connection(floor_layer, start, centers[0])
	var finish := _endpoint_connection(floor_layer, centers[-1], goal)
	if raw.is_empty() or finish.is_empty():
		return _fail("Cannot safely connect the exact endpoints to the route")
	for point in centers:
		if not raw[-1].is_equal_approx(point):
			raw.append(point)
	for point in finish:
		if not raw[-1].is_equal_approx(point):
			raw.append(point)
	return _simplify_path(raw, floor_layer)

func find_wander_path(floor_layer: TileMapLayer, start: Vector2, radius: float, collision_mask: int,
		min_steps: int, max_steps: int) -> PackedVector2Array:
	if not is_instance_valid(floor_layer) or not floor_layer.enabled or floor_layer.tile_set == null:
		return PackedVector2Array()
	_reference = floor_layer
	_prepare_collision_query(floor_layer, radius, collision_mask)
	var origin := floor_layer.local_to_map(floor_layer.to_local(start))
	if floor_layer.get_cell_source_id(origin) < 0:
		return PackedVector2Array()
	var path := _endpoint_connection(floor_layer, start, _center(origin))
	if path.is_empty():
		return path

	var pending: Array[Vector2i] = [origin]
	var distances: Dictionary[Vector2i, int] = {origin: 0}
	var parents: Dictionary[Vector2i, Vector2i] = {}
	var destinations: Array[Vector2i] = []
	var index := 0
	while index < pending.size():
		var cell := pending[index]
		index += 1
		var distance := distances[cell]
		if distance >= min_steps:
			destinations.append(cell)
		if distance >= max_steps:
			continue
		for direction in CARDINAL_DIRECTIONS:
			var neighbor := cell + direction
			if distances.has(neighbor) or floor_layer.get_cell_source_id(neighbor) < 0:
				continue
			if not can_travel(_center(cell), _center(neighbor)):
				continue
			distances[neighbor] = distance + 1
			parents[neighbor] = cell
			pending.append(neighbor)
	if destinations.is_empty():
		return PackedVector2Array()
	var destination: Vector2i = destinations.pick_random()
	var steps: Array[Vector2i] = []
	while destination != origin:
		steps.append(destination)
		destination = parents[destination]
	for step in range(steps.size() - 1, -1, -1):
		path.append(_center(steps[step]))
	return path

func _prepare_collision_query(node: Node2D, radius: float, collision_mask: int) -> void:
	_collision_mask = collision_mask
	_space = node.get_world_2d().direct_space_state
	var shape := CircleShape2D.new()
	shape.radius = maxf(radius, 0.1)
	_query = PhysicsShapeQueryParameters2D.new()
	_query.shape = shape
	_query.collision_mask = collision_mask
	_query.collide_with_areas = false

func can_travel(from: Vector2, to: Vector2) -> bool:
	if not is_instance_valid(_reference) or _query == null:
		return false
	return _point_clear(from) and _point_clear(to) and _motion_clear(from, to)

func _point_clear(point: Vector2) -> bool:
	_query.transform = Transform2D(0, point)
	_query.motion = Vector2.ZERO
	return _space.intersect_shape(_query, 1).is_empty()

func _motion_clear(from: Vector2, to: Vector2) -> bool:
	_query.transform = Transform2D(0, from)
	_query.motion = to - from
	var result := _space.cast_motion(_query)
	return result.size() == 2 and result[0] >= 1.0

func _center(cell: Vector2i) -> Vector2:
	return _reference.to_global(_reference.map_to_local(cell))

func _has_collision(layer: TileMapLayer, data: TileData) -> bool:
	if not layer.collision_enabled:
		return false
	for index in range(layer.tile_set.get_physics_layers_count()):
		if layer.tile_set.get_physics_layer_collision_layer(index) & _collision_mask:
			if data.get_collision_polygons_count(index) > 0:
				return true
	return false

func _endpoint_connection(floor_layer: TileMapLayer, from: Vector2, to: Vector2) -> PackedVector2Array:
	if from.is_equal_approx(to):
		return PackedVector2Array([from])
	if (_same_axis(from, to) and can_travel(from, to)) or _space_connection(floor_layer, from, to):
		return PackedVector2Array([from, to])
	# Exact clicks need not be at a tile center. Use a checked right-angle
	# connector inside the endpoint tile.
	var a := _reference.to_local(from)
	var b := _reference.to_local(to)
	for local_bend in [Vector2(b.x, a.y), Vector2(a.x, b.y)]:
		var bend := _reference.to_global(local_bend)
		if can_travel(from, bend) and can_travel(bend, to):
			return PackedVector2Array([from, bend, to])
	return PackedVector2Array()

func _same_axis(from: Vector2, to: Vector2) -> bool:
	var a := _reference.to_local(from)
	var b := _reference.to_local(to)
	return is_equal_approx(a.x, b.x) or is_equal_approx(a.y, b.y)

func _space_connection(floor_layer: TileMapLayer, from: Vector2, to: Vector2) -> bool:
	if has_floor_at(floor_layer, from) or has_floor_at(floor_layer, to):
		return false
	if is_instance_valid(floor_layer) and floor_layer.enabled and floor_layer.tile_set != null:
		var a := floor_layer.to_local(from)
		var b := floor_layer.to_local(to)
		var step := float(mini(floor_layer.tile_set.tile_size.x, floor_layer.tile_set.tile_size.y)) * 0.25
		var samples := ceili(a.distance_to(b) / step)
		if samples > MAX_SEARCH_CELLS:
			return false
		for index in range(1, samples):
			if floor_layer.get_cell_source_id(floor_layer.local_to_map(a.lerp(b, float(index) / samples))) >= 0:
				return false
	return can_travel(from, to)

func _simplify_path(raw: PackedVector2Array, floor_layer: TileMapLayer) -> PackedVector2Array:
	var result := PackedVector2Array([raw[0]])
	var current := 0
	while current < raw.size() - 1:
		var next := raw.size() - 1
		while next > current + 1:
			if (_same_axis(raw[current], raw[next]) and can_travel(raw[current], raw[next])
					or _space_connection(floor_layer, raw[current], raw[next])):
				break
			next -= 1
		result.append(raw[next])
		current = next
	return result

func _collect_layers(node: Node, result: Array[TileMapLayer]) -> void:
	if node is TileMapLayer:
		result.append(node)
	for child in node.get_children():
		_collect_layers(child, result)

func _fail(message: String) -> PackedVector2Array:
	last_error = message
	return PackedVector2Array()
