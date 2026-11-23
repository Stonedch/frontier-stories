class_name SquadPortrait
extends UIButton

signal portrait_dropped(source: SquadPortrait)

var allow_reordering := false
var drag_enabled := true

@onready var _portrait: TextureRect = $Contents/Portrait
@onready var _member_name: Label = $Contents/MemberName

func set_member_name(display_name: String, max_length := 0) -> void:
	_member_name.text = display_name.left(max_length) if max_length > 0 else display_name
	tooltip_text = display_name

func set_portrait(portrait: Texture2D) -> void:
	_portrait.texture = portrait

func _get_drag_data(_at_position: Vector2) -> Variant:
	if not drag_enabled:
		return null
	var preview := Panel.new()
	preview.name = "SquadPortraitPreview"
	preview.mouse_filter = Control.MOUSE_FILTER_IGNORE
	preview.size = size
	preview.modulate.a = 0.85
	preview.add_theme_stylebox_override("panel", get_theme_stylebox("pressed" if button_pressed else "normal"))
	preview.add_child($Contents.duplicate())
	set_drag_preview(preview)
	return self

func _can_drop_data(_at_position: Vector2, data: Variant) -> bool:
	if not data is SquadPortrait or data == self or data.button_group != button_group:
		return false
	return data.get_parent() != get_parent() or allow_reordering

func _drop_data(at_position: Vector2, data: Variant) -> void:
	if _can_drop_data(at_position, data):
		portrait_dropped.emit(data)
