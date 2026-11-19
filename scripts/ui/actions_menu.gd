extends "res://scripts/ui/bottom_bar_button.gd"

const Actions = preload("res://scripts/ui/action_bar.gd")
@export var actions: Actions

var _window: Window

func _ready() -> void:
	super._ready()
	text = "Действия"
	_window = preload("res://scripts/ui/actions_window.gd").new()
	_window.actions = actions
	_window.visible = false
	add_child(_window)
	_window.visibility_changed.connect(func(): set_pressed_no_signal(_window.visible))
	pressed.connect(_toggle_window)

func _toggle_window() -> void:
	if _window.visible:
		_window.hide()
	else:
		_window.open()
