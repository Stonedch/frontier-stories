@tool
class_name WallLayer
extends "res://scripts/maps/station_tile_layer.gd"

const Patterns = preload("res://scripts/maps/wall_patterns.gd")

@export_tool_button("Update wall connections") var update_action: Callable = update_connections

var _update_queued := false
var _updating := false
var connections_suspended := false

func _enter_tree() -> void:
	if not changed.is_connected(_queue_update):
		changed.connect(_queue_update)
	_queue_update()

func _queue_update() -> void:
	if connections_suspended or _update_queued or _updating or not is_inside_tree():
		return
	_update_queued = true
	_update_deferred.call_deferred()

func _update_cells(coords: Array[Vector2i], forced_cleanup: bool) -> void:
	super(coords, forced_cleanup)
	# Godot 4.7 may omit `changed` for erase_cell(); the cell update hook covers it.
	if not forced_cleanup and not coords.is_empty():
		_queue_update()

func _update_deferred() -> void:
	_update_queued = false
	if is_inside_tree() and not connections_suspended:
		update_connections()

func update_connections(progress := Callable()) -> void:
	if tile_set == null:
		return
	_updating = true
	var completed := 0
	var total := get_used_cells().size() if progress.is_valid() else 0
	var deadline := Time.get_ticks_usec() + 6000
	for index in range(tile_set.get_source_count()):
		var source_id := tile_set.get_source_id(index)
		var source := tile_set.get_source(source_id) as TileSetAtlasSource
		if source == null or not source.get_meta("wall_connections", false):
			continue
		for cell in get_used_cells_by_id(source_id):
			var atlas := Patterns.atlas_coords(Patterns.mask_at(self, cell, source_id))
			if source.has_tile(atlas) and (get_cell_atlas_coords(cell) != atlas or get_cell_alternative_tile(cell) != 0):
				set_cell(cell, source_id, atlas)
			completed += 1
			if progress.is_valid() and Time.get_ticks_usec() >= deadline:
				progress.call(float(completed) / total)
				await get_tree().process_frame
				deadline = Time.get_ticks_usec() + 6000
	_updating = false
