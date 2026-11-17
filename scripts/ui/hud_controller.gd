extends Node

const Camera = preload("res://scripts/render/entity_camera.gd")
const Route = preload("res://scripts/navigation/route_controller.gd")

@export var camera: Camera
@export var route: Route
@export var console: Window
@export var profiler: Window

func _ready() -> void:
	GameSettings.capture_changed.connect(_on_ui_toggled)
	_on_ui_toggled(false)

func _on_ui_toggled(_opened: bool) -> void:
	var enabled := not GameSettings.is_rebinding()
	camera.input_enabled = enabled
	route.set_process_unhandled_input(enabled)

func _input(event: InputEvent) -> void:
	if GameSettings.is_rebinding() or event.is_echo():
		return
	if event.is_action_pressed("toggle_debug_console"):
		console.set_open(not console.visible)
	elif event.is_action_pressed("toggle_debug_monitors"):
		profiler.set_open(not profiler.visible)
	else:
		return
	get_viewport().set_input_as_handled()
