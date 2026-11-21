extends RefCounted

const CATALOG_PATH := "res://resources/equipment_slots.json"

static var _catalog := _load_catalog()

static func ids() -> Array:
	return _catalog.get("slots", {}).keys()

static func has_slot(slot_id: String) -> bool:
	return _catalog.get("slots", {}).has(slot_id)

static func default_slot() -> String:
	return _catalog.get("default_slot", "")

static func background(slot_id: String) -> Texture2D:
	return _catalog.get("slots", {}).get(slot_id)

static func _load_catalog() -> Dictionary:
	var file := FileAccess.open(CATALOG_PATH, FileAccess.READ)
	if file == null:
		push_error("Cannot read equipment slot catalog: %s" % CATALOG_PATH)
		return {}
	var data = JSON.parse_string(file.get_as_text())
	if not data is Dictionary or not data.get("slots") is Dictionary \
			or not data.get("default_slot") is String or not data.slots.has(data.default_slot):
		push_error("Invalid equipment slot catalog: %s" % CATALOG_PATH)
		return {}
	var slots: Dictionary[String, Texture2D] = {}
	for slot_id in data.slots:
		var path = data.slots[slot_id]
		if slot_id.is_empty() or not path is String or not ResourceLoader.exists(path, "Texture2D"):
			push_error("Invalid equipment slot background for '%s' in %s" % [slot_id, CATALOG_PATH])
			return {}
		var texture := load(path) as Texture2D
		if texture == null:
			push_error("Cannot load equipment slot background: %s" % path)
			return {}
		slots[slot_id] = texture
	return {"slots": slots, "default_slot": data.default_slot}
