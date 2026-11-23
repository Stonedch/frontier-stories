extends Control

signal visible_unit_spoke(speaker: String, message: String)

const BUBBLE_SCENE := preload("res://scenes/ui/unit_speech_bubble.tscn")
const VoiceSynth := preload("res://scripts/audio/speech_voice_synth.gd")

var _voice_synth := VoiceSynth.new()

func show_speech(unit: SquadUnit, phrase: String) -> void:
	var sprite: Sprite2D = unit.get_node("Sprite")
	if not sprite.is_visible_in_tree():
		return
	var speaker := unit.personal_data.display_name()
	if speaker.is_empty():
		speaker = str(unit.name)
	var message := tr(phrase)
	var bubble := BUBBLE_SCENE.instantiate()
	bubble.sprite = sprite
	bubble.speech = unit.get_component(IdleSpeechComponent)
	bubble.speaker = speaker
	bubble.message = message
	bubble.voice_player = _play_voice(unit, message)

	var viewport_bounds := get_viewport_rect()
	var speaker_bounds := sprite.get_global_transform_with_canvas() * sprite.get_rect()
	if viewport_bounds.intersects(speaker_bounds):
		visible_unit_spoke.emit(speaker, message)
	add_child(bubble)

func _play_voice(unit: SquadUnit, message: String) -> AudioStreamPlayer2D:
	var stream := _voice_synth.render(message, unit.voice.voice_id)
	if stream == null:
		return null
	var player := AudioStreamPlayer2D.new()
	player.stream = stream
	player.bus = &"Voice"
	player.volume_db = -12.0 + linear_to_db(0.6)
	player.max_distance = 384.0
	unit.add_child(player)
	player.finished.connect(player.queue_free)
	player.play()
	return player
