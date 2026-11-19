extends "res://scripts/ui/game_window.gd"

signal use_requested(entity_id: int)
signal examine_requested(entity_id: int, screen_position: Vector2)
signal developer_menu_requested(entity_id: int, screen_position: Vector2)
var _use_button: Button
var _developer_button: Button
var _examine_button: Button
var _entries: VBoxContainer
var entity_id: int = -1
var _anchor := Vector2.ZERO

func _configure_window() -> void:
	title = "Действия"
	close_requested.connect(hide)

func _build_content(body: PanelContainer) -> void:
	var column := VBoxContainer.new()
	_entries = column
	column.custom_minimum_size.x = 150
	column.add_theme_constant_override("separation", 4)
	body.add_child(column)
	_use_button = _add_button(column, "Использовать", "", false, true)
	_use_button.pressed.connect(func():
		hide()
		use_requested.emit(entity_id)
	)
	var examine := _add_button(column, "Осмотр", "", false, true)
	_examine_button = examine
	examine.pressed.connect(func():
		hide()
		examine_requested.emit(entity_id, _anchor)
	)

	_developer_button = _add_button(column, "Меню разработчика", "", false, true)
	_developer_button.visible = GameSettings.developer_mode
	_developer_button.pressed.connect(func():
		if GameSettings.developer_mode:
			hide()
			developer_menu_requested.emit(entity_id, _anchor)
	)
	GameSettings.developer_mode_changed.connect(_on_developer_mode_changed)

func _on_developer_mode_changed(enabled: bool) -> void:
	_developer_button.visible = enabled
	_fit_contents.call_deferred()

func _fit_contents() -> void:
	if not _has_available_actions():
		hide()
		return
	var layout := content.get_parent() as Control
	min_size = Vector2i(layout.get_combined_minimum_size().ceil())
	size = min_size
	if visible:
		show_near(_anchor)

func open_for(id: int, screen_position: Vector2, can_use: bool = false) -> void:
	entity_id = id
	_anchor = screen_position
	_use_button.visible = can_use
	_examine_button.visible = id >= 0
	_developer_button.visible = GameSettings.developer_mode
	if not _has_available_actions():
		hide()
		return
	_fit_contents()
	show_near(screen_position)

func _has_available_actions() -> bool:
	for child in _entries.get_children():
		if child is BaseButton and child.visible and not child.disabled:
			return true
	return false
