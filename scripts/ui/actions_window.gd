extends "res://scripts/ui/game_window.gd"

const Actions = preload("res://scripts/ui/action_bar.gd")
var actions: Actions
var _buttons: Dictionary[StringName, Button] = {}

func _configure_window() -> void:
	title = "Действия"
	min_size = Vector2i(240, 160)
	preferred_size = Vector2i(320, 360)
	close_requested.connect(hide)

func _build_content(body: PanelContainer) -> void:
	var scroll := ScrollContainer.new()
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	body.add_child(scroll)
	var column := VBoxContainer.new()
	column.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	column.add_theme_constant_override("separation", 4)
	scroll.add_child(column)
	for action_id: StringName in actions.AVAILABLE_ACTIONS:
		var button := _add_button(column, actions.AVAILABLE_ACTIONS[action_id], "", false, true)
		button.toggle_mode = true
		button.custom_minimum_size.y = 32
		button.add_theme_stylebox_override("hover_pressed", _button_style("", Color("#126128")))
		button.pressed.connect(actions.toggle_action_visibility.bind(action_id))
		_buttons[action_id] = button
	actions.action_visibility_changed.connect(_on_action_changed)
	_refresh_actions()

func _on_action_changed(_action_id: StringName, _enabled: bool) -> void:
	_refresh_actions()

func _refresh_actions() -> void:
	for action_id in _buttons:
		_buttons[action_id].set_pressed_no_signal(actions.is_action_visible(action_id))

func open() -> void:
	menu_audio.play_click()
	if visible:
		bring_to_front()
	else:
		show_centered()
