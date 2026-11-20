extends Panel

const FONT = preload("res://assets/ui/game_menu/NotoSans-Regular.ttf")
const BOLD_FONT = preload("res://assets/ui/game_menu/NotoSans-Bold.ttf")
const GameClock = preload("res://scripts/time/game_clock.gd")
const BackgroundMusic = preload("res://scripts/audio/background_music.gd")
const MAX_MESSAGES := 200
const SCROLL_STEP := 48.0
const HUD_GAP := 8.0
const MIN_WIDTH := 240.0
const MIN_SQUAD_WIDTH := 120.0
const BOTTOM_BAR_CLEARANCE := 50.0
const PANEL_PADDING := 8.0
const HEADER_HEIGHT := 26.0
const TOP_ROW_HEIGHT := 24.0
const MINIMAP_HEIGHT := 144.0
const COLLAPSED_HEIGHT := HEADER_HEIGHT + PANEL_PADDING * 2.0
const TEXT_COLOR := Color("#ede9de")
const SPEAKER_COLOR := Color("#d9c098")
const TIME_COLOR := Color("#a6aab0")

@export var ecs: ECSController
@export var squad_bar: Control
@export var game_clock: GameClock
@export var background_music: BackgroundMusic

@onready var _minimap: Panel = $Minimap
@onready var _minimap_rows: VBoxContainer = $Minimap/Rows
@onready var _map_canvas: Control = $Minimap/Rows/MapCanvas

var _header: Button
var _indicator: Label
var _output: RichTextLabel
var _rows: VBoxContainer
var _date_label: Label
var _speed_controls: HBoxContainer
var _speed_buttons: Dictionary[float, Button] = {}
var _player: Panel
var _player_rows: VBoxContainer
var _player_header: Button
var _player_indicator: Label
var _track_title: Label
var _transport: HBoxContainer
var _playback_button: Button
var _playback_icon: Control
var _minimap_header: Button
var _minimap_indicator: Label
var _guide: Panel
var _guide_header: Button
var _guide_indicator: Label
var _bottom_resize_handles: Array[Control] = []
var _guide_resize_handles: Array[Control] = []
var _min_expanded_height: float
var _expanded_height: float
var _guide_expanded_height: float
var _resize_edges := Vector2i.ZERO
var _resizing_guide := false
var _resize_origin := Vector2.ZERO
var _resize_size := Vector2.ZERO
var _resize_total_height: float

func _ready() -> void:
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	var panel := StyleBoxFlat.new()
	panel.bg_color = Color(0.10, 0.11, 0.13, 0.90)
	panel.border_color = Color("#4d5153")
	panel.set_border_width_all(1)
	add_theme_stylebox_override("panel", panel)
	_date_label = Label.new()
	_date_label.name = "GameDate"
	_date_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_date_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	_date_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_date_label.add_theme_font_override("font", BOLD_FONT)
	_date_label.add_theme_font_size_override("font_size", 12)
	_date_label.add_theme_color_override("font_color", TEXT_COLOR)
	_date_label.add_theme_stylebox_override("normal", panel)
	add_child(_date_label)
	_date_label.set_anchors_and_offsets_preset(Control.PRESET_TOP_WIDE)
	game_clock.hour_changed.connect(_update_date)
	_update_date()
	_add_speed_controls()
	_add_player_panel(panel)
	_add_minimap_header(panel)
	_rows = _add_panel_rows(self)

	_header = _make_header("chat.title")
	_rows.add_child(_header)
	_indicator = _add_indicator(_header)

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
	_min_expanded_height = _rows.get_combined_minimum_size().y + PANEL_PADDING * 2.0
	_expanded_height = _min_expanded_height
	_guide_expanded_height = _min_expanded_height

	_guide = Panel.new()
	_guide.name = "Guide"
	_guide.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_guide.add_theme_stylebox_override("panel", panel)
	add_child(_guide)
	_guide.anchor_top = 1.0
	_guide.anchor_right = 1.0
	_guide.anchor_bottom = 1.0
	_guide.offset_top = HUD_GAP
	_guide_header = _make_header("guide.title")
	_guide.add_child(_guide_header)
	_guide_header.anchor_right = 1.0
	_guide_header.offset_left = PANEL_PADDING
	_guide_header.offset_right = -PANEL_PADDING
	_guide_header.offset_top = PANEL_PADDING
	_guide_header.offset_bottom = PANEL_PADDING + HEADER_HEIGHT
	_guide_indicator = _add_indicator(_guide_header)

	_bottom_resize_handles = _add_resize_handles(self)
	_guide_resize_handles = _add_resize_handles(_guide)
	get_window().focus_exited.connect(_stop_resize)
	get_viewport().size_changed.connect(_update_panel_heights)
	_header.set_pressed_no_signal(true)
	_header.toggled.connect(_set_expanded)
	_guide_header.toggled.connect(_set_guide_expanded)
	_set_expanded(true)
	_set_guide_expanded(false)
	_set_player_expanded(false)
	_set_minimap_expanded(true)
	ecs.unit_spoke.connect(_append_message)

func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and _date_label != null:
		_update_date()

func _update_date() -> void:
	var date := game_clock.get_calendar()
	_date_label.text = tr("calendar.date") % [date.year, tr(date.season), date.day, date.hour]

func _add_speed_controls() -> void:
	_speed_controls = HBoxContainer.new()
	_speed_controls.name = "GameSpeed"
	_speed_controls.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_speed_controls.add_theme_constant_override("separation", 4)
	add_child(_speed_controls)
	_speed_controls.set_anchors_and_offsets_preset(Control.PRESET_TOP_WIDE)
	var group := ButtonGroup.new()
	var normal := StyleBoxFlat.new()
	normal.bg_color = Color("#24282b")
	var hover := StyleBoxFlat.new()
	hover.bg_color = Color("#303436")
	var selected := StyleBoxFlat.new()
	selected.bg_color = Color("#4a5149")
	for multiplier: float in GameClock.SPEEDS:
		var button := Button.new()
		button.text = String.num(multiplier, 1).trim_suffix(".0") + "x"
		button.focus_mode = Control.FOCUS_NONE
		button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		button.toggle_mode = true
		button.button_group = group
		button.add_theme_font_override("font", BOLD_FONT)
		button.add_theme_font_size_override("font_size", 12)
		button.add_theme_color_override("font_pressed_color", Color("#f5e4bc"))
		button.add_theme_stylebox_override("normal", normal)
		button.add_theme_stylebox_override("hover", hover)
		button.add_theme_stylebox_override("pressed", selected)
		button.add_theme_stylebox_override("hover_pressed", selected)
		button.pressed.connect(game_clock.set_speed.bind(multiplier))
		_speed_controls.add_child(button)
		_speed_buttons[multiplier] = button
	game_clock.speed_changed.connect(_update_speed_buttons)
	_update_speed_buttons(game_clock.speed)

func _update_speed_buttons(multiplier: float) -> void:
	for option: float in _speed_buttons:
		_speed_buttons[option].set_pressed_no_signal(option == multiplier)

func _unhandled_input(event: InputEvent) -> void:
	if not GameSettings.is_rebinding() and event.is_action_pressed("toggle_pause", false, true):
		game_clock.toggle_pause()
		get_viewport().set_input_as_handled()

func _add_panel_rows(target: Panel) -> VBoxContainer:
	var rows := VBoxContainer.new()
	target.add_child(rows)
	_configure_panel_rows(rows)
	return rows

func _configure_panel_rows(rows: VBoxContainer) -> void:
	rows.mouse_filter = Control.MOUSE_FILTER_IGNORE
	rows.add_theme_constant_override("separation", 6)
	rows.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	rows.offset_left = PANEL_PADDING
	rows.offset_top = PANEL_PADDING
	rows.offset_right = -PANEL_PADDING
	rows.offset_bottom = -PANEL_PADDING

func _add_player_panel(panel: StyleBoxFlat) -> void:
	_player = Panel.new()
	_player.name = "Player"
	_player.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_player.add_theme_stylebox_override("panel", panel)
	add_child(_player)
	_player.set_anchors_and_offsets_preset(Control.PRESET_TOP_WIDE)
	_player_rows = _add_panel_rows(_player)
	_player_header = _make_header("player.title")
	_player_rows.add_child(_player_header)
	_player_indicator = _add_indicator(_player_header)
	_player_header.toggled.connect(_set_player_expanded)
	_track_title = Label.new()
	_track_title.name = "TrackTitle"
	_track_title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_track_title.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_track_title.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	_track_title.add_theme_font_override("font", FONT)
	_track_title.add_theme_font_size_override("font_size", 13)
	_track_title.add_theme_color_override("font_color", TEXT_COLOR)
	_player_rows.add_child(_track_title)
	_transport = HBoxContainer.new()
	_transport.name = "Transport"
	_transport.alignment = BoxContainer.ALIGNMENT_CENTER
	_transport.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_transport.add_theme_constant_override("separation", 6)
	_player_rows.add_child(_transport)
	_add_transport_button(&"Previous", "player.previous", background_music.skip.bind(-1))
	_playback_button = _add_transport_button(&"Playback", "player.pause", background_music.toggle_playback)
	_playback_icon = _playback_button.get_node("Icon")
	_add_transport_button(&"Next", "player.next", background_music.skip.bind(1))
	background_music.playback_changed.connect(_update_playback_button)
	_add_left_resize_handle(_player)

func _add_minimap_header(panel: StyleBoxFlat) -> void:
	_minimap.add_theme_stylebox_override("panel", panel)
	_configure_panel_rows(_minimap_rows)
	_map_canvas.custom_minimum_size.y = MINIMAP_HEIGHT
	_minimap_header = _make_header("minimap.title")
	_minimap_rows.add_child(_minimap_header)
	_minimap_rows.move_child(_minimap_header, 0)
	_minimap_indicator = _add_indicator(_minimap_header)
	_minimap_header.set_pressed_no_signal(true)
	_minimap_header.toggled.connect(_set_minimap_expanded)
	_add_left_resize_handle(_minimap)

func _add_transport_button(kind: StringName, tooltip: String, action: Callable) -> Button:
	var button := _make_header("")
	button.name = kind
	button.toggle_mode = false
	button.tooltip_text = tooltip
	button.custom_minimum_size.x = 38.0
	button.pressed.connect(action)
	_transport.add_child(button)
	var icon := Control.new()
	icon.name = "Icon"
	icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	button.add_child(icon)
	icon.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	icon.draw.connect(_draw_transport_icon.bind(icon, kind))
	return button

func _draw_transport_icon(icon: Control, kind: StringName) -> void:
	var center := (icon.size * 0.5).floor()
	if kind == &"Playback" and background_music.is_music_playing():
		icon.draw_rect(Rect2(center + Vector2(-5, -6), Vector2(3, 12)), TEXT_COLOR)
		icon.draw_rect(Rect2(center + Vector2(2, -6), Vector2(3, 12)), TEXT_COLOR)
		return
	var direction := -1.0 if kind == &"Previous" else 1.0
	var points := PackedVector2Array([
		center + Vector2(-5 * direction, -6),
		center + Vector2(5 * direction, 0),
		center + Vector2(-5 * direction, 6),
	])
	icon.draw_colored_polygon(points, TEXT_COLOR)
	if kind != &"Playback":
		var bar := center + Vector2(7 * direction - 1, -6)
		icon.draw_rect(Rect2(bar, Vector2(2, 12)), TEXT_COLOR)

func _set_player_expanded(expanded: bool) -> void:
	_track_title.visible = expanded
	_transport.visible = expanded
	_player_indicator.text = "−" if expanded else "+"
	_player_header.tooltip_text = "player.hide" if expanded else "player.show"
	_update_playback_button()
	_layout_top_panels()

func _set_minimap_expanded(expanded: bool) -> void:
	_map_canvas.visible = expanded
	_minimap_indicator.text = "−" if expanded else "+"
	_minimap_header.tooltip_text = "minimap.hide" if expanded else "minimap.show"
	_layout_top_panels()

func _layout_top_panels() -> void:
	var player_height := _player_rows.get_combined_minimum_size().y + PANEL_PADDING * 2.0
	var minimap_height := _minimap_rows.get_combined_minimum_size().y + PANEL_PADDING * 2.0
	var above_minimap := minimap_height + HUD_GAP
	var above_events := above_minimap + player_height + HUD_GAP
	var row_stride := TOP_ROW_HEIGHT + HUD_GAP
	_minimap.offset_top = -above_minimap
	_minimap.offset_bottom = -HUD_GAP
	_player.offset_top = -above_events
	_player.offset_bottom = -above_minimap - HUD_GAP
	_speed_controls.offset_top = -above_events - row_stride
	_speed_controls.offset_bottom = _speed_controls.offset_top + TOP_ROW_HEIGHT
	_date_label.offset_top = _speed_controls.offset_top - row_stride
	_date_label.offset_bottom = _date_label.offset_top + TOP_ROW_HEIGHT
	offset_top = HUD_GAP + above_events + row_stride * 2.0
	_update_panel_heights()

func _update_playback_button() -> void:
	_track_title.text = background_music.get_track_title()
	_playback_button.tooltip_text = "player.pause" if background_music.is_music_playing() else "player.play"
	_playback_icon.queue_redraw()

func _make_header(title: String) -> Button:
	var header := Button.new()
	header.text = title
	header.alignment = HORIZONTAL_ALIGNMENT_LEFT
	header.toggle_mode = true
	header.focus_mode = Control.FOCUS_NONE
	header.mouse_filter = Control.MOUSE_FILTER_PASS
	header.custom_minimum_size.y = HEADER_HEIGHT
	header.add_theme_font_override("font", BOLD_FONT)
	header.add_theme_font_size_override("font_size", 13)
	for state in ["normal", "hover", "pressed", "hover_pressed"]:
		var style := StyleBoxFlat.new()
		style.bg_color = Color("#303436") if "hover" in state else Color("#24282b")
		style.content_margin_left = 8.0
		header.add_theme_stylebox_override(state, style)
	return header

func _add_indicator(header: Button) -> Label:
	var indicator := Label.new()
	indicator.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	indicator.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	indicator.mouse_filter = Control.MOUSE_FILTER_IGNORE
	header.add_child(indicator)
	indicator.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	indicator.offset_right = -8.0
	return indicator

func _add_resize_handles(target: Panel) -> Array[Control]:
	_add_left_resize_handle(target)
	var bottom := _add_resize_handle(target, Vector2i(0, 1), Control.CURSOR_VSIZE, Vector2(0, 1), Vector2.ONE,
		Rect2(12, -6, -12, 6))
	var corner := _add_resize_handle(target, Vector2i.ONE, Control.CURSOR_BDIAGSIZE, Vector2(0, 1), Vector2(0, 1),
		Rect2(0, -12, 12, 12))
	return [bottom, corner]

func _add_left_resize_handle(target: Panel) -> void:
	_add_resize_handle(target, Vector2i(1, 0), Control.CURSOR_HSIZE, Vector2.ZERO, Vector2(0, 1),
		Rect2(0, 0, 6, 0))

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

func _add_resize_handle(target: Panel, edges: Vector2i, cursor: Control.CursorShape,
		first_anchor: Vector2, last_anchor: Vector2, rect: Rect2) -> Control:
	var handle := Control.new()
	handle.mouse_default_cursor_shape = cursor
	target.add_child(handle)
	handle.anchor_left = first_anchor.x
	handle.anchor_top = first_anchor.y
	handle.anchor_right = last_anchor.x
	handle.anchor_bottom = last_anchor.y
	handle.offset_left = rect.position.x
	handle.offset_top = rect.position.y
	handle.offset_right = rect.end.x
	handle.offset_bottom = rect.end.y
	handle.gui_input.connect(_begin_resize.bind(handle, edges))
	return handle

func _begin_resize(event: InputEvent, handle: Control, edges: Vector2i) -> void:
	if not event is InputEventMouseButton or event.button_index != MOUSE_BUTTON_LEFT or not event.pressed:
		return
	_resize_edges = edges
	_resize_origin = handle.get_global_transform() * event.position
	_resizing_guide = handle.get_parent() == _guide
	_resize_size = _guide.size if _resizing_guide else size
	_resize_total_height = size.y + _guide.size.y
	handle.accept_event()

func _resize_to(pointer: Vector2) -> void:
	var delta := pointer - _resize_origin
	if _resize_edges.x != 0:
		var max_width := maxf(MIN_WIDTH, get_viewport_rect().size.x - MIN_SQUAD_WIDTH - HUD_GAP * 3)
		var width := clampf(_resize_size.x - delta.x, MIN_WIDTH, max_width)
		offset_left = offset_right - width
		squad_bar.offset_right = offset_left - HUD_GAP
	if _resize_edges.y == 0:
		return
	if _resizing_guide:
		var max_height := maxf(_min_expanded_height, _available_height() - size.y)
		_guide_expanded_height = clampf(_resize_size.y + delta.y, _min_expanded_height, max_height)
	else:
		_expanded_height = clampf(_resize_size.y + delta.y, _min_expanded_height, _max_events_height())
		if _guide_header.button_pressed:
			_guide_expanded_height = maxf(_min_expanded_height, _resize_total_height - _expanded_height)
	_update_panel_heights()

func _stop_resize() -> void:
	_resize_edges = Vector2i.ZERO

func _set_expanded(expanded: bool) -> void:
	_output.visible = expanded
	_indicator.text = "−" if expanded else "+"
	_header.tooltip_text = "chat.hide" if expanded else "chat.show"
	for handle in _bottom_resize_handles:
		handle.visible = expanded
	_update_panel_heights()

func _set_guide_expanded(expanded: bool) -> void:
	_guide_indicator.text = "−" if expanded else "+"
	_guide_header.tooltip_text = "guide.hide" if expanded else "guide.show"
	for handle in _guide_resize_handles:
		handle.visible = expanded
	_update_panel_heights()

func _available_height() -> float:
	return get_viewport_rect().size.y - position.y - HUD_GAP - BOTTOM_BAR_CLEARANCE

func _max_events_height() -> float:
	var guide_min := _min_expanded_height if _guide_header.button_pressed else COLLAPSED_HEIGHT
	return maxf(_min_expanded_height, _available_height() - guide_min)

func _update_panel_heights() -> void:
	size.y = minf(_expanded_height, _max_events_height()) if _header.button_pressed else COLLAPSED_HEIGHT
	var guide_max := maxf(_min_expanded_height, _available_height() - size.y)
	var guide_height := minf(_guide_expanded_height, guide_max) if _guide_header.button_pressed else COLLAPSED_HEIGHT
	_guide.offset_bottom = HUD_GAP + guide_height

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
