extends RefCounted

const ACTIONS := {
	&"camera_pan_up": "controls.camera_pan_up",
	&"camera_pan_down": "controls.camera_pan_down",
	&"camera_pan_left": "controls.camera_pan_left",
	&"camera_pan_right": "controls.camera_pan_right",
	&"camera_pan_boost": "controls.camera_pan_boost",
	&"toggle_pause": "controls.toggle_pause",
}

var _defaults: Dictionary[StringName, int] = {}
var _keys: Dictionary[StringName, int] = {}

func load_bindings() -> void:
	for action: StringName in ACTIONS:
		var event := InputMap.action_get_events(action)[0] as InputEventKey
		_defaults[action] = event.physical_keycode
	var saved: Variant = SaveSystem.load_setting("controls", "keys", {})
	var keys := _defaults.duplicate()
	if saved is Dictionary:
		for action: StringName in ACTIONS:
			var key: Variant = saved.get(action, _defaults[action])
			if is_bindable_key(key):
				keys[action] = key
		if not saved.has(&"toggle_pause"):
			_keep_default_pause_key(keys)
	_apply(keys if _is_valid(keys) else _defaults)

func _keep_default_pause_key(bindings: Dictionary[StringName, int]) -> void:
	var pause_key := _defaults[&"toggle_pause"]
	for action: StringName in ACTIONS:
		if action == &"toggle_pause" or bindings[action] != pause_key:
			continue
		if not bindings.values().has(_defaults[action]):
			bindings[action] = _defaults[action]
			return
		for key: int in _defaults.values():
			if not bindings.values().has(key):
				bindings[action] = key
				return

func default_keys() -> Dictionary[StringName, int]:
	return _defaults.duplicate()

func keys() -> Dictionary[StringName, int]:
	return _keys.duplicate()

func save(keys_to_save: Dictionary[StringName, int]) -> Error:
	if not _is_valid(keys_to_save):
		return ERR_INVALID_PARAMETER
	var error := SaveSystem.save_setting("controls", "keys", keys_to_save.duplicate())
	if error == OK:
		_apply(keys_to_save)
	return error

func is_bindable_key(key: Variant) -> bool:
	return key is int and key > 0 and key != KEY_ESCAPE

func _is_valid(bindings: Dictionary[StringName, int]) -> bool:
	var assigned := {}
	for action: StringName in ACTIONS:
		var key: int = bindings.get(action, 0)
		if not is_bindable_key(key) or assigned.has(key):
			return false
		assigned[key] = true
	return true

func _apply(bindings: Dictionary[StringName, int]) -> void:
	_keys = bindings.duplicate()
	for action: StringName in ACTIONS:
		Input.action_release(action)
		InputMap.action_erase_events(action)
		var event := InputEventKey.new()
		event.physical_keycode = _keys[action]
		InputMap.action_add_event(action, event)
