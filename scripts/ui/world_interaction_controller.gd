extends Node

const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const Actions = preload("res://scripts/ui/action_bar.gd")
const Renderer = preload("res://scripts/systems/sprite_system.gd")
const Placement = preload("res://scripts/development/placement_controller.gd")
const Maps = preload("res://scripts/maps/map_controller.gd")

@export var ecs: ECS
@export var actions: Actions
@export var maps: Maps
@export var placement: Placement
var _renderer: Renderer
var _context: Window
var _examine: Window
var _developer: Window

func _ready() -> void:
	for system in ecs.systems:
		if system is Renderer:
			_renderer = system
	_context = preload("res://scripts/ui/entity_context_window.gd").new()
	_context.visible = false
	add_child(_context)
	_examine = preload("res://scripts/ui/examine_window.gd").new()
	_examine.visible = false
	add_child(_examine)
	_developer = preload("res://scripts/ui/developer_window.gd").new()
	_developer.ecs = ecs
	_developer.prototypes = ecs.prototypes
	_developer.visible = false
	add_child(_developer)
	_developer.placement_requested.connect(placement.begin_placement)
	_developer.removal_requested.connect(placement.begin_removal)
	_context.examine_requested.connect(_on_examine_requested)
	_context.developer_menu_requested.connect(_on_developer_menu_requested)
	GameSettings.developer_mode_changed.connect(func(enabled: bool):
		if not enabled:
			_developer.hide()
	)
	actions.combat_mode_changed.connect(func(_enabled: bool): _context.hide())
	GameSettings.capture_changed.connect(func(_active: bool): _context.hide())
	ecs.entities.entity_deleted.connect(_on_entity_deleted)
	maps.map_unloaded.connect(func():
		_context.hide()
		_examine.hide()
		_developer.hide()
	)

func _input(event: InputEvent) -> void:
	if _context.visible and event is InputEventMouseButton and event.pressed:
		var rect := Rect2(Vector2(_context.position), Vector2(_context.size))
		if not rect.has_point(event.position):
			_context.hide()

func _unhandled_input(event: InputEvent) -> void:
	if actions.combat_enabled or GameSettings.is_rebinding() or event.is_echo():
		return
	if not event.is_action_pressed("set_route_target"):
		return
	var screen_position: Vector2 = event.position if event is InputEventMouse else get_viewport().get_mouse_position()
	var world_position := get_viewport().get_canvas_transform().affine_inverse() * screen_position
	var entity := _renderer.pick_entity(world_position) if _renderer != null else null
	_context.open_for(entity.id if entity != null else -1, screen_position)
	get_viewport().set_input_as_handled()

func _on_examine_requested(entity_id: int, screen_position: Vector2) -> void:
	var entity := ecs.entities.get_entity(entity_id)
	if entity != null:
		_examine.show_entity(entity, screen_position)

func _on_entity_deleted(entity_id: int) -> void:
	if _context.entity_id == entity_id:
		_context.hide()
	if _examine.entity_id == entity_id:
		_examine.hide()
	if _developer.entity_id == entity_id:
		_developer.set_entity_context(-1)

func _on_developer_menu_requested(entity_id: int, screen_position: Vector2) -> void:
	if GameSettings.developer_mode and (entity_id < 0 or ecs.entities.has_entity(entity_id)):
		_developer.open_for(entity_id, screen_position)
