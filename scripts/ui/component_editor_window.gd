extends "res://scripts/ui/game_window.gd"

const ECS = preload("res://scripts/ecs/ecs_controller.gd")
const Editor = preload("res://scripts/development/component_editor.gd")
var ecs: ECS
var entity_id: int = -1
var _editor: Editor
var _selected_type: String = ""
var _selected_component: Component
var _adding := false
var _component_list: VBoxContainer
var _available: OptionButton
var _add_button_control: Button
var _heading: Label
var _selected_label: Label
var _json: TextEdit
var _runtime: TextEdit
var _status: Label
var _apply_button: Button
var _remove_button: Button

func _configure_window() -> void:
	title = "Настройки компонентов"
	min_size = Vector2i(620, 440)
	preferred_size = Vector2i(800, 600)
	_editor = Editor.new(ecs)
	close_requested.connect(hide)
	ecs.entities.entity_deleted.connect(func(id: int):
		if id == entity_id:
			hide()
			entity_id = -1
			_clear_selection()
	)
	GameSettings.developer_mode_changed.connect(func(enabled: bool):
		if not enabled:
			hide()
	)

func _build_content(body: PanelContainer) -> void:
	var column := VBoxContainer.new()
	column.add_theme_constant_override("separation", 6)
	body.add_child(column)
	_heading = Label.new()
	_heading.clip_text = true
	column.add_child(_heading)
	var split := HSplitContainer.new()
	split.size_flags_vertical = Control.SIZE_EXPAND_FILL
	column.add_child(split)
	var left := VBoxContainer.new()
	left.custom_minimum_size.x = 180
	split.add_child(left)
	var scroll := ScrollContainer.new()
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	left.add_child(scroll)
	_component_list = VBoxContainer.new()
	_component_list.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_component_list.add_theme_constant_override("separation", 4)
	scroll.add_child(_component_list)
	_available = OptionButton.new()
	_available.clip_text = true
	_available.focus_mode = Control.FOCUS_NONE
	left.add_child(_available)
	_add_button_control = _add_button(left, "Добавить компонент", "", false, true)
	_add_button_control.pressed.connect(_begin_add)
	var right := VBoxContainer.new()
	right.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	right.custom_minimum_size.x = 340
	split.add_child(right)
	_selected_label = Label.new()
	_selected_label.clip_text = true
	right.add_child(_selected_label)
	var hint := Label.new()
	hint.text = "Параметры JSON (формат прототипа)"
	right.add_child(hint)
	_json = TextEdit.new()
	_json.custom_minimum_size.y = 150
	_json.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_json.placeholder_text = "Выберите компонент"
	right.add_child(_json)
	_runtime = TextEdit.new()
	_runtime.editable = false
	_runtime.custom_minimum_size.y = 90
	_runtime.tooltip_text = "Текущее состояние (только просмотр)"
	right.add_child(_runtime)
	var actions := HBoxContainer.new()
	right.add_child(actions)
	for caption in ["Применить", "Удалить", "Обновить"]:
		var holder := VBoxContainer.new()
		holder.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		actions.add_child(holder)
		var button := _add_button(holder, caption, "", caption == "Удалить", true)
		match caption:
			"Применить":
				_apply_button = button
				button.pressed.connect(_apply_changes)
			"Удалить":
				_remove_button = button
				button.pressed.connect(_remove_component)
			"Обновить":
				button.pressed.connect(_reload)
	_status = Label.new()
	_status.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_status.custom_minimum_size.y = 32
	column.add_child(_status)
	_clear_selection()

func open_for(id: int) -> void:
	if not GameSettings.developer_mode or not ecs.entities.has_entity(id):
		return
	entity_id = id
	_clear_selection()
	_refresh_list()
	show_centered()

func _refresh_list() -> void:
	for child in _component_list.get_children():
		_component_list.remove_child(child)
		child.queue_free()
	_available.clear()
	var entity := ecs.entities.get_entity(entity_id)
	if entity == null:
		hide()
		return
	_heading.text = "%s (#%d)" % [entity.get_display_name(), entity.id]
	for type in _editor.component_types():
		if _editor.component(entity_id, type) != null:
			var button := _add_button(_component_list, type, "", false, true)
			button.clip_text = true
			button.toggle_mode = true
			button.set_pressed_no_signal(type == _selected_type and not _adding)
			button.pressed.connect(_select_component.bind(type))
		else:
			_available.add_item(type)
	_add_button_control.disabled = _available.item_count == 0

func _clear_selection() -> void:
	_selected_type = ""
	_selected_component = null
	_adding = false
	_selected_label.text = ""
	_json.text = ""
	_json.editable = false
	_runtime.text = ""
	_runtime.hide()
	_apply_button.disabled = true
	_remove_button.disabled = true
	_status.text = ""

func _select_component(type: String) -> void:
	var instance := _editor.component(entity_id, type)
	if instance == null:
		_clear_selection()
		_refresh_list()
		return
	_selected_type = type
	_selected_component = instance
	_adding = false
	_selected_label.text = type
	for button in _component_list.get_children():
		button.set_pressed_no_signal(button.text == type)
	_json.editable = true
	_json.text = JSON.stringify(instance.get_configuration(), "\t")
	var state := PackedStringArray()
	var config := instance.get_configuration()
	for property in instance.get_property_list():
		var key: String = property.name
		if property.usage & PROPERTY_USAGE_SCRIPT_VARIABLE and not key.begins_with("_") and not config.has(key):
			state.append("%s: %s" % [key, str(instance.get(key))])
	_runtime.text = "\n".join(state)
	_runtime.visible = not state.is_empty()
	_apply_button.disabled = false
	_remove_button.disabled = false
	_status.text = ""

func _begin_add() -> void:
	if _available.selected < 0:
		return
	_selected_type = _available.get_item_text(_available.selected)
	_selected_component = null
	_adding = true
	for button in _component_list.get_children():
		button.set_pressed_no_signal(false)
	_selected_label.text = _selected_type
	_json.editable = true
	_json.text = JSON.stringify(_editor.default_configuration(_selected_type), "\t")
	_runtime.hide()
	_apply_button.disabled = false
	_remove_button.disabled = true
	_set_status("Настройте параметры и нажмите «Применить».", false)

func _apply_changes() -> void:
	if _selected_type.is_empty():
		return
	var json := JSON.new()
	if json.parse(_json.text) != OK:
		_set_status(tr("Некорректный JSON: %s") % json.get_error_message(), true)
		return
	if not json.data is Dictionary:
		_set_status("Параметры должны быть JSON-объектом.", true)
		return
	if _editor.apply(entity_id, _selected_type, json.data, _selected_component, _adding) != OK:
		_set_status(_editor.last_error, true)
		return
	_refresh_list()
	_select_component(_selected_type)
	_set_status("Изменения применены.", false)

func _remove_component() -> void:
	if _editor.remove(entity_id, _selected_type, _selected_component) != OK:
		_set_status(_editor.last_error, true)
		return
	_clear_selection()
	_refresh_list()
	_set_status("Компонент удалён.", false)

func _reload() -> void:
	_refresh_list()
	if not _selected_type.is_empty() and not _adding:
		_select_component(_selected_type)

func _set_status(message: String, error: bool) -> void:
	_status.text = tr(message)
	_status.add_theme_color_override("font_color", Color("#ff8075") if error else Color("#a9d7ad"))
