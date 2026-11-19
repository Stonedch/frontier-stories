@tool
class_name PrototypeTileLayer
extends TileMapLayer

const TilePrototypes = preload("res://scripts/prototypes/tile_prototype_manager.gd")

signal cells_edited

@export_dir var tile_prototypes_directory: String = TilePrototypes.DEFAULT_DIRECTORY
@export_tool_button("Refresh tile prototypes") var refresh_action: Callable = refresh_prototypes

var _prototype_error: String = ""

func _enter_tree() -> void:
	if Engine.is_editor_hint():
		refresh_prototypes.call_deferred()

func _update_cells(_coords: Array[Vector2i], forced_cleanup: bool) -> void:
	if Engine.is_editor_hint() and not forced_cleanup:
		cells_edited.emit()

func refresh_prototypes() -> void:
	var manager := TilePrototypes.new()
	if manager.load_directory(tile_prototypes_directory) == OK:
		var generated := manager.create_tileset()
		if generated != null:
			# Keep a generated external TileSet external when saving the map scene.
			if tile_set != null and not tile_set.resource_path.is_empty():
				generated.take_over_path(tile_set.resource_path)
			tile_set = generated
	_prototype_error = manager.last_error
	update_configuration_warnings()

func _get_configuration_warnings() -> PackedStringArray:
	return PackedStringArray([_prototype_error]) if not _prototype_error.is_empty() else PackedStringArray()

func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED:
		TilePrototypes.update_translations(tile_set)
