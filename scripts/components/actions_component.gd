class_name ActionsComponent
extends Component

const Catalog = preload("res://scripts/prototypes/action_catalog.gd")
const Equipment = preload("res://scripts/components/equipment_component.gd")

var ids: Array[String] = []

func configure(data: Dictionary) -> Error:
	for key in data:
		if key != "ids":
			return ERR_INVALID_DATA
	var configured_ids = data.get("ids", [])
	if not configured_ids is Array:
		return ERR_INVALID_DATA
	var validated: Array[String] = []
	for action_id in configured_ids:
		if not action_id is String or not Catalog.has_action(action_id) or validated.has(action_id):
			return ERR_INVALID_DATA
		validated.append(action_id)
	ids = validated
	return OK

func get_configuration() -> Dictionary:
	return {"ids": ids.duplicate()}

static func collect(owner: Entity, entities: EntityManager) -> Dictionary:
	var available := {}
	if owner == null:
		return available
	_add_actions(owner, available)
	var equipment := owner.get_component(Equipment) as Equipment
	if equipment != null:
		for entry in equipment.slots.values():
			var item := entities.get_entity(entry.item_id)
			if item != null:
				_add_actions(item, available)
	return available

static func _add_actions(entity: Entity, available: Dictionary) -> void:
	var component := entity.get_component(load("res://scripts/components/actions_component.gd")) as ActionsComponent
	if component != null:
		for action_id in component.ids:
			available[action_id] = true
