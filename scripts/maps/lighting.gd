@tool
extends Node2D

const LIGHT_SHADER := preload("res://resources/shaders/breach_lighting.gdshader")
const GlassBackdrop := preload("res://scripts/render/glass_backdrop.gd")

const EXPOSED_COLOR := Color(0.64, 0.76, 0.93)
const NO_LAMP_LIGHT := Color(0, 0, 0, 0)
const LIGHT_RANGE := 8
const MAX_LIGHT_MAP_SIZE := 1024
const LIGHT_BLOCKS_PER_TILE := 8.0
const LIGHT_BRIGHTNESS_STEPS := 12.0
const CARDINAL_DIRECTIONS: Array[Vector2i] = [
	Vector2i.LEFT, Vector2i.RIGHT, Vector2i.UP, Vector2i.DOWN,
]

@export var floor_layer: StationTileLayer
@export var walls: StationTileLayer
@export var entities: Node2D
@export var ambient_color := Color(0.085, 0.09, 0.11, 1.0)

var _emitters: Array[Dictionary] = []
var _strengths: Dictionary[Vector2i, float] = {}
var _local_lights: Dictionary[Vector2i, Color] = {}
var _light_cells: Dictionary[Vector2i, bool] = {}
var _opaque_walls: Dictionary[Vector2i, bool] = {}
var _grid_transform := Transform2D.IDENTITY
var _material: ShaderMaterial
var _background_copy: BackBufferCopy
var _update_queued := false
var _preparation_suspended := false
var _lighting_state: Array = []

func _ready() -> void:
	for layer in [floor_layer, walls]:
		if is_instance_valid(layer):
			layer.changed.connect(queue_rebuild)
			layer.cells_edited.connect(queue_rebuild)
	queue_rebuild()

func _process(_delta: float) -> void:
	if _preparation_suspended:
		return
	var state := _get_lighting_state()
	if state != _lighting_state:
		_lighting_state = state
		queue_rebuild()
	elif not _update_queued:
		var emitters := _read_emitters()
		if emitters != _emitters:
			_rebuild_lamps(emitters)
	if Engine.is_editor_hint():
		return
	if is_instance_valid(entities):
		for entity in entities.get_children():
			var sprite := entity.get_node_or_null("Sprite") as Sprite2D
			if sprite != null:
				sprite.self_modulate = color_at(sprite.global_position)

func _get_lighting_state() -> Array:
	var state: Array = [ambient_color]
	for layer in [floor_layer, walls]:
		if is_instance_valid(layer):
			state.append_array([layer.global_transform, layer.enabled])
	return state

func _read_emitters() -> Array[Dictionary]:
	var emitters: Array[Dictionary] = []
	if not is_instance_valid(floor_layer) or floor_layer.tile_set == null or not is_instance_valid(entities):
		return emitters
	for entity in entities.get_children():
		if entity.is_queued_for_deletion():
			continue
		if entity is StationLight and entity.light.intensity > 0.0 and entity.is_visible_in_tree():
			emitters.append({
				"cell": floor_layer.local_to_map(floor_layer.to_local(entity.global_position)),
				"radius": entity.light.radius,
				"color": Color(entity.light.light_color, entity.light.intensity),
			})
		elif not Engine.is_editor_hint() and entity is CharacterUnit and entity.inventory.pda_light_on:
			if entities is EntityContainer and not entities.is_simulated(entity):
				continue
			emitters.append({
				"cell": floor_layer.local_to_map(floor_layer.to_local(entity.global_position)),
				"radius": 4,
				"color": Color(0.65, 0.96, 0.60, 0.45),
			})
	return emitters

func color_at(world_position: Vector2) -> Color:
	var block := (_grid_transform * world_position * LIGHT_BLOCKS_PER_TILE).floor()
	var grid_position := (block + Vector2(0.5, 0.5)) / LIGHT_BLOCKS_PER_TILE - Vector2(0.5, 0.5)
	var base := Vector2i(grid_position.floor())
	var offset := grid_position - Vector2(base)
	var top := lerpf(_strengths.get(base, 0.0), _strengths.get(base + Vector2i.RIGHT, 0.0), offset.x)
	var bottom := lerpf(_strengths.get(base + Vector2i.DOWN, 0.0),
		_strengths.get(base + Vector2i.ONE, 0.0), offset.x)
	var exposure := roundf(lerpf(top, bottom, offset.y) * LIGHT_BRIGHTNESS_STEPS) / LIGHT_BRIGHTNESS_STEPS
	var color := ambient_color.lerp(EXPOSED_COLOR, exposure)
	if not _local_lights.is_empty():
		var top_lamp: Color = _local_lights.get(base, NO_LAMP_LIGHT)
		var bottom_lamp: Color = _local_lights.get(base + Vector2i.DOWN, NO_LAMP_LIGHT)
		top_lamp = top_lamp.lerp(_local_lights.get(base + Vector2i.RIGHT, NO_LAMP_LIGHT), offset.x)
		bottom_lamp = bottom_lamp.lerp(_local_lights.get(base + Vector2i.ONE, NO_LAMP_LIGHT), offset.x)
		var lamp := top_lamp.lerp(bottom_lamp, offset.y)
		if lamp.a > 0.0:
			var strength := roundf(lamp.a * LIGHT_BRIGHTNESS_STEPS) / LIGHT_BRIGHTNESS_STEPS
			var lit := ambient_color.lerp(Color(lamp.r / lamp.a, lamp.g / lamp.a, lamp.b / lamp.a), strength)
			color = Color(maxf(color.r, lit.r), maxf(color.g, lit.g), maxf(color.b, lit.b))
	color.a = ambient_color.a
	return color

func queue_rebuild() -> void:
	if is_inside_tree() and not _update_queued and not _preparation_suspended:
		_update_queued = true
		_rebuild.call_deferred()

func suspend_preparation() -> void:
	_preparation_suspended = true

func prepare_lighting(progress: Callable) -> void:
	await _rebuild(progress)
	_lighting_state = _get_lighting_state()
	_preparation_suspended = false

func _rebuild(progress := Callable()) -> void:
	_update_queued = false
	if not is_inside_tree():
		return
	_strengths.clear()
	_light_cells.clear()
	_opaque_walls.clear()
	if not is_instance_valid(floor_layer) or floor_layer.tile_set == null or not floor_layer.enabled:
		_update_material()
		_rebuild_lamps([])
		if not Engine.is_editor_hint():
			_update_glass_backdrops([], [])
		return
	var tile_size := Vector2(floor_layer.tile_set.tile_size)
	var grid_origin := floor_layer.map_to_local(Vector2i.ZERO) - tile_size * 0.5
	var grid_to_floor := Transform2D(Vector2(tile_size.x, 0), Vector2(0, tile_size.y), grid_origin)
	_grid_transform = (floor_layer.global_transform * grid_to_floor).affine_inverse()

	var floor_cells: Dictionary[Vector2i, bool] = {}
	var wall_cells: Dictionary[Vector2i, bool] = {}
	var wall_rows: Dictionary[int, Vector2i] = {}
	var wall_columns: Dictionary[int, Vector2i] = {}
	var glass_floor_cells: Array[Vector2i] = []
	var glass_wall_cells: Array[Vector2i] = []
	for cell in floor_layer.get_used_cells():
		floor_cells[cell] = _transmits_light(floor_layer, cell)
		if floor_cells[cell]:
			glass_floor_cells.append(cell)
	_light_cells = floor_cells.duplicate()
	if is_instance_valid(walls) and walls.enabled and walls.tile_set != null:
		for cell in walls.get_used_cells():
			var floor_cell := Vector2i((_grid_transform * walls.to_global(walls.map_to_local(cell))).floor())
			wall_cells[floor_cell] = true
			if _transmits_light(walls, cell):
				glass_wall_cells.append(cell)
				if not _light_cells.has(floor_cell):
					_light_cells[floor_cell] = false
				continue
			_opaque_walls[floor_cell] = true
			# Distant wreck hulls still block light locally but don't extend the station hull.
			if not floor_layer.debris_by_cell.has(floor_cell):
				_include_in_extent(wall_rows, floor_cell.y, floor_cell.x)
				_include_in_extent(wall_columns, floor_cell.x, floor_cell.y)

	var completed := 0
	var deadline := Time.get_ticks_usec() + 6000
	for cell in _light_cells:
		if not _opaque_walls.has(cell) and (
				_light_cells[cell] or _is_exposed_to_space(cell, floor_cells, wall_cells, wall_rows, wall_columns)):
			_spread_light(cell, _light_cells, _opaque_walls)
		completed += 1
		if progress.is_valid() and Time.get_ticks_usec() >= deadline:
			progress.call(0.95 * float(completed) / _light_cells.size())
			await get_tree().process_frame
			deadline = Time.get_ticks_usec() + 6000
	_update_material()
	_rebuild_lamps(_read_emitters())
	if not Engine.is_editor_hint():
		_update_glass_backdrops(glass_floor_cells, glass_wall_cells)

func _rebuild_lamps(emitters: Array[Dictionary]) -> void:
	_emitters = emitters
	_local_lights.clear()
	for emitter in _emitters:
		if _light_cells.has(emitter.cell) and not _opaque_walls.has(emitter.cell):
			_spread_light(emitter.cell, _light_cells, _opaque_walls, emitter.radius, emitter.color)
	var bounds := _texture_bounds(_local_lights)
	var resolution := _texture_resolution(bounds)
	var lamps := Image.create_empty(resolution.x, resolution.y, false, Image.FORMAT_RGBA8)
	var pixel_scale := Vector2(resolution) / Vector2(bounds.size)
	for cell in _local_lights:
		var pixel := Vector2i((Vector2(cell - bounds.position) * pixel_scale).floor())
		if _local_lights[cell].a > lamps.get_pixelv(pixel).a:
			lamps.set_pixelv(pixel, _local_lights[cell])
	_material.set_shader_parameter("lamp_map", ImageTexture.create_from_image(lamps))
	_material.set_shader_parameter("lamp_map_origin", Vector2(bounds.position))
	_material.set_shader_parameter("lamp_map_size", Vector2(bounds.size))

func _transmits_light(layer: TileMapLayer, cell: Vector2i) -> bool:
	var source_id := layer.get_cell_source_id(cell)
	return layer.tile_set.has_source(source_id) and layer.tile_set.get_source(source_id).get_meta("transmits_light", false)

func _update_glass_backdrops(floor_cells: Array[Vector2i], wall_cells: Array[Vector2i]) -> void:
	var has_glass := not floor_cells.is_empty() or not wall_cells.is_empty()
	if has_glass and not is_instance_valid(_background_copy):
		_background_copy = BackBufferCopy.new()
		_background_copy.name = "GlassBackgroundCopy"
		_background_copy.copy_mode = BackBufferCopy.COPY_MODE_VIEWPORT
		# Capture after the starfield and its dust overlay, before any map tiles.
		_background_copy.z_as_relative = false
		_background_copy.z_index = -98
		add_child(_background_copy)
	if is_instance_valid(_background_copy):
		_background_copy.visible = has_glass
	_set_glass_cells(floor_layer, floor_cells)
	_set_glass_cells(walls, wall_cells)

func _set_glass_cells(layer: TileMapLayer, cells: Array[Vector2i]) -> void:
	if not is_instance_valid(layer):
		return
	var backdrop := layer.get_node_or_null(^"GlassBackdrop") as GlassBackdrop
	if backdrop == null:
		if cells.is_empty():
			return
		backdrop = GlassBackdrop.new(layer)
		backdrop.name = "GlassBackdrop"
		layer.add_child(backdrop)
	backdrop.set_cells(cells)

func _is_exposed_to_space(cell: Vector2i, floors: Dictionary[Vector2i, bool],
		wall_cells: Dictionary[Vector2i, bool], wall_rows: Dictionary[int, Vector2i],
		wall_columns: Dictionary[int, Vector2i]) -> bool:
	for direction in CARDINAL_DIRECTIONS:
		var neighbor := cell + direction
		if not wall_cells.has(neighbor) and floors.get(neighbor, true):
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
		wall_cells: Dictionary[Vector2i, bool], radius: int = LIGHT_RANGE,
		emitter: Color = NO_LAMP_LIGHT) -> void:
	var pending: Array[Vector2i] = [opening]
	var visited: Dictionary[Vector2i, bool] = {opening: true}
	var index := 0
	while index < pending.size():
		var cell := pending[index]
		index += 1
		var falloff := 1.0 - Vector2(cell - opening).length() / radius
		var strength := falloff * falloff
		if emitter.a > 0.0:
			strength = minf(1.0, strength * emitter.a)
			var previous: Color = _local_lights.get(cell, NO_LAMP_LIGHT)
			if strength > previous.a:
				_local_lights[cell] = Color(emitter.r * strength, emitter.g * strength, emitter.b * strength, strength)
		else:
			_strengths[cell] = maxf(_strengths.get(cell, 0.0), strength)
		if wall_cells.has(cell):
			continue
		for direction in CARDINAL_DIRECTIONS:
			var neighbor := cell + direction
			if visited.has(neighbor):
				continue
			visited[neighbor] = true
			if (neighbor - opening).length_squared() >= radius * radius:
				continue
			if floors.has(neighbor) or wall_cells.has(neighbor):
				pending.append(neighbor)

func _texture_bounds(cells: Dictionary) -> Rect2i:
	var bounds := Rect2i()
	for cell in cells:
		bounds = Rect2i(cell, Vector2i.ONE) if not bounds.has_area() else bounds.merge(Rect2i(cell, Vector2i.ONE))
	return bounds.grow(1) if bounds.has_area() else Rect2i(Vector2i.ZERO, Vector2i.ONE)

func _texture_resolution(bounds: Rect2i) -> Vector2i:
	return bounds.size.min(Vector2i(MAX_LIGHT_MAP_SIZE, MAX_LIGHT_MAP_SIZE))

func _update_material() -> void:
	var bounds := _texture_bounds(_strengths)
	var resolution := _texture_resolution(bounds)
	var image := Image.create_empty(resolution.x, resolution.y, false, Image.FORMAT_R8)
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
	_material.set_shader_parameter("ambient_color", Vector3(ambient_color.r, ambient_color.g, ambient_color.b))
	_material.set_shader_parameter("light_map_origin", Vector2(bounds.position))
	_material.set_shader_parameter("light_map_size", Vector2(bounds.size))
	_material.set_shader_parameter("world_to_floor_x", Vector2(_grid_transform.x.x, _grid_transform.y.x))
	_material.set_shader_parameter("world_to_floor_y", Vector2(_grid_transform.x.y, _grid_transform.y.y))
	_material.set_shader_parameter("world_to_floor_offset", _grid_transform.origin)
	for layer in [floor_layer, walls]:
		if not is_instance_valid(layer):
			continue
		if Engine.is_editor_hint():
			RenderingServer.canvas_item_set_material(layer.get_canvas_item(), _material.get_rid())
		else:
			layer.material = _material
