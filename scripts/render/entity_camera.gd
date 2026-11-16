class_name EntityCamera
extends Camera2D

const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const Transform = preload("res://scripts/components/transform_component.gd")

@export var ecs: ECS
@export var target_prototype_id: String = ""
@export_range(0.1, 8.0, 0.1) var min_zoom: float = 0.5
@export_range(0.1, 8.0, 0.1) var max_zoom: float = 4.0
@export_range(1.01, 2.0, 0.01) var zoom_factor: float = 1.2

var target_entity_id: int = -1

func _ready() -> void:
	max_zoom = maxf(min_zoom, max_zoom)
	set_zoom_level(zoom.x)
	_follow_target()
	make_current()
	force_update_scroll()

func _process(_delta: float) -> void:
	_follow_target()
	force_update_scroll()

func _unhandled_input(event: InputEvent) -> void:
	if event.is_echo():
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

func _follow_target() -> void:
	if not is_instance_valid(ecs) or not is_instance_valid(ecs.render_root):
		target_entity_id = -1
		return
	var entity := ecs.entities.get_entity(target_entity_id)
	if entity == null or entity.prototype_id != target_prototype_id or not entity.has_component(Transform):
		entity = null
		target_entity_id = -1
		for candidate in ecs.entities.get_entities_with(Transform):
			if candidate.prototype_id == target_prototype_id:
				entity = candidate
				target_entity_id = entity.id
				break
	if entity != null:
		var transform := entity.get_component(Transform) as Transform
		global_position = ecs.render_root.to_global(transform.position)
