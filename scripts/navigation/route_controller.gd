class_name RouteController
extends Node2D

const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const Camera = preload("res://scripts/render/entity_camera.gd")
const Maps = preload("res://scripts/maps/map_controller.gd")
const Transform = preload("res://scripts/components/transform_component.gd")
const Pathfinder = preload("res://scripts/navigation/grid_pathfinder.gd")
const Movement = preload("res://scripts/components/path_movement_component.gd")

const ROUTE_COLOR := Color(0.94, 0.93, 0.86, 0.85)
const ROUTE_OUTLINE_COLOR := Color(0.08, 0.08, 0.07, 0.45)

@export var ecs: ECS
@export var camera: Camera
@export var maps: Maps
@export_range(0.1, 16.0, 0.5) var agent_radius: float = 6.0
@export_flags_2d_physics var collision_mask: int = 1

var has_target: bool = false
var target_position: Vector2
var path_points := PackedVector2Array()
var route_available: bool = false
var last_error: String = ""

var _pathfinder := Pathfinder.new()
var _pending: bool = false
var _last_entity_id: int = -1
var _last_start := Vector2.INF
var _last_canvas := Transform2D.IDENTITY
var _last_global := Transform2D.IDENTITY

func _ready() -> void:
	if camera != null:
		camera.target_entity_changed.connect(_on_target_entity_changed)
	if maps != null:
		maps.map_loaded.connect(_on_map_loaded)
		maps.map_unloaded.connect(clear_route)

func _unhandled_input(event: InputEvent) -> void:
	if event.is_action_pressed("set_route_target"):
		set_target(get_global_mouse_position())
		get_viewport().set_input_as_handled()

func set_target(global_point: Vector2) -> void:
	if not global_point.is_finite() or not is_instance_valid(maps) or not is_instance_valid(camera) or not is_instance_valid(ecs):
		return
	var entity := ecs.entities.get_entity(camera.target_entity_id)
	if entity == null or not entity.has_component(Transform):
		return
	if not is_instance_valid(maps.get_map()):
		clear_route()
		return
	var floor_layer := maps.get_placement_layer(&"floors")
	if Pathfinder.has_floor_at(floor_layer, global_point):
		var cell := floor_layer.local_to_map(floor_layer.to_local(global_point))
		global_point = floor_layer.to_global(floor_layer.map_to_local(cell))
	if _last_entity_id != entity.id:
		_stop_motion()
	var movement := entity.get_component(Movement) as Movement
	if movement != null:
		movement.stop()
		movement.manual_path_pending = true
	# Bind the command before the first physics tick.
	_last_entity_id = entity.id
	_last_start = Vector2.INF
	target_position = to_local(global_point)
	has_target = true
	_pending = true
	path_points.clear()
	route_available = false
	queue_redraw()

func clear_route(stop_movement: bool = true) -> void:
	_stop_motion(not stop_movement)
	has_target = false
	_pending = false
	path_points.clear()
	route_available = false
	last_error = ""
	_last_entity_id = -1
	_last_start = Vector2.INF
	queue_redraw()

func _physics_process(_delta: float) -> void:
	if not has_target:
		_preview_current_movement()
		return
	if not is_instance_valid(ecs) or not is_instance_valid(camera) or not is_instance_valid(maps):
		clear_route()
		return
	if camera.target_entity_id != _last_entity_id:
		_on_target_entity_changed(camera.target_entity_id)
		return
	var entity := ecs.entities.get_entity(camera.target_entity_id)
	var transform := entity.get_component(Transform) as Transform if entity != null else null
	if transform == null:
		_stop_motion()
		path_points.clear()
		route_available = false
		_last_entity_id = -1
		queue_redraw()
		return
	var movement := entity.get_component(Movement) as Movement
	if movement != null and (movement.is_wandering or (movement.is_floating and movement.arrived)):
		clear_route(false)
		return
	var driven := movement != null and (movement.is_moving() or movement.is_floating
		or (movement.arrived and transform.position.is_equal_approx(movement.expected_position)))
	if (not driven and not transform.position.is_equal_approx(_last_start)) or global_transform != _last_global:
		_pending = true
	if movement != null and movement.blocked:
		_pending = true
	if not _pending:
		if movement != null and route_available:
			_sync_movement_path(transform, movement)
		_last_start = transform.position
		return
	var map := maps.get_map()
	if not is_instance_valid(map):
		clear_route()
		return
	_watch_layers(map)
	var body_radius := movement.radius if movement != null else agent_radius
	var mask := movement.collision_mask if movement != null else collision_mask
	var radius := body_radius * maxf(ecs.render_root.global_transform.x.length(), ecs.render_root.global_transform.y.length())
	var global_path := _pathfinder.find_path(map, ecs.render_root.to_global(transform.position),
		to_global(target_position), radius, mask, maps.get_placement_layer(&"floors"))
	path_points.clear()
	for point in global_path:
		path_points.append(to_local(point))
	route_available = not path_points.is_empty()
	var previous_error := last_error
	last_error = _pathfinder.last_error
	if not route_available and last_error != previous_error:
		GameLog.warning("RouteController", last_error)
	elif route_available:
		GameLog.info("RouteController", "Route for entity #%d: %d points" % [entity.id, path_points.size()])
	if movement != null:
		var entity_path := PackedVector2Array()
		for point in global_path:
			entity_path.append(ecs.render_root.to_local(point))
		movement.follow_path(entity_path)
	_last_entity_id = entity.id
	_last_start = transform.position
	_last_global = global_transform
	_pending = false
	queue_redraw()

func _on_target_entity_changed(entity_id: int) -> void:
	# Selection changes only the displayed route; other units keep their orders.
	clear_route(false)
	if not is_instance_valid(ecs):
		return
	var entity := ecs.entities.get_entity(entity_id)
	if entity == null:
		return
	var transform := entity.get_component(Transform) as Transform
	var movement := entity.get_component(Movement) as Movement
	if transform == null or movement == null or movement.is_wandering or movement.is_auto_equipping or movement.path.is_empty():
		return
	target_position = to_local(ecs.render_root.to_global(movement.path[-1]))
	has_target = true
	route_available = true
	_last_entity_id = entity_id
	_last_start = transform.position
	_last_global = global_transform
	_sync_movement_path(transform, movement)
	queue_redraw()

func _stop_motion(pending_only: bool = false) -> void:
	if not is_instance_valid(ecs):
		return
	var entity := ecs.entities.get_entity(_last_entity_id)
	if entity != null:
		var movement := entity.get_component(Movement) as Movement
		if movement != null and (not pending_only or movement.manual_path_pending):
			movement.stop()

func _preview_current_movement() -> void:
	var entity := ecs.entities.get_entity(camera.target_entity_id) if is_instance_valid(ecs) and is_instance_valid(camera) else null
	var movement := entity.get_component(Movement) as Movement if entity != null else null
	var transform := entity.get_component(Transform) as Transform if entity != null else null
	if transform != null and movement != null and movement.is_moving() and not movement.is_wandering:
		_sync_movement_path(transform, movement)
		return
	if not path_points.is_empty():
		path_points.clear()
		queue_redraw()

func _sync_movement_path(transform: Transform, movement: Movement) -> void:
	var remaining := PackedVector2Array([to_local(ecs.render_root.to_global(transform.position))])
	for index in range(movement.next_point, movement.path.size()):
		remaining.append(to_local(ecs.render_root.to_global(movement.path[index])))
	if remaining != path_points:
		path_points = remaining
		queue_redraw()

func _process(_delta: float) -> void:
	var canvas := get_global_transform_with_canvas()
	if not path_points.is_empty() and canvas != _last_canvas:
		_last_canvas = canvas
		queue_redraw()

func _draw() -> void:
	if path_points.size() < 2:
		return
	var canvas := get_global_transform_with_canvas()
	var screen_scale := maxf(0.01, minf(canvas.x.length(), canvas.y.length()))
	var width := 1.5 / screen_scale
	var outline_width := 3.5 / screen_scale
	draw_polyline(path_points, ROUTE_OUTLINE_COLOR, outline_width, true)
	draw_polyline(path_points, ROUTE_COLOR, width, true)

func _watch_layers(node: Node) -> void:
	if node is TileMapLayer and not node.changed.is_connected(_invalidate):
		node.changed.connect(_invalidate)
	for child in node.get_children():
		_watch_layers(child)

func _invalidate() -> void:
	_pending = has_target

func _on_map_loaded(_map: Node2D) -> void:
	clear_route()
