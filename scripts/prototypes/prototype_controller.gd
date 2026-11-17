class_name PrototypeController
extends Node

const TilePrototypes = preload("res://scripts/prototypes/tile_prototype_manager.gd")

@export_dir var prototypes_directory: String = "res://resources/prototypes/entities"
@export_file("*.json") var components_file: String = "res://resources/components.json"
@export_dir var tile_prototypes_directory: String = TilePrototypes.DEFAULT_DIRECTORY

var _manager: PrototypeManager = PrototypeManager.new()
var _tile_manager = TilePrototypes.new()
var tile_set: TileSet:
	get:
		return _tile_set
var _tile_set: TileSet
var initialized: bool = false
var last_error: String:
	get:
		return _manager.last_error if not _manager.last_error.is_empty() else _tile_manager.last_error

func _ready() -> void:
	if _manager.load_components(components_file) != OK:
		return
	if _manager.load_directory(prototypes_directory) != OK:
		return
	if _tile_manager.load_directory(tile_prototypes_directory) != OK:
		GameLog.error("PrototypeController", _tile_manager.last_error)
		return
	_tile_set = _tile_manager.create_tileset()
	initialized = _tile_set != null
	if initialized:
		GameLog.info("PrototypeController", "Entity and tile prototypes initialized")

func get_component_types() -> PackedStringArray:
	return _manager.get_component_types()

func get_component_script(type: String) -> Script:
	return _manager.get_component_script(type)

func get_entity_prototype(id: String) -> Dictionary:
	return _manager.get_prototype(id)

func get_entity_prototypes() -> Array[Dictionary]:
	return _manager.get_all_prototypes()

func get_tile_prototypes(category: String = "") -> Array[Dictionary]:
	return _tile_manager.get_all_prototypes(category)

func get_tile_prototype(id: String) -> Dictionary:
	return _tile_manager.get_prototype(id)

func get_tile_name(id: String) -> String:
	return _tile_manager.get_display_name(id)

func get_tile_description(id: String) -> String:
	return _tile_manager.get_description(id)

func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED:
		TilePrototypes.update_translations(_tile_set)

func spawn(prototype_id: String, entities: EntityManager) -> Entity:
	if not initialized:
		GameLog.error("PrototypeController", "Cannot spawn: prototypes are not initialized")
		return null
	return _manager.spawn(prototype_id, entities)
