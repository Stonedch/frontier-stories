class_name IdleSpeechSystem
extends System

signal unit_spoke(speaker: String, message: String)

const IdleSpeech = preload("res://scripts/components/idle_speech_component.gd")
const Movement = preload("res://scripts/components/path_movement_component.gd")
const PersonalData = preload("res://scripts/components/personal_data_component.gd")
const Renderer = preload("res://scripts/systems/sprite_system.gd")
const SpeechBubble = preload("res://scripts/ui/unit_speech_bubble.gd")
const VoiceSynth = preload("res://scripts/systems/speech_voice_synth.gd")

const PHRASE_COUNT := 20
const BUBBLE_DURATION := 4.0
const FADE_DURATION := 0.25
const HEAD_GAP := 3.0

var _renderer: Renderer
var _layer: CanvasLayer
var _bubbles: Dictionary[int, PanelContainer] = {}
var _players: Dictionary[int, AudioStreamPlayer2D] = {}
var _voice_synth := VoiceSynth.new()

func _init(manager: EntityManager, render_root: Node2D, renderer: Renderer) -> void:
	super(manager)
	_renderer = renderer
	_layer = CanvasLayer.new()
	_layer.name = "UnitSpeech"
	_layer.layer = 5
	render_root.add_child(_layer)

func update(delta: float) -> void:
	if not is_instance_valid(_layer) or not _layer.is_inside_tree():
		return
	for id in _bubbles.keys():
		var entity := entities.get_entity(id)
		if entity == null or not entity.has_component(IdleSpeech):
			_remove_bubble(id)
	var viewport := _layer.get_viewport()
	var viewport_bounds := viewport.get_visible_rect()
	var bubble_scale := _get_bubble_scale(viewport.get_camera_2d())
	for entity in entities.get_entities_with(IdleSpeech):
		var speech := entity.get_component(IdleSpeech) as IdleSpeech
		var movement := entity.get_component(Movement) as Movement
		var sprite := _renderer.get_sprite(entity.id)
		if not is_instance_valid(sprite) or not sprite.is_visible_in_tree() or (
				movement != null and movement.combat_enabled):
			speech.time_remaining = -1.0
			_remove_bubble(entity.id)
			continue

		if delta > 0.0 and speech.time_remaining < 0.0:
			speech.time_remaining = randf_range(8.0, 16.0)
		speech.time_remaining -= delta
		var bubble := _bubbles.get(entity.id) as PanelContainer
		if delta > 0.0 and speech.time_remaining <= 0.0:
			if bubble == null:
				var speaker_bounds := sprite.get_global_transform_with_canvas() * sprite.get_rect()
				bubble = _speak(entity, speech, sprite, viewport_bounds.intersects(speaker_bounds))
				speech.time_remaining = BUBBLE_DURATION
			else:
				_remove_bubble(entity.id)
				speech.time_remaining = randf_range(8.0, 16.0)
				continue

		if bubble != null:
			bubble.modulate.a = minf(1.0, speech.time_remaining / FADE_DURATION)
			bubble.scale = Vector2.ONE * bubble_scale
			var head := sprite.get_global_transform_with_canvas() * Vector2(0.0, sprite.get_rect().position.y)
			var bubble_size := bubble.size.max(bubble.get_combined_minimum_size()) * bubble_scale
			bubble.position = (head - Vector2(bubble_size.x * 0.5, bubble_size.y + HEAD_GAP * bubble_scale)).round()
			bubble.visible = viewport_bounds.intersects(Rect2(bubble.position, bubble_size))

func _get_bubble_scale(camera: Camera2D) -> float:
	if camera != null:
		var max_zoom = camera.get("max_zoom")
		if max_zoom is float and max_zoom > 0.0:
			return minf(camera.zoom.x / max_zoom, 1.0)
	return 1.0

func _speak(entity: Entity, speech: IdleSpeech, sprite: Sprite2D, in_camera_view: bool) -> PanelContainer:
	var phrase := randi_range(0, PHRASE_COUNT - 1) if speech.last_phrase < 0 else (
		(speech.last_phrase + randi_range(1, PHRASE_COUNT - 1)) % PHRASE_COUNT)
	speech.last_phrase = phrase
	var personal := entity.get_component(PersonalData) as PersonalData
	var speaker := personal.get_full_name() if personal != null else ""
	if speaker.is_empty():
		speaker = entity.get_display_name()
	var message := TranslationServer.translate("unit.speech.%02d" % (phrase + 1))
	if in_camera_view:
		unit_spoke.emit(speaker, message)
	var bubble := SpeechBubble.new(message, speaker)
	bubble.name = "Speaker_%d" % entity.id
	_layer.add_child(bubble)
	_bubbles[entity.id] = bubble
	var stream := _voice_synth.render(message, entity.id)
	if stream != null:
		var player := AudioStreamPlayer2D.new()
		player.name = "SpeechVoice"
		player.stream = stream
		player.bus = &"Voice"
		player.volume_db = -12.0 + linear_to_db(0.6)
		player.max_distance = 384.0
		sprite.add_child(player)
		_players[entity.id] = player
		player.play()
	return bubble

func _remove_bubble(id: int) -> void:
	var bubble := _bubbles.get(id) as PanelContainer
	if is_instance_valid(bubble):
		bubble.free()
	_bubbles.erase(id)
	var player = _players.get(id)
	if is_instance_valid(player):
		player.stop()
		player.free()
	_players.erase(id)

func shutdown() -> void:
	for id in _bubbles.keys():
		_remove_bubble(id)
	if is_instance_valid(_layer):
		_layer.free()
