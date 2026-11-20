class_name PlacementController
extends Node2D

const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const Maps = preload("res://scripts/maps/map_controller.gd")
const Sprite = preload("res://scripts/components/sprite_component.gd")
const Transform = preload("res://scripts/components/transform_component.gd")
const Renderer = preload("res://scripts/systems/sprite_system.gd")
const Patterns = preload("res://scripts/maps/wall_patterns.gd")
const MessageDialog = preload("res://scripts/ui/message_dialog.gd")
const PREVIEW_SHADER = preload("res://resources/shaders/placement_preview.gdshader")

@export var ecs: ECS
@export var maps: Maps
var active: bool = false
var removing: bool = false
var _renderer: Renderer
var _painting: bool = false
var _has_last_cell: bool = false
var _last_cell := Vector2i.ZERO
var category: StringName = &""
var prototype_id: String = ""
var _ghost: Sprite2D
var _data: Dictionary = {}
var _tile_texture: AtlasTexture
var _preview_rotation := 0.0
var _placement_error: MessageDialog

func _ready() -> void:
	z_index = 4095
	for system in ecs.systems:
		if system is Renderer:
			_renderer = system
	get_tree().root.focus_exited.connect(_end_paint)
	_ghost = Sprite2D.new()
	_ghost.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	var material := ShaderMaterial.new()
	material.shader = PREVIEW_SHADER
	_ghost.material = material
	_ghost.hide()
	add_child(_ghost)
	_placement_error = MessageDialog.new()
	_placement_error.visible = false
	add_child(_placement_error)
	maps.map_unloaded.connect(cancel)
	GameSettings.developer_mode_changed.connect(func(enabled: bool):
		if not enabled:
			cancel()
	)
	GameSettings.capture_changed.connect(func(capturing: bool):
		if capturing:
			cancel()
	)
	# Mouse events over embedded windows bypass the main viewport's _input.
	get_tree().node_added.connect(_watch_window)
	for window in get_tree().root.get_embedded_subwindows():
		_watch_window(window)

func _watch_window(node: Node) -> void:
	if node is Window:
		var handler := _on_window_input.bind(node)
		if not node.window_input.is_connected(handler):
			node.window_input.connect(handler)

func _on_window_input(event: InputEvent, window: Window) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and not event.pressed:
		_end_paint()
	elif event is InputEventMouseMotion:
		_has_last_cell = false
	if active and event is InputEventMouseButton and event.pressed and event.button_index == MOUSE_BUTTON_RIGHT:
		cancel()
		window.set_input_as_handled()

func begin_placement(kind: StringName, id: String) -> bool:
	if not GameSettings.developer_mode or not is_instance_valid(maps.get_map()) or GameSettings.is_rebinding():
		return false
	var texture: Texture2D
	var data: Dictionary = {}
	var preview_rotation := 0.0
	if kind == &"entities":
		data = ecs.prototypes.get_entity_prototype(id)
		var appearance := Sprite.new()
		var has_transform := false
		for definition in data.get("components", []):
			var fields: Dictionary = definition.duplicate(true)
			fields.erase("type")
			if definition.type == "Sprite" and appearance.configure(fields) == OK:
				texture = appearance.texture
			elif definition.type == "Transform":
				var transform := Transform.new()
				has_transform = transform.configure(fields) == OK
				preview_rotation = transform.rotation
		if not has_transform:
			return false
	elif kind in [&"floors", &"walls"]:
		for candidate in ecs.prototypes.get_tile_prototypes(kind):
			if candidate.id == id:
				data = candidate
				break
		if not data.is_empty():
			_tile_texture = AtlasTexture.new()
			_tile_texture.atlas = load(data.texture) as Texture2D
			_tile_texture.region = Rect2(Vector2.ZERO, Vector2(ecs.prototypes.tile_set.tile_size))
			_tile_texture.filter_clip = true
			texture = _tile_texture
	if data.is_empty() or texture == null:
		return false
	_preview_rotation = preview_rotation
	category = kind
	prototype_id = id
	_data = data
	_ghost.texture = texture
	active = true
	removing = false
	_end_paint()
	_ghost.material.set_shader_parameter("preview_color", Color(0.25, 1.0, 0.35, 0.65))
	update_preview(get_viewport().get_mouse_position())
	return true

func begin_removal(kind: StringName) -> bool:
	if not GameSettings.developer_mode or not is_instance_valid(maps.get_map()) or GameSettings.is_rebinding():
		return false
	if kind not in [&"entities", &"floors", &"walls"]:
		return false
	active = true
	removing = true
	category = kind
	prototype_id = ""
	_data.clear()
	_end_paint()
	_tile_texture = AtlasTexture.new()
	_tile_texture.filter_clip = true
	_ghost.material.set_shader_parameter("preview_color", Color(1.0, 0.2, 0.2, 0.65))
	update_preview(get_viewport().get_mouse_position())
	return true

func cancel() -> void:
	active = false
	removing = false
	_end_paint()
	category = &""
	prototype_id = ""
	_data.clear()
	_ghost.hide()
	_placement_error.hide()

func _input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and not event.pressed:
		_end_paint()
	if not active:
		return
	if event is InputEventMouseButton and event.pressed and event.button_index == MOUSE_BUTTON_RIGHT:
		cancel()
		get_viewport().set_input_as_handled()
	elif event is InputEventMouseMotion and not _over_world(event.position):
		_has_last_cell = false

func _unhandled_input(event: InputEvent) -> void:
	if not active:
		return
	if event is InputEventMouse and not get_viewport_rect().has_point(event.position):
		_has_last_cell = false
		return
	if event is InputEventMouseButton and event.pressed and event.button_index == MOUSE_BUTTON_LEFT:
		if category == &"entities":
			place_at(event.position)
		else:
			_painting = true
			_has_last_cell = false
			_paint_to(event.position)
		get_viewport().set_input_as_handled()
	elif event is InputEventMouseMotion and _painting:
		if event.button_mask & MOUSE_BUTTON_MASK_LEFT:
			_paint_to(event.position)
		else:
			_end_paint()
		get_viewport().set_input_as_handled()

func _process(_delta: float) -> void:
	if active:
		var pointer := get_viewport().get_mouse_position()
		update_preview(pointer)
		if _painting and Input.is_mouse_button_pressed(MOUSE_BUTTON_LEFT) and _over_world(pointer):
			_paint_to(pointer)

func _end_paint() -> void:
	_painting = false
	_has_last_cell = false

func _paint_to(screen_position: Vector2) -> void:
	var world_position := get_viewport().get_canvas_transform().affine_inverse() * screen_position
	var layer := _grid_layer()
	var map := maps.get_map()
	if not is_instance_valid(map):
		cancel()
		return
	var tile_size := Vector2(ecs.prototypes.tile_set.tile_size)
	var cell := layer.local_to_map(layer.to_local(world_position)) if layer != null else Vector2i((map.to_local(world_position) / tile_size).floor())
	if _has_last_cell and cell == _last_cell:
		return
	var current := _last_cell if _has_last_cell else cell
	# Fill skipped cells when a fast mouse movement crosses several tiles.
	var difference := (cell - current).abs()
	var step := Vector2i(signi(cell.x - current.x), signi(cell.y - current.y))
	var error := difference.x - difference.y
	while true:
		var center := layer.to_global(layer.map_to_local(current)) if layer != null else map.to_global((Vector2(current) + Vector2(0.5, 0.5)) * tile_size)
		if not _apply_world(center) and not removing:
			_end_paint()
			return
		if current == cell:
			break
		var twice := 2 * error
		if twice > -difference.y:
			error -= difference.y
			current.x += step.x
		if twice < difference.x:
			error += difference.x
			current.y += step.y
	_last_cell = cell
	_has_last_cell = true

func update_preview(screen_position: Vector2) -> void:
	if not active or not is_instance_valid(maps.get_map()):
		_ghost.hide()
		return
	var world_position := get_viewport().get_canvas_transform().affine_inverse() * screen_position
	if removing:
		_update_removal_preview(world_position)
		_ghost.visible = _ghost.visible and _over_world(screen_position)
		return
	if category == &"entities":
		_ghost.global_transform = ecs.render_root.global_transform * Transform2D(_preview_rotation, ecs.render_root.to_local(world_position))
	else:
		var layer := _grid_layer()
		var frame: Transform2D
		var cell: Vector2i
		if layer != null:
			cell = layer.local_to_map(layer.to_local(world_position))
			frame = layer.global_transform
			frame.origin = layer.to_global(layer.map_to_local(cell))
		else:
			var map := maps.get_map()
			var tile_size := Vector2(ecs.prototypes.tile_set.tile_size)
			cell = Vector2i((map.to_local(world_position) / tile_size).floor())
			frame = map.global_transform
			frame.origin = map.to_global((Vector2(cell) + Vector2(0.5, 0.5)) * tile_size)
		_ghost.global_transform = frame
		var atlas := Vector2i.ZERO
		if _data.has("autotile"):
			var walls := maps.get_placement_layer(&"walls")
			if walls != null:
				atlas = Patterns.atlas_coords(Patterns.mask_at(walls, cell, _data.source_id))
		_tile_texture.region = Rect2(Vector2(atlas * ecs.prototypes.tile_set.tile_size), Vector2(ecs.prototypes.tile_set.tile_size))
	_ghost.visible = _over_world(screen_position)

func _grid_layer() -> TileMapLayer:
	var layer := maps.get_placement_layer(category)
	if layer == null:
		layer = maps.get_placement_layer(&"walls" if category == &"floors" else &"floors")
	return layer

func _over_world(screen_position: Vector2) -> bool:
	if not get_viewport_rect().has_point(screen_position) or get_viewport().gui_get_hovered_control() != null:
		return false
	for window in get_tree().root.get_embedded_subwindows():
		if window.visible and Rect2(Vector2(window.position), Vector2(window.size)).has_point(screen_position):
			return false
	return true

func _update_removal_preview(world_position: Vector2) -> void:
	_ghost.hide()
	if category == &"entities":
		var entity := _renderer.pick_entity(world_position) if _renderer != null else null
		if entity == null:
			return
		var sprite := _renderer.get_sprite(entity.id)
		_ghost.texture = sprite.texture
		_ghost.global_transform = sprite.global_transform
	else:
		var layer := maps.get_placement_layer(category)
		if layer == null:
			return
		var cell := layer.local_to_map(layer.to_local(world_position))
		var source_id := layer.get_cell_source_id(cell)
		if source_id < 0:
			return
		var source := layer.tile_set.get_source(source_id) as TileSetAtlasSource
		if source == null:
			return
		_tile_texture.atlas = source.texture
		_tile_texture.region = Rect2(source.get_tile_texture_region(layer.get_cell_atlas_coords(cell)))
		_ghost.texture = _tile_texture
		var frame := layer.global_transform
		frame.origin = layer.to_global(layer.map_to_local(cell))
		_ghost.global_transform = frame
	_ghost.show()

func place_at(screen_position: Vector2) -> bool:
	if not active or not GameSettings.developer_mode or not is_instance_valid(maps.get_map()):
		return false
	var world_position := get_viewport().get_canvas_transform().affine_inverse() * screen_position
	return _apply_world(world_position)

func _apply_world(world_position: Vector2) -> bool:
	if not active or not GameSettings.developer_mode or _placement_error.visible:
		return false
	if removing:
		if category == &"entities":
			var entity := _renderer.pick_entity(world_position) if _renderer != null else null
			return entity != null and maps.remove_entity(entity.id)
		return maps.erase_tile(category, world_position)
	if category == &"entities":
		return maps.spawn_entity_at(prototype_id, world_position) != null
	if maps.place_tile(prototype_id, category, world_position):
		return true
	if not maps.last_error.is_empty():
		_placement_error.show_message(maps.last_error)
	return false
