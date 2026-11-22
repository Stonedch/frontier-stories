class_name FloatingWindow
extends Window

@export var preferred_size := Vector2i(440, 280)

var _caption := ""
var _return_focus: Control
var _resize_direction := Vector2i.ZERO
var _resize_start := Rect2i()
var _resize_pointer := Vector2.ZERO
var _resize_bounds := Rect2i()

@onready var content: Control = $Panel/Rows/Body
@onready var _header: PanelContainer = $Panel/Rows/Header
@onready var _heading: Label = $Panel/Rows/Header/Row/Heading
@onready var _close_button: Button = $Panel/Rows/Header/Row/Close

func _ready() -> void:
	size = preferred_size
	close_requested.connect(_close)
	window_input.connect(_on_window_input)
	focus_exited.connect(_stop_resize)
	_close_button.pressed.connect(_close)
	_header.gui_input.connect(_on_header_input)
	_add_resize_handles()

func open(caption: String, previous_focus: Control = null) -> void:
	if visible:
		grab_focus()
		return
	_return_focus = previous_focus
	_caption = caption
	_update_caption()
	popup_centered(size)
	if is_embedded():
		_offset_from_open_windows()
	_close_button.grab_focus()

func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready() and not _caption.is_empty():
		_update_caption()

func _update_caption() -> void:
	title = tr(_caption)
	_heading.text = _caption

func _offset_from_open_windows() -> void:
	var occupied: Array[Vector2i] = []
	for sibling in get_parent().get_children():
		if sibling != self and sibling is FloatingWindow and sibling.visible:
			occupied.append(sibling.position)

	var bounds := Rect2i(get_parent().get_viewport().get_visible_rect())
	var max_position := (bounds.end - size).max(bounds.position)
	var next_position := (position + Vector2i(24, 24)).min(max_position)
	while position in occupied and next_position != position:
		position = next_position
		next_position = (position + Vector2i(24, 24)).min(max_position)

func _close() -> void:
	_stop_resize()
	hide()
	var previous_focus := _return_focus
	_return_focus = null
	var stack := get_parent() as FloatingWindowStack
	if stack != null and stack.focus_top_window():
		return
	if is_instance_valid(previous_focus):
		previous_focus.grab_focus.call_deferred()

func _on_header_input(event: InputEvent) -> void:
	if _is_left_press(event):
		start_drag()
		set_input_as_handled()

func _on_window_input(event: InputEvent) -> void:
	if event.is_action_pressed("ui_cancel") and not event.is_echo():
		set_input_as_handled()
		_close()
	elif _resize_direction != Vector2i.ZERO:
		_handle_resize_motion(event)

func _add_resize_handles() -> void:
	var edges := {
		Vector2i(-1, -1): DisplayServer.WINDOW_EDGE_TOP_LEFT,
		Vector2i(0, -1): DisplayServer.WINDOW_EDGE_TOP,
		Vector2i(1, -1): DisplayServer.WINDOW_EDGE_TOP_RIGHT,
		Vector2i(-1, 0): DisplayServer.WINDOW_EDGE_LEFT,
		Vector2i(1, 0): DisplayServer.WINDOW_EDGE_RIGHT,
		Vector2i(-1, 1): DisplayServer.WINDOW_EDGE_BOTTOM_LEFT,
		Vector2i(0, 1): DisplayServer.WINDOW_EDGE_BOTTOM,
		Vector2i(1, 1): DisplayServer.WINDOW_EDGE_BOTTOM_RIGHT,
	}
	for direction: Vector2i in edges:
		var handle := Control.new()
		handle.name = "Resize_%d_%d" % [direction.x, direction.y]
		handle.mouse_default_cursor_shape = _resize_cursor(direction)
		add_child(handle)
		handle.anchor_left = 1.0 if direction.x > 0 else 0.0
		handle.anchor_right = 0.0 if direction.x < 0 else 1.0
		handle.anchor_top = 1.0 if direction.y > 0 else 0.0
		handle.anchor_bottom = 0.0 if direction.y < 0 else 1.0
		var thickness := 10.0 if direction.x != 0 and direction.y != 0 else 6.0
		handle.offset_left = -thickness if direction.x > 0 else (10.0 if direction.x == 0 else 0.0)
		handle.offset_right = thickness if direction.x < 0 else (-10.0 if direction.x == 0 else 0.0)
		handle.offset_top = -thickness if direction.y > 0 else (10.0 if direction.y == 0 else 0.0)
		handle.offset_bottom = thickness if direction.y < 0 else (-10.0 if direction.y == 0 else 0.0)
		handle.gui_input.connect(_on_resize_input.bind(handle, direction, edges[direction]))

func _resize_cursor(direction: Vector2i) -> Control.CursorShape:
	if direction.x == 0:
		return Control.CURSOR_VSIZE
	if direction.y == 0:
		return Control.CURSOR_HSIZE
	return Control.CURSOR_FDIAGSIZE if direction.x == direction.y else Control.CURSOR_BDIAGSIZE

func _on_resize_input(event: InputEvent, handle: Control, direction: Vector2i,
		edge: DisplayServer.WindowResizeEdge) -> void:
	if not _is_left_press(event):
		return
	if is_embedded():
		_resize_direction = direction
		_resize_start = Rect2i(position, size)
		_resize_pointer = Vector2(position) + handle.get_global_transform_with_canvas() * event.position
		_resize_bounds = Rect2i(get_parent().get_viewport().get_visible_rect()).merge(_resize_start)
	else:
		start_resize(edge)
	set_input_as_handled()

func _handle_resize_motion(event: InputEvent) -> void:
	if event is InputEventMouseMotion:
		if (event.button_mask & MOUSE_BUTTON_MASK_LEFT) == 0:
			_stop_resize()
			return
		_resize_to(Vector2(position) + event.position)
		set_input_as_handled()
	elif event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and not event.pressed:
		_resize_to(Vector2(position) + event.position)
		_stop_resize()

func _resize_to(pointer: Vector2) -> void:
	var delta := Vector2i((pointer - _resize_pointer).round())
	var next := _resize_start
	for axis in range(2):
		var direction := _resize_direction[axis]
		if direction == 0:
			continue
		var limit := _resize_bounds.end[axis] - _resize_start.position[axis]
		if direction < 0:
			limit = _resize_start.end[axis] - _resize_bounds.position[axis]
		next.size[axis] = clampi(
			_resize_start.size[axis] + delta[axis] * direction,
			min_size[axis],
			limit,
		)
		if direction < 0:
			next.position[axis] = _resize_start.end[axis] - next.size[axis]
	size = next.size
	position = next.position

func _stop_resize() -> void:
	_resize_direction = Vector2i.ZERO

func _is_left_press(event: InputEvent) -> bool:
	return event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and event.pressed
