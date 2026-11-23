extends Camera2D

const BOOST_MULTIPLIER := 2.0

@export_range(0.1, 8.0, 0.1) var min_zoom := 1.0
@export_range(0.1, 8.0, 0.1) var max_zoom := 4.0
@export_range(1.01, 2.0, 0.01) var zoom_factor := 1.2
@export_range(1.0, 4096.0, 1.0) var pan_speed := 1000.0

var input_enabled := true
var _zoom_level := 1.0

@onready var _initial_zoom := zoom.x

func _ready() -> void:
	GameSettings.interface_scale_changed.connect(_apply_zoom)
	set_zoom_level(_initial_zoom)

func _process(delta: float) -> void:
	if not input_enabled or get_viewport().gui_get_focus_owner() != null:
		return
	for window in get_viewport().get_embedded_subwindows():
		if window.has_focus():
			return
	var direction := Input.get_vector("camera_pan_left", "camera_pan_right", "camera_pan_up", "camera_pan_down")
	if direction == Vector2.ZERO:
		return
	var speed := pan_speed * BOOST_MULTIPLIER if Input.is_action_pressed("camera_pan_boost") else pan_speed
	global_position += (direction / _zoom_level).rotated(global_rotation) * speed * delta
	force_update_scroll()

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
	zoom = Vector2.ONE * (_zoom_level * 100.0 / GameSettings.interface_scale_percent())
	if is_inside_tree():
		force_update_scroll()

func center_on(world_position: Vector2) -> void:
	global_position = world_position
	reset_smoothing()
	force_update_scroll()

func get_zoom_ratio() -> float:
	return minf(_zoom_level / maxf(min_zoom, max_zoom), 1.0)
