class_name InventoryComponent
extends Component

signal changed

const CAPACITY := 64

var pda_light_on := false
var _items: Array[Dictionary] = []

func entries() -> Array[Dictionary]:
	return _items.duplicate(true)

func get_slot_item(slot: StringName) -> StringName:
	for item in _items:
		if item.slot == slot:
			return item.id
	return &""

func get_item_id(index: int) -> StringName:
	return _items[index].id if index >= 0 and index < _items.size() else &""

func weight_grams() -> int:
	var total := 0
	for item in _items:
		total += ItemCatalog.ITEMS[item.id].weight_grams
	return total

func can_add_item(id: StringName, carry_limit_grams: int) -> bool:
	return ItemCatalog.has_item(id) and _items.size() < CAPACITY \
		and weight_grams() + ItemCatalog.ITEMS[id].weight_grams <= carry_limit_grams

func add_item(id: StringName, carry_limit_grams: int) -> bool:
	if not can_add_item(id, carry_limit_grams):
		return false
	_items.append({"id": id, "slot": &""})
	changed.emit()
	return true

func equip(index: int) -> void:
	var id := get_item_id(index)
	if id == &"" or _items[index].slot != &"":
		return
	for slot: StringName in ItemCatalog.ITEMS[id].slots:
		if get_slot_item(slot) == &"":
			_items[index].slot = slot
			changed.emit()
			return

func unequip(index: int) -> void:
	if get_item_id(index) != &"" and _items[index].slot != &"":
		if _items[index].slot == &"pda":
			pda_light_on = false
		_items[index].slot = &""
		changed.emit()

func remove_item(index: int) -> void:
	if get_item_id(index) == &"":
		return
	if _items[index].slot == &"pda":
		pda_light_on = false
	_items.remove_at(index)
	changed.emit()

func toggle_pda_light() -> void:
	if get_slot_item(&"pda") == &"pda":
		pda_light_on = not pda_light_on
		changed.emit()

func restore(items: Array, light_on: bool) -> void:
	_items.assign(items.duplicate(true))
	pda_light_on = light_on and get_slot_item(&"pda") == &"pda"
	changed.emit()

static func is_valid(items: Variant) -> bool:
	if not items is Array or items.size() > CAPACITY:
		return false
	var occupied := {}
	for item in items:
		if not item is Dictionary or not ItemCatalog.has_item(item.get("id")):
			return false
		var slot: Variant = item.get("slot")
		if not (slot is StringName or slot is String):
			return false
		if slot != &"":
			if occupied.has(slot) or not ItemCatalog.fits_slot(item.id, slot):
				return false
			occupied[slot] = true
	return true
