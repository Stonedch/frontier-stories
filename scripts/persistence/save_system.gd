extends Node

const SETTINGS_PATH := "user://language.cfg"

var _settings := ConfigFile.new()

func _ready() -> void:
	var error := _settings.load(SETTINGS_PATH)
	if error == OK or error == ERR_FILE_NOT_FOUND:
		return
	_settings.clear()
	push_warning("SaveSystem could not load settings: %s" % error_string(error))

func load_setting(section: String, key: String, default_value: Variant) -> Variant:
	return _settings.get_value(section, key, default_value)

func save_setting(section: String, key: String, value: Variant) -> void:
	_settings.set_value(section, key, value)
	var error := _settings.save(SETTINGS_PATH)
	if error != OK:
		push_warning("SaveSystem could not save settings: %s" % error_string(error))
