class_name UICheckbox
extends UIButton

@onready var _mark: Label = $Mark

func _ready() -> void:
	super()
	add_theme_font_override("font", _mark.get_theme_font("font"))
	add_theme_font_size_override("font_size", _mark.get_theme_font_size("font_size"))
	var caption_color := _mark.get_theme_color("font_color")
	for state in ["font_color", "font_hover_color", "font_pressed_color", "font_hover_pressed_color", "font_focus_color"]:
		add_theme_color_override(state, caption_color)
	toggled.connect(_update_mark)
	_update_mark(button_pressed)

func set_checked_no_signal(checked: bool) -> void:
	set_pressed_no_signal(checked)
	if is_node_ready():
		_update_mark(checked)

func _update_mark(checked: bool) -> void:
	_mark.text = "[x]" if checked else "[ ]"
