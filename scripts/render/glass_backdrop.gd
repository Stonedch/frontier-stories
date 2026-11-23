extends Node2D

const BLUR_SHADER = preload("res://resources/shaders/glass_backdrop.gdshader")

var _cells: Array[Vector2i] = []
var _layer: TileMapLayer

func _init(layer: TileMapLayer) -> void:
	_layer = layer
	show_behind_parent = true
	var blur := ShaderMaterial.new()
	blur.shader = BLUR_SHADER
	material = blur

func set_cells(cells: Array[Vector2i]) -> void:
	if _cells == cells:
		return
	_cells = cells
	visible = not cells.is_empty()
	queue_redraw()

func _draw() -> void:
	if _cells.is_empty() or _layer.tile_set == null:
		return
	var size := Vector2(_layer.tile_set.tile_size)
	for cell in _cells:
		draw_rect(Rect2(_layer.map_to_local(cell) - size * 0.5, size), Color.WHITE)
