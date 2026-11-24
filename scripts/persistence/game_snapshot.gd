extends RefCounted

const GameClock := preload("res://scripts/time/game_clock.gd")
const Scenarios := preload("res://scripts/game/new_game_scenarios.gd")
const Catalog := preload("res://scripts/game/perks/perk_catalog.gd")
# Lamp positions in saved games are relative to the original Map/Lights node.
const LAMP_SAVE_OFFSET := Vector2(451, 7)
const MAX_WORLD_ITEMS := 65_536

static func capture(game: Node, speed: float) -> Dictionary:
	var map := game.get_node("Map")
	var clock := game.get_node("GameClock")
	var camera := game.get_node("Camera2D")
	var squad := game.get_node("Systems/SquadSystem")
	var characters: Array[Dictionary] = []
	var world_items: Array[Dictionary] = []
	var lamps: Array[Dictionary] = []
	var entities := game.get_node("Entities") as EntityContainer
	var records := entities.unloaded_entity_records()
	for entity in entities.get_children():
		if entity is Entity and not entity.is_queued_for_deletion():
			var selected: bool = entity is SquadUnit and squad.is_active_member(entity)
			var entry := WorldEntityState.capture(entity, selected)
			if not entry.is_empty():
				records.append(entry)
	for entry in records:
		match entry.kind:
			WorldEntityState.Kind.CHARACTER:
				characters.append(entry.data)
			WorldEntityState.Kind.ITEM:
				world_items.append(entry.data)
			WorldEntityState.Kind.LAMP:
				var lamp: Dictionary = entry.data.duplicate()
				lamp.position = map.to_local(lamp.position) - LAMP_SAVE_OFFSET
				lamps.append(lamp)
	return {
		"storyteller": GameSession.storyteller, "scenario": GameSession.scenario,
		"hours": clock.elapsed_hours, "speed": speed, "resume_speed": clock.get_resume_speed(),
		"camera_position": camera.global_position, "zoom": camera.get_zoom_level(),
		"map_transform": map.transform, "ambient": map.ambient_color,
		"floor": map.floor_layer.tile_map_data, "walls": map.walls.tile_map_data,
		"shuttle_anchors": map.floor_layer.shuttle_anchors.duplicate(),
		"lamps": lamps, "characters": characters, "world_items": world_items,
	}

static func is_valid(state: Variant) -> bool:
	if not state is Dictionary or not state.get("storyteller") is StringName or not state.get("scenario") is StringName:
		return false
	if state.scenario != &"" and not Scenarios.SQUAD_SIZES.has(state.scenario):
		return false
	if not _number(state.get("hours"), 0.0, 1.0e12) or state.get("speed") not in GameClock.SPEEDS:
		return false
	if state.get("resume_speed") not in GameClock.SPEEDS or state.resume_speed <= 0.0:
		return false
	if not _point(state.get("camera_position")) or not _number(state.get("zoom"), 0.1, 8.0):
		return false
	var transform: Variant = state.get("map_transform")
	if not transform is Transform2D or not transform.is_finite() or is_zero_approx(transform.determinant()):
		return false
	if not state.get("ambient") is Color or not _tile_data(state.get("floor")) or not _tile_data(state.get("walls")):
		return false
	var shuttle_anchors: Variant = state.get("shuttle_anchors", [])
	if not shuttle_anchors is Array or shuttle_anchors.size() > 256:
		return false
	for anchor in shuttle_anchors:
		if not anchor is Vector2i:
			return false
	if not state.get("characters") is Array or state.characters.size() > 2048:
		return false
	if not state.get("lamps") is Array or state.lamps.size() > 2048:
		return false
	var world_items: Variant = state.get("world_items", [])
	if not world_items is Array or world_items.size() > MAX_WORLD_ITEMS:
		return false
	for item in world_items:
		if not item is Dictionary or not ItemCatalog.has_item(item.get("id")) or not _valid_entity_pose(item):
			return false
	for record in state.characters:
		if not _valid_character(record):
			return false
	for lamp in state.lamps:
		if not lamp is Dictionary or not _valid_entity_pose(lamp) or not lamp.get("color") is Color:
			return false
		if not lamp.get("radius") is int or not _number(lamp.radius, 1, 32):
			return false
		if not _number(lamp.get("intensity"), 0.0, 2.0) or not lamp.get("visible") is bool:
			return false
	return true

static func _valid_character(record: Variant) -> bool:
	if not record is Dictionary or not record.get("squad") is bool or not record.get("active") is bool:
		return false
	for key in ["node_name", "first_name", "last_name", "nickname"]:
		if not record.get(key) is String or record[key].length() > 256:
			return false
	if record.get("species") not in SpeciesComponent.SPECIES or record.get("sex") not in SpeciesComponent.SEXES:
		return false
	if not record.get("skin") is Color or not record.get("eyes") is Color or not record.get("voice") is int:
		return false
	if not _number(record.get("height"), 75.0, 125.0) or not _number(record.get("width"), 75.0, 125.0):
		return false
	if not _valid_entity_pose(record) or not record.has("rotation") or not _point(record.get("velocity")):
		return false
	var facing: Variant = record.get("facing", CharacterUnit.Facing.SOUTH)
	if not facing is int or facing < CharacterUnit.Facing.SOUTH or facing > CharacterUnit.Facing.WEST:
		return false
	var speech: Variant = record.get("speech", [])
	if not speech is Array or (not speech.is_empty() and (speech.size() != 3 or
			not _number(speech[0], -1.0, 60.0) or not speech[1] is int or not speech[2] is bool)):
		return false
	if not record.get("route") is PackedVector2Array or not record.get("next_point") is int:
		return false
	if record.next_point < 0 or record.next_point > record.route.size() or not _number(record.get("wander_wait"), -1, 10):
		return false
	var collision_mask: Variant = record.get("collision_mask", 1)
	if not collision_mask is int or collision_mask < 0 or collision_mask > 0xffffffff or (
			not _number(record.get("movement_radius", 6.0), 0.1, 16.0)):
		return false
	if not _number(record.get("athletics_distance", 0.0), 0.0, 1.0e12):
		return false
	if not _number(record.get("base_speed", UnitStatsComponent.DEFAULT_SPEED),
			UnitStatsComponent.MIN_SPEED, UnitStatsComponent.MAX_SPEED):
		return false
	if not InventoryComponent.is_valid(record.get("inventory", [])) or not record.get("pda_light_on", false) is bool:
		return false
	var carry_limit: Variant = record.get("carry_limit_grams", UnitStatsComponent.DEFAULT_CARRY_LIMIT_GRAMS)
	if not carry_limit is int or carry_limit < 0 or carry_limit > UnitStatsComponent.MAX_CARRY_LIMIT_GRAMS:
		return false
	if not _number(record.get("eva_distance", 0.0), 0.0, 1.0e12):
		return false
	for point in record.route:
		if not _point(point):
			return false
	if not record.get("perks") is Dictionary:
		return false
	for perk in record.perks:
		var progress: Variant = record.perks[perk]
		if not (perk is StringName or perk is String) or not Catalog.has_perk(perk) or not progress is Array or progress.size() != 2:
			return false
		if not progress[0] is int or progress[0] < 0 or not progress[1] is int or progress[1] < 0:
			return false
	return true

static func _valid_entity_pose(record: Dictionary) -> bool:
	var node_name: Variant = record.get("node_name", "")
	return node_name is String and node_name.length() <= 256 and _point(record.get("position")) and (
		_point(record.get("scale", Vector2.ONE)) and _number(record.get("rotation", 0.0), -1.0e8, 1.0e8))

static func _number(value: Variant, low: float, high: float) -> bool:
	return (value is float or value is int) and is_finite(value) and value >= low and value <= high

static func _point(value: Variant) -> bool:
	return value is Vector2 and value.is_finite()

static func _tile_data(value: Variant) -> bool:
	return value is PackedByteArray and (value.is_empty() or (value.size() >= 2 and (value.size() - 2) % 12 == 0))

static func restore(game: Node, state: Dictionary) -> void:
	GameSession.storyteller = state.storyteller
	GameSession.scenario = state.scenario
	var map := game.get_node("Map")
	map.transform = state.map_transform
	map.ambient_color = state.ambient
	map.floor_layer.tile_map_data = state.floor
	map.walls.tile_map_data = state.walls
	map.floor_layer.shuttle_anchors.assign(state.get("shuttle_anchors", []))
	var entities := game.get_node("Entities") as EntityContainer
	entities.clear_persisted_entities(state.has("world_items"))
	for record in state.lamps:
		var lamp: Dictionary = record.duplicate()
		lamp.position = map.to_global(lamp.position + LAMP_SAVE_OFFSET)
		entities.add_persisted_entity(WorldEntityState.Kind.LAMP, lamp)
	map.queue_rebuild()

	for item in state.get("world_items", []):
		entities.add_persisted_entity(WorldEntityState.Kind.ITEM, item)
	var selection: Array[SquadUnit] = []
	for record in state.characters:
		var unit := entities.add_persisted_entity(WorldEntityState.Kind.CHARACTER, record)
		if unit is SquadUnit and record.active:
			selection.append(unit)
	entities.refresh_simulation_chunks()
	game.get_node("Systems/SquadSystem").select_members(selection)

	var clock := game.get_node("GameClock")
	clock.restore_elapsed_hours(state.hours)
	clock.set_speed(state.resume_speed)
	clock.set_speed(state.speed)
	var camera := game.get_node("Camera2D")
	camera.center_on(state.camera_position)
	camera.set_zoom_level(state.zoom)
