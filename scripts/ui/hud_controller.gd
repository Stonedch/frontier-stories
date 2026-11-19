extends Node

const GameWindow = preload("res://scripts/ui/game_window.gd")
const Camera = preload("res://scripts/render/entity_camera.gd")
const Actions = preload("res://scripts/ui/action_bar.gd")
const Route = preload("res://scripts/navigation/route_controller.gd")
const Movement = preload("res://scripts/components/path_movement_component.gd")

@export var camera: Camera
@export var route: Route
@export var actions: Actions
@export var console: Window
@export var profiler: Window

func _ready() -> void:
	GameSettings.capture_changed.connect(_on_ui_toggled)
	actions.combat_mode_changed.connect(_on_combat_mode_changed)
	camera.target_entity_changed.connect(_on_target_entity_changed)
	_on_target_entity_changed(camera.target_entity_id)

func _on_combat_mode_changed(enabled: bool) -> void:
	var movement := _selected_movement()
	if movement != null:
		movement.combat_enabled = enabled
	_on_ui_toggled(enabled)

func _on_target_entity_changed(_entity_id: int) -> void:
	var movement := _selected_movement()
	actions.set_combat_enabled(movement != null and movement.combat_enabled)
	_on_ui_toggled(false)

func _selected_movement() -> Movement:
	if not is_instance_valid(camera.ecs):
		return null
	var entity := camera.ecs.entities.get_entity(camera.target_entity_id)
	return entity.get_component(Movement) as Movement if entity != null else null

func _on_ui_toggled(_opened: bool) -> void:
	var enabled := not GameSettings.is_rebinding()
	camera.input_enabled = enabled
	route.set_process_unhandled_input(enabled and actions.combat_enabled)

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
