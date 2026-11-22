extends Node2D

func _ready() -> void:
	get_viewport().size_changed.connect(queue_redraw)
	_process(0.0)

func _process(_delta: float) -> void:
	global_transform = get_canvas_transform().affine_inverse()

func _draw() -> void:
	draw_rect(get_viewport_rect().grow(1.0), Color.WHITE)
