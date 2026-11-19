extends Node

# SS14 AudioUIController: global UI sources, ClickGain=0.25, HoverGain=0.05.
var click_player: AudioStreamPlayer
var hover_player: AudioStreamPlayer

func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	click_player = _create_player(preload("res://assets/audio/ui/click.ogg"), 0.25)
	hover_player = _create_player(preload("res://assets/audio/ui/hover.ogg"), 0.05)

func _create_player(stream: AudioStream, gain: float) -> AudioStreamPlayer:
	var player := AudioStreamPlayer.new()
	player.stream = stream
	player.bus = &"UI"
	player.volume_db = linear_to_db(gain)
	add_child(player)
	return player

func bind_hover(button: BaseButton) -> void:
	button.mouse_entered.connect(func():
		if not button.disabled:
			hover_player.play()
	)

func play_click() -> void:
	click_player.play()

func quit_with_sound() -> void:
	play_click()
	await click_player.finished
	get_tree().quit()
