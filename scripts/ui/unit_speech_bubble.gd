extends PanelContainer

const PANEL_TEXTURE = preload("res://assets/ui/speech_bubble/tooltip.png")
const MESSAGE_FONT = preload("res://assets/ui/game_menu/NotoSans-Regular.ttf")
const SPEAKER_FONT = preload("res://assets/ui/game_menu/NotoSans-Bold.ttf")
const FONT_SIZE := 12
const MAX_TEXT_WIDTH := 256.0

func _init(message: String, speaker: String) -> void:
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_theme_stylebox_override("panel", StyleBoxEmpty.new())

	var rows := VBoxContainer.new()
	rows.mouse_filter = Control.MOUSE_FILTER_IGNORE
	rows.add_theme_constant_override("separation", 1)
	add_child(rows)

	var panel := StyleBoxTexture.new()
	panel.texture = PANEL_TEXTURE
	for side in [SIDE_LEFT, SIDE_TOP, SIDE_RIGHT, SIDE_BOTTOM]:
		panel.set_texture_margin(side, 2.0)
	panel.content_margin_left = 9.0
	panel.content_margin_right = 9.0
	panel.content_margin_top = 2.0
	panel.content_margin_bottom = 2.0

	var message_panel := PanelContainer.new()
	message_panel.name = "MessagePanel"
	message_panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	message_panel.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	message_panel.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	message_panel.self_modulate = Color(1, 1, 1, 0.75)
	message_panel.add_theme_stylebox_override("panel", panel)
	rows.add_child(message_panel)
	message_panel.add_child(_make_label("Message", message, MESSAGE_FONT))
	rows.add_child(_make_label("Speaker", speaker, SPEAKER_FONT))

func _make_label(label_name: String, value: String, font: Font) -> Label:
	var label := Label.new()
	label.name = label_name
	label.text = value
	label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	label.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	label.add_theme_font_override("font", font)
	label.add_theme_font_size_override("font_size", FONT_SIZE)
	label.add_theme_color_override("font_color", Color.WHITE)
	var width := font.get_string_size(value, HORIZONTAL_ALIGNMENT_LEFT, -1, FONT_SIZE).x
	label.custom_minimum_size.x = minf(ceilf(width), MAX_TEXT_WIDTH)
	return label
