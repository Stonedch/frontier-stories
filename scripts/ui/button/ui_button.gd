class_name UIButton
extends Button

@export var button_sounds: ButtonSounds
@export var focus_on_ready := false

func _ready() -> void:
	if button_sounds != null:
		button_sounds.bind_button(self)
	if focus_on_ready:
		grab_focus()

func _wait_for_click() -> bool:
	if button_sounds == null:
		return true
	return await button_sounds.wait_for_click()
