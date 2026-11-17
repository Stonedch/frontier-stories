class_name MapController
extends Node

const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const Marker = preload("res://scripts/maps/entity_marker.gd")
const Transform = preload("res://scripts/components/transform_component.gd")
const TileLayer = preload("res://scripts/maps/prototype_tile_layer.gd")

signal map_loaded(map: Node2D)
signal map_unloaded

@export var ecs: ECS
@export var map_scene: PackedScene

var last_error: String = ""
var _map: Node2D
var _spawned_ids: Array[int] = []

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
		var transform := entity.get_component(Transform) as Transform
		if transform == null:
			_rollback(candidate, created)
			return _fail("Marker '%s': prototype requires a Transform component" % marker_name)
		transform.position = relative.origin
		transform.rotation = relative.get_rotation()
	# A failed replacement leaves the previous map intact.
	unload_map()
	_map = candidate
	_spawned_ids = created
	last_error = ""
	map_loaded.emit(_map)
	GameLog.info("MapController", "Loaded %s: %d entities" % [scene.resource_path, created.size()])
	return OK

func unload_map() -> void:
	var had_map := is_instance_valid(_map) or not _spawned_ids.is_empty()
	if is_instance_valid(ecs):
		for id in _spawned_ids:
			ecs.entities.delete_entity(id)
	_spawned_ids.clear()
	if is_instance_valid(_map):
		_map.free()
	_map = null
	if had_map:
		map_unloaded.emit()
		GameLog.info("MapController", "Map unloaded")

func get_map() -> Node2D:
	return _map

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
