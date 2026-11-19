extends Node

const LIGHT_SHADER = preload("res://resources/shaders/breach_lighting.gdshader")
const EXPOSED_COLOR := Color(0.64, 0.76, 0.93)
const LIGHT_RANGE := 8
const MAX_LIGHT_MAP_SIZE := 1024
const LIGHT_BLOCKS_PER_TILE := 8.0
const LIGHT_BRIGHTNESS_STEPS := 12.0
const CARDINAL_DIRECTIONS: Array[Vector2i] = [
	Vector2i.LEFT, Vector2i.RIGHT, Vector2i.UP, Vector2i.DOWN,
]

var _floor: TileMapLayer
var _walls: TileMapLayer
var _ambient := Color.WHITE
var _strengths: Dictionary[Vector2i, float] = {}
var _grid_transform := Transform2D.IDENTITY
var _material: ShaderMaterial
var _update_queued := false

func _init(ambient: Color) -> void:
	_ambient = ambient

func set_layers(floor_layer: TileMapLayer, wall_layer: TileMapLayer) -> void:
	_floor = floor_layer
	_walls = wall_layer
	for layer in [_floor, _walls]:
		if is_instance_valid(layer) and not layer.changed.is_connected(queue_rebuild):
			layer.changed.connect(queue_rebuild)
	queue_rebuild()

func color_at(world_position: Vector2) -> Color:
	var block := (_grid_transform * world_position * LIGHT_BLOCKS_PER_TILE).floor()
	var grid_position := (block + Vector2(0.5, 0.5)) / LIGHT_BLOCKS_PER_TILE - Vector2(0.5, 0.5)
	var base := Vector2i(grid_position.floor())
	var offset := grid_position - Vector2(base)
	var top := lerpf(_strengths.get(base, 0.0), _strengths.get(base + Vector2i.RIGHT, 0.0), offset.x)
	var bottom := lerpf(_strengths.get(base + Vector2i.DOWN, 0.0),
		_strengths.get(base + Vector2i.ONE, 0.0), offset.x)
	var exposure := roundf(lerpf(top, bottom, offset.y) * LIGHT_BRIGHTNESS_STEPS) / LIGHT_BRIGHTNESS_STEPS
	var color := _ambient.lerp(EXPOSED_COLOR, exposure)
	color.a = _ambient.a
	return color

func queue_rebuild() -> void:
	if not _update_queued:
		_update_queued = true
		_rebuild.call_deferred()

func _rebuild() -> void:
	_update_queued = false
	_strengths.clear()
	if not is_instance_valid(_floor) or _floor.tile_set == null:
		return
	var tile_size := Vector2(_floor.tile_set.tile_size)
	var grid_origin := _floor.map_to_local(Vector2i.ZERO) - tile_size * 0.5
	var grid_to_floor := Transform2D(Vector2(tile_size.x, 0), Vector2(0, tile_size.y), grid_origin)
	_grid_transform = (_floor.global_transform * grid_to_floor).affine_inverse()

	var floor_cells: Dictionary[Vector2i, bool] = {}
	var wall_cells: Dictionary[Vector2i, bool] = {}
	var wall_rows: Dictionary[int, Vector2i] = {}
	var wall_columns: Dictionary[int, Vector2i] = {}
	for cell in _floor.get_used_cells():
		floor_cells[cell] = true
	if is_instance_valid(_walls):
		for cell in _walls.get_used_cells():
			var floor_cell := Vector2i((_grid_transform * _walls.to_global(_walls.map_to_local(cell))).floor())
			wall_cells[floor_cell] = true
			_include_in_extent(wall_rows, floor_cell.y, floor_cell.x)
			_include_in_extent(wall_columns, floor_cell.x, floor_cell.y)

	for cell in floor_cells:
		if not wall_cells.has(cell) and _is_exposed_to_space(cell, floor_cells, wall_cells, wall_rows, wall_columns):
			_spread_light(cell, floor_cells, wall_cells)
	_update_material()

func _is_exposed_to_space(cell: Vector2i, floors: Dictionary[Vector2i, bool],
		walls: Dictionary[Vector2i, bool], wall_rows: Dictionary[int, Vector2i],
		wall_columns: Dictionary[int, Vector2i]) -> bool:
	for direction in CARDINAL_DIRECTIONS:
		var neighbor := cell + direction
		if not floors.has(neighbor) and not walls.has(neighbor):
			return true

	# A floor extension must leave any gaps in the hull exposed.
	var hull_row: Vector2i = wall_rows.get(cell.y, Vector2i(cell.x + 1, cell.x - 1))
	var hull_column: Vector2i = wall_columns.get(cell.x, Vector2i(cell.y + 1, cell.y - 1))
	return (
		(cell.x < hull_row.x and _continues_hull_edge(wall_rows, cell.y, cell.x, 0))
		or (cell.x > hull_row.y and _continues_hull_edge(wall_rows, cell.y, cell.x, 1))
		or (cell.y < hull_column.x and _continues_hull_edge(wall_columns, cell.x, cell.y, 0))
		or (cell.y > hull_column.y and _continues_hull_edge(wall_columns, cell.x, cell.y, 1))
	)

func _continues_hull_edge(extents: Dictionary[int, Vector2i], line: int, coord: int,
		edge: int) -> bool:
	for distance in range(1, LIGHT_RANGE + 1):
		for neighbor in [line - distance, line + distance]:
			if extents.has(neighbor) and extents[neighbor][edge] == coord:
				return true
	return false

func _include_in_extent(extents: Dictionary[int, Vector2i], key: int, coord: int) -> void:
	var extent: Vector2i = extents.get(key, Vector2i(coord, coord))
	extents[key] = Vector2i(mini(extent.x, coord), maxi(extent.y, coord))

func _spread_light(opening: Vector2i, floors: Dictionary[Vector2i, bool],
		walls: Dictionary[Vector2i, bool]) -> void:
	var pending: Array[Vector2i] = [opening]
	var visited: Dictionary[Vector2i, bool] = {opening: true}
	var index := 0
	while index < pending.size():
		var cell := pending[index]
		index += 1
		var falloff := 1.0 - Vector2(cell - opening).length() / LIGHT_RANGE
		_strengths[cell] = maxf(_strengths.get(cell, 0.0), falloff * falloff)
		if walls.has(cell):
			continue
		for direction in CARDINAL_DIRECTIONS:
			var neighbor := cell + direction
			if visited.has(neighbor):
				continue
			visited[neighbor] = true
			if (neighbor - opening).length_squared() >= LIGHT_RANGE * LIGHT_RANGE:
				continue
			if floors.has(neighbor) or walls.has(neighbor):
				pending.append(neighbor)

func _update_material() -> void:
	var bounds := Rect2i()
	for cell in _strengths:
		bounds = Rect2i(cell, Vector2i.ONE) if not bounds.has_area() else bounds.merge(Rect2i(cell, Vector2i.ONE))
	bounds = bounds.grow(1) if bounds.has_area() else Rect2i(Vector2i.ZERO, Vector2i.ONE)
	var resolution := Vector2i(mini(bounds.size.x, MAX_LIGHT_MAP_SIZE),
		mini(bounds.size.y, MAX_LIGHT_MAP_SIZE))
	var image := Image.create(resolution.x, resolution.y, false, Image.FORMAT_R8)
	var pixel_scale := Vector2(resolution) / Vector2(bounds.size)
	for cell in _strengths:
		var pixel := Vector2i((Vector2(cell - bounds.position) * pixel_scale).floor())
		var strength := maxf(image.get_pixelv(pixel).r, _strengths[cell])
		image.set_pixelv(pixel, Color(strength, 0, 0))
	if _material == null:
		_material = ShaderMaterial.new()
		_material.shader = LIGHT_SHADER
		_material.set_shader_parameter("exposed_color", Vector3(EXPOSED_COLOR.r, EXPOSED_COLOR.g, EXPOSED_COLOR.b))
		_material.set_shader_parameter("blocks_per_tile", LIGHT_BLOCKS_PER_TILE)
		_material.set_shader_parameter("brightness_steps", LIGHT_BRIGHTNESS_STEPS)
	_material.set_shader_parameter("light_map", ImageTexture.create_from_image(image))
	_material.set_shader_parameter("light_map_origin", Vector2(bounds.position))
	_material.set_shader_parameter("light_map_size", Vector2(bounds.size))
	_material.set_shader_parameter("world_to_floor_x", Vector2(_grid_transform.x.x, _grid_transform.y.x))
	_material.set_shader_parameter("world_to_floor_y", Vector2(_grid_transform.x.y, _grid_transform.y.y))
	_material.set_shader_parameter("world_to_floor_offset", _grid_transform.origin)
	for layer in [_floor, _walls]:
		if is_instance_valid(layer):
			layer.material = _material
