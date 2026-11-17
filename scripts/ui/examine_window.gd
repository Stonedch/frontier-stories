extends "res://scripts/ui/game_window.gd"

const Description = preload("res://scripts/components/description_component.gd")
var entity_id: int = -1
var _name_label: Label
var _description_label: Label

func _configure_window() -> void:
	title = "Осмотр"
	min_size = Vector2i(280, 120)
	preferred_size = Vector2i(360, 160)
	close_requested.connect(hide)

func _build_content(body: PanelContainer) -> void:
	var scroll := ScrollContainer.new()
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	body.add_child(scroll)
	var column := VBoxContainer.new()
	column.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	column.add_theme_constant_override("separation", 8)
	scroll.add_child(column)
	_name_label = Label.new()
	_name_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_name_label.add_theme_font_override("font", BOLD_FONT)
	_name_label.add_theme_font_size_override("font_size", 16)
	_name_label.add_theme_color_override("font_color", Color(0.94, 0.93, 0.86, 1))
	column.add_child(_name_label)
	_description_label = Label.new()
	_description_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	column.add_child(_description_label)

func show_entity(entity: Entity, screen_position: Vector2) -> void:
	entity_id = entity.id
	_name_label.text = entity.name
	var description := entity.get_component(Description) as Description
	_description_label.text = description.text if description != null else ""
	_description_label.visible = not _description_label.text.is_empty()
	show_near(screen_position)
