extends Window

# Port of EscapeMenu.xaml and the Nanotrasen window/button sheetlets.
const BUTTON_TEXTURE = preload("res://assets/ui/game_menu/button.png")
const FONT = preload("res://assets/ui/game_menu/NotoSans-Regular.ttf")
const BOLD_FONT = preload("res://assets/ui/game_menu/NotoSans-Bold.ttf")
var _dragging := false
var _drag_start := Vector2.ZERO
var menu_audio: Node
var _resize_edges := Vector2i.ZERO
var _resize_origin := Rect2i()
var _resize_mouse := Vector2.ZERO

func _ready() -> void:
	title = "Игровое меню"
	borderless = true
	unresizable = false
	transient = true
	exclusive = false
	unfocusable = true
	var theme_override := Theme.new()
	theme_override.default_font = FONT
	theme_override.default_font_size = 12
	theme_override.set_font("font", "TooltipLabel", FONT)
	theme = theme_override
	var root := VBoxContainer.new()
	root.add_theme_constant_override("separation", 0)
	root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(root)
	var header := PanelContainer.new()
	header.custom_minimum_size.y = 26
	var header_style := StyleBoxFlat.new()
	header_style.bg_color = Color("#25252a")
	header_style.content_margin_bottom = 0
	header.add_theme_stylebox_override("panel", header_style)
	header.gui_input.connect(_drag_header)
	root.add_child(header)
	var row := HBoxContainer.new()
	row.mouse_filter = Control.MOUSE_FILTER_PASS
	header.add_child(row)
	var label := Label.new()
	label.text = title
	label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	label.add_theme_font_override("font", BOLD_FONT)
	label.add_theme_font_size_override("font_size", 14)
	label.add_theme_color_override("font_color", Color("#a88b5e"))
	label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var title_margin := MarginContainer.new()
	title_margin.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	title_margin.add_theme_constant_override("margin_left", 8)
	title_margin.mouse_filter = Control.MOUSE_FILTER_PASS
	row.add_child(title_margin)
	title_margin.add_child(label)
	var close_margin := MarginContainer.new()
	for side in ["left", "right", "top", "bottom"]:
		close_margin.add_theme_constant_override("margin_" + side, 3)
	row.add_child(close_margin)
	var close := TextureButton.new()
	close.texture_normal = preload("res://assets/ui/game_menu/cross.png")
	close.self_modulate = Color("#444444")
	close.mouse_entered.connect(func(): close.self_modulate = Color("#b62124"))
	close.mouse_exited.connect(func(): close.self_modulate = Color("#444444"))
	close.pressed.connect(func(): close_requested.emit())
	close.tooltip_text = "Закрыть (Esc)"
	close_margin.add_child(close)
	menu_audio.bind_hover(close)
	var body := PanelContainer.new()
	body.size_flags_vertical = Control.SIZE_EXPAND_FILL
	var background := StyleBoxTexture.new()
	background.texture = preload("res://assets/ui/game_menu/window_background.png")
	for side in [SIDE_LEFT, SIDE_RIGHT, SIDE_BOTTOM]:
		background.set_texture_margin(side, 2)
		background.set_expand_margin(side, 2)
	background.content_margin_left = 8
	background.content_margin_right = 8
	background.content_margin_top = 8
	background.content_margin_bottom = 8
	body.add_theme_stylebox_override("panel", background)
	root.add_child(body)
	var column := VBoxContainer.new()
	column.custom_minimum_size.x = 150
	column.add_theme_constant_override("separation", 4)
	body.add_child(column)
	_add_button(column, "Руководство")
	_add_separator(column)
	_add_button(column, "Wiki", "OpenLeft")
	_add_button(column, "Обновления", "OpenBoth")
	_add_button(column, "Обратная связь", "OpenRight")
	_add_separator(column)
	_add_button(column, "Настройки")
	_add_separator(column)
	_add_button(column, "Отключиться", "OpenLeft", true)
	var quit := _add_button(column, "Выйти", "OpenRight", true, true)
	quit.pressed.connect(menu_audio.quit_with_sound)
	size = Vector2i(root.get_combined_minimum_size().ceil())
	min_size = size
	_add_resize_handles()
	visibility_changed.connect(func():
		_dragging = false
		_resize_edges = Vector2i.ZERO
	)

func _add_resize_handles() -> void:
	# Borderless windows need their own resize hit areas.
	for edges in [Vector2i(-1, 0), Vector2i(1, 0), Vector2i(0, -1), Vector2i(0, 1),
		Vector2i(-1, -1), Vector2i(1, -1), Vector2i(-1, 1), Vector2i(1, 1)]:
		var handle := Control.new()
		handle.name = "Resize_%s_%s" % [edges.x, edges.y]
		add_child(handle)
		handle.anchor_left = 0.0 if edges.x <= 0 else 1.0
		handle.anchor_right = 1.0 if edges.x >= 0 else 0.0
		handle.anchor_top = 0.0 if edges.y <= 0 else 1.0
		handle.anchor_bottom = 1.0 if edges.y >= 0 else 0.0
		var thickness := 8.0 if edges.x != 0 and edges.y != 0 else 4.0
		handle.offset_left = -thickness if edges.x > 0 else (4.0 if edges.x == 0 else 0.0)
		handle.offset_right = thickness if edges.x < 0 else (-4.0 if edges.x == 0 else 0.0)
		handle.offset_top = -thickness if edges.y > 0 else (4.0 if edges.y == 0 else 0.0)
		handle.offset_bottom = thickness if edges.y < 0 else (-4.0 if edges.y == 0 else 0.0)
		if edges.x == 0:
			handle.mouse_default_cursor_shape = Control.CURSOR_VSIZE
		elif edges.y == 0:
			handle.mouse_default_cursor_shape = Control.CURSOR_HSIZE
		else:
			handle.mouse_default_cursor_shape = Control.CURSOR_FDIAGSIZE if edges.x == edges.y else Control.CURSOR_BDIAGSIZE
		handle.gui_input.connect(_on_resize_input.bind(edges))

func _on_resize_input(event: InputEvent, edges: Vector2i) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		_resize_edges = edges if event.pressed else Vector2i.ZERO
		_resize_origin = Rect2i(position, size)
		_resize_mouse = Vector2(position) + event.global_position
		set_input_as_handled()
	elif event is InputEventMouseMotion and _resize_edges != Vector2i.ZERO:
		_resize_by(Vector2i(Vector2(position) + event.global_position - _resize_mouse))
		set_input_as_handled()

func handle_parent_input(event: InputEvent) -> bool:
	# Embedded windows stop receiving motion as soon as the pointer leaves them.
	# Continue an existing drag using events delivered to the parent viewport.
	if not visible or _resize_edges == Vector2i.ZERO:
		return false
	if event is InputEventMouseMotion:
		_resize_by(Vector2i(event.global_position - _resize_mouse))
		return true
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		if not event.pressed:
			_resize_edges = Vector2i.ZERO
		return true
	return false

func _resize_by(delta: Vector2i) -> void:
	var next_position := _resize_origin.position
	var next_size := _resize_origin.size
	for axis in [0, 1]:
		if _resize_edges[axis] == 0:
			continue
		next_size[axis] = maxi(min_size[axis], _resize_origin.size[axis] + delta[axis] * _resize_edges[axis])
		if _resize_edges[axis] < 0:
			next_position[axis] += _resize_origin.size[axis] - next_size[axis]
	position = next_position
	size = next_size

func _add_button(column: VBoxContainer, caption: String, shape := "", negative := false, available := false) -> Button:
	var button := Button.new()
	button.text = caption
	button.disabled = not available
	button.focus_mode = Control.FOCUS_NONE
	button.add_theme_color_override("font_color", Color("#ffffff"))
	button.add_theme_color_override("font_disabled_color", Color("#e5e5e581"))
	var palette := {"normal": "#424665", "hover": "#4f5376", "pressed": "#126128", "disabled": "#2c3046"}
	if negative:
		palette = {"normal": "#a00a12", "hover": "#b62124", "pressed": "#880008", "disabled": "#700000"}
	for state in palette:
		button.add_theme_stylebox_override(state, _button_style(shape, Color(palette[state])))
	button.add_theme_stylebox_override("focus", StyleBoxEmpty.new())
	if not available:
		button.tooltip_text = "Этот раздел ещё не реализован в GodotStation."
	column.add_child(button)
	menu_audio.bind_hover(button)
	return button

func _button_style(shape: String, tint: Color) -> StyleBoxTexture:
	var style := StyleBoxTexture.new()
	style.texture = BUTTON_TEXTURE
	for side in [SIDE_LEFT, SIDE_TOP, SIDE_RIGHT, SIDE_BOTTOM]:
		style.set_texture_margin(side, 10)
	style.content_margin_left = 14
	style.content_margin_right = 14
	style.content_margin_top = 2
	style.content_margin_bottom = 2
	if not shape.is_empty():
		var atlas := AtlasTexture.new()
		atlas.atlas = BUTTON_TEXTURE
		match shape:
			"OpenLeft":
				atlas.region = Rect2(10, 0, 14, 24)
				style.texture_margin_left = 0
				style.content_margin_left = 8
			"OpenRight":
				atlas.region = Rect2(0, 0, 14, 24)
				style.texture_margin_right = 0
				style.content_margin_right = 8
			"OpenBoth":
				atlas.region = Rect2(10, 0, 3, 24)
				style.texture_margin_left = 0
				style.texture_margin_right = 0
				style.content_margin_left = 8
				style.content_margin_right = 8
		style.texture = atlas
	style.modulate_color = tint
	return style

func _add_separator(column: VBoxContainer) -> void:
	var margin := MarginContainer.new()
	margin.add_theme_constant_override("margin_top", 3)
	margin.add_theme_constant_override("margin_bottom", 2)
	var line := ColorRect.new()
	line.color = Color("#444550")
	line.custom_minimum_size.y = 2
	line.mouse_filter = Control.MOUSE_FILTER_IGNORE
	margin.add_child(line)
	column.add_child(margin)

func _drag_header(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		_dragging = event.pressed
		_drag_start = event.position
	elif event is InputEventMouseMotion and _dragging:
		position += Vector2i(event.position - _drag_start)
