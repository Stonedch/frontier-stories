extends "res://scripts/ui/game_window.gd"

const Saves = preload("res://scripts/saves/session_saves.gd")
const SaveWindow = preload("res://scripts/ui/save_game_window.gd")
const ChangelogWindow = preload("res://scripts/ui/changelog_window.gd")
const QUICK_SAVE_NAME := "Быстрое сохранение"

var console_window: Window
var profiler_window: Window
var saves: Saves
var _settings: Window
var _quick_save_status: Label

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
	var save_window := _add_save_window(false)
	var load_window := _add_save_window(true)
	load_window.game_loaded.connect(func(): close_requested.emit())
	var quick_save := _add_button(column, "save.quick", false, true)
	quick_save.tooltip_text = ""
	quick_save.pressed.connect(_quick_save)
	_add_button(column, "save.save", false, true).pressed.connect(save_window.open)
	_add_button(column, "save.load", false, true).pressed.connect(load_window.open)
	_quick_save_status = Label.new()
	_quick_save_status.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_quick_save_status.hide()
	column.add_child(_quick_save_status)
	visibility_changed.connect(_quick_save_status.hide)
	_add_separator(column)
	var settings := _add_button(column, "Настройки", false, true)
	settings.pressed.connect(_settings.open)
	var console := _add_button(column, "Консоль", false, true)
	console.pressed.connect(console_window.open)
	var profiler := _add_button(column, "Профайлер", false, true)
	profiler.pressed.connect(profiler_window.open)
	_add_separator(column)
	var changelog := ChangelogWindow.new()
	changelog.menu_audio = menu_audio
	changelog.visible = false
	add_child(changelog)
	_add_button(column, "Обновления", false, true).pressed.connect(changelog.open)
	visibility_changed.connect(func():
		if not visible:
			changelog.hide()
	)
	_add_separator(column)
	_add_button(column, "Мультиплеер")
	_add_separator(column)
	var quit := _add_button(column, "Выйти", true, true)
	quit.pressed.connect(menu_audio.quit_with_sound)

func _quick_save() -> void:
	menu_audio.play_click()
	if saves.save_game(QUICK_SAVE_NAME):
		_quick_save_status.hide()
	else:
		_quick_save_status.text = saves.last_error
		_quick_save_status.show()

func _add_save_window(loading: bool) -> SaveWindow:
	var window := SaveWindow.new()
	window.saves = saves
	window.loading = loading
	window.menu_audio = menu_audio
	window.visible = false
	add_child(window)
	visibility_changed.connect(func():
		if not visible:
			window.hide()
	)
	return window

func close_settings() -> bool:
	if _settings != null and _settings.visible:
		_settings.close_window()
		return true
	return false
