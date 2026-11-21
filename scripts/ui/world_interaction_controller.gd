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
const AutoEquipment = preload("res://scripts/components/auto_equipment_component.gd")
const Equipment = preload("res://scripts/components/equipment_component.gd")
const EquipmentSlots = preload("res://scripts/prototypes/equipment_slots.gd")
const Equippable = preload("res://scripts/components/equippable_component.gd")
const ActionCatalog = preload("res://scripts/prototypes/action_catalog.gd")
const ActionSource = preload("res://scripts/components/actions_component.gd")
const PdaFlashlight = preload("res://scripts/components/pda_flashlight_component.gd")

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

const PASSENGER_UNIFORM = preload("res://assets/sprites/items/clothing/passenger_jumpsuit/equipped.png")
const AUTO_SCAN_INTERVAL := 0.5

var _equipment_orders: Dictionary[int, Dictionary] = {}
var _dropped_by: Dictionary[int, int] = {}
var _auto_scan_remaining := 0.0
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
	actions.action_requested.connect(_on_action_requested)
	_context.examine_requested.connect(_on_examine_requested)
	_context.developer_menu_requested.connect(_on_developer_menu_requested)
	GameSettings.developer_mode_changed.connect(func(enabled: bool):
		if not enabled:
			_developer.hide()
	)
	GameSettings.capture_changed.connect(func(_active: bool): _context.hide())
	ecs.entities.entity_changed.connect(_on_action_source_changed)
	ecs.entities.entity_deleting.connect(_release_equipment)
	ecs.entities.entity_deleted.connect(_on_entity_deleted)
	maps.map_unloaded.connect(func():
		_context.hide()
		_examine.hide()
		_developer.hide()
		for owner_id in _equipment_orders.keys():
			_cancel_equipment_order(owner_id)
		for owner in ecs.entities.get_entities_with(PdaFlashlight):
			owner.remove_component(PdaFlashlight)
		for owner in ecs.entities.get_entities_with(Equipment):
			_release_equipment(owner)
			_update_worn_uniform(owner, {})
			_sync_actions(owner)
		_dropped_by.clear()
		_auto_scan_remaining = 0.0
		_refresh_equipment_icons(camera.target_entity_id)
	)

	_refresh_equipment_icons(camera.target_entity_id)

func _input(event: InputEvent) -> void:
	if _context.visible and event is InputEventMouseButton and event.pressed:
		var rect := Rect2(Vector2(_context.position), Vector2(_context.size))
		if not rect.has_point(event.position):
			_context.hide()

func _unhandled_input(event: InputEvent) -> void:
	if actions.is_action_active("combat_mode") or GameSettings.is_rebinding() or event.is_echo():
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

func _release_equipment(owner: Entity) -> void:
	var equipment := owner.get_component(Equipment) as Equipment
	if equipment == null:
		return
	var equipped_items := equipment.slots.values()
	equipment.slots.clear()
	for equipped in equipped_items:
		var item := ecs.entities.get_entity(equipped.item_id)
		if item != null:
			item.add_component(equipped.transform)

func _on_entity_deleted(entity_id: int) -> void:
	_equipment_orders.erase(entity_id)
	_dropped_by.erase(entity_id)
	for item_id in _dropped_by.keys():
		if _dropped_by[item_id] == entity_id:
			_dropped_by.erase(item_id)
	for owner in ecs.entities.get_entities_with(Equipment):
		var slots := (owner.get_component(Equipment) as Equipment).slots
		for slot_id in slots.keys():
			if slots[slot_id].item_id == entity_id:
				slots.erase(slot_id)
				_sync_actions(owner)
				_update_worn_uniform(owner, slots)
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
	if movement == null or movement.combat_enabled or not owner.has_component(Transform) \
			or item == null or item.has_component(Movement) or not item.has_component(Transform):
		return false
	var equipment := owner.get_component(Equipment) as Equipment
	var equippable := item.get_component(Equippable) as Equippable
	return equippable != null and (equipment == null or not equipment.slots.has(equippable.slot))

func _get_or_add_equipment(owner: Entity) -> Equipment:
	var equipment := owner.get_component(Equipment) as Equipment
	if equipment == null:
		equipment = Equipment.new()
		owner.add_component(equipment)
	return equipment

func _on_use_requested(item_id: int) -> void:
	var owner_id := camera.target_entity_id
	if not _can_equip(owner_id, ecs.entities.get_entity(item_id)):
		return
	route.clear_route()
	for other_id in _equipment_orders.keys():
		var order := _equipment_orders[other_id]
		if other_id == owner_id or (order.get("automatic", false) and order.item_id == item_id):
			_cancel_equipment_order(other_id)
	_equipment_orders[owner_id] = {"item_id": item_id}

func _physics_process(delta: float) -> void:
	delta *= ecs.get_simulation_speed()
	if delta <= 0.0:
		return
	for owner_id in _equipment_orders.keys():
		var order: Dictionary = _equipment_orders[owner_id]
		var item := ecs.entities.get_entity(order.item_id)
		if not _can_equip(owner_id, item) or (order.get("automatic", false)
				and not ecs.entities.get_entity(owner_id).has_component(AutoEquipment)):
			_cancel_equipment_order(owner_id)
			continue
		var owner := ecs.entities.get_entity(owner_id)
		var movement := owner.get_component(Movement) as Movement
		var origin := owner.get_component(Transform) as Transform
		var target := item.get_component(Transform) as Transform
		if not order.has("path"):
			if movement.manual_path_pending:
				_equipment_orders.erase(owner_id)
				continue
			var path := _find_equipment_path(origin, target, movement)
			if path.is_empty():
				GameLog.warning("Equipment", _pathfinder.last_error)
				_equipment_orders.erase(owner_id)
				continue
			movement.follow_path(path)
			order.path = path
		if movement.path != order.path or movement.manual_path_pending:
			_equipment_orders.erase(owner_id)
		elif order.get("automatic", false) and (not target.position.is_equal_approx(movement.path[-1])
				or not Pathfinder.has_floor_at(maps.get_placement_layer(&"floors"), ecs.render_root.to_global(target.position))):
			_cancel_equipment_order(owner_id)
		elif movement.arrived:
			_equipment_orders.erase(owner_id)
			if movement.is_auto_equipping:
				movement.stop()
			if origin.position.is_equal_approx(target.position) or (movement.is_floating
					and origin.position.distance_to(target.position) <= Movement.FLOATING_ARRIVAL_DISTANCE):
				var equippable := item.get_component(Equippable) as Equippable
				var slots := _get_or_add_equipment(owner).slots
				slots[equippable.slot] = {"item_id": item.id, "transform": target}
				_dropped_by.erase(item.id)
				item.remove_component(Transform)
				_update_worn_uniform(owner, slots)
				_refresh_equipment_icons(camera.target_entity_id)

	_auto_scan_remaining -= delta
	if _auto_scan_remaining <= 0.0:
		_auto_scan_remaining = AUTO_SCAN_INTERVAL
		_scan_for_equipment()

func _cancel_equipment_order(owner_id: int) -> void:
	var owner := ecs.entities.get_entity(owner_id)
	var movement := owner.get_component(Movement) as Movement if owner != null else null
	if movement != null and movement.is_auto_equipping:
		movement.stop()
	_equipment_orders.erase(owner_id)

func _find_equipment_path(origin: Transform, target: Transform, movement: Movement) -> PackedVector2Array:
	var world := ecs.render_root
	var scale_factor := maxf(world.global_transform.x.length(), world.global_transform.y.length())
	var path := _pathfinder.find_path(maps.get_map(), world.to_global(origin.position),
		world.to_global(target.position), movement.radius * scale_factor, movement.collision_mask,
		maps.get_placement_layer(&"floors"))
	for index in range(path.size()):
		path[index] = world.to_local(path[index])
	return path

func _scan_for_equipment() -> void:
	var grid := maps.get_placement_layer(&"floors")
	if grid == null or not grid.enabled or grid.tile_set == null:
		return
	var to_grid := grid.global_transform.affine_inverse() * ecs.render_root.global_transform
	var owners := ecs.entities.get_entities_with(AutoEquipment)
	if owners.is_empty():
		return
	var items: Array[Entity] = []
	var item_cells: Dictionary[int, Vector2i] = {}
	for item in ecs.entities.get_entities_with(Equippable):
		var transform := item.get_component(Transform) as Transform
		if transform == null:
			continue
		var item_cell := grid.local_to_map(to_grid * transform.position)
		if grid.get_cell_source_id(item_cell) < 0:
			continue
		items.append(item)
		item_cells[item.id] = item_cell
	if items.is_empty():
		return
	var reserved: Dictionary[int, bool] = {}
	for order in _equipment_orders.values():
		reserved[order.item_id] = true
	for owner in owners:
		var movement := owner.get_component(Movement) as Movement
		var origin := owner.get_component(Transform) as Transform
		if movement == null or origin == null or movement.combat_enabled or movement.manual_path_pending:
			continue
		if _equipment_orders.has(owner.id) or (movement.is_moving() and not movement.is_wandering):
			continue
		var has_manual_route := owner.id == camera.target_entity_id and route.has_target
		if has_manual_route and not movement.arrived:
			continue
		var cell := grid.local_to_map(to_grid * origin.position)
		var auto := owner.get_component(AutoEquipment) as AutoEquipment
		var candidates: Array[Dictionary] = []
		for item in items:
			var offset := item_cells[item.id] - cell
			var distance := absi(offset.x) + absi(offset.y)
			if distance > auto.radius_tiles:
				if _dropped_by.get(item.id, -1) == owner.id:
					_dropped_by.erase(item.id)
				continue
			if reserved.has(item.id) or _dropped_by.get(item.id, -1) == owner.id or not _can_equip(owner.id, item):
				continue
			candidates.append({"item": item, "distance": distance})
		candidates.sort_custom(func(a: Dictionary, b: Dictionary) -> bool: return a.distance < b.distance)
		for candidate in candidates:
			var item: Entity = candidate.item
			var path := _find_equipment_path(origin, item.get_component(Transform) as Transform, movement)
			if path.is_empty():
				continue
			if has_manual_route:
				route.clear_route(false)
			movement.follow_path(path)
			movement.is_auto_equipping = true
			_equipment_orders[owner.id] = {"item_id": item.id, "path": path, "automatic": true}
			reserved[item.id] = true
			break

func _refresh_equipment_icons(owner_id: int) -> void:
	var owner := ecs.entities.get_entity(owner_id)
	var equipment := owner.get_component(Equipment) as Equipment if owner != null else null
	var slots: Dictionary = equipment.slots if equipment != null else {}
	for slot_id: String in EquipmentSlots.ids():
		var equipped: Dictionary = slots.get(slot_id, {})
		var item := ecs.entities.get_entity(equipped.get("item_id", -1))
		var appearance := item.get_component(Appearance) as Appearance if item != null else null
		inventory.set_equipment_icon(slot_id, appearance.texture if appearance != null else null)
	_sync_actions(owner)

func _on_action_source_changed(entity: Entity) -> void:
	if entity.id == camera.target_entity_id or entity.has_component(PdaFlashlight):
		_sync_actions(entity)
		return
	for owner in ecs.entities.get_entities_with(Equipment):
		var equipment := owner.get_component(Equipment) as Equipment
		for entry in equipment.slots.values():
			if entry.item_id == entity.id:
				_sync_actions(owner)
				return

func _sync_actions(owner: Entity) -> void:
	var available := ActionSource.collect(owner, ecs.entities)
	var movement := owner.get_component(Movement) as Movement if owner != null else null
	if movement == null:
		available.erase("combat_mode")
	elif not available.has("combat_mode"):
		movement.combat_enabled = false
	if owner != null and not available.has("pda_flashlight"):
		owner.remove_component(PdaFlashlight)
	if owner != null and owner.id != camera.target_entity_id:
		return
	for action_id: String in ActionCatalog.ids():
		var active := false
		match action_id:
			"combat_mode":
				active = movement != null and movement.combat_enabled
			"pda_flashlight":
				active = owner != null and owner.has_component(PdaFlashlight)
		actions.set_action_state(action_id, available.has(action_id), active)

func _on_action_requested(action_id: String) -> void:
	var owner := ecs.entities.get_entity(camera.target_entity_id)
	if not ActionSource.collect(owner, ecs.entities).has(action_id):
		return
	match action_id:
		"combat_mode":
			var movement := owner.get_component(Movement) as Movement
			if movement != null:
				movement.combat_enabled = not movement.combat_enabled
				_context.hide()
		"pda_flashlight":
			if owner.has_component(PdaFlashlight):
				owner.remove_component(PdaFlashlight)
			else:
				owner.add_component(PdaFlashlight.new())
	_sync_actions(owner)

func has_equipment_order(owner_id: int) -> bool:
	return _equipment_orders.has(owner_id)

func restore_saved_equipment(records: Array[Dictionary], ids: Dictionary[int, int]) -> void:
	for record in records:
		var owner := ecs.entities.get_entity(ids[record.owner])
		var slots := _get_or_add_equipment(owner).slots
		slots[record.slot] = {"item_id": ids[record.item], "transform": record.transform}
		_update_worn_uniform(owner, slots)
	_refresh_equipment_icons(camera.target_entity_id)

func _update_worn_uniform(owner: Entity, slots: Dictionary) -> void:
	var appearance := owner.get_component(Appearance) as Appearance
	if appearance != null:
		appearance.uniform_sheet = PASSENGER_UNIFORM if slots.has("uniform") else null

func _on_drop_requested(slot_id: String) -> void:
	var owner_id := camera.target_entity_id
	var owner := ecs.entities.get_entity(owner_id)
	var equipment := owner.get_component(Equipment) as Equipment if owner != null else null
	if equipment == null:
		return
	var slots := equipment.slots
	var equipped: Dictionary = slots.get(slot_id, {})
	var origin := owner.get_component(Transform) as Transform
	var item := ecs.entities.get_entity(equipped.get("item_id", -1))
	if origin == null or item == null:
		return
	var transform: Transform = equipped.transform
	transform.position = origin.position
	slots.erase(slot_id)
	_dropped_by[item.id] = owner_id
	item.add_component(transform)
	_update_worn_uniform(owner, slots)
	_refresh_equipment_icons(owner_id)
