@tool
extends Node

const LIGHT_SHADER = preload("res://resources/shaders/breach_lighting.gdshader")
const LightEmitter = preload("res://scripts/components/light_emitter_component.gd")
const PdaFlashlight = preload("res://scripts/components/pda_flashlight_component.gd")
const Transform = preload("res://scripts/components/transform_component.gd")
const GlassBackdrop = preload("res://scripts/render/glass_backdrop.gd")
const EntityMarker = preload("res://scripts/maps/entity_marker.gd")
const PrototypeTileLayer = preload("res://scripts/maps/prototype_tile_layer.gd")
const EXPOSED_COLOR := Color(0.64, 0.76, 0.93)
const NO_LAMP_LIGHT := Color(0, 0, 0, 0)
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
var _entities: EntityManager
var _render_root: Node2D
var _emitters: Array[Dictionary] = []
var _strengths: Dictionary[Vector2i, float] = {}
var _local_lights: Dictionary[Vector2i, Color] = {}
var _grid_transform := Transform2D.IDENTITY
var _material: ShaderMaterial
var _background_copy: BackBufferCopy
var _update_queued := false
var _preview_marker_provider: Callable
var _preview_markers: Array[EntityMarker] = []
var _preview_items: Array[CanvasItem] = []
var _preview_layer_state: Array = []

func _init(ambient: Color, entities: EntityManager, render_root: Node2D) -> void:
	_ambient = ambient
	_entities = entities
	_render_root = render_root

func set_layers(floor_layer: TileMapLayer, wall_layer: TileMapLayer) -> void:
	_floor = floor_layer
	_walls = wall_layer
	for layer in [_floor, _walls]:
		if not is_instance_valid(layer):
			continue
		if not layer.changed.is_connected(queue_rebuild):
			layer.changed.connect(queue_rebuild)
		if Engine.is_editor_hint() and layer is PrototypeTileLayer:
			if not layer.cells_edited.is_connected(queue_rebuild):
				layer.cells_edited.connect(queue_rebuild)
	queue_rebuild()

func _process(_delta: float) -> void:
	if Engine.is_editor_hint() and _preview_marker_provider.is_valid():
		var markers: Array[EntityMarker] = _preview_marker_provider.call()
		var layer_state: Array = []
		for layer in [_floor, _walls]:
			if is_instance_valid(layer):
				layer_state.append_array([layer.global_transform, layer.enabled])
		if markers != _preview_markers or _preview_layer_state != layer_state or _ambient != _render_root.modulate:
			_preview_markers = markers
			_preview_layer_state = layer_state
			_ambient = _render_root.modulate
			queue_rebuild()
	if _read_emitters() != _emitters:
		queue_rebuild()

func set_preview_marker_provider(provider: Callable) -> void:
	_preview_marker_provider = provider

func clear_preview_materials() -> void:
	_preview_marker_provider = Callable()
	for item in _preview_items:
		if is_instance_valid(item):
			RenderingServer.canvas_item_set_material(item.get_canvas_item(),
				item.material.get_rid() if item.material != null else RID())
	_preview_items.clear()

func _exit_tree() -> void:
	if Engine.is_editor_hint():
		clear_preview_materials()

func _read_emitters() -> Array[Dictionary]:
	var emitters: Array[Dictionary] = []
	if not is_instance_valid(_floor) or _floor.tile_set == null or not is_instance_valid(_render_root):
		return emitters
	if Engine.is_editor_hint():
		for marker in _preview_markers:
			if not is_instance_valid(marker):
				continue
			var light := marker.get_preview_light()
			if light.is_empty() or light.intensity <= 0.0:
				continue
			emitters.append({
				"cell": _floor.local_to_map(_floor.to_local(marker.global_position)),
				"radius": light.radius,
				"color": Color(light.color, light.intensity),
			})
		return emitters
	for light_script: Script in [LightEmitter, PdaFlashlight]:
		for entity in _entities.get_entities_with(light_script):
			var transform := entity.get_component(Transform) as Transform
			var light := entity.get_component(light_script) as LightEmitter
			if transform == null or light.intensity <= 0.0:
				continue
			var position := _floor.to_local(_render_root.to_global(transform.position))
			emitters.append({
				"cell": _floor.local_to_map(position),
				"radius": light.radius,
				"color": Color(light.color, light.intensity),
				"portable": light_script == PdaFlashlight,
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
	var color := _ambient.lerp(EXPOSED_COLOR, exposure)
	if not _local_lights.is_empty():
		var top_lamp: Color = _local_lights.get(base, NO_LAMP_LIGHT)
		var bottom_lamp: Color = _local_lights.get(base + Vector2i.DOWN, NO_LAMP_LIGHT)
		top_lamp = top_lamp.lerp(_local_lights.get(base + Vector2i.RIGHT, NO_LAMP_LIGHT), offset.x)
		bottom_lamp = bottom_lamp.lerp(_local_lights.get(base + Vector2i.ONE, NO_LAMP_LIGHT), offset.x)
		var lamp := top_lamp.lerp(bottom_lamp, offset.y)
		if lamp.a > 0.0:
			var strength := roundf(lamp.a * LIGHT_BRIGHTNESS_STEPS) / LIGHT_BRIGHTNESS_STEPS
			var lit := _ambient.lerp(Color(lamp.r / lamp.a, lamp.g / lamp.a, lamp.b / lamp.a), strength)
			color = Color(maxf(color.r, lit.r), maxf(color.g, lit.g), maxf(color.b, lit.b))
	color.a = _ambient.a
	return color

func queue_rebuild() -> void:
	if not _update_queued:
		_update_queued = true
		_rebuild.call_deferred()

func _rebuild() -> void:
	_update_queued = false
	if Engine.is_editor_hint() and not _preview_marker_provider.is_valid():
		return
	_strengths.clear()
	_local_lights.clear()
	_emitters = _read_emitters()
	if not is_instance_valid(_floor) or _floor.tile_set == null or not _floor.enabled:
		if _material != null:
			_update_material()
		return
	var tile_size := Vector2(_floor.tile_set.tile_size)
	var grid_origin := _floor.map_to_local(Vector2i.ZERO) - tile_size * 0.5
	var grid_to_floor := Transform2D(Vector2(tile_size.x, 0), Vector2(0, tile_size.y), grid_origin)
	_grid_transform = (_floor.global_transform * grid_to_floor).affine_inverse()

	var floor_cells: Dictionary[Vector2i, bool] = {}
	var wall_cells: Dictionary[Vector2i, bool] = {}
	var opaque_walls: Dictionary[Vector2i, bool] = {}
	var wall_rows: Dictionary[int, Vector2i] = {}
	var wall_columns: Dictionary[int, Vector2i] = {}
	var glass_floor_cells: Array[Vector2i] = []
	var glass_wall_cells: Array[Vector2i] = []
	for cell in _floor.get_used_cells():
		floor_cells[cell] = _transmits_light(_floor, cell)
		if floor_cells[cell]:
			glass_floor_cells.append(cell)
	var light_cells := floor_cells.duplicate()
	if is_instance_valid(_walls) and _walls.enabled and _walls.tile_set != null:
		for cell in _walls.get_used_cells():
			var floor_cell := Vector2i((_grid_transform * _walls.to_global(_walls.map_to_local(cell))).floor())
			wall_cells[floor_cell] = true
			if _transmits_light(_walls, cell):
				glass_wall_cells.append(cell)
				if not light_cells.has(floor_cell):
					light_cells[floor_cell] = false
				continue
			opaque_walls[floor_cell] = true
			_include_in_extent(wall_rows, floor_cell.y, floor_cell.x)
			_include_in_extent(wall_columns, floor_cell.x, floor_cell.y)

	for cell in light_cells:
		if not opaque_walls.has(cell) and (
				light_cells[cell] or _is_exposed_to_space(cell, floor_cells, wall_cells, wall_rows, wall_columns)):
			_spread_light(cell, light_cells, opaque_walls)
	for emitter in _emitters:
		if (floor_cells.has(emitter.cell) or emitter.get("portable", false)) and not opaque_walls.has(emitter.cell):
			_spread_light(emitter.cell, light_cells, opaque_walls, emitter.radius, emitter.color)
	_update_material()
	if not Engine.is_editor_hint():
		_update_glass_backdrops(glass_floor_cells, glass_wall_cells)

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
		get_parent().add_child(_background_copy)
	if is_instance_valid(_background_copy):
		_background_copy.visible = has_glass
	_set_glass_cells(_floor, floor_cells)
	_set_glass_cells(_walls, wall_cells)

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
		walls: Dictionary[Vector2i, bool], wall_rows: Dictionary[int, Vector2i],
		wall_columns: Dictionary[int, Vector2i]) -> bool:
	for direction in CARDINAL_DIRECTIONS:
		var neighbor := cell + direction
		if not walls.has(neighbor) and floors.get(neighbor, true):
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
		walls: Dictionary[Vector2i, bool], radius: int = LIGHT_RANGE,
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
		if walls.has(cell):
			continue
		for direction in CARDINAL_DIRECTIONS:
			var neighbor := cell + direction
			if visited.has(neighbor):
				continue
			visited[neighbor] = true
			if (neighbor - opening).length_squared() >= radius * radius:
				continue
			if floors.has(neighbor) or walls.has(neighbor):
				pending.append(neighbor)

func _update_material() -> void:
	var bounds := Rect2i()
	for cell in _strengths:
		bounds = Rect2i(cell, Vector2i.ONE) if not bounds.has_area() else bounds.merge(Rect2i(cell, Vector2i.ONE))
	for cell in _local_lights:
		bounds = Rect2i(cell, Vector2i.ONE) if not bounds.has_area() else bounds.merge(Rect2i(cell, Vector2i.ONE))
	bounds = bounds.grow(1) if bounds.has_area() else Rect2i(Vector2i.ZERO, Vector2i.ONE)
	var resolution := Vector2i(mini(bounds.size.x, MAX_LIGHT_MAP_SIZE),
		mini(bounds.size.y, MAX_LIGHT_MAP_SIZE))
	var image := Image.create(resolution.x, resolution.y, false, Image.FORMAT_R8)
	var lamps := Image.create(resolution.x, resolution.y, false, Image.FORMAT_RGBA8)
	var pixel_scale := Vector2(resolution) / Vector2(bounds.size)
	for cell in _strengths:
		var pixel := Vector2i((Vector2(cell - bounds.position) * pixel_scale).floor())
		var strength := maxf(image.get_pixelv(pixel).r, _strengths[cell])
		image.set_pixelv(pixel, Color(strength, 0, 0))
	for cell in _local_lights:
		var pixel := Vector2i((Vector2(cell - bounds.position) * pixel_scale).floor())
		if _local_lights[cell].a > lamps.get_pixelv(pixel).a:
			lamps.set_pixelv(pixel, _local_lights[cell])
	if _material == null:
		_material = ShaderMaterial.new()
		_material.shader = LIGHT_SHADER
		_material.set_shader_parameter("exposed_color", Vector3(EXPOSED_COLOR.r, EXPOSED_COLOR.g, EXPOSED_COLOR.b))
		_material.set_shader_parameter("blocks_per_tile", LIGHT_BLOCKS_PER_TILE)
		_material.set_shader_parameter("brightness_steps", LIGHT_BRIGHTNESS_STEPS)
	_material.set_shader_parameter("light_map", ImageTexture.create_from_image(image))
	_material.set_shader_parameter("lamp_map", ImageTexture.create_from_image(lamps))
	_material.set_shader_parameter("ambient_color", Vector3(_ambient.r, _ambient.g, _ambient.b))
	_material.set_shader_parameter("light_map_origin", Vector2(bounds.position))
	_material.set_shader_parameter("light_map_size", Vector2(bounds.size))
	_material.set_shader_parameter("world_to_floor_x", Vector2(_grid_transform.x.x, _grid_transform.y.x))
	_material.set_shader_parameter("world_to_floor_y", Vector2(_grid_transform.x.y, _grid_transform.y.y))
	_material.set_shader_parameter("world_to_floor_offset", _grid_transform.origin)
	if Engine.is_editor_hint():
		_apply_preview_materials()
		return
	for layer in [_floor, _walls]:
		if is_instance_valid(layer):
			layer.material = _material

func _apply_preview_materials() -> void:
	var items: Array[CanvasItem] = []
	for item in [_floor, _walls] + _preview_markers:
		if is_instance_valid(item):
			items.append(item)
			# Apply to the renderer without writing a generated material into the edited scene.
			RenderingServer.canvas_item_set_material(item.get_canvas_item(), _material.get_rid())
	for item in _preview_items:
		if is_instance_valid(item) and not items.has(item):
			RenderingServer.canvas_item_set_material(item.get_canvas_item(),
				item.material.get_rid() if item.material != null else RID())
	_preview_items = items
