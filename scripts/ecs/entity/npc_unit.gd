extends CharacterUnit

@export var starting_equipment: Dictionary[StringName, StringName] = {}

func _ready() -> void:
	if not starting_equipment.is_empty():
		var items: Array[Dictionary] = []
		for slot in starting_equipment:
			items.append({"id": starting_equipment[slot], "slot": slot})
		if InventoryComponent.is_valid(items):
			inventory.restore(items, false)
			return
		push_warning("Invalid starting equipment for %s" % name)
	refresh_appearance()
