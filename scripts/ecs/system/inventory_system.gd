class_name InventorySystem
extends System

const WORLD_ITEM := preload("res://scenes/game/items/world_item.tscn")
const REACH := 48.0

@export var entities: EntityContainer

func nearby_items(unit: CharacterUnit) -> Array[WorldItem]:
	var items: Array[WorldItem] = []
	if _can_manage(unit):
		for item in entities.get_entities_with(ItemComponent):
			if item is WorldItem and _can_pick_up(unit, item):
				items.append(item)
	return items

func pick_up(unit: CharacterUnit, item: WorldItem) -> void:
	if not _can_manage(unit) or not _can_pick_up(unit, item):
		return
	if unit.inventory.add_item(item.item_id, unit.stats.carry_limit_grams):
		item.queue_free()

func drop(unit: CharacterUnit, index: int) -> void:
	if not _can_manage(unit):
		return
	var id := unit.inventory.get_item_id(index)
	if id != &"":
		spawn_item(id, unit.global_position)
		unit.inventory.remove_item(index)

func spawn_item(id: StringName, point: Vector2) -> WorldItem:
	var item := WORLD_ITEM.instantiate() as WorldItem
	item.item_id = id
	item.position = entities.to_local(point)
	entities.add_child(item)
	return item

func _can_manage(unit: CharacterUnit) -> bool:
	return is_instance_valid(unit) and unit is SquadUnit and unit.get_parent() == entities and not unit.is_queued_for_deletion()

func _can_pick_up(unit: CharacterUnit, item: WorldItem) -> bool:
	return is_instance_valid(item) and not item.is_queued_for_deletion() and item.get_parent() == entities \
		and item.global_position.distance_squared_to(unit.global_position) <= REACH * REACH
