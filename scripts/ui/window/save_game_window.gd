extends FloatingWindow

const SLOT_BUTTON := preload("res://scenes/ui/button.tscn")

@export var save_mode := false
var simulation_speed := 1.0
var _slot := ""
var _slot_name := ""

@onready var _name: LineEdit = %SaveName
@onready var _list: VBoxContainer = %Slots
@onready var _status: Label = %Status
@onready var _accept: Button = %Accept
@onready var _delete: Button = %Delete
@onready var _confirm_delete: FloatingWindow = %ConfirmDelete
@onready var _delete_prompt: Label = _confirm_delete.get_node("%Prompt")

func _ready() -> void:
	super()
	%Cancel.pressed.connect(_close)
	_accept.pressed.connect(_submit)
	_delete.pressed.connect(_open_delete_confirmation)
	_confirm_delete.get_node("%Confirm").pressed.connect(_delete_slot)
	_delete.visible = not save_mode
	_name.text_submitted.connect(func(_value: String): _submit())

func open(caption: String, previous_focus: Control = null) -> void:
	if not visible:
		_status.hide()
		_name.visible = save_mode
		_name.clear()
		_accept.text = "save.save" if save_mode else "save.load"
		_refresh_slots()
	super(caption, previous_focus)
	if save_mode:
		_name.grab_focus()

func _refresh_slots() -> void:
	_slot = ""
	for child in _list.get_children():
		_list.remove_child(child)
		child.queue_free()
	var group := ButtonGroup.new()
	var saves := SessionSaves.list_saves()
	for entry in saves:
		var button := SLOT_BUTTON.instantiate() as Button
		var date := Time.get_datetime_string_from_unix_time(int(entry.timestamp), true)
		button.custom_minimum_size.y = 32
		button.add_theme_font_size_override("font_size", 16)
		var summary := PackedStringArray()
		for category in ["scenario", "storyteller"]:
			var id: Variant = entry.get(category)
			if id is StringName and id != &"":
				var key := "%s.%s.name" % [category, id]
				var localized_name := tr(key)
				if localized_name != key:
					summary.append(localized_name)
		var save_name: String = entry.name
		button.text = "%s · %s" % [save_name.replace("\r", " ").replace("\n", " "), date]
		if not summary.is_empty():
			button.text += "\n" + " · ".join(summary)
		button.tooltip_text = button.text
		button.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
		button.toggle_mode = true
		button.disabled = save_mode
		button.button_group = group
		button.pressed.connect(_select_slot.bind(entry.slot, entry.name))
		_list.add_child(button)
	_accept.disabled = not save_mode
	_delete.disabled = true

func _select_slot(slot: String, save_name: String) -> void:
	_slot = slot
	_slot_name = save_name
	_accept.disabled = false
	_delete.disabled = false
	_status.hide()

func _open_delete_confirmation() -> void:
	_delete_prompt.text = tr("save.delete_prompt") % _slot_name
	_confirm_delete.open("save.confirm_delete", _delete)
	_confirm_delete.get_node("%Cancel").grab_focus()

func _delete_slot() -> void:
	_confirm_delete._close()
	if not SessionSaves.delete_game(_slot):
		_show_status(SessionSaves.last_error)
		return
	_refresh_slots()
	%Cancel.grab_focus.call_deferred()

func _submit() -> void:
	if save_mode:
		if SessionSaves.save_game(_name.text, simulation_speed):
			_name.clear()
			_refresh_slots()
			_show_status("save.saved")
		else:
			_show_status(SessionSaves.last_error)
	elif not _slot.is_empty() and not SessionSaves.load_game(_slot):
		_show_status(SessionSaves.last_error)

func _show_status(message: String) -> void:
	_status.text = message
	_status.show()
