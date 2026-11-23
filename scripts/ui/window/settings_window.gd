extends FloatingWindow

const SECTION_SCENE := preload("res://scenes/ui/collapsible_section.tscn")
const CAPTION_SCENE := preload("res://scenes/ui/caption.tscn")
const CHECKBOX_SCENE := preload("res://scenes/ui/checkbox.tscn")
const STEPPER_SCENE := preload("res://scenes/ui/percentage_stepper.tscn")
const RESET_SAVE_ROW_SCENE := preload("res://scenes/ui/reset_save_row.tscn")
const LANGUAGE_BUTTON_SCENE := preload("res://scenes/ui/language_button.tscn")
const BUTTON_SCENE := preload("res://scenes/ui/button.tscn")

@export var save_feedback: FloatingWindow
@export var language_picker: FloatingWindow

@onready var _groups: VBoxContainer = $Panel/Rows/Body/Padding/ScrollArea/Scroll/Groups

var _audio: Dictionary[StringName, float] = {}
var _volume_steppers: Dictionary[StringName, PercentageStepper] = {}
var _developer_mode: UICheckbox
var _interface_scale: PercentageStepper
var _interface_scale_percent := GameSettings.DEFAULT_INTERFACE_SCALE
var _control_keys: Dictionary[StringName, int] = {}
var _control_buttons: Dictionary[StringName, Button] = {}
var _control_prompt: Label
var _pending_control: StringName = &""

func _ready() -> void:
	super()
	_build_general(_add_section("Общие"))
	_build_controls(_add_section("Управление"))
	_add_section("Видео")
	_build_audio(_add_section("Звук"))
	_build_interface(_add_section("Интерфейс"))
	visibility_changed.connect(_on_visibility_changed)

func open(caption: String, previous_focus: Control = null) -> void:
	if not visible:
		_developer_mode.set_checked_no_signal(GameSettings.developer_mode)
		_control_keys = GameSettings.controls.keys()
		_refresh_controls()
		_audio = GameSettings.audio_volumes()
		_refresh_audio()
		_set_interface_scale(GameSettings.interface_scale_percent())
	super(caption, previous_focus)

func _add_section(section_title: String) -> VBoxContainer:
	var section := SECTION_SCENE.instantiate() as CollapsibleSection
	section.title = section_title
	section.starts_expanded = true
	_groups.add_child(section)
	var column := VBoxContainer.new()
	column.add_theme_constant_override("separation", 6)
	section.content.add_child(column)
	return column

func _build_general(column: VBoxContainer) -> void:
	_developer_mode = CHECKBOX_SCENE.instantiate() as UICheckbox
	_developer_mode.name = "DeveloperMode"
	_developer_mode.text = "Режим разработчика"
	column.add_child(_developer_mode)
	_add_actions(column, _reset_general, _save_general)

func _reset_general() -> void:
	_developer_mode.set_checked_no_signal(GameSettings.DEFAULT_DEVELOPER_MODE)

func _save_general() -> void:
	_show_save_feedback(GameSettings.save_developer_mode(_developer_mode.button_pressed))

func _build_controls(column: VBoxContainer) -> void:
	for action: StringName in GameSettings.ControlBindings.ACTIONS:
		var row := HBoxContainer.new()
		row.add_theme_constant_override("separation", 8)
		column.add_child(row)
		var label := _caption_label(GameSettings.ControlBindings.ACTIONS[action])
		label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		row.add_child(label)
		var button := BUTTON_SCENE.instantiate() as Button
		button.custom_minimum_size.x = 104
		button.alignment = HORIZONTAL_ALIGNMENT_CENTER
		if action == &"squad_select":
			button.tooltip_text = "controls.squad_select_hint"
		button.pressed.connect(_begin_control_capture.bind(action))
		row.add_child(button)
		_control_buttons[action] = button
	_control_prompt = _caption_label("")
	_control_prompt.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_control_prompt.hide()
	column.add_child(_control_prompt)
	_add_actions(column, _reset_controls, _save_controls)

func _begin_control_capture(action: StringName) -> void:
	_pending_control = action
	_control_prompt.text = "controls.press_mouse" if GameSettings.controls.uses_mouse(action) else "controls.press_key"
	_control_prompt.show()

func _cancel_control_capture() -> void:
	_pending_control = &""
	_control_prompt.hide()

func _on_window_input(event: InputEvent) -> void:
	if _pending_control == &"":
		super(event)
		return
	var mouse_binding := GameSettings.controls.uses_mouse(_pending_control)
	if not event is InputEventKey and not (mouse_binding and event is InputEventMouseButton):
		super(event)
		return
	set_input_as_handled()
	if not event.is_pressed() or event.is_echo():
		return
	var key: int
	if event is InputEventKey:
		key = event.physical_keycode if event.physical_keycode != 0 else event.keycode
		if key == KEY_ESCAPE:
			_cancel_control_capture()
			return
		if mouse_binding:
			return
	else:
		key = event.button_index
	if not GameSettings.controls.is_bindable(_pending_control, key):
		return
	if GameSettings.controls.is_binding_in_use(_control_keys, _pending_control, key):
		_control_prompt.text = "controls.key_in_use"
		return
	_control_keys[_pending_control] = key
	_cancel_control_capture()
	_refresh_controls()

func _refresh_controls() -> void:
	for action: StringName in _control_buttons:
		_control_buttons[action].text = GameSettings.controls.binding_label(action, _control_keys[action])

func _reset_controls() -> void:
	_cancel_control_capture()
	_control_keys = GameSettings.controls.default_keys()
	_refresh_controls()

func _save_controls() -> void:
	_cancel_control_capture()
	_show_save_feedback(GameSettings.controls.save(_control_keys))

func _build_audio(column: VBoxContainer) -> void:
	var grid := GridContainer.new()
	grid.columns = 2
	grid.add_theme_constant_override("h_separation", 12)
	grid.add_theme_constant_override("v_separation", 6)
	column.add_child(grid)
	for channel: StringName in GameSettings.AUDIO_CHANNELS:
		var channel_label := _caption_label(GameSettings.AUDIO_CHANNELS[channel])
		channel_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		grid.add_child(channel_label)
		var stepper := STEPPER_SCENE.instantiate() as PercentageStepper
		stepper.value_changed.connect(_set_volume.bind(channel))
		grid.add_child(stepper)
		_volume_steppers[channel] = stepper
	_add_actions(column, _reset_audio, _save_audio)

func _build_interface(column: VBoxContainer) -> void:
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 8)
	column.add_child(row)
	var label := _caption_label("Язык")
	label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	row.add_child(label)
	var button := LANGUAGE_BUTTON_SCENE.instantiate() as OpenWindowButton
	button.custom_minimum_size.x = 144
	button.target_window = language_picker
	row.add_child(button)

	var scale_row := HBoxContainer.new()
	scale_row.add_theme_constant_override("separation", 8)
	column.add_child(scale_row)
	var scale_label := _caption_label("settings.interface_size")
	scale_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	scale_row.add_child(scale_label)
	_interface_scale = STEPPER_SCENE.instantiate() as PercentageStepper
	_interface_scale.minimum = GameSettings.MIN_INTERFACE_SCALE
	_interface_scale.maximum = GameSettings.MAX_INTERFACE_SCALE
	_interface_scale.value_changed.connect(_on_interface_scale_changed)
	scale_row.add_child(_interface_scale)
	_set_interface_scale(GameSettings.interface_scale_percent())
	_add_actions(column, _set_interface_scale.bind(GameSettings.DEFAULT_INTERFACE_SCALE), _save_interface)

func _on_interface_scale_changed(percent: float) -> void:
	_interface_scale_percent = roundi(percent)

func _set_interface_scale(percent: int) -> void:
	_interface_scale_percent = percent
	_interface_scale.set_value_no_signal(percent)

func _save_interface() -> void:
	_show_save_feedback(GameSettings.save_interface_scale(_interface_scale_percent))

func _add_actions(column: VBoxContainer, reset: Callable, save: Callable) -> void:
	var row := RESET_SAVE_ROW_SCENE.instantiate()
	column.add_child(row)
	(row.get_node("Reset") as Button).pressed.connect(reset)
	(row.get_node("Save") as Button).pressed.connect(save)

func _caption_label(label_text: String) -> Label:
	var label := CAPTION_SCENE.instantiate() as Label
	label.text = label_text
	return label

func _set_volume(value: float, channel: StringName) -> void:
	_audio[channel] = value
	GameSettings.preview_volume(channel, value)

func _refresh_audio() -> void:
	for channel in _volume_steppers:
		_volume_steppers[channel].set_value_no_signal(_audio[channel])

func _reset_audio() -> void:
	for channel in _audio:
		_set_volume(GameSettings.DEFAULT_VOLUME, channel)
	_refresh_audio()

func _save_audio() -> void:
	_show_save_feedback(GameSettings.save_audio(_audio))

func _show_save_feedback(error: Error) -> void:
	if save_feedback == null:
		return
	var message := save_feedback.get_node("%Message") as Label
	message.text = "settings.saved" if error == OK else "settings.save_failed"
	save_feedback.open("menu.settings", gui_get_focus_owner())

func _on_visibility_changed() -> void:
	if not visible:
		_cancel_control_capture()
		var saved := GameSettings.audio_volumes()
		for channel in saved:
			GameSettings.preview_volume(channel, saved[channel])
