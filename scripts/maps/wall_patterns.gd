@tool
extends RefCounted

const TILE_SIZE := 32
const ATLAS_COLUMNS := 8
const NEIGHBORS := [Vector2i.DOWN, Vector2i.RIGHT, Vector2i.UP, Vector2i.LEFT,
	Vector2i(1, 1), Vector2i(1, -1), Vector2i(-1, -1), Vector2i(-1, 1)]
const PEERING_BITS := [TileSet.CELL_NEIGHBOR_BOTTOM_SIDE, TileSet.CELL_NEIGHBOR_RIGHT_SIDE,
	TileSet.CELL_NEIGHBOR_TOP_SIDE, TileSet.CELL_NEIGHBOR_LEFT_SIDE,
	TileSet.CELL_NEIGHBOR_BOTTOM_RIGHT_CORNER, TileSet.CELL_NEIGHBOR_TOP_RIGHT_CORNER,
	TileSet.CELL_NEIGHBOR_TOP_LEFT_CORNER, TileSet.CELL_NEIGHBOR_BOTTOM_LEFT_CORNER]

static var masks: Array[int] = _build_masks()

static func normalize(mask: int) -> int:
	# A diagonal affects a corner only when both adjacent sides are walls.
	for corner in range(4):
		if not (mask & (1 << corner)) or not (mask & (1 << ((corner + 1) % 4))):
			mask &= ~(1 << (corner + 4))
	return mask

static func mask_at(layer: TileMapLayer, cell: Vector2i, source_id: int) -> int:
	var mask := 0
	for index in range(NEIGHBORS.size()):
		if layer.get_cell_source_id(cell + NEIGHBORS[index]) == source_id:
			mask |= 1 << index
	return normalize(mask)

static func atlas_coords(mask: int) -> Vector2i:
	var index := masks.find(normalize(mask))
	return Vector2i(index % ATLAS_COLUMNS, floori(float(index) / ATLAS_COLUMNS))

static func _build_masks() -> Array[int]:
	var result: Array[int] = []
	for mask in range(256):
		if normalize(mask) == mask:
			result.append(mask)
	result.make_read_only()
	return result
