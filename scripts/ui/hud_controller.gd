extends Node

const GameWindow = preload("res://scripts/ui/game_window.gd")
const Camera = preload("res://scripts/render/entity_camera.gd")
const Actions = preload("res://scripts/ui/action_bar.gd")
const Route = preload("res://scripts/navigation/route_controller.gd")

@export var camera: Camera
@export var route: Route
@export var actions: Actions
@export var console: Window
@export var profiler: Window

func _ready() -> void:
	GameSettings.capture_changed.connect(_on_ui_toggled)
	actions.action_state_changed.connect(func(_id: String, _active: bool): _on_ui_toggled(false))
	_on_ui_toggled(false)

func _on_ui_toggled(_opened: bool) -> void:
	var enabled := not GameSettings.is_rebinding()
	camera.input_enabled = enabled
	route.set_process_unhandled_input(enabled and actions.is_action_active("combat_mode"))

func _input(event: InputEvent) -> void:
	if GameSettings.is_rebinding():
		return
	if event is InputEventMouseButton and event.pressed:
		GameWindow.release_text_focus_outside(event.position)
	if GameWindow.route_text_input(event):
		get_viewport().set_input_as_handled()
		return
	if event.is_echo():
		return
	if event.is_action_pressed("toggle_debug_console"):
		console.set_open(not console.visible)
	elif event.is_action_pressed("toggle_debug_monitors"):
		profiler.set_open(not profiler.visible)
	else:
		return
	get_viewport().set_input_as_handled()
