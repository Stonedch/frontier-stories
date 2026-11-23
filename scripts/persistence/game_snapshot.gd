extends RefCounted

const GameClock := preload("res://scripts/time/game_clock.gd")
const Scenarios := preload("res://scripts/game/new_game_scenarios.gd")
const Catalog := preload("res://scripts/game/perks/perk_catalog.gd")
const SQUAD := preload("res://scenes/game/units/squad_unit.tscn")
const NPC := preload("res://scenes/game/units/npc/npc_unit.tscn")
const LAMP := preload("res://scenes/game/maps/floor_lamp.tscn")

static func capture(game: Node, speed: float) -> Dictionary:
	var map := game.get_node("Map")
	var clock := game.get_node("GameClock")
	var camera := game.get_node("Camera2D")
	var squad := game.get_node("Systems/SquadSystem")
	var characters: Array[Dictionary] = []
	for unit in game.get_node("Entities").get_children():
		if unit is CharacterUnit and not unit.is_queued_for_deletion():
			characters.append(_capture_unit(unit, unit is SquadUnit and squad.is_active_member(unit)))
	var lamps: Array[Dictionary] = []
	for lamp in map.lights.get_children():
		if lamp is StationLight and not lamp.is_queued_for_deletion():
			lamps.append({"position": lamp.position, "color": lamp.light_color, "radius": lamp.radius,
				"intensity": lamp.intensity, "visible": lamp.visible})
	return {
		"storyteller": GameSession.storyteller, "scenario": GameSession.scenario,
		"hours": clock.elapsed_hours, "speed": speed, "resume_speed": clock.get_resume_speed(),
		"camera_position": camera.global_position, "zoom": camera.zoom.x,
		"map_transform": map.transform, "ambient": map.ambient_color,
		"floor": map.floor_layer.tile_map_data, "walls": map.walls.tile_map_data,
		"lamps": lamps, "characters": characters,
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
	for lamp in map.lights.get_children():
		map.lights.remove_child(lamp)
		lamp.queue_free()
	for record in state.lamps:
		var lamp := LAMP.instantiate() as StationLight
		lamp.position = record.position
		lamp.light_color = record.color
		lamp.radius = record.radius
		lamp.intensity = record.intensity
		lamp.visible = record.visible
		map.lights.add_child(lamp)
	map.queue_rebuild()

	var entities := game.get_node("Entities")
	for unit in entities.get_children():
		entities.remove_child(unit)
		unit.queue_free()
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
