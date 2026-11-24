class_name GridPathfinder
extends RefCounted

const MAX_SEARCH_CELLS := 65536
const LOCAL_MAP_MARGIN := 32
const SIMPLIFY_LOOKAHEAD := 16
const CARDINAL_DIRECTIONS: Array[Vector2i] = [
	Vector2i.LEFT, Vector2i.RIGHT, Vector2i.UP, Vector2i.DOWN,
]

var last_error: String = ""
var route := PackedVector2Array()
var _reference: TileMapLayer
var _space: PhysicsDirectSpaceState2D
var _query: PhysicsShapeQueryParameters2D
var _collision_mask: int
var _search: CellSearch
var _route_start: Vector2
var _route_goal: Vector2
var _route_floor: TileMapLayer

class SearchEntry:
	var cell: Vector2i
	var distance: float
	var remaining: float

	func _init(position: Vector2i, travelled: float, estimate: float) -> void:
		cell = position
		distance = travelled
		remaining = estimate

	func precedes(other: SearchEntry) -> bool:
		var cost := distance + remaining
		var other_cost := other.distance + other.remaining
		return remaining < other.remaining if cost == other_cost else cost < other_cost

class CellSearch:
	var start: Vector2i
	var goal: Vector2i
	var bounds: Rect2i
	var blocked: Dictionary[Vector2i, bool]
	var step_size: Vector2
	var pending: Array[SearchEntry] = []
	var distances: Dictionary[Vector2i, float] = {}
	var parents: Dictionary[Vector2i, Vector2i] = {}
	var checked: Dictionary[Vector2i, bool] = {}

static func has_floor_at(layer: TileMapLayer, global_point: Vector2) -> bool:
	if not is_instance_valid(layer) or not layer.enabled or layer.tile_set == null:
		return false
	return layer.get_cell_source_id(layer.local_to_map(layer.to_local(global_point))) >= 0

# Points are in global coordinates. Run physics queries during the physics step.
func find_path(map: Node2D, start: Vector2, goal: Vector2, radius: float, collision_mask: int,
		floor_layer: TileMapLayer) -> PackedVector2Array:
	start_path(map, start, goal, radius, collision_mask, floor_layer)
	advance_path()
	return route

func start_path(map: Node2D, start: Vector2, goal: Vector2, radius: float, collision_mask: int,
		floor_layer: TileMapLayer) -> void:
	last_error = ""
	_reference = null
	_search = null
	_route_start = start
	_route_goal = goal
	_route_floor = floor_layer
	route = _prepare_path(map, start, goal, radius, collision_mask, floor_layer)

func _prepare_path(map: Node2D, start: Vector2, goal: Vector2, radius: float, collision_mask: int,
		floor_layer: TileMapLayer) -> PackedVector2Array:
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
	if not _point_clear(start) or not _point_clear(goal):
		return _fail("The origin or destination overlaps a collision shape")
	if start.is_equal_approx(goal):
		return PackedVector2Array([start])
	if (_same_axis(start, goal) and _motion_clear(start, goal)) or _space_connection(floor_layer, start, goal):
		return PackedVector2Array([start, goal])
	var start_cell := _reference.local_to_map(_reference.to_local(start))
	var goal_cell := _reference.local_to_map(_reference.to_local(goal))
	var bounds := Rect2i(start_cell, Vector2i.ONE).expand(goal_cell)
	if float(bounds.size.x) * float(bounds.size.y) > MAX_SEARCH_CELLS:
		return _fail("The route exceeds the navigation search limit")
	var nearby := bounds.grow(LOCAL_MAP_MARGIN)
	var search_rect := Rect2(_reference.map_to_local(nearby.position),
		_reference.map_to_local(nearby.end) - _reference.map_to_local(nearby.position))
	var blocked: Dictionary[Vector2i, bool] = {}
	for layer in layers:
		if not layer.enabled or layer.tile_set == null or layer.tile_set.get_physics_layers_count() == 0:
			continue
		var layer_rect := (layer.global_transform.affine_inverse() * _reference.global_transform * search_rect)
		var cells := (layer as StationTileLayer).cells_in_local_rect(layer_rect) if layer is StationTileLayer else layer.get_used_cells()
		for cell in cells:
			var data := layer.get_cell_tile_data(cell)
			if data == null or not _has_collision(layer, data):
				continue
			var point := layer.to_global(layer.map_to_local(cell))
			var grid_cell := _reference.local_to_map(_reference.to_local(point))
			# Support aligned layers, including translated/rotated map scenes.
			if not nearby.has_point(grid_cell) or not point.is_equal_approx(_center(grid_cell)):
				continue
			bounds = bounds.expand(grid_cell)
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
	if blocked.has(start_cell) or blocked.has(goal_cell) or (
			not _point_clear(_center(start_cell)) or not _point_clear(_center(goal_cell))):
		return _fail("The origin or destination is blocked")
	_search = CellSearch.new()
	_search.start = start_cell
	_search.goal = goal_cell
	_search.bounds = bounds
	_search.blocked = blocked
	_search.step_size = Vector2(cell_width, cell_height)
	_search.pending.append(SearchEntry.new(start_cell, 0.0, _estimate(start_cell, goal_cell, _search.step_size)))
	_search.distances[start_cell] = 0.0
	_search.checked[start_cell] = true
	_search.checked[goal_cell] = true
	return PackedVector2Array()

func advance_path(deadline_usec := 0) -> bool:
	if _search == null:
		return true
	var search := _search
	while not search.pending.is_empty():
		if deadline_usec > 0 and Time.get_ticks_usec() >= deadline_usec:
			return false
		var current := _pop_search_entry(search.pending)
		if current.distance > search.distances[current.cell]:
			continue
		if current.cell == search.goal:
			route = _complete_path(search)
			_search = null
			return true
		_expand_cell(search, current)
	route = _fail("The destination is unreachable")
	_search = null
	return true

func cancel_path() -> void:
	_search = null

func _expand_cell(search: CellSearch, current: SearchEntry) -> void:
	var from := _center(current.cell)
	for direction in CARDINAL_DIRECTIONS:
		var neighbor := current.cell + direction
		var distance := current.distance + (search.step_size.x if direction.x != 0 else search.step_size.y)
		if not search.bounds.has_point(neighbor) or search.blocked.has(neighbor) or distance >= search.distances.get(neighbor, INF):
			continue
		var target := _center(neighbor)
		if not search.checked.has(neighbor):
			search.checked[neighbor] = _point_clear(target)
		if not search.checked[neighbor] or not _motion_clear(from, target):
			continue
		search.distances[neighbor] = distance
		search.parents[neighbor] = current.cell
		_push_search_entry(search.pending, SearchEntry.new(neighbor, distance, _estimate(neighbor, search.goal, search.step_size)))

func _complete_path(search: CellSearch) -> PackedVector2Array:
	var centers := PackedVector2Array()
	var cell := search.goal
	while cell != search.start:
		centers.append(_center(cell))
		cell = search.parents[cell]
	centers.append(_center(search.start))
	centers.reverse()
	var floor_layer := _route_floor
	var start := _route_start
	var goal := _route_goal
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

func _estimate(cell: Vector2i, goal: Vector2i, step_size: Vector2) -> float:
	return Vector2((goal - cell).abs()).dot(step_size)

func _push_search_entry(heap: Array[SearchEntry], entry: SearchEntry) -> void:
	var index := heap.size()
	heap.append(entry)
	while index > 0:
		var parent := (index - 1) >> 1
		if not entry.precedes(heap[parent]):
			break
		heap[index] = heap[parent]
		index = parent
	heap[index] = entry

func _pop_search_entry(heap: Array[SearchEntry]) -> SearchEntry:
	var first := heap[0]
	var last: SearchEntry = heap.pop_back()
	if heap.is_empty():
		return first
	var index := 0
	var child := 1
	while child < heap.size():
		if child + 1 < heap.size() and heap[child + 1].precedes(heap[child]):
			child += 1
		if not heap[child].precedes(last):
			break
		heap[index] = heap[child]
		index = child
		child = index * 2 + 1
	heap[index] = last
	return first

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
	# Collapse straight runs before trying more expensive space shortcuts.
	var corners := PackedVector2Array([raw[0]])
	for index in range(1, raw.size() - 1):
		var incoming := raw[index - 1].direction_to(raw[index])
		var outgoing := raw[index].direction_to(raw[index + 1])
		if not incoming.is_equal_approx(outgoing):
			corners.append(raw[index])
	if raw.size() > 1:
		corners.append(raw[-1])
	var result := PackedVector2Array([raw[0]])
	var current := 0
	while current < corners.size() - 1:
		var next := mini(current + SIMPLIFY_LOOKAHEAD, corners.size() - 1)
		while next > current + 1:
			if (_same_axis(corners[current], corners[next]) and can_travel(corners[current], corners[next])
					or _space_connection(floor_layer, corners[current], corners[next])):
				break
			next -= 1
		result.append(corners[next])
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
