extends Control

const VIEW_HEIGHT_MULTIPLIER := 5.0
const BACKGROUND := Color("#14181c")
const BORDER := Color("#4d5153")
const FLOOR_COLOR := Color("#506771")
const WALL_COLOR := Color("#a5b0af")
const UNIT_COLOR := Color("#e9b970")
const ACTIVE_UNIT_COLOR := Color("#fff2c3")
const VIEW_COLOR := Color("#67757a")

@export var floor_layers: Array[TileMapLayer] = []
@export var wall_layers: Array[TileMapLayer] = []

var entities: EntityContainer
var squad_system: SquadSystem

func set_station_layers(floor_layer: TileMapLayer, wall_layer: TileMapLayer) -> void:
	floor_layers.assign([floor_layer] if floor_layer != null else [])
	wall_layers.assign([wall_layer] if wall_layer != null else [])

func _process(_delta: float) -> void:
	if is_visible_in_tree():
		queue_redraw()

func _get_tooltip(at_position: Vector2) -> String:
	var viewport := get_viewport()
	var camera := viewport.get_camera_2d()
	if camera == null or not Rect2(Vector2.ZERO, size).has_point(at_position):
		return ""
	var world_to_minimap := _get_world_to_minimap(camera, viewport.get_visible_rect(),
		viewport.get_canvas_transform().affine_inverse())
	var world_position := world_to_minimap.affine_inverse() * at_position
	var has_tile := false
	for layer in floor_layers + wall_layers:
		if not is_instance_valid(layer) or not layer.enabled or layer.tile_set == null:
			continue
		var cell := layer.local_to_map(layer.to_local(world_position))
		if layer.get_cell_source_id(cell) < 0:
			continue
		has_tile = true
		if layer is StationTileLayer:
			var fragment: StationTileLayer.Fragment = layer.debris_by_cell.get(cell)
			if fragment != null:
				var name_key := "minimap.shuttle_wreck_name" if fragment.is_shuttle else "minimap.debris_name"
				return tr(name_key) % fragment.number
	return tr("minimap.unnamed") if has_tile else ""

func _draw() -> void:
	var bounds := Rect2(Vector2.ZERO, size)
	draw_rect(bounds, BACKGROUND)
	var viewport := get_viewport()
	var camera := viewport.get_camera_2d()
	if size.y <= 0.0 or camera == null:
		return

	var view := viewport.get_visible_rect()
	var screen_to_world := viewport.get_canvas_transform().affine_inverse()
	var world_to_minimap := _get_world_to_minimap(camera, view, screen_to_world)

	_draw_tiles(floor_layers, FLOOR_COLOR, world_to_minimap, bounds)
	_draw_tiles(wall_layers, WALL_COLOR, world_to_minimap, bounds)
	draw_set_transform_matrix(Transform2D.IDENTITY)
	_draw_view(world_to_minimap * screen_to_world, view)

	if is_instance_valid(entities):
		for unit in entities.get_entities_with(SquadMemberComponent):
			var point := world_to_minimap * unit.global_position
			if bounds.has_point(point):
				var active := squad_system != null and unit is SquadUnit and squad_system.is_active_member(unit)
				draw_circle(point, 2.5 if active else 1.6, ACTIVE_UNIT_COLOR if active else UNIT_COLOR, true, -1.0, true)
	draw_rect(bounds.grow(-0.5), BORDER, false, 1.0)

func _get_world_to_minimap(camera: Camera2D, view: Rect2, screen_to_world: Transform2D) -> Transform2D:
	var center := screen_to_world * view.get_center()
	var view_height := view.size.y / camera.zoom.y
	var scale_factor := size.y / maxf(view_height * VIEW_HEIGHT_MULTIPLIER, 0.001)
	return Transform2D(0.0, Vector2.ONE * scale_factor, 0.0, size * 0.5 - center * scale_factor)

func _draw_tiles(layers: Array[TileMapLayer], color: Color, world_to_minimap: Transform2D, bounds: Rect2) -> void:
	for layer in layers:
		if not is_instance_valid(layer) or not layer.enabled or layer.tile_set == null:
			continue
		var tile_size := Vector2(layer.tile_set.tile_size) * 0.9
		var layer_to_minimap := world_to_minimap * layer.global_transform
		var visible_area := (layer_to_minimap.affine_inverse() * bounds).grow(tile_size.length() * 0.5)
		draw_set_transform_matrix(layer_to_minimap)
		var cells := (layer as StationTileLayer).cells_in_local_rect(visible_area) if layer is StationTileLayer else layer.get_used_cells()
		for cell in cells:
			var center := layer.map_to_local(cell)
			if visible_area.has_point(center):
				draw_rect(Rect2(center - tile_size * 0.5, tile_size), color)

func _draw_view(screen_to_minimap: Transform2D, view: Rect2) -> void:
	draw_polyline(PackedVector2Array([
		screen_to_minimap * view.position,
		screen_to_minimap * Vector2(view.end.x, view.position.y),
		screen_to_minimap * view.end,
		screen_to_minimap * Vector2(view.position.x, view.end.y),
		screen_to_minimap * view.position,
	]), VIEW_COLOR, 1.0)
