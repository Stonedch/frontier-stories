extends RefCounted

const TileLayer = preload("res://scripts/maps/prototype_tile_layer.gd")
const NEIGHBORS := [Vector2i.LEFT, Vector2i.RIGHT, Vector2i.UP, Vector2i.DOWN]
const EMPTY := -1
const JOIN_BLOCKED := -2

var _shuttle_by_cell: Dictionary[Vector2i, int] = {}
var _next_id := 0

func clear() -> void:
	_shuttle_by_cell.clear()
	_next_id = 0

func rebuild(map: Node2D, reference: TileMapLayer) -> void:
	clear()
	if reference == null:
		return
	_collect_cells(map, reference)
	for cell in _shuttle_by_cell:
		if _shuttle_by_cell[cell] != EMPTY:
			continue
		var id := _allocate_id()
		var pending: Array[Vector2i] = [cell]
		_shuttle_by_cell[cell] = id
		var index := 0
		while index < pending.size():
			for offset: Vector2i in NEIGHBORS:
				var neighbor := pending[index] + offset
				if _shuttle_by_cell.get(neighbor, JOIN_BLOCKED) == EMPTY:
					_shuttle_by_cell[neighbor] = id
					pending.append(neighbor)
			index += 1

func get_shuttle_id(cell: Vector2i) -> int:
	return _shuttle_by_cell.get(cell, EMPTY)

func get_placement_shuttle(cell: Vector2i) -> int:
	var id := get_shuttle_id(cell)
	for offset: Vector2i in NEIGHBORS:
		var neighbor_id := get_shuttle_id(cell + offset)
		if neighbor_id == EMPTY:
			continue
		if id != EMPTY and id != neighbor_id:
			return JOIN_BLOCKED
		id = neighbor_id
	return id

func add_cell(cell: Vector2i, id: int) -> void:
	_shuttle_by_cell[cell] = _allocate_id() if id == EMPTY else id

func _allocate_id() -> int:
	var id := _next_id
	_next_id += 1
	return id

func _collect_cells(node: Node, reference: TileMapLayer) -> void:
	if node is TileLayer and node.enabled and node.tile_set != null:
		for cell in node.get_used_cells():
			var center: Vector2 = node.to_global(node.map_to_local(cell))
			_shuttle_by_cell[reference.local_to_map(reference.to_local(center))] = EMPTY
	for child in node.get_children():
		_collect_cells(child, reference)
