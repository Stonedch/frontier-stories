class_name GridPathfinder
extends RefCounted

var last_error: String = ""
var _reference: TileMapLayer
var _walkable: Dictionary[Vector2i, bool] = {}
var _space: PhysicsDirectSpaceState2D
var _query: PhysicsShapeQueryParameters2D
var _collision_mask: int

func get_tile_center(map: Node2D, global_point: Vector2) -> Vector2:
	if not is_instance_valid(map) or not global_point.is_finite():
		return Vector2.INF
	var layers: Array[TileMapLayer] = []
	_collect_layers(map, layers)
	var fallback: TileMapLayer
	for layer in layers:
		if not layer.enabled or layer.tile_set == null:
			continue
		if fallback == null:
			fallback = layer
		var cell := layer.local_to_map(layer.to_local(global_point))
		if layer.get_cell_source_id(cell) >= 0:
			return layer.to_global(layer.map_to_local(cell))
	# Empty cells still belong to the map grid and can receive an unreachable marker.
	if fallback != null:
		var cell := fallback.local_to_map(fallback.to_local(global_point))
		return fallback.to_global(fallback.map_to_local(cell))
	return Vector2.INF

# Points are in global coordinates. Run physics queries during the physics step.
func find_path(map: Node2D, start: Vector2, goal: Vector2, radius: float, collision_mask: int) -> PackedVector2Array:
	last_error = ""
	_walkable.clear()
	_reference = null
	if not is_instance_valid(map) or not start.is_finite() or not goal.is_finite():
		return _fail("Map or route endpoints are invalid")
	_collision_mask = collision_mask
	_space = map.get_world_2d().direct_space_state
	var shape := CircleShape2D.new()
	shape.radius = maxf(radius, 0.1)
	_query = PhysicsShapeQueryParameters2D.new()
	_query.shape = shape
	_query.collision_mask = collision_mask
	_query.collide_with_areas = false
	var layers: Array[TileMapLayer] = []
	_collect_layers(map, layers)
	for layer in layers:
		if not layer.enabled or layer.tile_set == null:
			continue
		layer.update_internals()
		var cell := layer.local_to_map(layer.to_local(start))
		var data := layer.get_cell_tile_data(cell)
		if data != null and not _has_collision(layer, data):
			_reference = layer
			break
	if _reference == null:
		return _fail("The route origin is not on a floor tile")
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
			if _has_collision(layer, data):
				blocked[grid_cell] = true
			else:
				_walkable[grid_cell] = true
	for cell in _walkable.keys():
		if blocked.has(cell) or not _point_clear(_center(cell)):
			_walkable.erase(cell)
	var start_cell := _reference.local_to_map(_reference.to_local(start))
	var goal_cell := _reference.local_to_map(_reference.to_local(goal))
	if not _walkable.has(start_cell) or not _walkable.has(goal_cell):
		return _fail("The origin or destination is blocked or outside the floor")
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
	var raw := _axis_connection(start, centers[0])
	var finish := _axis_connection(centers[-1], goal)
	if raw.is_empty() or finish.is_empty():
		return _fail("Cannot safely connect the exact endpoints to the route")
	for point in centers:
		if not raw[-1].is_equal_approx(point):
			raw.append(point)
	for point in finish:
		if not raw[-1].is_equal_approx(point):
			raw.append(point)
	return _simplify_cardinal(raw)

func can_travel(from: Vector2, to: Vector2) -> bool:
	if not is_instance_valid(_reference) or _query == null:
		return false
	return _on_floor(from, to) and _point_clear(from) and _point_clear(to) and _motion_clear(from, to)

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

func _on_floor(from: Vector2, to: Vector2) -> bool:
	# Supercover grid traversal: do not connect across holes, including a corner
	# shared with an empty cell. Physics casts alone cannot detect missing floors.
	var size := Vector2(_reference.tile_set.tile_size)
	var origin := _reference.map_to_local(Vector2i.ZERO) - size * 0.5
	var a := (_reference.to_local(from) - origin) / size
	var b := (_reference.to_local(to) - origin) / size
	var cell := Vector2i(floori(a.x), floori(a.y))
	var end := Vector2i(floori(b.x), floori(b.y))
	var delta := b - a
	var step := Vector2i(int(signf(delta.x)), int(signf(delta.y)))
	var interval := Vector2(INF if step.x == 0 else absf(1.0 / delta.x), INF if step.y == 0 else absf(1.0 / delta.y))
	var next := Vector2(INF, INF)
	if step.x != 0:
		next.x = (cell.x + (1 if step.x > 0 else 0) - a.x) / delta.x
	if step.y != 0:
		next.y = (cell.y + (1 if step.y > 0 else 0) - a.y) / delta.y
	if not _walkable.has(cell):
		return false
	while cell != end:
		if is_equal_approx(next.x, next.y):
			if not _walkable.has(cell + Vector2i(step.x, 0)) or not _walkable.has(cell + Vector2i(0, step.y)):
				return false
			cell += step
			next += interval
		elif next.x < next.y:
			cell.x += step.x
			next.x += interval.x
		else:
			cell.y += step.y
			next.y += interval.y
		if not _walkable.has(cell):
			return false
	return true

func _axis_connection(from: Vector2, to: Vector2) -> PackedVector2Array:
	if from.is_equal_approx(to):
		return PackedVector2Array([from])
	if _same_axis(from, to) and can_travel(from, to):
		return PackedVector2Array([from, to])
	# Exact clicks need not be at a tile center. Use a checked right-angle
	# connector inside the endpoint tile, keeping the cross at the clicked point.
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

func _simplify_cardinal(raw: PackedVector2Array) -> PackedVector2Array:
	var result := PackedVector2Array([raw[0]])
	var current := 0
	while current < raw.size() - 1:
		var next := raw.size() - 1
		while next > current + 1 and (not _same_axis(raw[current], raw[next]) or not can_travel(raw[current], raw[next])):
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
