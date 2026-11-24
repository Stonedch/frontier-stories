class_name EntityContainer
extends Node2D

@export var simulation_floor: TileMapLayer

var _simulation_chunks: Dictionary[Vector2i, bool] = {}
var _simulated_entities: Array[Entity] = []
var _unloaded_by_chunk: Dictionary[Vector2i, Array] = {}

func refresh_simulation_chunks() -> void:
	_simulation_chunks.clear()
	_simulated_entities.clear()
	if simulation_floor == null or simulation_floor.tile_set == null:
		return
	var all_entities := get_children()
	for child in all_entities:
		if child is SquadUnit and not child.is_queued_for_deletion() and child.get_component(SquadMemberComponent) != null:
			var center := _chunk_at_world(child.global_position)
			for y in range(-MapChunks.ACTIVE_RADIUS, MapChunks.ACTIVE_RADIUS + 1):
				for x in range(-MapChunks.ACTIVE_RADIUS, MapChunks.ACTIVE_RADIUS + 1):
					_simulation_chunks[center + Vector2i(x, y)] = true
	for child in all_entities:
		if not child is Entity or child.is_queued_for_deletion():
			continue
		if child is SquadUnit or is_simulated(child):
			_simulated_entities.append(child)
			continue
		var record := WorldEntityState.capture(child)
		if record.is_empty():
			continue
		_store_record(_chunk_at_world(child.global_position), record)
		remove_child(child)
		child.queue_free()
	for chunk in _simulation_chunks:
		if not _unloaded_by_chunk.has(chunk):
			continue
		var records: Array = _unloaded_by_chunk[chunk]
		_unloaded_by_chunk.erase(chunk)
		for record in records:
			var entity := WorldEntityState.restore(record, self)
			_simulated_entities.append(entity)

func add_persisted_entity(kind: WorldEntityState.Kind, data: Dictionary) -> Entity:
	var record := {"kind": kind, "data": data}
	if simulation_floor == null or simulation_floor.tile_set == null or (
			kind == WorldEntityState.Kind.CHARACTER and data.squad):
		return WorldEntityState.restore(record, self)
	_store_record(_chunk_at_world(data.position), record)
	return null

func unloaded_entity_records() -> Array[Dictionary]:
	var result: Array[Dictionary] = []
	for records in _unloaded_by_chunk.values():
		result.append_array(records)
	return result

func clear_persisted_entities(replace_items: bool) -> void:
	for child in get_children():
		if child is CharacterUnit or child is StationLight or (replace_items and child is WorldItem):
			remove_child(child)
			child.queue_free()
	if replace_items:
		_unloaded_by_chunk.clear()
	else:
		for chunk in _unloaded_by_chunk.keys():
			var items: Array = _unloaded_by_chunk[chunk].filter(
				func(record: Dictionary) -> bool: return record.kind == WorldEntityState.Kind.ITEM)
			if items.is_empty():
				_unloaded_by_chunk.erase(chunk)
			else:
				_unloaded_by_chunk[chunk] = items

func _store_record(chunk: Vector2i, record: Dictionary) -> void:
	if not _unloaded_by_chunk.has(chunk):
		_unloaded_by_chunk[chunk] = []
	_unloaded_by_chunk[chunk].append(record)

func is_simulated(entity: Entity) -> bool:
	return simulation_floor == null or simulation_floor.tile_set == null or (
		_simulation_chunks.has(_chunk_at_world(entity.global_position)))

func _chunk_at_world(point: Vector2) -> Vector2i:
	return MapChunks.chunk_at(simulation_floor.local_to_map(simulation_floor.to_local(point)))

func get_simulated_entities_with(component_script: Script) -> Array[Entity]:
	if simulation_floor == null or simulation_floor.tile_set == null:
		return get_entities_with(component_script)
	var result: Array[Entity] = []
	for entity in _simulated_entities:
		if is_instance_valid(entity) and entity.get_parent() == self and not entity.is_queued_for_deletion() and (
				entity.get_component(component_script) != null and is_simulated(entity)):
			result.append(entity)
	return result

func get_entities_with(component_script: Script) -> Array[Entity]:
	var result: Array[Entity] = []
	for child in get_children():
		if child is Entity and not child.is_queued_for_deletion() and child.get_component(component_script) != null:
			result.append(child)
	return result
