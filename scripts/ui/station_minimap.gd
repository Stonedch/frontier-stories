extends Control

const Maps = preload("res://scripts/maps/map_controller.gd")
const Camera = preload("res://scripts/render/entity_camera.gd")
const TileLayer = preload("res://scripts/maps/prototype_tile_layer.gd")
const Walls = preload("res://scripts/maps/wall_layer.gd")
const Movement = preload("res://scripts/components/path_movement_component.gd")
const Transform = preload("res://scripts/components/transform_component.gd")

const VIEW_HEIGHT_MULTIPLIER := 5.0
const BACKGROUND := Color("#14181c")
const BORDER := Color("#4d5153")
const FLOOR_COLOR := Color("#506771")
const WALL_COLOR := Color("#a5b0af")
const UNIT_COLOR := Color("#e9b970")
const SELECTED_COLOR := Color("#fff2c3")

@export var maps: Maps
@export var camera: Camera

var _floors: Dictionary[TileMapLayer, PackedVector2Array] = {}
var _walls: Dictionary[TileMapLayer, PackedVector2Array] = {}
var _tiles_dirty := true

func _ready() -> void:
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	clip_contents = true
	maps.map_loaded.connect(_on_map_loaded)
	maps.map_unloaded.connect(_invalidate_tiles)
	_on_map_loaded(maps.get_map())

func _on_map_loaded(map: Node2D) -> void:
	if is_instance_valid(map) and not map.child_order_changed.is_connected(_invalidate_tiles):
		map.child_order_changed.connect(_invalidate_tiles)
	_invalidate_tiles()

func _invalidate_tiles() -> void:
	_tiles_dirty = true

func _process(_delta: float) -> void:
	if not is_visible_in_tree():
		return
	if _tiles_dirty:
		_floors.clear()
		_walls.clear()
		var map := maps.get_map()
		if is_instance_valid(map):
			_cache_tiles(map)
		_tiles_dirty = false
	queue_redraw()

func _cache_tiles(node: Node) -> void:
	var layer := node as TileLayer
	if layer != null:
		if not layer.changed.is_connected(_invalidate_tiles):
			layer.changed.connect(_invalidate_tiles)
		if layer.enabled and layer.tile_set != null:
			var centers := PackedVector2Array()
			for cell in layer.get_used_cells():
				centers.append(layer.map_to_local(cell))
			if layer is Walls:
				_walls[layer] = centers
			else:
				_floors[layer] = centers
	for child in node.get_children():
		_cache_tiles(child)

func _get_world_to_minimap() -> Transform2D:
	var viewport := camera.get_viewport()
	var view := viewport.get_visible_rect()
	var screen_to_world := viewport.get_canvas_transform().affine_inverse()
	var center := screen_to_world * view.get_center()
	var world_height := screen_to_world.basis_xform(Vector2(0, view.size.y)).length()
	var scale_factor := size.y / maxf(world_height * VIEW_HEIGHT_MULTIPLIER, 0.001)
	return Transform2D(0.0, Vector2.ONE * scale_factor, 0.0, size * 0.5 - center * scale_factor)

func _draw() -> void:
	var bounds := Rect2(Vector2.ZERO, size)
	draw_rect(bounds, BACKGROUND)
	if size.y > 0.0 and is_instance_valid(maps.get_map()):
		var world_to_minimap := _get_world_to_minimap()
		_draw_tiles(_floors, FLOOR_COLOR, world_to_minimap, bounds)
		_draw_tiles(_walls, WALL_COLOR, world_to_minimap, bounds)
		draw_set_transform_matrix(Transform2D.IDENTITY)
		for unit in maps.ecs.entities.get_entities_with(Movement):
			var transform := unit.get_component(Transform) as Transform
			if transform == null:
				continue
			var point := world_to_minimap * maps.ecs.render_root.to_global(transform.position)
			if bounds.has_point(point):
				var selected := unit.id == camera.target_entity_id
				draw_circle(point, 2.5 if selected else 1.6, SELECTED_COLOR if selected else UNIT_COLOR, true, -1.0, true)
	draw_rect(bounds.grow(-0.5), BORDER, false, 1.0)

func _draw_tiles(tiles: Dictionary[TileMapLayer, PackedVector2Array], color: Color,
		world_to_minimap: Transform2D, bounds: Rect2) -> void:
	for layer in tiles:
		if not is_instance_valid(layer) or not layer.enabled or layer.tile_set == null:
			continue
		var tile_size := Vector2(layer.tile_set.tile_size) * 0.9
		var layer_to_minimap := world_to_minimap * layer.global_transform
		var visible_area := (layer_to_minimap.affine_inverse() * bounds).grow(tile_size.length() * 0.5)
		draw_set_transform_matrix(layer_to_minimap)
		for center in tiles[layer]:
			if visible_area.has_point(center):
				draw_rect(Rect2(center - tile_size * 0.5, tile_size), color)
