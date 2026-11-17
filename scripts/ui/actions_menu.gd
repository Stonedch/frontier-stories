extends Button

const Actions = preload("res://scripts/ui/action_bar.gd")
@export var actions: Actions

var _window: Window

func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	text = "Действия"
	toggle_mode = true
	add_theme_font_override("font", preload("res://assets/ui/game_menu/NotoSans-Regular.ttf"))
	add_theme_font_size_override("font_size", 12)
	focus_mode = Control.FOCUS_NONE
	custom_minimum_size.x = 110
	for state in ["normal", "hover", "pressed", "hover_pressed"]:
		var style := StyleBoxFlat.new()
		style.bg_color = Color.TRANSPARENT
		if state == "hover":
			style.bg_color = Color(1, 1, 1, 0.06)
		elif state in ["pressed", "hover_pressed"]:
			style.bg_color = Color(1, 1, 1, 0.09)
		style.border_width_right = 1
		style.border_color = Color(0.38, 0.39, 0.36, 1)
		style.content_margin_left = 14
		style.content_margin_right = 14
		add_theme_stylebox_override(state, style)
	add_theme_stylebox_override("focus", StyleBoxEmpty.new())
	add_theme_color_override("font_color", Color(0.94, 0.93, 0.86, 0.85))
	_window = preload("res://scripts/ui/actions_window.gd").new()
	_window.actions = actions
	_window.visible = false
	add_child(_window)
	_window.visibility_changed.connect(func(): set_pressed_no_signal(_window.visible))
	pressed.connect(_toggle_window)

func _toggle_window() -> void:
	if _window.visible:
		_window.hide()
	else:
		_window.open()
