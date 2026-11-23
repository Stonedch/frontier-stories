extends RefCounted

const ACTIONS := {
	&"camera_pan_up": "controls.camera_pan_up",
	&"camera_pan_down": "controls.camera_pan_down",
	&"camera_pan_left": "controls.camera_pan_left",
	&"camera_pan_right": "controls.camera_pan_right",
	&"camera_pan_boost": "controls.camera_pan_boost",
	&"toggle_pause": "controls.toggle_pause",
	&"squad_select": "controls.squad_select",
	&"squad_extend_selection": "controls.squad_extend_selection",
	&"set_route_target": "controls.set_route_target",
}

var _defaults: Dictionary[StringName, int] = {}
var _keys: Dictionary[StringName, int] = {}

func load_bindings() -> void:
	for action: StringName in ACTIONS:
		var event := InputMap.action_get_events(action)[0]
		_defaults[action] = event.button_index if event is InputEventMouseButton else event.physical_keycode
	var saved: Variant = SaveSystem.load_setting("controls", "keys", {})
	var bindings := _defaults.duplicate()
	if saved is Dictionary:
		for action: StringName in ACTIONS:
			var key: Variant = saved.get(action, _defaults[action])
			if is_bindable(action, key):
				bindings[action] = key
		if not saved.has(&"toggle_pause"):
			_keep_default_pause_key(bindings)
		if not saved.has(&"squad_extend_selection"):
			for key: int in [KEY_SHIFT, KEY_CTRL, KEY_ALT, KEY_META]:
				if not is_binding_in_use(bindings, &"squad_extend_selection", key):
					bindings[&"squad_extend_selection"] = key
					break
		if not saved.has(&"set_route_target"):
			for button: int in [MOUSE_BUTTON_RIGHT, MOUSE_BUTTON_XBUTTON1, MOUSE_BUTTON_XBUTTON2, MOUSE_BUTTON_LEFT]:
				if not is_binding_in_use(bindings, &"set_route_target", button):
					bindings[&"set_route_target"] = button
					break
	_apply(bindings if _is_valid(bindings) else _defaults)

func _keep_default_pause_key(bindings: Dictionary[StringName, int]) -> void:
	var pause_key := _defaults[&"toggle_pause"]
	for action: StringName in ACTIONS:
		if action == &"toggle_pause" or uses_mouse(action) or bindings[action] != pause_key:
			continue
		if not bindings.values().has(_defaults[action]):
			bindings[action] = _defaults[action]
			return
		for other: StringName in _defaults:
			if not uses_mouse(other) and not is_binding_in_use(bindings, action, _defaults[other]):
				bindings[action] = _defaults[other]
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

func uses_mouse(action: StringName) -> bool:
	return action == &"squad_select" or action == &"set_route_target"

func is_bindable(action: StringName, key: Variant) -> bool:
	if uses_mouse(action):
		return key is int and key in [MOUSE_BUTTON_LEFT, MOUSE_BUTTON_RIGHT, MOUSE_BUTTON_XBUTTON1, MOUSE_BUTTON_XBUTTON2]
	return key is int and key > 0 and key != KEY_ESCAPE

func is_binding_in_use(bindings: Dictionary[StringName, int], action: StringName, key: int) -> bool:
	for other: StringName in bindings:
		if action == other or uses_mouse(action) != uses_mouse(other) or bindings[other] != key:
			continue
		if action == &"camera_pan_boost" and other == &"squad_extend_selection":
			continue
		if action == &"squad_extend_selection" and other == &"camera_pan_boost":
			continue
		return true
	return false

func binding_label(action: StringName, key: int) -> String:
	if not uses_mouse(action):
		return OS.get_keycode_string(key)
	match key:
		MOUSE_BUTTON_LEFT:
			return "controls.mouse_left"
		MOUSE_BUTTON_RIGHT:
			return "controls.mouse_right"
		MOUSE_BUTTON_XBUTTON1:
			return "controls.mouse_side_1"
		MOUSE_BUTTON_XBUTTON2:
			return "controls.mouse_side_2"
	return ""

func extends_squad_selection(event: InputEventWithModifiers) -> bool:
	match _keys[&"squad_extend_selection"]:
		KEY_SHIFT: return event.shift_pressed
		KEY_CTRL: return event.ctrl_pressed
		KEY_ALT: return event.alt_pressed
		KEY_META: return event.meta_pressed
		_: return Input.is_action_pressed(&"squad_extend_selection")

func _is_valid(bindings: Dictionary[StringName, int]) -> bool:
	for action: StringName in ACTIONS:
		var key: int = bindings.get(action, 0)
		if not is_bindable(action, key) or is_binding_in_use(bindings, action, key):
			return false
	return true

func _apply(bindings: Dictionary[StringName, int]) -> void:
	_keys = bindings.duplicate()
	for action: StringName in ACTIONS:
		Input.action_release(action)
		InputMap.action_erase_events(action)
		if uses_mouse(action):
			var mouse := InputEventMouseButton.new()
			mouse.button_index = _keys[action] as MouseButton
			InputMap.action_add_event(action, mouse)
		else:
			var key := InputEventKey.new()
			key.physical_keycode = _keys[action] as Key
			InputMap.action_add_event(action, key)
