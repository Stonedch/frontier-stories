extends UIButton

@export var target_window: FloatingWindow

func _ready() -> void:
	super()
	pressed.connect(_open_window)

func _open_window() -> void:
	if target_window != null:
		target_window.open(text, self)
