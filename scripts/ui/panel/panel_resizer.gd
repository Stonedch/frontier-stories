class_name PanelResizer
extends Control

@export var body: Control
@export var minimum_width := 280.0
@export var minimum_body_height := 120.0
@export var adjacent_gap := 16.0
@export var footer_clearance := 28.0

var _adjacent_control: Control
var _column: Control
var _panel_above: PanelResizer
var _panel_below: PanelResizer
var _preferred_size: Vector2
var _resize_edges := Vector2i.ZERO
var _resize_origin := Vector2.ZERO
var _resize_size := Vector2.ZERO

@onready var _panel := get_parent() as PanelContainer
@onready var _left_handle: Control = $Left
@onready var _bottom_handle: Control = $Bottom
@onready var _corner_handle: Control = $Corner

func _ready() -> void:
	set_process_input(false)
	_preferred_size = Vector2(_panel.custom_minimum_size.x, body.custom_minimum_size.y)
	_left_handle.gui_input.connect(_begin_resize.bind(_left_handle, Vector2i(1, 0)))
	_bottom_handle.gui_input.connect(_begin_resize.bind(_bottom_handle, Vector2i(0, 1)))
	_corner_handle.gui_input.connect(_begin_resize.bind(_corner_handle, Vector2i.ONE))
	body.visibility_changed.connect(_on_body_visibility_changed)
	var parent_control := _panel.get_parent_control()
	if parent_control != null:
		parent_control.resized.connect(_apply_size)
	else:
		get_viewport().size_changed.connect(_apply_size)
	_on_body_visibility_changed()

func reserve_space_for(control: Control) -> void:
	_adjacent_control = control
	if _adjacent_control != null:
		_adjacent_control.minimum_size_changed.connect(_apply_size)
	_apply_size.call_deferred()

func resize_with_column(column: Control, panel_above: PanelResizer = null) -> void:
	_column = column
	_panel_above = panel_above
	if _panel_above != null:
		_panel_above._panel_below = self
	_preferred_size.x = column.size.x
	get_viewport().size_changed.connect(_apply_size)
	_panel.item_rect_changed.connect(_apply_size, CONNECT_DEFERRED)
	_apply_size.call_deferred()

func _on_body_visibility_changed() -> void:
	_bottom_handle.visible = body.visible
	_corner_handle.visible = body.visible
	var panel := self
	while panel != null:
		panel._apply_size.call_deferred()
		panel = panel._panel_above

func _apply_size() -> void:
	if is_instance_valid(_column):
		_apply_column_size()
		return
	var available := _panel.get_parent_area_size()
	var layout := _panel.get_parent_control() as MarginContainer
	if layout != null:
		available.x -= layout.get_theme_constant("margin_left") + layout.get_theme_constant("margin_right")
		available.y -= layout.get_theme_constant("margin_top") + layout.get_theme_constant("margin_bottom")
	if is_instance_valid(_adjacent_control):
		available.x -= _adjacent_control.get_combined_minimum_size().x + adjacent_gap

	var max_width := maxf(available.x, 0.0)
	_panel.custom_minimum_size.x = clampf(_preferred_size.x, minf(minimum_width, max_width), max_width)
	if body.visible:
		var panel_chrome := _panel.get_combined_minimum_size().y - body.get_combined_minimum_size().y
		var max_height := maxf(available.y - panel_chrome - footer_clearance, 0.0)
		body.custom_minimum_size.y = clampf(_preferred_size.y, minf(minimum_body_height, max_height), max_height)

func _apply_column_size() -> void:
	var bounds := get_viewport_rect()
	if _panel_above == null:
		var right_edge := _column.get_global_rect().end.x
		var side_margin := bounds.end.x - right_edge
		var max_width := maxf(right_edge - bounds.position.x - side_margin, 0.0)
		if is_instance_valid(_adjacent_control):
			max_width = maxf(max_width - _adjacent_control.get_combined_minimum_size().x - adjacent_gap, 0.0)
		var width := clampf(_preferred_size.x, minf(minimum_width, max_width), max_width)
		_column.offset_left = _column.offset_right - width
	if body.visible:
		var bottom := bounds.end.y - footer_clearance
		if _panel_below != null:
			bottom -= _panel_below._reserved_height() + _column.get_theme_constant("separation")
		var height_limit := maxf(bottom - body.get_global_rect().position.y, 0.0)
		body.custom_minimum_size.y = clampf(_preferred_size.y, minf(minimum_body_height, height_limit), height_limit)

func _reserved_height() -> float:
	var height := _panel.get_combined_minimum_size().y
	if body.visible:
		height += minimum_body_height - body.get_combined_minimum_size().y
	if _panel_below != null:
		height += _panel_below._reserved_height() + _column.get_theme_constant("separation")
	return height

func _begin_resize(event: InputEvent, handle: Control, edges: Vector2i) -> void:
	if not event is InputEventMouseButton or event.button_index != MOUSE_BUTTON_LEFT or not event.pressed:
		return
	_resize_edges = edges
	_resize_origin = handle.get_global_transform_with_canvas() * event.position
	_resize_size = Vector2(_panel.size.x, body.custom_minimum_size.y)
	set_process_input(true)
	handle.accept_event()

func _input(event: InputEvent) -> void:
	if event is InputEventMouseMotion:
		var delta: Vector2 = event.position - _resize_origin
		if _resize_edges.x != 0:
			var width_owner := self
			while width_owner._panel_above != null:
				width_owner = width_owner._panel_above
			width_owner._preferred_size.x = maxf(_resize_size.x - delta.x, width_owner.minimum_width)
			if width_owner != self:
				width_owner._apply_size()
		if _resize_edges.y != 0:
			_preferred_size.y = maxf(_resize_size.y + delta.y, minimum_body_height)
		_apply_size()
	elif event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and not event.pressed:
		set_process_input(false)
	else:
		return
	get_viewport().set_input_as_handled()
