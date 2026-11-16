class_name PrototypeController
extends Node

@export_dir var prototypes_directory: String = "res://resources/prototypes/entities"
@export_file("*.json") var components_file: String = "res://resources/components.json"

var _manager: PrototypeManager = PrototypeManager.new()
var initialized: bool = false
var last_error: String:
	get:
		return _manager.last_error

func _ready() -> void:
	if _manager.load_components(components_file) != OK:
		return
	initialized = _manager.load_directory(prototypes_directory) == OK

func spawn(prototype_id: String, entities: EntityManager) -> Entity:
	if not initialized:
		push_error("PrototypeController is not initialized")
		return null
	return _manager.spawn(prototype_id, entities)
