extends Control

const EntityCamera := preload("res://scripts/render/entity_camera.gd")
const NAME_SCENE := preload("res://scenes/ui/unit_name_label.tscn")
const DRAG_THRESHOLD := 6.0
const FRAME_FILL := Color("#e3d1a621")
const NAME_GAP := 3.0

var _squad: SquadSystem
var _dragging := false
var _double_click := false
var _extend_selection := false
var _origin := Vector2.ZERO
var _pointer := Vector2.ZERO
var _active_labels: Dictionary[SquadUnit, Label] = {}

func _ready() -> void:
	set_process_input(false)
	get_window().focus_exited.connect(_cancel_selection)

func bind_squad(squad: SquadSystem) -> void:
	_squad = squad
	_squad.active_members_changed.connect(_refresh_active_labels)
	_refresh_active_labels()

func click_member(member: SquadUnit, extend_selection: bool, double_click: bool) -> void:
	if double_click:
		var camera := get_viewport().get_camera_2d() as EntityCamera
		if camera != null:
			camera.center_on(member.global_position)
	else:
		_squad.select_member(member, extend_selection)

func _unhandled_input(event: InputEvent) -> void:
	if not is_instance_valid(_squad) or not event is InputEventMouseButton:
		return
	if not event.is_action_pressed(&"squad_select"):
		return
	_origin = event.position
	_pointer = event.position
	_double_click = event.double_click
	_extend_selection = GameSettings.controls.extends_squad_selection(event)
	set_process_input(true)
	get_viewport().set_input_as_handled()

func _input(event: InputEvent) -> void:
	if event is InputEventMouseMotion:
		_update_pointer(event.position)
	elif event is InputEventMouseButton and event.is_action_released(&"squad_select"):
		_update_pointer(event.position)
		_finish_selection()
	elif event.is_action_pressed("ui_cancel"):
		_cancel_selection()
	else:
		return
	get_viewport().set_input_as_handled()

func _update_pointer(point: Vector2) -> void:
	_pointer = point
	_dragging = _dragging or _origin.distance_squared_to(point) >= DRAG_THRESHOLD * DRAG_THRESHOLD
	queue_redraw()

func _finish_selection() -> void:
	var members := _squad.get_members()
	if _dragging:
		var box := _selection_box()
		var enclosed: Array[SquadUnit] = []
		for member: SquadUnit in members:
			var bounds := _sprite_bounds(member)
			if bounds.has_area() and box.intersects(bounds):
				enclosed.append(member)
		_squad.select_members(enclosed, _extend_selection)
	else:
		members.reverse()
		for member: SquadUnit in members:
			if _sprite_bounds(member).has_point(_pointer):
				click_member(member, _extend_selection, _double_click)
				_cancel_selection()
				return
		if not _extend_selection:
			_squad.select_members([])
	_cancel_selection()

func _cancel_selection() -> void:
	_dragging = false
	set_process_input(false)
	queue_redraw()

func _selection_box() -> Rect2:
	return Rect2(_origin, _pointer - _origin).abs().intersection(get_viewport_rect())

func _sprite_bounds(member: SquadUnit) -> Rect2:
	var sprite := member.get_node("Sprite") as Sprite2D
	if sprite.texture == null or not sprite.is_visible_in_tree():
		return Rect2()
	return sprite.get_global_transform_with_canvas() * sprite.get_rect()

func _refresh_active_labels() -> void:
	if not is_inside_tree():
		return
	for member: SquadUnit in _active_labels.keys():
		if not _squad.is_active_member(member):
			_active_labels[member].queue_free()
			_active_labels.erase(member)
	for member: SquadUnit in _squad.get_active_members():
		if not _active_labels.has(member):
			var label := NAME_SCENE.instantiate()
			label.set_display_name(member.get_display_name())
			add_child(label)
			_active_labels[member] = label
	_update_active_labels()

func _process(_delta: float) -> void:
	_update_active_labels()

func _update_active_labels() -> void:
	var camera := get_viewport().get_camera_2d() as EntityCamera
	var label_scale := camera.get_zoom_ratio() if camera != null else 1.0
	for member: SquadUnit in _active_labels:
		var label := _active_labels[member]
		var sprite := member.get_node("Sprite") as Sprite2D
		var speech := member.get_component(IdleSpeechComponent) as IdleSpeechComponent
		var head := sprite.get_global_transform_with_canvas() * Vector2(0.0, sprite.get_rect().position.y)
		var label_size := label.get_combined_minimum_size() * label_scale
		label.scale = Vector2.ONE * label_scale
		label.position = (head - Vector2(label_size.x * 0.5, label_size.y + NAME_GAP * label_scale)).round()
		label.visible = sprite.is_visible_in_tree() and (speech == null or not speech.speaking) and (
				get_viewport_rect().intersects(Rect2(label.position, label_size)))

func _draw() -> void:
	if _dragging:
		draw_rect(_selection_box(), FRAME_FILL)
