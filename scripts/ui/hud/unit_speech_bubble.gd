extends VBoxContainer

const EntityCamera := preload("res://scripts/render/entity_camera.gd")
const FADE_DURATION := 0.25
const HEAD_GAP := 3.0
const MAX_TEXT_WIDTH := 240.0

var sprite: Sprite2D
var speech: IdleSpeechComponent
var speaker: String
var message: String
var voice_player: AudioStreamPlayer2D

@onready var _speaker: Label = $Speaker
@onready var _message: Label = $Panel/Message

func _ready() -> void:
	_set_text(_speaker, speaker)
	_set_text(_message, message)
	_process(0.0)

func _set_text(label: Label, value: String) -> void:
	label.text = value
	var font := label.get_theme_font("font")
	var width := font.get_string_size(value, HORIZONTAL_ALIGNMENT_LEFT, -1, label.get_theme_font_size("font_size")).x
	label.custom_minimum_size.x = minf(ceilf(width), MAX_TEXT_WIDTH)

func _process(_delta: float) -> void:
	if not is_instance_valid(sprite) or sprite.is_queued_for_deletion() or not is_instance_valid(speech) or not speech.speaking:
		queue_free()
		return
	var camera := get_viewport().get_camera_2d() as EntityCamera
	var bubble_scale := 1.0
	if camera != null:
		bubble_scale = minf(camera.zoom.x / maxf(camera.min_zoom, camera.max_zoom), 1.0)
	scale = Vector2.ONE * bubble_scale
	var head := sprite.get_global_transform_with_canvas() * Vector2(0.0, sprite.get_rect().position.y)
	var bubble_size := size.max(get_combined_minimum_size()) * bubble_scale
	position = (head - Vector2(bubble_size.x * 0.5, bubble_size.y + HEAD_GAP * bubble_scale)).round()
	modulate.a = clampf(speech.time_remaining / FADE_DURATION, 0.0, 1.0)
	visible = sprite.is_visible_in_tree() and get_viewport_rect().intersects(Rect2(position, bubble_size))

func _exit_tree() -> void:
	if is_instance_valid(voice_player):
		voice_player.stop()
		voice_player.queue_free()
