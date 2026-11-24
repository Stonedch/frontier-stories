class_name MapChunks
extends RefCounted

const SIZE := 64
const ACTIVE_RADIUS := 1

static func chunk_at(cell: Vector2i) -> Vector2i:
	return Vector2i(floori(float(cell.x) / SIZE), floori(float(cell.y) / SIZE))
