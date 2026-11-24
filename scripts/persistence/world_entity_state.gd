class_name WorldEntityState
extends RefCounted

const Catalog := preload("res://scripts/game/perks/perk_catalog.gd")
const SQUAD := preload("res://scenes/game/units/squad_unit.tscn")
const NPC := preload("res://scenes/game/units/npc/npc_unit.tscn")
const LAMP := preload("res://scenes/game/maps/floor_lamp.tscn")

enum Kind { CHARACTER, ITEM, LAMP }

static func capture(entity: Entity, selected := false) -> Dictionary:
	if entity is CharacterUnit:
		return {"kind": Kind.CHARACTER, "data": _capture_unit(entity, selected)}
	if entity is WorldItem:
		var item := {"id": entity.item_id, "position": entity.global_position}
		var node_name := String(entity.name)
		if node_name == node_name.validate_node_name():
			item["node_name"] = node_name
		if entity.global_rotation != 0.0:
			item["rotation"] = entity.global_rotation
		if entity.scale != Vector2.ONE:
			item["scale"] = entity.scale
		return {"kind": Kind.ITEM, "data": item}
	if entity is StationLight:
		return {"kind": Kind.LAMP, "data": {
			"position": entity.global_position, "node_name": String(entity.name),
			"rotation": entity.global_rotation, "scale": entity.scale,
			"color": entity.light.light_color, "radius": entity.light.radius,
			"intensity": entity.light.intensity, "visible": entity.visible,
		}}
	return {}

static func restore(entry: Dictionary, entities: Node2D) -> Entity:
	var record: Dictionary = entry.data
	match entry.kind:
		Kind.CHARACTER:
			return _restore_unit(record, entities)
		Kind.ITEM:
			return _restore_item(record, entities)
		Kind.LAMP:
			var lamp := LAMP.instantiate() as StationLight
			lamp.light.light_color = record.color
			lamp.light.radius = record.radius
			lamp.light.intensity = record.intensity
			lamp.visible = record.visible
			return _attach(lamp, record, entities)
	return null

static func spawn_item(id: StringName, position: Vector2, entities: Node2D) -> WorldItem:
	return _restore_item({"id": id, "position": position}, entities)

static func _restore_item(record: Dictionary, entities: Node2D) -> WorldItem:
	var scene: PackedScene = ItemCatalog.ITEMS[record.id].scene
	return _attach(scene.instantiate() as WorldItem, record, entities) as WorldItem

static func _attach(entity: Entity, record: Dictionary, entities: Node2D) -> Entity:
	var node_name: String = record.get("node_name", "")
	var has_name := not node_name.is_empty() and node_name == node_name.validate_node_name()
	if has_name:
		entity.name = node_name
	entity.position = entities.to_local(record.position)
	if record.has("rotation"):
		entity.rotation = record.rotation - entities.global_rotation
	entity.scale = record.get("scale", entity.scale)
	entities.add_child(entity, has_name)
	return entity

static func _capture_unit(unit: CharacterUnit, active: bool) -> Dictionary:
	var movement := unit.get_component(PathMovementComponent) as PathMovementComponent
	var wandering := unit.get_component(WanderingComponent) as WanderingComponent
	var speech := unit.get_component(IdleSpeechComponent) as IdleSpeechComponent
	var perks := {}
	for perk in Catalog.ids():
		perks[perk] = [unit.perks.get_level(perk), unit.perks.get_experience(perk)]
	return {
		"node_name": String(unit.name), "squad": unit is SquadUnit, "active": active,
		"position": unit.global_position, "rotation": unit.global_rotation, "scale": unit.scale,
		"facing": unit.get_facing(),
		"first_name": unit.personal_data.first_name, "last_name": unit.personal_data.last_name,
		"nickname": unit.personal_data.nickname, "species": unit.species_data.species, "sex": unit.species_data.sex,
		"skin": unit.appearance.skin_color, "eyes": unit.appearance.eye_color,
		"height": unit.appearance.height_percent, "width": unit.appearance.width_percent,
		"voice": unit.voice.voice_id, "perks": perks, "route": movement.path,
		"next_point": movement.next_point, "velocity": movement.velocity,
		"movement_radius": movement.radius, "collision_mask": movement.collision_mask,
		"base_speed": unit.stats.speed,
		"carry_limit_grams": unit.stats.carry_limit_grams,
		"inventory": unit.inventory.entries(), "pda_light_on": unit.inventory.pda_light_on,
		"athletics_distance": movement.athletics_distance,
		"eva_distance": movement.eva_distance,
		"wander_wait": wandering.wait_remaining if wandering != null else -1.0,
		"speech": [speech.time_remaining, speech.last_phrase, speech.speaking] if speech != null else [],
	}

static func _restore_unit(record: Dictionary, entities: Node2D) -> CharacterUnit:
	var unit := (SQUAD if record.squad else NPC).instantiate() as CharacterUnit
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
	movement.radius = record.get("movement_radius", movement.radius)
	movement.collision_mask = record.get("collision_mask", movement.collision_mask)
	movement.athletics_distance = record.get("athletics_distance", 0.0)
	movement.eva_distance = record.get("eva_distance", 0.0)
	var wandering := unit.get_component(WanderingComponent) as WanderingComponent
	if wandering != null:
		wandering.wait_remaining = record.wander_wait
	var speech := unit.get_component(IdleSpeechComponent) as IdleSpeechComponent
	var speech_state: Array = record.get("speech", [])
	if speech != null and not speech_state.is_empty():
		speech.time_remaining = speech_state[0]
		speech.last_phrase = speech_state[1]
		speech.speaking = speech_state[2]
	unit.set_facing(record.get("facing", CharacterUnit.Facing.SOUTH))
	if unit is SquadUnit:
		unit.refresh_appearance()
	return _attach(unit, record, entities) as CharacterUnit
