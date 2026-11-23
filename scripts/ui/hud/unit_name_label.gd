extends Label

const MAX_NAME_WIDTH := 240.0

func set_display_name(value: String) -> void:
	text = value
	var width := get_theme_font("font").get_string_size(value, HORIZONTAL_ALIGNMENT_LEFT, -1, get_theme_font_size("font_size")).x
	custom_minimum_size.x = minf(ceilf(width), MAX_NAME_WIDTH)
