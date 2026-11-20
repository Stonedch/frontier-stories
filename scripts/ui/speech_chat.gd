extends Panel

const FONT = preload("res://assets/ui/game_menu/NotoSans-Regular.ttf")
const BOLD_FONT = preload("res://assets/ui/game_menu/NotoSans-Bold.ttf")
const MAX_MESSAGES := 200
const SCROLL_STEP := 48.0
const HUD_GAP := 8.0
const MIN_WIDTH := 240.0
const MIN_SQUAD_WIDTH := 120.0
const BOTTOM_BAR_CLEARANCE := 50.0
const PANEL_PADDING := 8.0
const TEXT_COLOR := Color("#ede9de")
const SPEAKER_COLOR := Color("#d9c098")
const TIME_COLOR := Color("#a6aab0")

@export var ecs: ECSController
@export var squad_bar: Control

var _header: Button
var _indicator: Label
var _output: RichTextLabel
var _rows: VBoxContainer
var _bottom_resize_handles: Array[Control] = []
var _expanded_height: float
var _resize_edges := Vector2i.ZERO
var _resize_origin := Vector2.ZERO
var _resize_size := Vector2.ZERO

func _ready() -> void:
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	var panel := StyleBoxFlat.new()
	panel.bg_color = Color(0.10, 0.11, 0.13, 0.90)
	panel.border_color = Color("#4d5153")
	panel.set_border_width_all(1)
	add_theme_stylebox_override("panel", panel)
	_rows = VBoxContainer.new()
	_rows.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_rows.add_theme_constant_override("separation", 6)
	add_child(_rows)
	_rows.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_rows.offset_left = PANEL_PADDING
	_rows.offset_top = PANEL_PADDING
	_rows.offset_right = -PANEL_PADDING
	_rows.offset_bottom = -PANEL_PADDING

	_header = Button.new()
	_header.text = "chat.title"
	_header.alignment = HORIZONTAL_ALIGNMENT_LEFT
	_header.toggle_mode = true
	_header.focus_mode = Control.FOCUS_NONE
	_header.mouse_filter = Control.MOUSE_FILTER_PASS
	_header.custom_minimum_size.y = 26
	_header.add_theme_font_override("font", BOLD_FONT)
	_header.add_theme_font_size_override("font_size", 13)
	for state in ["normal", "hover", "pressed", "hover_pressed"]:
		var style := StyleBoxFlat.new()
		style.bg_color = Color("#303436") if "hover" in state else Color("#24282b")
		style.content_margin_left = 8.0
		_header.add_theme_stylebox_override(state, style)
	_rows.add_child(_header)
	_indicator = Label.new()
	_indicator.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	_indicator.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	_indicator.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_header.add_child(_indicator)
	_indicator.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_indicator.offset_right = -8.0

	_output = RichTextLabel.new()
	_output.custom_minimum_size.y = 80
	_output.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_output.scroll_following = true
	_output.focus_mode = Control.FOCUS_NONE
	_output.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_output.get_v_scroll_bar().focus_mode = Control.FOCUS_NONE
	_output.add_theme_font_override("normal_font", FONT)
	_output.add_theme_font_override("bold_font", BOLD_FONT)
	_output.add_theme_font_size_override("normal_font_size", 13)
	_output.add_theme_font_size_override("bold_font_size", 13)
	_output.add_theme_color_override("default_color", TEXT_COLOR)
	_output.add_theme_constant_override("line_separation", 4)
	_rows.add_child(_output)
	_expanded_height = _rows.get_combined_minimum_size().y + PANEL_PADDING * 2.0

	_add_resize_handle(Vector2i(1, 0), Control.CURSOR_HSIZE, Vector2.ZERO, Vector2(0, 1),
		Rect2(0, 0, 6, 0))
	_add_resize_handle(Vector2i(0, 1), Control.CURSOR_VSIZE, Vector2(0, 1), Vector2.ONE,
		Rect2(12, -6, -12, 6))
	_add_resize_handle(Vector2i.ONE, Control.CURSOR_BDIAGSIZE, Vector2(0, 1), Vector2(0, 1),
		Rect2(0, -12, 12, 12))
	get_window().focus_exited.connect(_stop_resize)
	_header.set_pressed_no_signal(true)
	_header.toggled.connect(_set_expanded)
	_set_expanded(true)
	ecs.unit_spoke.connect(_append_message)

func _input(event: InputEvent) -> void:
	if _resize_edges != Vector2i.ZERO:
		if event is InputEventMouseMotion:
			_resize_to(event.position)
			get_viewport().set_input_as_handled()
			return
		if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and not event.pressed:
			_stop_resize()
			return
	if not event is InputEventMouseButton or not event.pressed or GameSettings.is_rebinding():
		return
	if event.button_index not in [MOUSE_BUTTON_WHEEL_UP, MOUSE_BUTTON_WHEEL_DOWN]:
		return
	if not _output.is_visible_in_tree() or not _output.get_global_rect().has_point(event.position):
		return
	var scrollbar := _output.get_v_scroll_bar()
	if not scrollbar.is_visible_in_tree():
		return
	var hovered := get_viewport().gui_get_hovered_control()
	if hovered != null and hovered != scrollbar:
		return
	var direction := -1.0 if event.button_index == MOUSE_BUTTON_WHEEL_UP else 1.0
	scrollbar.value += direction * SCROLL_STEP * event.factor
	get_viewport().set_input_as_handled()

func _add_resize_handle(edges: Vector2i, cursor: Control.CursorShape,
		first_anchor: Vector2, last_anchor: Vector2, rect: Rect2) -> void:
	var handle := Control.new()
	handle.mouse_default_cursor_shape = cursor
	add_child(handle)
	handle.anchor_left = first_anchor.x
	handle.anchor_top = first_anchor.y
	handle.anchor_right = last_anchor.x
	handle.anchor_bottom = last_anchor.y
	handle.offset_left = rect.position.x
	handle.offset_top = rect.position.y
	handle.offset_right = rect.end.x
	handle.offset_bottom = rect.end.y
	handle.gui_input.connect(_begin_resize.bind(handle, edges))
	if edges.y != 0:
		_bottom_resize_handles.append(handle)

func _begin_resize(event: InputEvent, handle: Control, edges: Vector2i) -> void:
	if not event is InputEventMouseButton or event.button_index != MOUSE_BUTTON_LEFT or not event.pressed:
		return
	_resize_edges = edges
	_resize_origin = handle.get_global_transform() * event.position
	_resize_size = size
	handle.accept_event()

func _resize_to(pointer: Vector2) -> void:
	var delta := pointer - _resize_origin
	if _resize_edges.x != 0:
		var max_width := maxf(MIN_WIDTH, get_viewport_rect().size.x - MIN_SQUAD_WIDTH - HUD_GAP * 3)
		var width := clampf(_resize_size.x - delta.x, MIN_WIDTH, max_width)
		offset_left = offset_right - width
		squad_bar.offset_right = offset_left - HUD_GAP
	if _resize_edges.y != 0:
		var min_height := _rows.get_combined_minimum_size().y + PANEL_PADDING * 2.0
		var max_height := maxf(min_height, get_viewport_rect().size.y - position.y - BOTTOM_BAR_CLEARANCE)
		_expanded_height = clampf(_resize_size.y + delta.y, min_height, max_height)
		size.y = _expanded_height

func _stop_resize() -> void:
	_resize_edges = Vector2i.ZERO

func _set_expanded(expanded: bool) -> void:
	_output.visible = expanded
	_indicator.text = "−" if expanded else "+"
	_header.tooltip_text = "chat.hide" if expanded else "chat.show"
	for handle in _bottom_resize_handles:
		handle.visible = expanded
	size.y = _expanded_height if expanded else _rows.get_combined_minimum_size().y + PANEL_PADDING * 2.0

func _append_message(speaker: String, message: String) -> void:
	if _output.get_total_character_count() > 0:
		_output.newline()
	_output.push_color(TIME_COLOR)
	_output.add_text("[%s] " % Time.get_time_string_from_system())
	_output.pop()
	_output.push_color(SPEAKER_COLOR)
	_output.push_bold()
	_output.add_text(speaker + ": ")
	_output.pop()
	_output.pop()
	_output.add_text(message)
	if _output.get_paragraph_count() > MAX_MESSAGES:
		_output.remove_paragraph(0)
