class_name EntityCamera
extends Camera2D

signal target_entity_changed(entity_id: int)

const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const Transform = preload("res://scripts/components/transform_component.gd")
const SHIFT_PAN_MULTIPLIER := 2.0

@export var ecs: ECS
@export var target_prototype_id: String = ""
@export_range(0.1, 8.0, 0.1) var min_zoom: float = 1.0
@export_range(0.1, 8.0, 0.1) var max_zoom: float = 4.0
@export_range(1.01, 2.0, 0.01) var zoom_factor: float = 1.2

# Speed is in screen pixels per second.
@export_range(1.0, 4096.0, 1.0) var pan_speed: float = 1000.0

var input_enabled: bool = true

var target_entity_id: int = -1:
	set(value):
		if target_entity_id == value:
			return
		target_entity_id = value
		target_entity_changed.emit(value)
var _initial_focus_pending := true

func _ready() -> void:
	max_zoom = maxf(min_zoom, max_zoom)
	set_zoom_level(zoom.x)
	_update_target()
	make_current()
	force_update_scroll()

func _process(delta: float) -> void:
	_update_target()
	if input_enabled and get_viewport().gui_get_focus_owner() == null and not _window_text_has_focus():
		var input := Input.get_vector("camera_pan_left", "camera_pan_right", "camera_pan_up", "camera_pan_down")
		var world_motion := (input / zoom).rotated(global_rotation)
		var speed := pan_speed * SHIFT_PAN_MULTIPLIER if Input.is_key_pressed(KEY_SHIFT) else pan_speed
		global_position += world_motion * speed * delta
	force_update_scroll()

func _unhandled_input(event: InputEvent) -> void:
	if not input_enabled or event.is_echo():
		return
	var amount: float = event.factor if event is InputEventMouseButton else 1.0
	if event.is_action_pressed("camera_zoom_in"):
		set_zoom_level(zoom.x * pow(zoom_factor, amount))
	elif event.is_action_pressed("camera_zoom_out"):
		set_zoom_level(zoom.x / pow(zoom_factor, amount))
	else:
		return
	get_viewport().set_input_as_handled()

func set_zoom_level(value: float) -> void:
	zoom = Vector2.ONE * clampf(value, min_zoom, max_zoom)
	if is_inside_tree():
		force_update_scroll()

func center_on_entity(entity_id: int) -> void:
	if not is_instance_valid(ecs) or not is_instance_valid(ecs.render_root):
		return
	var entity := ecs.entities.get_entity(entity_id)
	var transform := entity.get_component(Transform) as Transform if entity != null else null
	if transform == null:
		return
	target_entity_id = entity_id
	_initial_focus_pending = false
	global_position = ecs.render_root.to_global(transform.position)
	reset_smoothing()
	force_update_scroll()

func _update_target() -> void:
	if not is_instance_valid(ecs) or not is_instance_valid(ecs.render_root):
		target_entity_id = -1
		return
	var entity := ecs.entities.get_entity(target_entity_id)
	if entity == null or not entity.has_component(Transform):
		entity = null
		target_entity_id = -1
		for candidate in ecs.entities.get_entities_with(Transform):
			if candidate.prototype_id == target_prototype_id:
				entity = candidate
				target_entity_id = entity.id
				break
	if _initial_focus_pending and entity != null:
		center_on_entity(entity.id)

func _window_text_has_focus() -> bool:
	for window in get_tree().root.get_embedded_subwindows():
		if window.visible:
			var owner := window.gui_get_focus_owner()
			if owner is LineEdit or owner is TextEdit:
				return true
	return false
