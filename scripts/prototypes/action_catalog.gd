extends RefCounted

const CATALOG_PATH := "res://resources/actions.json"

static var _actions := _load_actions()

static func ids() -> Array:
	return _actions.keys()

static func has_action(action_id: String) -> bool:
	return _actions.has(action_id)

static func definition(action_id: String) -> Dictionary:
	return _actions[action_id]

static func _load_actions() -> Dictionary:
	var file := FileAccess.open(CATALOG_PATH, FileAccess.READ)
	if file == null:
		push_error("Cannot read action catalog: %s" % CATALOG_PATH)
		return {}
	var data = JSON.parse_string(file.get_as_text())
	if not data is Dictionary:
		push_error("Invalid action catalog: %s" % CATALOG_PATH)
		return {}
	for action_id in data:
		var action = data[action_id]
		if action_id.is_empty() or not action is Dictionary or not action.get("icon") is String \
				or not action.get("tooltip") is String or not action.get("active_tooltip") is String:
			push_error("Invalid action definition: %s" % action_id)
			return {}
		for texture_key in ["icon", "active_icon", "active_overlay", "background"]:
			if action.has(texture_key) and (not action[texture_key] is String \
					or not ResourceLoader.exists(action[texture_key], "Texture2D")):
				push_error("Invalid texture '%s' for action '%s'" % [texture_key, action_id])
				return {}
		var padding = action.get("padding", 0)
		if not action.get("trim_icon", false) is bool or not (padding is float or padding is int) \
				or not is_finite(float(padding)) or padding < 0:
			push_error("Invalid icon settings for action '%s'" % action_id)
			return {}
	return data
