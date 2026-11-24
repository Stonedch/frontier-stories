@tool
class_name StationTileLayer
extends TileMapLayer

signal cells_edited

class Fragment:
	var number: int
	var cells: Array[Vector2i]
	var is_shuttle := false

	func _init(fragment_number: int, fragment_cells: Array[Vector2i]) -> void:
		number = fragment_number
		cells = fragment_cells

var debris_by_cell: Dictionary[Vector2i, Fragment] = {}
var shuttle_anchors: Array[Vector2i] = []
var _chunk_cells: Dictionary[Vector2i, Array] = {}
var _chunks_dirty := true

func _ready() -> void:
	changed.connect(_invalidate_chunks)

func _update_cells(coords: Array[Vector2i], forced_cleanup: bool) -> void:
	if not forced_cleanup and not coords.is_empty():
		_invalidate_chunks()
		cells_edited.emit()

func cells_in_local_rect(local_rect: Rect2) -> Array[Vector2i]:
	if _chunks_dirty:
		_chunk_cells.clear()
		for cell in get_used_cells():
			var chunk := MapChunks.chunk_at(cell)
			if not _chunk_cells.has(chunk):
				_chunk_cells[chunk] = []
			_chunk_cells[chunk].append(cell)
		_chunks_dirty = false
	var first := local_to_map(local_rect.position)
	var last := local_to_map(local_rect.end)
	var first_chunk := MapChunks.chunk_at(first)
	var last_chunk := MapChunks.chunk_at(last)
	var bounds := Rect2i(first, last - first + Vector2i.ONE)
	var cells: Array[Vector2i] = []
	for y in range(first_chunk.y, last_chunk.y + 1):
		for x in range(first_chunk.x, last_chunk.x + 1):
			for cell: Vector2i in _chunk_cells.get(Vector2i(x, y), []):
				if bounds.has_point(cell):
					cells.append(cell)
	return cells

func _invalidate_chunks() -> void:
	_chunks_dirty = true
