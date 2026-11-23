extends Camera2D

const BOOST_MULTIPLIER := 2.0

@export_range(1.0, 4096.0, 1.0) var pan_speed := 1000.0

func _process(delta: float) -> void:
	if get_viewport().gui_get_focus_owner() != null:
		return
	for window in get_viewport().get_embedded_subwindows():
		if window.has_focus():
			return
	var direction := Input.get_vector("camera_pan_left", "camera_pan_right", "camera_pan_up", "camera_pan_down")
	if direction == Vector2.ZERO:
		return
	var speed := pan_speed * BOOST_MULTIPLIER if Input.is_action_pressed("camera_pan_boost") else pan_speed
	global_position += (direction / zoom).rotated(global_rotation) * speed * delta
	force_update_scroll()
