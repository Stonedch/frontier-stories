extends "res://scripts/ui/game_window.gd"

const Saves = preload("res://scripts/saves/session_saves.gd")

signal game_loaded

var saves: Saves
var loading := false
var _name_input: LineEdit
var _entries: ItemList
var _status: Label
var _submit: Button
var _delete: Button
var _pending_delete := ""

func _configure_window() -> void:
	title = tr("save.load" if loading else "save.save")
	preferred_size = Vector2i(440, 270 if loading else 280)
	unfocusable = false
	close_requested.connect(hide)

func _build_content(body: PanelContainer) -> void:
	var column := VBoxContainer.new()
	column.add_theme_constant_override("separation", 8)
	body.add_child(column)
	_entries = ItemList.new()
	_entries.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_entries.custom_minimum_size.y = 120
	_entries.item_selected.connect(_on_entry_selected)
	column.add_child(_entries)
	_status = Label.new()
	_status.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_status.add_theme_color_override("font_color", Color("#ffabab"))
	_status.hide()
	column.add_child(_status)
	if loading:
		_entries.item_activated.connect(func(_index: int): _commit())
	else:
		_name_input = LineEdit.new()
		_name_input.placeholder_text = "save.name"
		_name_input.max_length = 80
		_name_input.text_submitted.connect(func(_text: String): _commit())
		column.add_child(_name_input)
	var buttons := HBoxContainer.new()
	column.add_child(buttons)
	_submit = _add_button(buttons, tr("save.load" if loading else "save.save"), "", false, true)
	_submit.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_submit.tooltip_text = ""
	_submit.pressed.connect(_commit)
	if loading:
		_delete = _add_button(buttons, tr("save.delete"), "", true, true)
		_delete.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		_delete.tooltip_text = ""
		_delete.pressed.connect(_delete_selected)
	saves.saves_changed.connect(_on_saves_changed)

func open() -> void:
	menu_audio.play_click()
	if visible:
		bring_to_front()
	else:
		_refresh_entries()
		if not loading:
			_name_input.clear()
		_show_beside_menu()
	if _name_input != null:
		_name_input.grab_focus()

func _on_saves_changed() -> void:
	if visible:
		_refresh_entries(true)

func _refresh_entries(preserve_selection := false) -> void:
	var selected_file := ""
	var selected_index := 0
	var selection := _entries.get_selected_items()
	if preserve_selection and not selection.is_empty():
		selected_file = _entries.get_item_metadata(selection[0]).file
		if loading:
			selected_index = selection[0]
	_entries.clear()
	if not loading:
		_entries.add_item(tr("save.new_slot"))
		_entries.set_item_metadata(0, {"name": "", "file": ""})
	for entry in saves.list_saves():
		var index := _entries.add_item("%s  ·  %s" % [entry.name, entry.time])
		_entries.set_item_metadata(index, entry)
		if entry.file == selected_file:
			selected_index = index
	_set_status(tr("save.empty") if _entries.item_count == 0 else "")
	_submit.disabled = _entries.item_count == 0
	if not _submit.disabled:
		_entries.select(mini(selected_index, _entries.item_count - 1))
		_entries.ensure_current_is_visible()
	if loading:
		_reset_delete()
		_delete.disabled = _submit.disabled

func _show_beside_menu() -> void:
	var menu := get_parent() as Window
	var viewport_size := Vector2i(get_tree().root.get_visible_rect().size)
	var gap := 12
	var right := menu.position.x + menu.size.x + gap
	var left := menu.position.x - size.x - gap
	var x := left if left >= 0 and (loading or right + size.x > viewport_size.x) else right
	var y := menu.position.y + (menu.size.y - size.y) / 2
	position = Vector2i(x, y).clamp(Vector2i.ZERO, (viewport_size - size).max(Vector2i.ZERO))
	show()
	bring_to_front()

func _on_entry_selected(index: int) -> void:
	_set_status("")
	if loading:
		_submit.disabled = false
		_delete.disabled = false
		_reset_delete()
	else:
		_name_input.text = _entries.get_item_metadata(index).name

func _commit() -> void:
	var selected := _entries.get_selected_items()
	if selected.is_empty():
		return
	var file_name: String = _entries.get_item_metadata(selected[0]).file
	if loading:
		if not saves.load_game(file_name):
			_set_status(saves.last_error)
			return
		hide()
		game_loaded.emit()
	elif saves.save_game(_name_input.text, file_name):
		hide()
	else:
		_set_status(saves.last_error)

func _delete_selected() -> void:
	var selected := _entries.get_selected_items()
	if selected.is_empty():
		return
	var entry: Dictionary = _entries.get_item_metadata(selected[0])
	if _pending_delete != entry.file:
		_pending_delete = entry.file
		_delete.text = tr("save.confirm_delete")
		_set_status(tr("save.delete_prompt") % entry.name)
		return
	if not saves.delete_save(entry.file):
		_reset_delete()
		_set_status(saves.last_error)

func _reset_delete() -> void:
	_pending_delete = ""
	_delete.text = tr("save.delete")

func _set_status(message: String) -> void:
	_status.text = message
	_status.visible = not message.is_empty()
