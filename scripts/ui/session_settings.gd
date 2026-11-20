extends Node

signal developer_mode_changed(enabled: bool)
signal binding_drafts_changed
signal bindings_changed
signal capture_changed(active: bool)
signal capture_message_changed(message: String)
signal audio_drafts_changed

const HUD_SLOT_COUNT := 10
const AUDIO_SETTINGS_PATH := "user://audio_settings.cfg"
const DEFAULT_AUDIO_VOLUME := 100.0
const AUDIO_CHANNELS := {
	&"Master": "Общая громкость",
	&"Music": "Фоновая музыка",
	&"Voice": "Реплики",
	&"Footsteps": "Шаги",
	&"UI": "Звуки интерфейса",
}

const CONTROL_ACTIONS := {
	"toggle_inventory": "Инвентарь",
	"toggle_actions": "Панель действий",
	"toggle_pause": "Пауза",
	"hud_action_1": "Действие HUD 1",
	"hud_action_2": "Действие HUD 2",
	"hud_action_3": "Действие HUD 3",
	"hud_action_4": "Действие HUD 4",
	"hud_action_5": "Действие HUD 5",
	"hud_action_6": "Действие HUD 6",
	"hud_action_7": "Действие HUD 7",
	"hud_action_8": "Действие HUD 8",
	"hud_action_9": "Действие HUD 9",
	"hud_action_10": "Действие HUD 10",

	"camera_pan_up": "Камера вверх",
	"camera_pan_down": "Камера вниз",
	"camera_pan_left": "Камера влево",
	"camera_pan_right": "Камера вправо",
	"camera_zoom_in": "Приблизить камеру",
	"camera_zoom_out": "Отдалить камеру",
	"set_route_target": "Приказать двигаться",
	"toggle_debug_monitors": "Панель отладки",
	"toggle_debug_console": "Консоль разработчика",
}

var developer_mode: bool = true:
	set(value):
		if developer_mode == value:
			return
		developer_mode = value
		developer_mode_changed.emit(value)

const LANGUAGES := {"ru": "Русский", "en": "English"}
var default_language: String = "en"

var pending_action: StringName = &""
var _defaults: Dictionary[StringName, Array] = {}
var _binding_drafts: Dictionary[StringName, Array] = {}
var _audio_volumes: Dictionary[StringName, float] = {}
var _audio_drafts: Dictionary[StringName, float] = {}

func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	default_language = current_language()
	for action: StringName in CONTROL_ACTIONS:
		_defaults[action] = InputMap.action_get_events(action).duplicate(true)
	_load_audio()
	begin_edit()

func is_rebinding() -> bool:
	return pending_action != &""

func begin_capture(action: StringName) -> void:
	if not CONTROL_ACTIONS.has(action):
		return
	pending_action = action
	capture_message_changed.emit(tr("Нажмите клавишу или кнопку мыши. Esc — отмена."))
	capture_changed.emit(true)

func cancel_capture() -> void:
	pending_action = &""
	capture_changed.emit(false)
	capture_message_changed.emit("")

func _input(event: InputEvent) -> void:
	if capture_event(event):
		get_viewport().set_input_as_handled()

# Embedded windows receive mouse events directly, so they also call this.
func capture_event(event: InputEvent) -> bool:
	if not is_rebinding():
		return false
	if not (event is InputEventKey or event is InputEventMouseButton):
		return false
	event.set_meta("binding_captured", true)
	if not event.is_pressed() or event.is_echo():
		return true
	var binding: InputEvent
	if event is InputEventKey:
		if event.keycode == KEY_ESCAPE or event.physical_keycode == KEY_ESCAPE:
			cancel_capture()
			return true
		if event.keycode in [KEY_SHIFT, KEY_CTRL, KEY_ALT, KEY_META]:
			return true
		var key := InputEventKey.new()
		key.physical_keycode = event.physical_keycode if event.physical_keycode != 0 else event.keycode
		key.ctrl_pressed = event.ctrl_pressed
		key.alt_pressed = event.alt_pressed
		key.shift_pressed = event.shift_pressed
		key.meta_pressed = event.meta_pressed
		binding = key
	else:
		var mouse := InputEventMouseButton.new()
		mouse.button_index = event.button_index
		mouse.ctrl_pressed = event.ctrl_pressed
		mouse.alt_pressed = event.alt_pressed
		mouse.shift_pressed = event.shift_pressed
		mouse.meta_pressed = event.meta_pressed
		binding = mouse
	for action: StringName in CONTROL_ACTIONS:
		if action == pending_action:
			continue
		for existing in _binding_drafts[action]:
			if existing.is_match(binding):
				capture_message_changed.emit(tr("Уже назначено: %s. Выберите другую клавишу.") % tr(CONTROL_ACTIONS[action]))
				return true
	_binding_drafts[pending_action] = [binding]
	cancel_capture()
	binding_drafts_changed.emit()
	return true

func begin_edit() -> void:
	cancel_capture()
	for action: StringName in CONTROL_ACTIONS:
		_binding_drafts[action] = InputMap.action_get_events(action).duplicate(true)
	binding_drafts_changed.emit()
	_audio_drafts = _audio_volumes.duplicate()
	_apply_audio_drafts()

func audio_volume(channel: StringName) -> float:
	return _audio_drafts.get(channel, DEFAULT_AUDIO_VOLUME)

func set_audio_draft(value: float, channel: StringName) -> void:
	if not AUDIO_CHANNELS.has(channel) or not is_finite(value):
		return
	_audio_drafts[channel] = clampf(value, 0.0, DEFAULT_AUDIO_VOLUME)
	_apply_audio_volume(channel, _audio_drafts[channel])
	audio_drafts_changed.emit()

func reset_audio() -> void:
	for channel: StringName in AUDIO_CHANNELS:
		_audio_drafts[channel] = DEFAULT_AUDIO_VOLUME
	_apply_audio_drafts()

func save_audio() -> void:
	var config := ConfigFile.new()
	for channel: StringName in AUDIO_CHANNELS:
		config.set_value("audio", channel, audio_volume(channel))
	if config.save(AUDIO_SETTINGS_PATH) == OK:
		_audio_volumes = _audio_drafts.duplicate()
	else:
		GameLog.warning("GameSettings", "Could not save audio settings")

func _load_audio() -> void:
	var config := ConfigFile.new()
	config.load(AUDIO_SETTINGS_PATH)
	for channel: StringName in AUDIO_CHANNELS:
		var value = config.get_value("audio", channel, DEFAULT_AUDIO_VOLUME)
		var volume := DEFAULT_AUDIO_VOLUME
		if (value is int or value is float) and is_finite(float(value)):
			volume = clampf(float(value), 0.0, DEFAULT_AUDIO_VOLUME)
		_audio_volumes[channel] = volume

func _apply_audio_drafts() -> void:
	for channel: StringName in AUDIO_CHANNELS:
		_apply_audio_volume(channel, audio_volume(channel))
	audio_drafts_changed.emit()

func _apply_audio_volume(channel: StringName, percent: float) -> void:
	var bus_index := AudioServer.get_bus_index(channel)
	if bus_index >= 0:
		AudioServer.set_bus_volume_db(bus_index, linear_to_db(maxf(percent / 100.0, 0.0001)))
		AudioServer.set_bus_mute(bus_index, percent == 0.0)

func reset_bindings() -> void:
	cancel_capture()
	_binding_drafts = _defaults.duplicate(true)
	binding_drafts_changed.emit()

func save_bindings() -> void:
	cancel_capture()
	for action in _binding_drafts:
		Input.action_release(action)
		InputMap.action_erase_events(action)
		for event in _binding_drafts[action]:
			InputMap.action_add_event(action, event.duplicate())
	bindings_changed.emit()

func binding_text(action: StringName, draft: bool = false) -> String:
	var names := PackedStringArray()
	var events := _binding_drafts[action] if draft else InputMap.action_get_events(action)
	for event in events:
		names.append(event.as_text().replace(" (Physical)", ""))
	return ", ".join(names) if not names.is_empty() else "Не назначено"

func current_language() -> String:
	var language := TranslationServer.get_locale().split("_")[0]
	return language if LANGUAGES.has(language) else "en"

func set_language(language: String) -> void:
	if LANGUAGES.has(language):
		TranslationServer.set_locale(language)
