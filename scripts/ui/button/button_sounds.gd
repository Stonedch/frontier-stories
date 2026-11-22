class_name ButtonSounds
extends Node

@export var button_root: Node

var _waiting_for_click := false

@onready var _click_sound: AudioStreamPlayer = $ClickSound
@onready var _hover_sound: AudioStreamPlayer = $HoverSound

func _ready() -> void:
	if button_root != null:
		bind_buttons(button_root)

func bind_buttons(root: Node) -> void:
	for node in root.find_children("*", "BaseButton", true, false):
		bind_button(node as BaseButton)

func bind_button(button: BaseButton) -> void:
	var hover := _on_button_hovered.bind(button)
	if not button.mouse_entered.is_connected(hover):
		button.mouse_entered.connect(hover)
	if not button.pressed.is_connected(play_click):
		button.pressed.connect(play_click)

func play_click() -> void:
	if not _waiting_for_click:
		_click_sound.play()

func play_hover() -> void:
	if not _waiting_for_click:
		_hover_sound.play()

func wait_for_click() -> bool:
	if _waiting_for_click:
		return false
	if _click_sound.stream == null:
		return true
	_waiting_for_click = true
	var duration := _click_sound.stream.get_length() + AudioServer.get_output_latency()
	await get_tree().create_timer(duration).timeout
	_waiting_for_click = false
	return true

func _on_button_hovered(button: BaseButton) -> void:
	if not button.disabled:
		play_hover()
