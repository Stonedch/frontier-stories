extends Node2D

const PathMovementSystem := preload("res://scripts/ecs/system/path_movement_system.gd")
const EntityCamera := preload("res://scripts/render/entity_camera.gd")
const ROUTE_COLOR := Color("#e3d1a6cc")
const ROUTE_SHADOW := Color("#14181caa")
const DRAG_THRESHOLD := 6.0

@export var squad_system: SquadSystem
@export var movement_system: PathMovementSystem

var _members: Array[SquadUnit] = []
var _origin_screen := Vector2.ZERO
var _origin_world := Vector2.ZERO
var _pointer := Vector2.ZERO
var _dragging := false
var _formation: Dictionary[SquadUnit, Vector2] = {}

func _ready() -> void:
	set_process_input(false)
	get_window().focus_exited.connect(_cancel_order)

func _unhandled_input(event: InputEvent) -> void:
	if not event is InputEventMouseButton or not event.is_action_pressed(&"set_route_target"):
		return
	var camera := get_viewport().get_camera_2d() as EntityCamera
	if camera != null and not camera.input_enabled:
		return
	_members = squad_system.get_active_members()
	if _members.is_empty():
		return
	_origin_screen = event.position
	_origin_world = _world_point(_origin_screen)
	_pointer = _origin_screen
	set_process_input(true)
	get_viewport().set_input_as_handled()

func _input(event: InputEvent) -> void:
	if event is InputEventMouseMotion:
		_update_pointer(event.position)
	elif event is InputEventMouseButton and event.is_action_released(&"set_route_target"):
		_update_pointer(event.position)
		if _dragging:
			movement_system.order_formation(_formation)
		else:
			movement_system.order_members(_members, _world_point(_pointer))
		_cancel_order()
	elif event.is_action_pressed("ui_cancel"):
		_cancel_order()
	else:
		return
	get_viewport().set_input_as_handled()

func _update_pointer(point: Vector2) -> void:
	_pointer = point
	_dragging = _dragging or point.distance_squared_to(_origin_screen) >= DRAG_THRESHOLD * DRAG_THRESHOLD
	if _dragging:
		_update_formation()

func _update_formation() -> void:
	_formation = movement_system.line_formation(_members, _origin_world, _world_point(_pointer))

func _world_point(screen_point: Vector2) -> Vector2:
	return get_canvas_transform().affine_inverse() * screen_point

func _cancel_order() -> void:
	_members.clear()
	_formation.clear()
	_dragging = false
	set_process_input(false)

func _process(_delta: float) -> void:
	if _dragging:
		_update_formation()
	queue_redraw()

func _draw() -> void:
	var camera := get_viewport().get_camera_2d()
	var pixel := 1.0 / camera.zoom.x if camera != null else 1.0
	for unit in squad_system.get_active_members():
		var movement := unit.get_component(PathMovementComponent) as PathMovementComponent
		if movement == null or not movement.is_moving():
			continue
		var points := PackedVector2Array([to_local(unit.global_position)])
		for index in range(movement.next_point, movement.path.size()):
			points.append(to_local(movement.path[index]))
		draw_polyline(points, ROUTE_SHADOW, 3.0 * pixel, true)
		draw_polyline(points, ROUTE_COLOR, pixel, true)
	if _dragging:
		_draw_formation(pixel)

func _draw_formation(pixel: float) -> void:
	var start := to_local(_origin_world)
	var end := to_local(_world_point(_pointer))
	for target: Vector2 in _formation.values():
		var point := to_local(target)
		if start.distance_squared_to(point) > start.distance_squared_to(end):
			end = point
	var perpendicular := start.direction_to(end).orthogonal() * (5.0 * pixel)
	if perpendicular.is_zero_approx():
		perpendicular = Vector2.DOWN * 5.0 * pixel
	draw_line(start, end, ROUTE_COLOR, pixel, true)
	for target: Vector2 in _formation.values():
		var point := to_local(target)
		draw_line(point - perpendicular, point + perpendicular, ROUTE_SHADOW, 4.0 * pixel, true)
		draw_line(point - perpendicular, point + perpendicular, ROUTE_COLOR, 2.0 * pixel, true)
