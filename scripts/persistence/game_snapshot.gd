extends RefCounted

const GameClock := preload("res://scripts/time/game_clock.gd")
const Scenarios := preload("res://scripts/game/new_game_scenarios.gd")
const Catalog := preload("res://scripts/game/perks/perk_catalog.gd")
const SQUAD := preload("res://scenes/game/units/squad_unit.tscn")
const NPC := preload("res://scenes/game/units/npc/npc_unit.tscn")
const LAMP := preload("res://scenes/game/maps/floor_lamp.tscn")

# Lamp positions in saved games are relative to the original Map/Lights node.
const LAMP_SAVE_OFFSET := Vector2(451, 7)

static func capture(game: Node, speed: float) -> Dictionary:
	var map := game.get_node("Map")
	var clock := game.get_node("GameClock")
	var camera := game.get_node("Camera2D")
	var squad := game.get_node("Systems/SquadSystem")
	var characters: Array[Dictionary] = []
	var world_items: Array[Dictionary] = []
	var lamps: Array[Dictionary] = []
	for entity in game.get_node("Entities").get_children():
		if entity.is_queued_for_deletion():
			continue
		if entity is CharacterUnit:
			characters.append(_capture_unit(entity, entity is SquadUnit and squad.is_active_member(entity)))
		elif entity is WorldItem:
			world_items.append({"id": entity.item_id, "position": entity.global_position})
		elif entity is StationLight:
			lamps.append({"position": map.to_local(entity.global_position) - LAMP_SAVE_OFFSET,
				"color": entity.light.light_color, "radius": entity.light.radius,
				"intensity": entity.light.intensity, "visible": entity.visible})
	return {
		"storyteller": GameSession.storyteller, "scenario": GameSession.scenario,
		"hours": clock.elapsed_hours, "speed": speed, "resume_speed": clock.get_resume_speed(),
		"camera_position": camera.global_position, "zoom": camera.get_zoom_level(),
		"map_transform": map.transform, "ambient": map.ambient_color,
		"floor": map.floor_layer.tile_map_data, "walls": map.walls.tile_map_data,
		"lamps": lamps, "characters": characters, "world_items": world_items,
	}

static func _capture_unit(unit: CharacterUnit, active: bool) -> Dictionary:
	var movement := unit.get_component(PathMovementComponent) as PathMovementComponent
	var wandering := unit.get_component(WanderingComponent) as WanderingComponent
	var perks := {}
	for perk in Catalog.ids():
		perks[perk] = [unit.perks.get_level(perk), unit.perks.get_experience(perk)]
	return {
		"node_name": String(unit.name), "squad": unit is SquadUnit, "active": active,
		"position": unit.global_position, "rotation": unit.global_rotation,
		"first_name": unit.personal_data.first_name, "last_name": unit.personal_data.last_name,
		"nickname": unit.personal_data.nickname, "species": unit.species_data.species, "sex": unit.species_data.sex,
		"skin": unit.appearance.skin_color, "eyes": unit.appearance.eye_color,
		"height": unit.appearance.height_percent, "width": unit.appearance.width_percent,
		"voice": unit.voice.voice_id, "perks": perks, "route": movement.path,
		"next_point": movement.next_point, "velocity": movement.velocity,
		"base_speed": unit.stats.speed,
		"carry_limit_grams": unit.stats.carry_limit_grams,
		"inventory": unit.inventory.entries(), "pda_light_on": unit.inventory.pda_light_on,
		"athletics_distance": movement.athletics_distance,
		"eva_distance": movement.eva_distance,
		"wander_wait": wandering.wait_remaining if wandering != null else -1.0,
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
	if not state.get("characters") is Array or state.characters.size() > 2048:
		return false
	if not state.get("lamps") is Array or state.lamps.size() > 2048:
		return false
	var world_items: Variant = state.get("world_items", [])
	if not world_items is Array or world_items.size() > 2048:
		return false
	for item in world_items:
		if not item is Dictionary or not ItemCatalog.has_item(item.get("id")) or not _point(item.get("position")):
			return false
	for record in state.characters:
		if not _valid_character(record):
			return false
	for lamp in state.lamps:
		if not lamp is Dictionary or not _point(lamp.get("position")) or not lamp.get("color") is Color:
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
	if not _point(record.get("position")) or not _point(record.get("velocity")) or not _number(record.get("rotation"), -1.0e8, 1.0e8):
		return false
	if not record.get("route") is PackedVector2Array or not record.get("next_point") is int:
		return false
	if record.next_point < 0 or record.next_point > record.route.size() or not _number(record.get("wander_wait"), -1, 10):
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
	var entities := game.get_node("Entities") as EntityContainer
	for entity in entities.get_children():
		if entity is CharacterUnit or entity is StationLight or (entity is WorldItem and state.has("world_items")):
			entities.remove_child(entity)
			entity.queue_free()
	for record in state.lamps:
		var lamp := LAMP.instantiate() as StationLight
		lamp.position = entities.to_local(map.to_global(record.position + LAMP_SAVE_OFFSET))
		lamp.light.light_color = record.color
		lamp.light.radius = record.radius
		lamp.light.intensity = record.intensity
		lamp.visible = record.visible
		entities.add_child(lamp)
	map.queue_rebuild()

	if state.has("world_items"):
		var inventory_system := game.get_node("Systems/InventorySystem") as InventorySystem
		for item in state.world_items:
			inventory_system.spawn_item(item.id, item.position)
	var selection: Array[SquadUnit] = []
	for record in state.characters:
		var unit := _restore_unit(record, entities)
		if unit is SquadUnit and record.active:
			selection.append(unit)
	game.get_node("Systems/SquadSystem").select_members(selection)

	var clock := game.get_node("GameClock")
	clock.restore_elapsed_hours(state.hours)
	clock.set_speed(state.resume_speed)
	clock.set_speed(state.speed)
	var camera := game.get_node("Camera2D")
	camera.center_on(state.camera_position)
	camera.set_zoom_level(state.zoom)

static func _restore_unit(record: Dictionary, entities: Node) -> CharacterUnit:
	var unit := (SQUAD if record.squad else NPC).instantiate() as CharacterUnit
	if not record.node_name.is_empty() and record.node_name == record.node_name.validate_node_name():
		unit.name = record.node_name
	unit.personal_data.first_name = record.first_name
	unit.personal_data.last_name = record.last_name
	unit.personal_data.nickname = record.nickname
	unit.species_data.species = record.species
	unit.species_data.sex = record.sex
	unit.appearance.skin_color = record.skin
	unit.appearance.eye_color = record.eyes
	unit.appearance.height_percent = record.height
	unit.appearance.width_percent = record.width
	unit.voice.voice_id = record.voice
	unit.stats.speed = record.get("base_speed", unit.stats.speed)
	unit.stats.carry_limit_grams = record.get("carry_limit_grams", unit.stats.carry_limit_grams)
	unit.inventory.restore(record.get("inventory", []), record.get("pda_light_on", false))
	for perk in record.perks:
		var progress: Array = record.perks[perk]
		unit.perks.set_level(perk, progress[0])
		unit.perks.add_experience(perk, progress[1])
	var movement := unit.get_component(PathMovementComponent) as PathMovementComponent
	movement.path = record.route
	movement.next_point = record.next_point
	movement.velocity = record.velocity
	movement.athletics_distance = record.get("athletics_distance", 0.0)
	movement.eva_distance = record.get("eva_distance", 0.0)
	var wandering := unit.get_component(WanderingComponent) as WanderingComponent
	if wandering != null:
		wandering.wait_remaining = record.wander_wait
	if unit is SquadUnit:
		unit.refresh_appearance()
	entities.add_child(unit, true)
	unit.global_position = record.position
	unit.global_rotation = record.rotation
	return unit
