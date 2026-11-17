extends "res://scripts/ui/game_window.gd"

signal placement_requested(category: StringName, prototype_id: String)

const Prototypes = preload("res://scripts/prototypes/prototype_controller.gd")
const CATEGORIES := {
	&"entities": "Спавн сущностей",
	&"floors": "Спавн тайлов пола",
	&"walls": "Спавн тайлов стен",
}

var prototypes: Prototypes
var category: StringName = &"entities"
var _list: VBoxContainer
var entries: Array[Dictionary] = []

func _configure_window() -> void:
	title = CATEGORIES[category]
	min_size = Vector2i(300, 220)
	preferred_size = Vector2i(420, 480)
	close_requested.connect(hide)

func _build_content(body: PanelContainer) -> void:
	var scroll := ScrollContainer.new()
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	body.add_child(scroll)
	_list = VBoxContainer.new()
	_list.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_list.add_theme_constant_override("separation", 4)
	scroll.add_child(_list)

func open() -> void:
	if not GameSettings.developer_mode:
		return
	_refresh_list()
	menu_audio.play_click()
	if visible:
		bring_to_front()
	else:
		show_centered()

func _refresh_list() -> void:
	for child in _list.get_children():
		_list.remove_child(child)
		child.queue_free()
	entries = prototypes.get_entity_prototypes() if category == &"entities" else prototypes.get_tile_prototypes(category)
	for data in entries:
		var button := _add_button(_list, data.get("name", data.id), "", false, true)
		button.tooltip_text = data.id
		button.clip_text = true
		button.pressed.connect(_select_prototype.bind(data.id))
	if entries.is_empty():
		var empty := Label.new()
		empty.text = "Нет доступных прототипов"
		_list.add_child(empty)

func _select_prototype(prototype_id: String) -> void:
	if GameSettings.developer_mode:
		placement_requested.emit(category, prototype_id)
