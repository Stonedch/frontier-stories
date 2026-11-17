extends Node

const Camera = preload("res://scripts/render/entity_camera.gd")
const Route = preload("res://scripts/navigation/route_controller.gd")
const Console = preload("res://scripts/debug/debug_console.gd")

@export var camera: Camera
@export var route: Route
@export var console: Console

func _ready() -> void:
	console.toggled.connect(_on_ui_toggled)
	GameSettings.capture_changed.connect(_on_ui_toggled)
	_on_ui_toggled(false)

func _on_ui_toggled(_opened: bool) -> void:
	var enabled := not console.is_open and not GameSettings.is_rebinding()
	camera.input_enabled = enabled
	route.set_process_unhandled_input(enabled)
