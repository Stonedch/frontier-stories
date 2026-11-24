extends Camera2D

const BOOST_MULTIPLIER := 2.0

@export_range(0.1, 8.0, 0.1) var min_zoom := 1.0
@export_range(0.1, 8.0, 0.1) var max_zoom := 4.0
@export_range(1.01, 2.0, 0.01) var zoom_factor := 1.2
@export_range(1.0, 4096.0, 1.0) var pan_speed := 1000.0
@export_range(128.0, 4096.0, 1.0) var view_radius := 1800.0
@export var squad_system: SquadSystem

var input_enabled := true
var _zoom_level := 1.0

@onready var _initial_zoom := zoom.x

func _ready() -> void:
	GameSettings.interface_scale_changed.connect(_apply_zoom)
	get_viewport().size_changed.connect(_apply_zoom)
	set_zoom_level(_initial_zoom)

func _process(delta: float) -> void:
	var members := _camera_members()
	var previous := global_position
	global_position = _constrain_position(previous, members)
	var direction := _pan_direction()
	if direction != Vector2.ZERO:
		var speed := pan_speed * BOOST_MULTIPLIER if Input.is_action_pressed("camera_pan_boost") else pan_speed
		var target := global_position + (direction / _zoom_level).rotated(global_rotation) * speed * delta
		global_position = _constrain_position(target, members, true)
	if global_position != previous:
		force_update_scroll()

func _pan_direction() -> Vector2:
	if not input_enabled or get_viewport().gui_get_focus_owner() != null:
		return Vector2.ZERO
	for window in get_viewport().get_embedded_subwindows():
		if window.has_focus():
			return Vector2.ZERO
	return Input.get_vector("camera_pan_left", "camera_pan_right", "camera_pan_up", "camera_pan_down")

func _unhandled_input(event: InputEvent) -> void:
	if not input_enabled or not event is InputEventMouseButton:
		return
	if event.is_action_pressed("camera_zoom_in"):
		set_zoom_level(_zoom_level * pow(zoom_factor, event.factor))
	elif event.is_action_pressed("camera_zoom_out"):
		set_zoom_level(_zoom_level / pow(zoom_factor, event.factor))
	elif event.is_action_pressed("camera_zoom_reset"):
		set_zoom_level(_initial_zoom)
	else:
		return
	get_viewport().set_input_as_handled()

func set_zoom_level(value: float) -> void:
	_zoom_level = clampf(value, min_zoom, maxf(min_zoom, max_zoom))
	_apply_zoom()

func get_zoom_level() -> float:
	return _zoom_level

func _apply_zoom() -> void:
	var requested_zoom := _zoom_level * 100.0 / GameSettings.interface_scale_percent()
	if squad_system != null:
		var minimum_zoom := _screen_half_diagonal() / view_radius
		requested_zoom = maxf(requested_zoom, minimum_zoom)
	zoom = Vector2.ONE * requested_zoom
	if is_inside_tree():
		global_position = _constrain_position(global_position, _camera_members())
		force_update_scroll()

func center_on(world_position: Vector2) -> void:
	global_position = _constrain_position(world_position, _camera_members())
	reset_smoothing()
	force_update_scroll()

func _screen_half_diagonal() -> float:
	return get_viewport().get_visible_rect().size.length() * 0.5

func _camera_members() -> Array[SquadUnit]:
	if squad_system == null:
		return []
	var selected := squad_system.get_active_members()
	return squad_system.get_members() if selected.is_empty() else selected

func _constrain_position(target: Vector2, members: Array[SquadUnit], pan := false) -> Vector2:
	if members.is_empty():
		return global_position if pan and squad_system != null else target
	var center_radius := maxf(0.0, view_radius - _screen_half_diagonal() / zoom.x)
	var closest := global_position
	var best_distance := INF
	for member in members:
		var anchor := member.global_position
		if pan and global_position.distance_to(anchor) > center_radius + 0.01:
			continue
		var offset := target - anchor
		if offset.length_squared() <= center_radius * center_radius:
			return target
		var candidate := anchor + offset.limit_length(center_radius)
		var distance := target.distance_squared_to(candidate)
		if distance < best_distance:
			closest = candidate
			best_distance = distance
	return closest

func get_zoom_ratio() -> float:
	return minf(_zoom_level / maxf(min_zoom, max_zoom), 1.0)
