extends Window

# Shared window frame, controls and button styling for game menus.
const BUTTON_TEXTURE = preload("res://assets/ui/game_menu/button.png")
const FONT = preload("res://assets/ui/game_menu/NotoSans-Regular.ttf")
const BOLD_FONT = preload("res://assets/ui/game_menu/NotoSans-Bold.ttf")
# Exactly one window owns a drag, even when the pointer crosses other windows.
static var _capture_owner: Window
static var _window_order: Array[Window] = []
var _dragging := false
var _drag_origin := Vector2i.ZERO
var menu_audio: Node
var _resize_edges := Vector2i.ZERO
var _resize_origin := Rect2i()
var _resize_mouse := Vector2.ZERO

var content: PanelContainer
var preferred_size := Vector2i.ZERO

func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	_window_order.append(self)
	if menu_audio == null:
		menu_audio = preload("res://scripts/ui/menu_audio.gd").new()
		add_child(menu_audio)
	borderless = true
	# Custom border handles own resizing; disable the engine's competing handles.
	unresizable = true
	transient = false
	exclusive = false
	# Keep keyboard and world mouse commands on the main viewport.
	# grab_focus() still raises embedded windows with this flag.
	unfocusable = true
	window_input.connect(_on_window_interaction)
	_configure_window()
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
	content = PanelContainer.new()
	var body := content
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
	_build_content(body)
	min_size = Vector2i(root.get_combined_minimum_size().ceil()).max(min_size)
	size = min_size.max(preferred_size)
	_add_resize_handles()
	visibility_changed.connect(func():
		_end_drag()
		if not visible:
			var owner := gui_get_focus_owner()
			if owner is LineEdit or owner is TextEdit:
				owner.release_focus()
	)

func _configure_window() -> void:
	pass

func _build_content(_body: PanelContainer) -> void:
	pass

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
		var thickness := 10.0 if edges.x != 0 and edges.y != 0 else 6.0
		handle.offset_left = -thickness if edges.x > 0 else (10.0 if edges.x == 0 else 0.0)
		handle.offset_right = thickness if edges.x < 0 else (-10.0 if edges.x == 0 else 0.0)
		handle.offset_top = -thickness if edges.y > 0 else (10.0 if edges.y == 0 else 0.0)
		handle.offset_bottom = thickness if edges.y < 0 else (-10.0 if edges.y == 0 else 0.0)
		if edges.x == 0:
			handle.mouse_default_cursor_shape = Control.CURSOR_VSIZE
		elif edges.y == 0:
			handle.mouse_default_cursor_shape = Control.CURSOR_HSIZE
		else:
			handle.mouse_default_cursor_shape = Control.CURSOR_FDIAGSIZE if edges.x == edges.y else Control.CURSOR_BDIAGSIZE
		handle.gui_input.connect(_on_resize_input.bind(edges))

func _on_resize_input(event: InputEvent, edges: Vector2i) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and event.pressed:
		_begin_drag(Vector2(position) + event.global_position, edges)
		set_input_as_handled()

func _begin_drag(pointer: Vector2, edges: Vector2i) -> void:
	bring_to_front()
	_capture_owner = self
	_dragging = edges == Vector2i.ZERO
	_resize_edges = edges
	_resize_origin = Rect2i(position, size)
	_drag_origin = position
	_resize_mouse = pointer

func _end_drag() -> void:
	_dragging = false
	_resize_edges = Vector2i.ZERO
	if _capture_owner == self:
		_capture_owner = null

func handle_parent_input(event: InputEvent) -> bool:
	# The main viewport receives events outside embedded windows.
	return _route_drag_input(event, Vector2.ZERO)

func _route_drag_input(event: InputEvent, viewport_origin: Vector2) -> bool:
	if not is_instance_valid(_capture_owner):
		return false
	if event is InputEventMouseMotion:
		_capture_owner._update_drag(viewport_origin + event.position)
		return true
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		if not event.pressed:
			_capture_owner._update_drag(viewport_origin + event.position)
			_capture_owner._end_drag()
		return true
	return false

func _update_drag(pointer: Vector2) -> void:
	var delta := Vector2i((pointer - _resize_mouse).round())
	if _dragging:
		position = _drag_origin + delta
	else:
		_resize_by(delta)

func _exit_tree() -> void:
	_end_drag()
	_window_order.erase(self)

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
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and event.pressed:
		_begin_drag(Vector2(position) + event.global_position, Vector2i.ZERO)
		set_input_as_handled()

func bring_to_front() -> void:
	if visible:
		for other in _window_order:
			if is_instance_valid(other) and other != self:
				var owner := other.gui_get_focus_owner()
				if owner is LineEdit or owner is TextEdit:
					owner.release_focus()
		_window_order.erase(self)
		_window_order.append(self)
		grab_focus()

func _on_window_interaction(event: InputEvent) -> void:
	if GameSettings.capture_event(event):
		set_input_as_handled()
		return
	if event.is_action_pressed("ui_cancel") and not event.is_echo():
		set_input_as_handled()
		close_requested.emit()
		return
	# A captured drag may pass over this window while resizing another one.
	if _route_drag_input(event, Vector2(position)):
		set_input_as_handled()
		return
	if event is InputEventMouseButton and event.pressed:
		bring_to_front()

func show_centered() -> void:
	position = Vector2i((get_tree().root.get_visible_rect().size - Vector2(size)) * 0.5)
	show()
	bring_to_front()

func close_frontmost() -> bool:
	for index in range(_window_order.size() - 1, -1, -1):
		var window := _window_order[index]
		if is_instance_valid(window) and window.visible:
			window.close_requested.emit()
			return true
	return false

func show_near(screen_position: Vector2) -> void:
	var viewport_size := get_tree().root.get_visible_rect().size
	var maximum := (viewport_size - Vector2(size)).max(Vector2.ZERO)
	position = Vector2i((screen_position + Vector2(12, 12)).clamp(Vector2.ZERO, maximum))
	show()
	bring_to_front()

static func release_text_focus_outside(screen_position: Vector2) -> void:
	for window in _window_order:
		if not is_instance_valid(window) or not window.visible:
			continue
		var owner := window.gui_get_focus_owner()
		if (owner is LineEdit or owner is TextEdit) and not Rect2(Vector2(window.position), Vector2(window.size)).has_point(screen_position):
			owner.release_focus()

static func route_text_input(event: InputEvent) -> bool:
	if not event is InputEventKey:
		return false
	for index in range(_window_order.size() - 1, -1, -1):
		var window := _window_order[index]
		if not is_instance_valid(window) or not window.visible:
			continue
		var owner := window.gui_get_focus_owner()
		if owner is LineEdit or owner is TextEdit:
			if event.is_action_pressed("ui_cancel") and not event.is_echo():
				window.close_requested.emit()
				return true
			window.push_input(event, true)
			return true
		return false
	return false
