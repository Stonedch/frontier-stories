extends Node

const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const Actions = preload("res://scripts/ui/action_bar.gd")
const Renderer = preload("res://scripts/systems/sprite_system.gd")
const Placement = preload("res://scripts/development/placement_controller.gd")
const Maps = preload("res://scripts/maps/map_controller.gd")

const Camera = preload("res://scripts/render/entity_camera.gd")
const Inventory = preload("res://scripts/ui/inventory_bar.gd")
const Route = preload("res://scripts/navigation/route_controller.gd")
const Movement = preload("res://scripts/components/path_movement_component.gd")
const Transform = preload("res://scripts/components/transform_component.gd")
const Appearance = preload("res://scripts/components/sprite_component.gd")
const Pathfinder = preload("res://scripts/navigation/grid_pathfinder.gd")

@export var camera: Camera
@export var inventory: Inventory
@export var route: Route
@export var ecs: ECS
@export var actions: Actions
@export var maps: Maps
@export var placement: Placement
var _renderer: Renderer
var _context: Window
var _examine: Window
var _developer: Window

const EQUIPMENT_SLOTS := {"PDA": "pda", "PassengerJumpsuit": "uniform"}
const PASSENGER_UNIFORM = preload("res://assets/sprites/items/clothing/passenger_jumpsuit/equipped.png")

var _equipment_orders: Dictionary[int, Dictionary] = {}
var _equipped_items: Dictionary[int, Dictionary] = {}
var _pathfinder := Pathfinder.new()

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
	_context.use_requested.connect(_on_use_requested)
	inventory.drop_requested.connect(_on_drop_requested)
	camera.target_entity_changed.connect(_refresh_equipment_icons)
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
		_equipment_orders.clear()
		_equipped_items.clear()
		_refresh_equipment_icons(camera.target_entity_id)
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
	_context.open_for(entity.id if entity != null else -1, screen_position, _can_equip(camera.target_entity_id, entity))
	get_viewport().set_input_as_handled()

func _on_examine_requested(entity_id: int, screen_position: Vector2) -> void:
	var entity := ecs.entities.get_entity(entity_id)
	if entity != null:
		_examine.show_entity(entity, screen_position)

func _on_entity_deleted(entity_id: int) -> void:
	_equipment_orders.erase(entity_id)
	var owned: Dictionary = _equipped_items.get(entity_id, {})
	_equipped_items.erase(entity_id)
	for equipped: Dictionary in owned.values():
		var item := ecs.entities.get_entity(equipped.item_id)
		if item != null:
			item.add_component(equipped.transform)
	for owner_id in _equipped_items:
		var slots: Dictionary = _equipped_items[owner_id]
		for slot_id in slots.keys():
			if slots[slot_id].item_id == entity_id:
				slots.erase(slot_id)
				_update_worn_uniform(owner_id, slots)
	_refresh_equipment_icons(camera.target_entity_id)
	if _context.entity_id == entity_id:
		_context.hide()
	if _examine.entity_id == entity_id:
		_examine.hide()
	if _developer.entity_id == entity_id:
		_developer.set_entity_context(-1)

func _on_developer_menu_requested(entity_id: int, screen_position: Vector2) -> void:
	if GameSettings.developer_mode and (entity_id < 0 or ecs.entities.has_entity(entity_id)):
		_developer.open_for(entity_id, screen_position)

func _can_equip(owner_id: int, item: Entity) -> bool:
	var owner := ecs.entities.get_entity(owner_id)
	var movement := owner.get_component(Movement) as Movement if owner != null else null
	if item == null or not EQUIPMENT_SLOTS.has(item.prototype_id) or not item.has_component(Transform):
		return false
	var slots: Dictionary = _equipped_items.get(owner_id, {})
	return (
		movement != null and not movement.combat_enabled and owner.has_component(Transform)
		and not slots.has(EQUIPMENT_SLOTS[item.prototype_id])
	)

func _on_use_requested(item_id: int) -> void:
	var owner_id := camera.target_entity_id
	if not _can_equip(owner_id, ecs.entities.get_entity(item_id)):
		return
	route.clear_route()
	_equipment_orders[owner_id] = {"item_id": item_id}

func _physics_process(_delta: float) -> void:
	for owner_id in _equipment_orders.keys():
		var order: Dictionary = _equipment_orders[owner_id]
		var item := ecs.entities.get_entity(order.item_id)
		if not _can_equip(owner_id, item):
			_equipment_orders.erase(owner_id)
			continue
		var owner := ecs.entities.get_entity(owner_id)
		var movement := owner.get_component(Movement) as Movement
		var origin := owner.get_component(Transform) as Transform
		var target := item.get_component(Transform) as Transform
		if not order.has("path"):
			if movement.manual_path_pending:
				_equipment_orders.erase(owner_id)
				continue
			var world := ecs.render_root
			var scale_factor := maxf(world.global_transform.x.length(), world.global_transform.y.length())
			var path := _pathfinder.find_path(maps.get_map(), world.to_global(origin.position),
				world.to_global(target.position), movement.radius * scale_factor, movement.collision_mask)
			if path.is_empty():
				GameLog.warning("Equipment", _pathfinder.last_error)
				_equipment_orders.erase(owner_id)
				continue
			for index in range(path.size()):
				path[index] = world.to_local(path[index])
			movement.follow_path(path)
			order.path = path
		if movement.path != order.path or movement.manual_path_pending:
			_equipment_orders.erase(owner_id)
		elif movement.arrived:
			_equipment_orders.erase(owner_id)
			if origin.position.is_equal_approx(target.position):
				var slots: Dictionary = _equipped_items.get_or_add(owner_id, {})
				slots[EQUIPMENT_SLOTS[item.prototype_id]] = {"item_id": item.id, "transform": target}
				item.remove_component(Transform)
				_update_worn_uniform(owner_id, slots)
				_refresh_equipment_icons(camera.target_entity_id)

func _refresh_equipment_icons(owner_id: int) -> void:
	var slots: Dictionary = _equipped_items.get(owner_id, {})
	for slot_id: String in EQUIPMENT_SLOTS.values():
		var equipped: Dictionary = slots.get(slot_id, {})
		var item := ecs.entities.get_entity(equipped.get("item_id", -1))
		var appearance := item.get_component(Appearance) as Appearance if item != null else null
		inventory.set_equipment_icon(slot_id, appearance.texture if appearance != null else null)

func _update_worn_uniform(owner_id: int, slots: Dictionary) -> void:
	var owner := ecs.entities.get_entity(owner_id)
	var appearance := owner.get_component(Appearance) as Appearance if owner != null else null
	if appearance != null:
		appearance.uniform_sheet = PASSENGER_UNIFORM if slots.has("uniform") else null

func _on_drop_requested(slot_id: String) -> void:
	var owner_id := camera.target_entity_id
	var slots: Dictionary = _equipped_items.get(owner_id, {})
	var equipped: Dictionary = slots.get(slot_id, {})
	var owner := ecs.entities.get_entity(owner_id)
	var origin := owner.get_component(Transform) as Transform if owner != null else null
	var item := ecs.entities.get_entity(equipped.get("item_id", -1))
	if origin == null or item == null:
		return
	var transform: Transform = equipped.transform
	transform.position = origin.position
	slots.erase(slot_id)
	item.add_component(transform)
	_update_worn_uniform(owner_id, slots)
	_refresh_equipment_icons(owner_id)
