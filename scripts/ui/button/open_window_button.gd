class_name OpenWindowButton
extends UIButton

@export var target_window: FloatingWindow
@export var window_title := ""

func _ready() -> void:
	super()
	pressed.connect(_open_window)

func _open_window() -> void:
	if target_window != null:
		var caption := text if window_title.is_empty() else window_title
		target_window.open(caption, self)
