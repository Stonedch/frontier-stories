extends "res://scripts/ui/game_window.gd"

var console_window: Window
var profiler_window: Window
var _settings: Window

func _configure_window() -> void:
	title = "Игровое меню"

func _build_content(body: PanelContainer) -> void:
	_settings = preload("res://scripts/ui/settings_window.gd").new()
	_settings.menu_audio = menu_audio
	_settings.visible = false
	add_child(_settings)
	var column := VBoxContainer.new()
	column.custom_minimum_size.x = 150
	column.add_theme_constant_override("separation", 4)
	body.add_child(column)
	_add_button(column, "Руководство")
	_add_separator(column)
	_add_button(column, "Wiki", "OpenLeft")
	_add_button(column, "Обновления", "OpenBoth")
	_add_button(column, "Обратная связь", "OpenRight")
	_add_separator(column)
	var settings := _add_button(column, "Настройки", "", false, true)
	settings.pressed.connect(_settings.open)
	var console := _add_button(column, "Консоль", "OpenLeft", false, true)
	console.pressed.connect(console_window.open)
	var profiler := _add_button(column, "Профайлер", "OpenRight", false, true)
	profiler.pressed.connect(profiler_window.open)
	_add_separator(column)
	_add_button(column, "Отключиться", "OpenLeft", true)
	var quit := _add_button(column, "Выйти", "OpenRight", true, true)
	quit.pressed.connect(menu_audio.quit_with_sound)

func close_settings() -> bool:
	if _settings != null and _settings.visible:
		_settings.close_window()
		return true
	return false
