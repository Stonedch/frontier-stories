class_name SquadBar
extends MarginContainer

signal unit_focus_requested(entity_id: int)

const Camera = preload("res://scripts/render/entity_camera.gd")
const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const SquadMember = preload("res://scripts/components/squad_member_component.gd")
const PersonalData = preload("res://scripts/components/personal_data_component.gd")
const Sprite = preload("res://scripts/components/sprite_component.gd")
const ACCENT := Color(0.94, 0.93, 0.86, 0.85)

@export var ecs: ECS
@export var camera: Camera

var _normal_style: StyleBoxFlat
var _selected_style: StyleBoxFlat
var _row: HBoxContainer
var _cells: Dictionary[int, Dictionary] = {}

func _ready() -> void:
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	_normal_style = StyleBoxFlat.new()
	_normal_style.bg_color = Color(0.22, 0.24, 0.25, 0.9)
	_normal_style.border_color = Color(0.09, 0.10, 0.11, 0.95)
	_normal_style.set_border_width_all(1)
	_normal_style.set_content_margin_all(1)
	_selected_style = _normal_style.duplicate() as StyleBoxFlat
	_selected_style.bg_color = Color(0.32, 0.34, 0.32, 0.95)
	_selected_style.border_color = ACCENT
	_selected_style.set_border_width_all(2)
	if camera != null:
		camera.target_entity_changed.connect(_update_selection)
	add_theme_constant_override("margin_left", 12)
	add_theme_constant_override("margin_right", 12)
	add_theme_constant_override("margin_top", 6)
	var scroll := ScrollContainer.new()
	scroll.custom_minimum_size.y = 94
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_AUTO
	scroll.vertical_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	scroll.mouse_filter = Control.MOUSE_FILTER_PASS
	add_child(scroll)
	_row = HBoxContainer.new()
	_row.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_row.alignment = BoxContainer.ALIGNMENT_CENTER
	_row.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_row.add_theme_constant_override("separation", 8)
	scroll.add_child(_row)

func _process(_delta: float) -> void:
	var active: Dictionary[int, bool] = {}
	if is_instance_valid(ecs):
		for entity in ecs.entities.get_entities_with(SquadMember):
			var appearance := entity.get_component(Sprite) as Sprite
			var data := entity.get_component(PersonalData) as PersonalData
			active[entity.id] = true
			if not _cells.has(entity.id):
				_add_cell(entity.id)
			var cell := _cells[entity.id]
			var front := appearance.get_direction_texture("south") if appearance != null else null
			if cell.source != front:
				cell.portrait.texture = front
				cell.source = front
			var uniform := appearance.get_uniform_texture("south") if front != null else null
			if cell.uniform.texture != uniform:
				cell.uniform.texture = uniform
			var display_name: String = data.first_name if data != null and not data.first_name.is_empty() else entity.name
			cell.label.text = display_name
			cell.panel.tooltip_text = display_name
	for id in _cells.keys():
		if not active.has(id):
			var contents: Control = _cells[id].contents
			_row.remove_child(contents)
			contents.queue_free()
			_cells.erase(id)
	_update_selection(camera.target_entity_id if is_instance_valid(camera) else -1)

func _add_cell(id: int) -> void:
	var contents := VBoxContainer.new()
	contents.name = "Unit_%d" % id
	contents.custom_minimum_size.x = 52
	contents.size_flags_vertical = Control.SIZE_SHRINK_BEGIN
	contents.mouse_filter = Control.MOUSE_FILTER_STOP
	contents.gui_input.connect(_on_cell_input.bind(id))
	contents.add_theme_constant_override("separation", 1)
	var panel := PanelContainer.new()
	panel.mouse_filter = Control.MOUSE_FILTER_PASS
	panel.custom_minimum_size = Vector2(52, 56)
	panel.add_theme_stylebox_override("panel", _normal_style)
	contents.add_child(panel)
	var portrait := TextureRect.new()
	portrait.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	portrait.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	portrait.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	portrait.mouse_filter = Control.MOUSE_FILTER_IGNORE
	panel.add_child(portrait)
	var uniform := TextureRect.new()
	uniform.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	uniform.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	uniform.mouse_filter = Control.MOUSE_FILTER_IGNORE
	portrait.add_child(uniform)
	uniform.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	var label := Label.new()
	label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	label.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	label.add_theme_font_size_override("font_size", 12)
	label.add_theme_color_override("font_color", ACCENT)
	label.add_theme_color_override("font_shadow_color", Color.BLACK)
	label.add_theme_constant_override("shadow_offset_x", 1)
	label.add_theme_constant_override("shadow_offset_y", 1)
	label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	contents.add_child(label)
	_row.add_child(contents)
	_cells[id] = {"contents": contents, "panel": panel, "portrait": portrait,
		"uniform": uniform, "label": label, "source": null, "selected": false}

func _on_cell_input(event: InputEvent, entity_id: int) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and event.pressed and event.double_click:
		unit_focus_requested.emit(entity_id)
		get_viewport().set_input_as_handled()

func _update_selection(entity_id: int) -> void:
	for id in _cells:
		var selected := id == entity_id
		var cell := _cells[id]
		if cell.selected != selected:
			cell.panel.add_theme_stylebox_override("panel", _selected_style if selected else _normal_style)
			cell.selected = selected
