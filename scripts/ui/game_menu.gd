class_name GameMenu
extends Button

signal toggled_menu(opened: bool)

const Saves = preload("res://scripts/saves/session_saves.gd")

@export var console_window: Window
@export var profiler_window: Window
@export var saves: Saves

var _window: Window
var _icon: TextureRect
var _audio: Node

func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	tooltip_text = "Открыть меню игры. (Esc)"
	focus_mode = Control.FOCUS_NONE
	_build_button()
	_audio = preload("res://scripts/ui/menu_audio.gd").new()
	add_child(_audio)
	_audio.bind_hover(self)
	pressed.connect(toggle_menu)
	_window = preload("res://scripts/ui/escape_menu_window.gd").new()
	_window.menu_audio = _audio
	_window.console_window = console_window
	_window.profiler_window = profiler_window
	_window.saves = saves
	_window.visible = false
	add_child(_window)
	_window.close_requested.connect(close_menu)

func _build_button() -> void:
	custom_minimum_size = Vector2(42, 42)
	texture_filter = CanvasItem.TEXTURE_FILTER_LINEAR
	var colors := {"normal": Color.TRANSPARENT, "hover": Color(1, 1, 1, 0.06),
		"pressed": Color(1, 1, 1, 0.09), "hover_pressed": Color(1, 1, 1, 0.12)}
	for state in colors:
		var style := StyleBoxFlat.new()
		style.bg_color = colors[state]
		style.set_content_margin_all(0)
		style.border_width_left = 1
		style.border_color = Color(0.38, 0.39, 0.36, 1)
		add_theme_stylebox_override(state, style)
	add_theme_stylebox_override("focus", StyleBoxEmpty.new())
	_icon = TextureRect.new()
	_icon.texture = preload("res://assets/ui/game_menu/hamburger.png")
	_icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	_icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	_icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(_icon)
	_icon.set_anchors_and_offsets_preset(Control.PRESET_CENTER)
	var half_size := Vector2(10, 10)
	_icon.offset_left = -half_size.x
	_icon.offset_right = half_size.x
	_icon.offset_top = -half_size.y
	_icon.offset_bottom = half_size.y

func _process(_delta: float) -> void:
	var tint := Color(0.94, 0.93, 0.86, 0.85)
	if is_pressed():
		tint = Color("#c9c8b9")
	elif is_hovered():
		tint = Color("#ffffff")
	_icon.self_modulate = tint

func is_open() -> bool:
	return _window.visible

func get_menu_audio() -> Node:
	return _audio

func toggle_menu() -> void:
	if is_open():
		close_menu()
	else:
		_audio.play_click()
		set_pressed_no_signal(true)
		_window.show_centered()
		toggled_menu.emit(true)

func close_menu() -> void:
	if not is_open():
		return
	_audio.play_click()
	_window.hide()
	set_pressed_no_signal(false)
	toggled_menu.emit(false)

func _input(event: InputEvent) -> void:
	if _window != null and _window.handle_parent_input(event):
		get_viewport().set_input_as_handled()

func _unhandled_key_input(event: InputEvent) -> void:
	if event.is_action_pressed("ui_cancel") and not event.is_echo():
		get_viewport().set_input_as_handled()
		if not _window.close_frontmost():
			toggle_menu()
