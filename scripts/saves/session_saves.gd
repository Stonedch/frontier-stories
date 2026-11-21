extends Node

signal saves_changed

const Maps = preload("res://scripts/maps/map_controller.gd")
const Camera = preload("res://scripts/render/entity_camera.gd")
const Interaction = preload("res://scripts/ui/world_interaction_controller.gd")
const TileLayer = preload("res://scripts/maps/prototype_tile_layer.gd")
const Walls = preload("res://scripts/maps/wall_layer.gd")
const Transform = preload("res://scripts/components/transform_component.gd")
const Movement = preload("res://scripts/components/path_movement_component.gd")
const Equipment = preload("res://scripts/components/equipment_component.gd")
const EquipmentSlots = preload("res://scripts/prototypes/equipment_slots.gd")
const Equippable = preload("res://scripts/components/equippable_component.gd")
const ActionSource = preload("res://scripts/components/actions_component.gd")
const PdaFlashlight = preload("res://scripts/components/pda_flashlight_component.gd")
const GameClock = preload("res://scripts/time/game_clock.gd")

const DIRECTORY := "user://saves"
const SAVE_VERSION := 3
const MAX_FILE_SIZE := 64 * 1024 * 1024

@export var maps: Maps
@export var camera: Camera
@export var interaction: Interaction
@export var game_clock: GameClock

var last_error := ""

func save_game(save_name: String, file_name := "") -> bool:
	last_error = ""
	save_name = save_name.strip_edges()
	if save_name.is_empty():
		return _fail("save.name_required")
	if not file_name.is_empty() and _read_save(file_name, true).is_empty():
		return _fail("save.missing")
	var map := maps.get_map()
	if not is_instance_valid(map):
		return _fail("save.no_map")
	var metadata := {
		"version": SAVE_VERSION, "name": save_name,
		"time": Time.get_datetime_string_from_system(false, true),
		"timestamp": Time.get_unix_time_from_system(),
	}
	var state := {
		"map_transform": map.transform, "ambient": map.modulate,
		"layers": [], "entities": _capture_entities(),
		"equipment": _capture_equipment(),
		"elapsed_hours": game_clock.elapsed_hours,
		"camera": {"position": camera.global_position, "zoom": camera.zoom.x, "target": camera.target_entity_id},
	}
	_collect_layers(map, map.global_transform.affine_inverse(), state.layers)
	var directory := ProjectSettings.globalize_path(DIRECTORY)
	if DirAccess.make_dir_recursive_absolute(directory) != OK:
		return _fail("save.write_failed")
	var write_id := Crypto.new().generate_random_bytes(16).hex_encode()
	if file_name.is_empty():
		file_name = write_id + ".save"
	var temporary_name := write_id + ".tmp"
	var temporary := DIRECTORY.path_join(temporary_name)
	var file := FileAccess.open(temporary, FileAccess.WRITE)
	if file == null:
		return _fail("save.write_failed")
	file.store_var(metadata, false)
	file.store_var(state, false)
	file.flush()
	var written := file.get_error() == OK and file.get_length() <= MAX_FILE_SIZE
	file.close()
	if written and DirAccess.rename_absolute(directory.path_join(temporary_name), directory.path_join(file_name)) == OK:
		saves_changed.emit()
		return true
	DirAccess.remove_absolute(ProjectSettings.globalize_path(temporary))
	return _fail("save.write_failed")

func list_saves() -> Array[Dictionary]:
	var result: Array[Dictionary] = []
	for file_name in DirAccess.get_files_at(DIRECTORY):
		if not file_name.ends_with(".save"):
			continue
		var state := _read_save(file_name, true)
		if not state.is_empty():
			result.append({"file": file_name, "name": state.name, "time": state.time, "timestamp": state.timestamp})
	result.sort_custom(func(a: Dictionary, b: Dictionary) -> bool: return a.timestamp > b.timestamp)
	return result

func delete_save(file_name: String) -> bool:
	last_error = ""
	if _read_save(file_name, true).is_empty():
		return _fail("save.missing")
	if DirAccess.remove_absolute(ProjectSettings.globalize_path(DIRECTORY.path_join(file_name))) != OK:
		return _fail("save.delete_failed")
	saves_changed.emit()
	return true

func load_game(file_name: String) -> bool:
	last_error = ""
	var state := _read_save(file_name)
	if state.is_empty() or not state.get("entities") is Array or not state.get("equipment") is Array:
		return _fail("save.read_failed")
	var elapsed_hours = state.get("elapsed_hours", 0.0)
	if not elapsed_hours is float or not is_finite(elapsed_hours) or elapsed_hours < 0.0 or elapsed_hours >= float(1 << 52):
		return _fail("save.read_failed")
	var view = state.get("camera")
	if not view is Dictionary or not view.get("position") is Vector2 or not view.position.is_finite() \
			or not view.get("zoom") is float or not is_finite(view.zoom) or view.zoom <= 0.0 or not view.get("target") is int:
		return _fail("save.read_failed")
	var legacy_actions: bool = state.save_version == 2
	var entities := _prepare_entities(state.entities, legacy_actions)
	if entities.size() != state.entities.size():
		return _fail("save.read_failed")
	var equipment := _prepare_equipment(state.equipment, entities, legacy_actions)
	if equipment.size() != state.equipment.size():
		return _fail("save.read_failed")
	var map := _prepare_map(state)
	if map == null:
		return _fail("save.read_failed")

	# Commit only after the replacement map and every record are ready.
	var ids := maps.replace_saved_map(map, entities)
	interaction.restore_saved_equipment(equipment, ids)
	for record in entities:
		if record.flashlight:
			var owner := maps.ecs.entities.get_entity(ids[record.id])
			if ActionSource.collect(owner, maps.ecs.entities).has("pda_flashlight"):
				owner.add_component(PdaFlashlight.new())
	camera.target_entity_id = ids.get(view.target, -1)
	camera.global_position = view.position
	camera.set_zoom_level(view.zoom)
	camera.reset_smoothing()
	camera.force_update_scroll()
	game_clock.restore_elapsed_hours(elapsed_hours)
	return true

func _read_save(file_name: String, metadata_only := false) -> Dictionary:
	if file_name != file_name.get_file() or not file_name.ends_with(".save"):
		return {}
	var file := FileAccess.open(DIRECTORY.path_join(file_name), FileAccess.READ)
	if file == null or file.get_length() > MAX_FILE_SIZE:
		return {}
	var metadata = file.get_var(false)
	if not metadata is Dictionary or metadata.get("version") not in [2, SAVE_VERSION] or not metadata.get("name") is String \
			or metadata.name.strip_edges().is_empty() or not metadata.get("time") is String \
			or not metadata.get("timestamp") is float or not is_finite(metadata.timestamp):
		return {}
	if metadata_only:
		return metadata
	var state = file.get_var(false)
	if not state is Dictionary or file.get_error() != OK:
		return {}
	state.save_version = metadata.version
	return state

func _capture_entities() -> Array[Dictionary]:
	var result: Array[Dictionary] = []
	var prototypes := maps.ecs.prototypes
	var scripts: Dictionary[String, String] = {}
	for type in prototypes.get_component_types():
		scripts[prototypes.get_component_script(type).resource_path] = type
	for entity in maps.ecs.entities.get_all_entities():
		var configurations := {}
		var components := entity.components
		for path in components:
			if scripts.has(path):
				configurations[scripts[path]] = components[path].get_configuration()
		var record := {"id": entity.id, "name": entity.name, "prototype": entity.prototype_id, "components": configurations}
		if entity.has_component(PdaFlashlight):
			record.flashlight = true
		var movement := entity.get_component(Movement) as Movement
		if movement != null:
			var keep_path := not movement.manual_path_pending and not interaction.has_equipment_order(entity.id)
			record.movement = {"combat": movement.combat_enabled, "velocity": movement.velocity,
				"path": movement.path if keep_path else PackedVector2Array(),
				"next": movement.next_point if keep_path else 0, "wandering": keep_path and movement.is_wandering,
				"arrived": keep_path and movement.arrived}
		result.append(record)
	return result

func _prepare_entities(raw: Array, legacy_actions: bool) -> Array[Dictionary]:
	var prepared: Array[Dictionary] = []
	var used_ids := {}
	var prototypes := maps.ecs.prototypes
	for record in raw:
		if not record is Dictionary or not record.get("id") is int or used_ids.has(record.id) \
				or not record.get("name") is String or not record.get("prototype") is String or not record.get("components") is Dictionary:
			return []
		var components := {}
		for type in record.components:
			if not type is String or not record.components[type] is Dictionary:
				return []
			var script := prototypes.get_component_script(type)
			if script == null:
				return []
			var component: Component = script.new()
			if component.configure(record.components[type]) != OK:
				return []
			components[type] = component
		if legacy_actions:
			var prototype := prototypes.get_entity_prototype(record.prototype)
			for definition in prototype.get("components", []):
				if definition.type == "Actions":
					var source := ActionSource.new()
					if source.configure({"ids": definition.ids}) != OK:
						return []
					components["Actions"] = source
					break
		var flashlight = record.get("flashlight", false)
		if not flashlight is bool:
			return []
		if record.has("movement") and not _restore_movement(record.movement, components):
			return []
		var equippable := components.get("Equippable") as Equippable
		prepared.append({"id": record.id, "name": record.name, "prototype": record.prototype,
			"components": components.values(), "has_transform": components.has("Transform"),
			"has_movement": components.has("PathMovement"), "flashlight": flashlight,
			"equipment_slot": equippable.slot if equippable != null else ""})
		used_ids[record.id] = true
	return prepared

func _restore_movement(state: Variant, components: Dictionary) -> bool:
	var movement := components.get("PathMovement") as Movement
	var transform := components.get("Transform") as Transform
	if movement == null or not state is Dictionary or not state.get("path") is PackedVector2Array \
			or not state.get("next") is int or state.next < 0 or state.next > state.path.size() \
			or not state.get("velocity") is Vector2 or not state.velocity.is_finite() \
			or not state.get("combat") is bool or not state.get("wandering") is bool or not state.get("arrived") is bool:
		return false
	for point in state.path:
		if not point.is_finite():
			return false
	movement.combat_enabled = state.combat
	movement.velocity = state.velocity
	movement.follow_path(state.path, state.wandering)
	movement.next_point = state.next
	movement.arrived = state.arrived
	if transform != null:
		movement.expected_position = transform.position
	return true

func _capture_equipment() -> Array[Dictionary]:
	var result: Array[Dictionary] = []
	for owner in maps.ecs.entities.get_entities_with(Equipment):
		var equipment := owner.get_component(Equipment) as Equipment
		for slot_id in equipment.slots:
			var equipped: Dictionary = equipment.slots[slot_id]
			result.append({"owner": owner.id, "item": equipped.item_id, "slot": slot_id,
				"transform": equipped.transform.get_configuration()})
	return result

func _prepare_equipment(raw: Array, entities: Array[Dictionary], legacy_actions: bool) -> Array[Dictionary]:
	var result: Array[Dictionary] = []
	var by_id := {}
	for entity in entities:
		by_id[entity.id] = entity
	var items := {}
	var owner_slots := {}
	for record in raw:
		if not record is Dictionary or not record.get("owner") is int or not record.get("item") is int \
				or not record.get("slot") is String or not record.get("transform") is Dictionary:
			return []
		var flashlight = record.get("flashlight") if legacy_actions else false
		if not flashlight is bool or (flashlight and record.slot != "pda"):
			return []
		var owner: Dictionary = by_id.get(record.owner, {})
		var item: Dictionary = by_id.get(record.item, {})
		var slot_key := [record.owner, record.slot]
		if owner.is_empty() or not owner.has_transform or not owner.has_movement or item.is_empty() or item.has_transform or item.has_movement \
				or item.equipment_slot != record.slot or not EquipmentSlots.has_slot(record.slot) or items.has(record.item) or owner_slots.has(slot_key):
			return []
		var transform := Transform.new()
		if transform.configure(record.transform) != OK:
			return []
		if flashlight:
			owner.flashlight = true
		result.append({"owner": record.owner, "item": record.item, "slot": record.slot, "transform": transform})
		items[record.item] = true
		owner_slots[slot_key] = true
	return result

func _collect_layers(node: Node, to_map_space: Transform2D, layers: Array) -> void:
	if node is TileLayer:
		var cells := PackedInt32Array()
		for cell in node.get_used_cells():
			var atlas: Vector2i = node.get_cell_atlas_coords(cell)
			cells.append_array(PackedInt32Array([cell.x, cell.y, node.get_cell_source_id(cell),
				atlas.x, atlas.y, node.get_cell_alternative_tile(cell)]))
		layers.append({"walls": node is Walls, "name": str(node.name), "transform": to_map_space * node.global_transform,
			"z": node.z_index, "modulate": node.modulate, "enabled": node.enabled,
			"collision": node.collision_enabled, "cells": cells})
	for child in node.get_children():
		_collect_layers(child, to_map_space, layers)

func _prepare_map(state: Dictionary) -> Node2D:
	if not state.get("map_transform") is Transform2D or not state.map_transform.is_finite() \
			or not _is_finite_color(state.get("ambient")) or not state.get("layers") is Array:
		return null
	var map := Node2D.new()
	map.name = "SavedStation"
	map.transform = state.map_transform
	map.modulate = state.ambient
	for saved_layer in state.layers:
		var layer := _prepare_layer(saved_layer)
		if layer == null:
			map.free()
			return null
		map.add_child(layer)
	return map

func _prepare_layer(data: Variant) -> TileMapLayer:
	if not data is Dictionary or not data.get("walls") is bool or not data.get("name") is String \
			or not data.get("transform") is Transform2D or not data.transform.is_finite() \
			or not data.get("z") is int or absi(data.z) > 4096 or not data.get("enabled") is bool \
			or not data.get("collision") is bool or not _is_finite_color(data.get("modulate")) \
			or not data.get("cells") is PackedInt32Array or data.cells.size() % 6 != 0:
		return null
	var layer: TileMapLayer = Walls.new() if data.walls else TileLayer.new()
	layer.name = data.name
	layer.transform = data.transform
	layer.z_index = data.z
	layer.modulate = data.modulate
	layer.enabled = data.enabled
	layer.collision_enabled = data.collision
	layer.tile_set = maps.ecs.prototypes.tile_set
	var cells: PackedInt32Array = data.cells
	for index in range(0, cells.size(), 6):
		var source_id := cells[index + 2]
		var atlas := Vector2i(cells[index + 3], cells[index + 4])
		var alternative := cells[index + 5]
		var source := layer.tile_set.get_source(source_id) as TileSetAtlasSource if layer.tile_set.has_source(source_id) else null
		if source == null or not source.has_tile(atlas) or not source.has_alternative_tile(atlas, alternative):
			layer.free()
			return null
		layer.set_cell(Vector2i(cells[index], cells[index + 1]), source_id, atlas, alternative)
	return layer

func _is_finite_color(value: Variant) -> bool:
	return value is Color and Vector4(value.r, value.g, value.b, value.a).is_finite()

func _fail(message: String) -> bool:
	last_error = tr(message)
	return false
