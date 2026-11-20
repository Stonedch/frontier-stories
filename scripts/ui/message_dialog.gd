extends "res://scripts/ui/game_window.gd"

var _message: Label
var _confirm: Button

func _configure_window() -> void:
	title = tr("construction.error_title")
	preferred_size = Vector2i(360, 120)
	transient = true
	exclusive = true
	unfocusable = false
	close_requested.connect(hide)

func _build_content(body: PanelContainer) -> void:
	var column := VBoxContainer.new()
	column.add_theme_constant_override("separation", 8)
	body.add_child(column)
	_message = Label.new()
	_message.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_message.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_message.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	column.add_child(_message)
	_confirm = _add_button(column, tr("construction.confirm_error"), "", false, true)
	_confirm.tooltip_text = ""
	_confirm.focus_mode = Control.FOCUS_ALL
	_confirm.size_flags_horizontal = Control.SIZE_SHRINK_END
	_confirm.pressed.connect(hide)

func show_message(message: String) -> void:
	_message.text = message
	show_centered()
	_confirm.grab_focus()
