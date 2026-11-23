extends FloatingWindow

const SLOT_BUTTON := preload("res://scenes/ui/button.tscn")

@export var save_mode := false
var simulation_speed := 1.0
var _slot := ""

@onready var _name: LineEdit = %SaveName
@onready var _list: VBoxContainer = %Slots
@onready var _status: Label = %Status
@onready var _accept: Button = %Accept

func _ready() -> void:
	super()
	%Cancel.pressed.connect(_close)
	_accept.pressed.connect(_submit)
	_name.text_submitted.connect(func(_value: String): _submit())

func open(caption: String, previous_focus: Control = null) -> void:
	if not visible:
		_slot = ""
		_status.hide()
		_name.visible = save_mode
		_name.clear()
		_accept.text = "save.save" if save_mode else "save.load"
		_refresh_slots()
	super(caption, previous_focus)
	if save_mode:
		_name.grab_focus()

func _refresh_slots() -> void:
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
		button.text = "%s · %s" % [entry.name, date]
		button.tooltip_text = button.text
		button.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
		button.toggle_mode = true
		button.disabled = save_mode
		button.button_group = group
		button.pressed.connect(_select_slot.bind(entry.slot))
		_list.add_child(button)
	_accept.disabled = not save_mode

func _select_slot(slot: String) -> void:
	_slot = slot
	_accept.disabled = false
	_status.hide()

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
