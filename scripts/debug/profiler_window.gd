extends "res://scripts/ui/game_window.gd"

const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const Maps = preload("res://scripts/maps/map_controller.gd")
const Camera = preload("res://scripts/render/entity_camera.gd")
const Monitors = preload("res://scripts/debug/debug_overlay.gd")

@export var ecs: ECS
@export var maps: Maps
@export var camera: Camera
var monitors: Monitors
var _scroll: ScrollContainer
var _content_margin: MarginContainer

func _configure_window() -> void:
	title = "Профайлер"
	min_size.x = 440
	preferred_size.x = 640
	close_requested.connect(set_open.bind(false))

func _build_content(body: PanelContainer) -> void:
	_scroll = ScrollContainer.new()
	_scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	body.add_child(_scroll)
	_content_margin = MarginContainer.new()
	_content_margin.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_content_margin.add_theme_constant_override("margin_right", 8)
	_content_margin.minimum_size_changed.connect(_fit_content_height, CONNECT_DEFERRED)
	_scroll.add_child(_content_margin)
	monitors = Monitors.new()
	monitors.ecs = ecs
	monitors.maps = maps
	monitors.camera = camera
	_content_margin.add_child(monitors)
	visibility_changed.connect(func(): monitors.set_overlay_visible(visible))
	monitors.set_overlay_visible(visible)

func open() -> void:
	set_open(true)

func set_open(opened: bool) -> void:
	if opened:
		if visible:
			bring_to_front()
		else:
			show_centered()
			_fit_content_height.call_deferred()
	else:
		hide()

func _fit_content_height() -> void:
	if not visible:
		return
	var viewport_height := floori(get_tree().root.get_visible_rect().size.y)
	var frame_height := content.position.y + content.get_theme_stylebox("panel").get_minimum_size().y
	var content_height := _content_margin.get_combined_minimum_size().y
	var fitted_height := clampi(ceili(frame_height + content_height), min_size.y, maxi(min_size.y, viewport_height))
	var was_centered := position.y == (maxi(0, viewport_height - size.y) >> 1)
	if size.y != fitted_height:
		size.y = fitted_height
	var available_y := maxi(0, viewport_height - size.y)
	if was_centered:
		position.y = available_y >> 1
	else:
		position.y = clampi(position.y, 0, available_y)
