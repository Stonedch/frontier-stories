class_name EquippableComponent
extends Component

const EquipmentSlots = preload("res://scripts/prototypes/equipment_slots.gd")

var slot: String = EquipmentSlots.default_slot()

func configure(data: Dictionary) -> Error:
	for key in data:
		if key != "slot":
			return ERR_INVALID_DATA
	var configured_slot = data.get("slot", EquipmentSlots.default_slot())
	if not configured_slot is String or not EquipmentSlots.has_slot(configured_slot):
		return ERR_INVALID_DATA
	slot = configured_slot
	return OK

func get_configuration() -> Dictionary:
	return {"slot": slot}
