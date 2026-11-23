class_name ItemCatalog
extends RefCounted

const SLOTS := [
	&"head", &"glasses", &"mask", &"ears", &"neck", &"uniform", &"suit", &"gloves",
	&"shoes", &"back", &"belt", &"pda", &"left_pocket", &"right_pocket", &"right_hand", &"left_hand",
]
const ITEMS := {
	&"passenger_jumpsuit": {
		"name": "entity.passenger_jumpsuit.name", "description": "entity.passenger_jumpsuit.description",
		"icon": preload("res://assets/sprites/items/clothing/passenger_jumpsuit/icon.png"),
		"weight_grams": 500,
		"slots": [&"uniform"],
	},
	&"pda": {
		"name": "inventory.pda", "description": "entity.pda.description",
		"icon": preload("res://assets/sprites/pda/pda.png"),
		"weight_grams": 250,
		"slots": [&"pda"],
	},
	&"wrench": {
		"name": "entity.wrench.name", "description": "entity.wrench.description",
		"icon": preload("res://assets/sprites/items/tools/wrench/icon.png"),
		"weight_grams": 1500,
		"slots": [&"right_hand", &"left_hand"],
	},
}

static func has_item(id: Variant) -> bool:
	return (id is StringName or id is String) and ITEMS.has(id)

static func fits_slot(id: StringName, slot: StringName) -> bool:
	return slot in ITEMS[id].slots
