extends RefCounted

const BOLD_FONT = preload("res://assets/ui/game_menu/NotoSans-Bold.ttf")
const HEIGHT := 26.0

static func create(title: String) -> Button:
	var header := Button.new()
	header.text = title
	header.alignment = HORIZONTAL_ALIGNMENT_LEFT
	header.toggle_mode = true
	header.focus_mode = Control.FOCUS_NONE
	header.mouse_filter = Control.MOUSE_FILTER_PASS
	header.custom_minimum_size.y = HEIGHT
	header.add_theme_font_override("font", BOLD_FONT)
	header.add_theme_font_size_override("font_size", 13)
	for state in ["normal", "hover", "pressed", "hover_pressed"]:
		var style := StyleBoxFlat.new()
		style.bg_color = Color("#303436") if "hover" in state else Color("#24282b")
		style.content_margin_left = 8.0
		header.add_theme_stylebox_override(state, style)
	return header

static func add_indicator(header: Button) -> Label:
	var indicator := Label.new()
	indicator.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	indicator.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	indicator.mouse_filter = Control.MOUSE_FILTER_IGNORE
	header.add_child(indicator)
	indicator.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	indicator.offset_right = -8.0
	return indicator
