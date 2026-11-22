extends Node

const SETTINGS_PATH := "user://language.cfg"
const LEGACY_AUDIO_PATH := "user://audio_settings.cfg"

var _settings := ConfigFile.new()

func _ready() -> void:
	var error := _settings.load(SETTINGS_PATH)
	if error != OK and error != ERR_FILE_NOT_FOUND:
		_settings.clear()
		push_warning("SaveSystem could not load settings: %s" % error_string(error))
	if not _settings.has_section_key("audio", "volumes"):
		_load_legacy_audio()

func _load_legacy_audio() -> void:
	var legacy := ConfigFile.new()
	if legacy.load(LEGACY_AUDIO_PATH) != OK or not legacy.has_section("audio"):
		return
	var volumes := {}
	for channel in legacy.get_section_keys("audio"):
		volumes[channel] = legacy.get_value("audio", channel)
	_settings.set_value("audio", "volumes", volumes)

func load_setting(section: String, key: String, default_value: Variant) -> Variant:
	return _settings.get_value(section, key, default_value)

func save_setting(section: String, key: String, value: Variant) -> Error:
	var had_previous := _settings.has_section_key(section, key)
	var previous: Variant = _settings.get_value(section, key) if had_previous else null
	_settings.set_value(section, key, value)
	var error := _settings.save(SETTINGS_PATH)
	if error != OK:
		_settings.set_value(section, key, previous)
		push_warning("SaveSystem could not save settings: %s" % error_string(error))
	return error
