extends CanvasLayer

const GameClock := preload("res://scripts/time/game_clock.gd")
const EntityCamera := preload("res://scripts/render/entity_camera.gd")

@export var clock: GameClock
@export var camera: EntityCamera

var _previous_speed := 1.0

@onready var _shade: ColorRect = $Shade
@onready var _button: Button = $MenuButton
@onready var _windows: FloatingWindowStack = $Windows
@onready var _menu: FloatingWindow = $Windows/MenuWindow

func _ready() -> void:
	_button.pressed.connect(_toggle_menu)
	%Resume.pressed.connect(_menu.close_requested.emit)
	%QuickSave.pressed.connect(_quick_save)
	_menu.visibility_changed.connect(_on_menu_visibility_changed)

func _toggle_menu() -> void:
	if not _windows.close_top_window():
		_menu.open("Игровое меню")
		%Resume.grab_focus()
	_button.set_pressed_no_signal(_menu.visible)

func _unhandled_key_input(event: InputEvent) -> void:
	if event.is_action_pressed("ui_cancel") and not event.is_echo():
		get_viewport().set_input_as_handled()
		$ButtonSounds.play_click()
		_toggle_menu()
	elif _menu.visible:
		get_viewport().set_input_as_handled()

func _on_menu_visibility_changed() -> void:
	var opened := _menu.visible
	_shade.visible = opened
	_button.set_pressed_no_signal(opened)
	camera.input_enabled = not opened
	if opened:
		_previous_speed = clock.speed
		%SaveWindow.simulation_speed = _previous_speed
		clock.set_speed(0.0)
	else:
		for window in _windows.get_children():
			if window is Window and window != _menu and window.visible:
				window.close_requested.emit()
		clock.set_speed(_previous_speed)

func _quick_save() -> void:
	var feedback := $Windows/SettingsFeedbackWindow as FloatingWindow
	var message := feedback.get_node("%Message") as Label
	message.text = "save.saved" if SessionSaves.quick_save(_previous_speed) else SessionSaves.last_error
	feedback.open("save.quick", %QuickSave)
