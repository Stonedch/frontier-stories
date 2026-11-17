class_name SquadBar
extends MarginContainer

signal unit_focus_requested(entity_id: int)

const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const SquadMember = preload("res://scripts/components/squad_member_component.gd")
const PersonalData = preload("res://scripts/components/personal_data_component.gd")
const Sprite = preload("res://scripts/components/sprite_component.gd")
const ACCENT := Color(0.94, 0.93, 0.86, 0.85)

@export var ecs: ECS

var _row: HBoxContainer
var _cells: Dictionary[int, Dictionary] = {}

func _ready() -> void:
	mouse_filter = Control.MOUSE_FILTER_IGNORE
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
			if data == null or appearance == null or appearance.texture == null:
				continue
			active[entity.id] = true
			if not _cells.has(entity.id):
				_add_cell(entity.id)
			var cell := _cells[entity.id]
			var front := appearance.get_direction_texture("south")
			if cell.source != front:
				var crop := AtlasTexture.new()
				crop.atlas = front
				crop.region = Rect2(0, 0, front.get_width(), front.get_height() * 0.5)
				crop.filter_clip = true
				cell.portrait.texture = crop
				cell.source = front
			cell.label.text = data.first_name
			cell.panel.tooltip_text = data.first_name
	for id in _cells.keys():
		if not active.has(id):
			var contents: Control = _cells[id].contents
			_row.remove_child(contents)
			contents.queue_free()
			_cells.erase(id)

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
	var style := StyleBoxFlat.new()
	style.bg_color = Color(0.22, 0.24, 0.25, 0.9)
	style.border_color = Color(0.09, 0.10, 0.11, 0.95)
	style.set_border_width_all(1)
	style.set_content_margin_all(1)
	panel.add_theme_stylebox_override("panel", style)
	contents.add_child(panel)
	var portrait := TextureRect.new()
	portrait.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	portrait.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	portrait.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	portrait.mouse_filter = Control.MOUSE_FILTER_IGNORE
	panel.add_child(portrait)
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
		"label": label, "source": null}

func _on_cell_input(event: InputEvent, entity_id: int) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and event.pressed and event.double_click:
		unit_focus_requested.emit(entity_id)
		get_viewport().set_input_as_handled()
