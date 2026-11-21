class_name EntityManager
extends RefCounted

signal entity_changed(entity: Entity)
signal entity_deleting(entity: Entity)
signal entity_deleted(id: int)

var _next_id: int = 0
var _entities: Dictionary[int, Entity] = {}
var _indices: Dictionary = {}
var _queries: Dictionary = {}

func create_entity(entity_name: String = "Entity") -> Entity:
	var entity := Entity.new(_next_id, entity_name)
	_entities[_next_id] = entity
	_next_id += 1
	entity.component_changed.connect(_on_component_changed.bind(entity))
	GameLog.info("EntityManager", "Created entity #%d (%s)" % [entity.id, entity.name])
	return entity

func delete_entity(id: int) -> void:
	var entity := get_entity(id)
	if entity == null:
		GameLog.warning("EntityManager", "Cannot delete missing entity #%d" % id)
		return
	entity_deleting.emit(entity)
	entity.component_changed.disconnect(_on_component_changed.bind(entity))
	for key in entity.components:
		_indices[key].erase(id)
		_queries.erase(key)
	_entities.erase(id)
	entity_deleted.emit(id)
	GameLog.info("EntityManager", "Deleted entity #%d (%s)" % [id, entity.name])

func _on_component_changed(key: String, entity: Entity) -> void:
	if not _indices.has(key):
		_indices[key] = {}
	if entity.components.has(key):
		_indices[key][entity.id] = entity
	else:
		_indices[key].erase(entity.id)
	_queries.erase(key)
	entity_changed.emit(entity)

func get_entity(id: int) -> Entity:
	return _entities.get(id)

func has_entity(id: int) -> bool:
	return _entities.has(id)

func get_all_entities() -> Array[Entity]:
	var result: Array[Entity] = []
	result.assign(_entities.values())
	return result

func get_entities_with(component_script: Script) -> Array[Entity]:
	var key := component_script.resource_path
	if not _queries.has(key):
		var result: Array[Entity] = []
		if _indices.has(key):
			result.assign(_indices[key].values())
		result.make_read_only()
		_queries[key] = result
	return _queries[key]

func get_entity_size() -> int:
	return _entities.size()
