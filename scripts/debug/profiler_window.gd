extends "res://scripts/ui/game_window.gd"

const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const Maps = preload("res://scripts/maps/map_controller.gd")
const Camera = preload("res://scripts/render/entity_camera.gd")
const Monitors = preload("res://scripts/debug/debug_overlay.gd")

@export var ecs: ECS
@export var maps: Maps
@export var camera: Camera
var monitors: Monitors

func _configure_window() -> void:
	title = "Профайлер"
	min_size = Vector2i(440, 300)
	preferred_size = Vector2i(640, 600)
	close_requested.connect(set_open.bind(false))
	visibility_changed.connect(func(): monitors.set_overlay_visible(visible))

func _build_content(body: PanelContainer) -> void:
	var scroll := ScrollContainer.new()
	body.add_child(scroll)
	monitors = Monitors.new()
	monitors.ecs = ecs
	monitors.maps = maps
	monitors.camera = camera
	scroll.add_child(monitors)

func open() -> void:
	set_open(true)

func set_open(opened: bool) -> void:
	if opened:
		if visible:
			bring_to_front()
		else:
			show_centered()
	else:
		hide()
