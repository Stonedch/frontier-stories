extends RefCounted

enum Shape { COMPLETE, TOP_RIGHT, BOTTOM_LEFT, RECTANGLE }

const BUTTON_TEXTURE = preload("res://assets/ui/game_menu/button.png")
const PALETTE := {"normal": "#424665", "hover": "#4f5376", "pressed": "#126128", "disabled": "#2c3046"}
const NEGATIVE_PALETTE := {"normal": "#a00a12", "hover": "#b62124", "pressed": "#880008", "disabled": "#700000"}
const NEGATIVE_META := &"menu_button_negative"
const SHAPE_META := &"menu_button_shape"

static func add_button(container: BoxContainer, button: Button, negative: bool) -> void:
	button.set_meta(NEGATIVE_META, negative)
	_set_shape(button, Shape.COMPLETE)
	var update := _update_layout.bind(container)
	if not container.pre_sort_children.is_connected(update):
		container.pre_sort_children.connect(update)
	container.add_child(button)

static func _update_layout(container: BoxContainer) -> void:
	var group: Array[Button] = []
	var first_cut_is_top_right := container.is_vertical() or container.is_layout_rtl()
	for child in container.get_children():
		if not child is Control or not child.visible:
			continue
		if child is Button and child.has_meta(NEGATIVE_META):
			group.append(child)
		else:
			_shape_group(group, first_cut_is_top_right)
			group.clear()
	_shape_group(group, first_cut_is_top_right)

static func _shape_group(group: Array[Button], first_cut_is_top_right: bool) -> void:
	if group.is_empty():
		return
	if group.size() == 1:
		_set_shape(group[0], Shape.COMPLETE)
		return
	_set_shape(group[0], Shape.TOP_RIGHT if first_cut_is_top_right else Shape.BOTTOM_LEFT)
	for index in range(1, group.size() - 1):
		_set_shape(group[index], Shape.RECTANGLE)
	_set_shape(group[-1], Shape.BOTTOM_LEFT if first_cut_is_top_right else Shape.TOP_RIGHT)

static func _set_shape(button: Button, shape: Shape) -> void:
	if button.get_meta(SHAPE_META, -1) == shape:
		return
	button.set_meta(SHAPE_META, shape)
	var palette := NEGATIVE_PALETTE if button.get_meta(NEGATIVE_META) else PALETTE
	for state in palette:
		button.add_theme_stylebox_override(state, _button_style(shape, Color(palette[state])))

static func _button_style(shape: Shape, tint: Color) -> StyleBoxTexture:
	var style := StyleBoxTexture.new()
	style.texture = BUTTON_TEXTURE
	for side in [SIDE_LEFT, SIDE_TOP, SIDE_RIGHT, SIDE_BOTTOM]:
		style.set_texture_margin(side, 10)
	style.content_margin_left = 14
	style.content_margin_right = 14
	style.content_margin_top = 2
	style.content_margin_bottom = 2
	style.modulate_color = tint
	if shape == Shape.COMPLETE:
		return style
	var atlas := AtlasTexture.new()
	atlas.atlas = BUTTON_TEXTURE
	match shape:
		Shape.TOP_RIGHT:
			atlas.region = Rect2(10, 0, 14, 24)
		Shape.BOTTOM_LEFT:
			atlas.region = Rect2(0, 0, 14, 24)
		Shape.RECTANGLE:
			atlas.region = Rect2(10, 0, 3, 24)
	if shape != Shape.BOTTOM_LEFT:
		style.texture_margin_left = 0
		style.content_margin_left = 8
	if shape != Shape.TOP_RIGHT:
		style.texture_margin_right = 0
		style.content_margin_right = 8
	style.texture = atlas
	return style
