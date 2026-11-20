class_name MapController
extends Node

const SquadMember = preload("res://scripts/components/squad_member_component.gd")
const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const Marker = preload("res://scripts/maps/entity_marker.gd")
const Transform = preload("res://scripts/components/transform_component.gd")
const Walls = preload("res://scripts/maps/wall_layer.gd")
const Patterns = preload("res://scripts/maps/wall_patterns.gd")
const TileLayer = preload("res://scripts/maps/prototype_tile_layer.gd")
const BreachLighting = preload("res://scripts/maps/breach_lighting.gd")
const ShuttleGrid = preload("res://scripts/maps/shuttle_grid.gd")

signal map_loaded(map: Node2D)
signal map_unloaded

@export var ecs: ECS
@export var map_scene: PackedScene

var last_error: String = ""
var _map: Node2D
var _breach_lighting: BreachLighting
var _spawned_ids: Array[int] = []
var _shuttles := ShuttleGrid.new()

func _ready() -> void:
	if ecs == null or ecs.prototypes == null:
		_fail("MapController requires ECSController with PrototypeController")
		return
	if not ecs.is_node_ready():
		await ecs.ready
	if not ecs.prototypes.is_node_ready():
		await ecs.prototypes.ready
	if map_scene != null:
		load_map(map_scene)

func load_map(scene: PackedScene) -> Error:
	if ecs == null or ecs.render_root == null or ecs.prototypes == null or not ecs.prototypes.initialized:
		return _fail("MapController requires initialized ECS, prototypes and render_root")
	if scene == null:
		return _fail("Map scene is missing")
	var instance := scene.instantiate()
	if not instance is Node2D:
		instance.free()
		return _fail("Map scene root must extend Node2D")
	var candidate: Node2D = instance
	_configure_tile_layers(candidate)
	ecs.render_root.add_child(candidate)
	var markers: Array[Node] = []
	_collect_markers(candidate, markers)
	var created: Array[int] = []
	for marker: Marker in markers:
		var marker_name := marker.name
		var prototype_id := marker.prototype_id
		var relative := ecs.render_root.global_transform.affine_inverse() * marker.global_transform
		if not relative.get_scale().is_equal_approx(Vector2.ONE):
			_rollback(candidate, created)
			return _fail("Marker '%s': scaled or skewed entity transforms are not supported" % marker_name)
		if not is_zero_approx(relative.x.dot(relative.y)):
			_rollback(candidate, created)
			return _fail("Marker '%s': skewed entity transforms are not supported" % marker_name)
		var entity := ecs.spawn(prototype_id)
		if entity == null:
			_rollback(candidate, created)
			return _fail("Marker '%s': cannot spawn '%s'" % [marker_name, prototype_id])
		created.append(entity.id)
		if marker.squad_member:
			entity.add_component(SquadMember.new())
		var transform := entity.get_component(Transform) as Transform
		if transform == null:
			_rollback(candidate, created)
			return _fail("Marker '%s': prototype requires a Transform component" % marker_name)
		transform.position = relative.origin
		transform.rotation = relative.get_rotation()
	# A failed replacement leaves the previous map intact.
	unload_map()
	_activate_map(candidate, created)
	GameLog.info("MapController", "Loaded %s: %d entities" % [scene.resource_path, created.size()])
	return OK

func _activate_map(candidate: Node2D, created: Array[int]) -> void:
	_map = candidate
	_spawned_ids = created
	_breach_lighting = BreachLighting.new(_map.modulate, ecs.entities, ecs.render_root)
	_map.add_child(_breach_lighting)
	_refresh_map_layers()
	_shuttles.rebuild(_map, _shuttle_reference())
	ecs.set_sprite_ambient_color(_map.modulate, _breach_lighting.color_at)
	last_error = ""
	map_loaded.emit(_map)

func replace_saved_map(candidate: Node2D, records: Array[Dictionary]) -> Dictionary[int, int]:
	unload_map()
	for entity in ecs.entities.get_all_entities():
		ecs.entities.delete_entity(entity.id)
	ecs.render_root.add_child(candidate)
	var created: Array[int] = []
	var ids: Dictionary[int, int] = {}
	for record in records:
		var entity := ecs.entities.create_entity(record.name)
		entity.prototype_id = record.prototype
		for component: Component in record.components:
			entity.add_component(component)
		created.append(entity.id)
		ids[record.id] = entity.id
	_activate_map(candidate, created)
	return ids

func unload_map() -> void:
	var had_map := is_instance_valid(_map) or not _spawned_ids.is_empty()
	if is_instance_valid(ecs):
		for id in _spawned_ids:
			ecs.entities.delete_entity(id)
		if had_map:
			ecs.set_sprite_ambient_color(Color.WHITE)
			ecs.set_station_floor(null)
	_spawned_ids.clear()
	if is_instance_valid(_map):
		_map.free()
	_map = null
	_breach_lighting = null
	_shuttles.clear()
	if had_map:
		map_unloaded.emit()
		GameLog.info("MapController", "Map unloaded")

func get_map() -> Node2D:
	return _map

# IDs describe the current map topology and can change after demolition.
func get_shuttle_id_at(global_point: Vector2) -> int:
	var reference := _shuttle_reference()
	if reference == null or not global_point.is_finite():
		return ShuttleGrid.EMPTY
	return _shuttles.get_shuttle_id(reference.local_to_map(reference.to_local(global_point)))

func spawn_entity_at(prototype_id: String, global_point: Vector2) -> Entity:
	if not is_instance_valid(_map) or not global_point.is_finite():
		return null
	var entity := ecs.spawn(prototype_id)
	if entity == null:
		return null
	var transform := entity.get_component(Transform) as Transform
	if transform == null:
		ecs.entities.delete_entity(entity.id)
		_fail("Spawned entities require a Transform component")
		return null
	# Developer spawns are not recruited into the squad automatically.
	if entity.has_component(SquadMember):
		entity.remove_component(SquadMember)
	transform.position = ecs.render_root.to_local(global_point)
	_spawned_ids.append(entity.id)
	return entity

func get_placement_layer(category: StringName, create: bool = false) -> TileMapLayer:
	if not is_instance_valid(_map) or category not in [&"floors", &"walls"]:
		return null
	var layer := _find_placement_layer(_map, category == &"walls")
	if layer != null or not create:
		return layer
	var reference := _find_placement_layer(_map, category != &"walls")
	layer = Walls.new() if category == &"walls" else TileLayer.new()
	layer.name = "Walls" if category == &"walls" else "Floor"
	layer.tile_set = ecs.prototypes.tile_set
	layer.z_index = -1 if category == &"walls" else -2
	if reference != null:
		layer.transform = _map.global_transform.affine_inverse() * reference.global_transform
	_map.add_child(layer)
	_refresh_map_layers()
	return layer

func _refresh_map_layers() -> void:
	var floor_layer := get_placement_layer(&"floors")
	ecs.set_station_floor(floor_layer)
	if is_instance_valid(_breach_lighting):
		_breach_lighting.set_layers(floor_layer, get_placement_layer(&"walls"))

func place_tile(prototype_id: String, category: StringName, global_point: Vector2) -> bool:
	last_error = ""
	if not global_point.is_finite():
		return false
	var data: Dictionary = {}
	for candidate in ecs.prototypes.get_tile_prototypes(category):
		if candidate.id == prototype_id:
			data = candidate
			break
	if data.is_empty():
		return false
	var layer := get_placement_layer(category)
	var reference := _shuttle_reference()
	var preview_layer := layer if layer != null else reference
	var shuttle_id := ShuttleGrid.EMPTY
	if preview_layer != null:
		var preview_cell := preview_layer.local_to_map(preview_layer.to_local(global_point))
		var center := preview_layer.to_global(preview_layer.map_to_local(preview_cell))
		shuttle_id = _shuttles.get_placement_shuttle(reference.local_to_map(reference.to_local(center)))
		if shuttle_id == ShuttleGrid.JOIN_BLOCKED:
			_fail(tr("construction.shuttle_join_blocked"))
			return false
	if layer == null:
		layer = get_placement_layer(category, true)
	if layer == null or not layer.tile_set.has_source(data.source_id):
		return false
	var cell := layer.local_to_map(layer.to_local(global_point))
	var atlas := Patterns.atlas_coords(Patterns.mask_at(layer, cell, data.source_id)) if data.has("autotile") else Vector2i.ZERO
	layer.set_cell(cell, data.source_id, atlas)
	reference = _shuttle_reference()
	var center := layer.to_global(layer.map_to_local(cell))
	_shuttles.add_cell(reference.local_to_map(reference.to_local(center)), shuttle_id)
	if layer is Walls:
		layer.update_connections()
	layer.changed.emit()
	if is_instance_valid(_breach_lighting):
		_breach_lighting.queue_rebuild()
	GameLog.info("MapController", "Placed %s at %s" % [prototype_id, cell])
	return true

func remove_entity(entity_id: int) -> bool:
	if not ecs.entities.has_entity(entity_id):
		return false
	ecs.entities.delete_entity(entity_id)
	_spawned_ids.erase(entity_id)
	return true

func erase_tile(category: StringName, global_point: Vector2) -> bool:
	if not global_point.is_finite():
		return false
	var layer := get_placement_layer(category)
	if layer == null:
		return false
	var cell := layer.local_to_map(layer.to_local(global_point))
	if layer.get_cell_source_id(cell) < 0:
		return false
	layer.erase_cell(cell)
	_shuttles.rebuild(_map, _shuttle_reference())
	if layer is Walls:
		layer.update_connections()
	# Godot may omit changed for erase_cell; notify navigation explicitly.
	layer.changed.emit()
	GameLog.info("MapController", "Removed %s tile at %s" % [category, cell])
	return true

func _shuttle_reference() -> TileMapLayer:
	var floor_layer := get_placement_layer(&"floors")
	return floor_layer if floor_layer != null else get_placement_layer(&"walls")

func _find_placement_layer(node: Node, walls: bool) -> TileMapLayer:
	if node is TileLayer and (node is Walls) == walls and node.enabled and node.tile_set != null:
		return node
	for child in node.get_children():
		var found := _find_placement_layer(child, walls)
		if found != null:
			return found
	return null

func _collect_markers(node: Node, result: Array[Node]) -> void:
	if node is Marker:
		result.append(node)
	for child in node.get_children():
		_collect_markers(child, result)

func _configure_tile_layers(node: Node) -> void:
	if node is TileLayer:
		node.tile_set = ecs.prototypes.tile_set
	for child in node.get_children():
		_configure_tile_layers(child)

func _rollback(candidate: Node2D, ids: Array[int]) -> void:
	for id in ids:
		ecs.entities.delete_entity(id)
	candidate.free()

func _exit_tree() -> void:
	unload_map()

func _fail(message: String) -> Error:
	last_error = message
	GameLog.error("MapController", message)
	return ERR_INVALID_DATA
