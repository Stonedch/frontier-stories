@tool
class_name StationTileLayer
extends TileMapLayer

signal cells_edited

func _update_cells(_coords: Array[Vector2i], forced_cleanup: bool) -> void:
	if not forced_cleanup:
		cells_edited.emit()
