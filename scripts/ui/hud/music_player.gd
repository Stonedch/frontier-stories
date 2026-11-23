extends CollapsibleSection

const ICON_COLOR := Color("#ede9de")

@export var button_sounds: ButtonSounds

@onready var _track: Label = %TrackTitle
@onready var _previous: Button = %Previous
@onready var _playback: Button = %Playback
@onready var _next: Button = %Next
@onready var _playback_icon := _add_icon(_playback, 0)

func _ready() -> void:
	super()
	_add_icon(_previous, -1)
	_add_icon(_next, 1)
	_previous.pressed.connect(BackgroundMusic.skip.bind(-1))
	_playback.pressed.connect(BackgroundMusic.toggle_playback)
	_next.pressed.connect(BackgroundMusic.skip.bind(1))
	BackgroundMusic.playback_changed.connect(_refresh_player)
	_refresh_player()
	if button_sounds != null:
		button_sounds.bind_buttons(self)

func _set_expanded(expanded: bool) -> void:
	super(expanded)
	_header.tooltip_text = "player.hide" if expanded else "player.show"

func _refresh_player() -> void:
	var has_track := BackgroundMusic.stream != null
	_track.text = BackgroundMusic.get_track_title()
	_playback.tooltip_text = "player.pause" if BackgroundMusic.is_music_playing() else "player.play"
	for button in [_previous, _playback, _next]:
		button.disabled = not has_track
	_playback_icon.queue_redraw()

func _add_icon(button: Button, direction: int) -> Control:
	var icon := Control.new()
	icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	button.add_child(icon)
	icon.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	icon.draw.connect(_draw_icon.bind(icon, direction))
	return icon

func _draw_icon(icon: Control, direction: int) -> void:
	var center := (icon.size * 0.5).floor()
	if direction == 0 and BackgroundMusic.is_music_playing():
		icon.draw_rect(Rect2(center + Vector2(-4, -5), Vector2(2, 10)), ICON_COLOR)
		icon.draw_rect(Rect2(center + Vector2(2, -5), Vector2(2, 10)), ICON_COLOR)
		return
	var facing := -1.0 if direction < 0 else 1.0
	icon.draw_colored_polygon(PackedVector2Array([
		center + Vector2(-4 * facing, -5),
		center + Vector2(4 * facing, 0),
		center + Vector2(-4 * facing, 5),
	]), ICON_COLOR)
	if direction != 0:
		icon.draw_rect(Rect2(center + Vector2(6 * facing - 1, -5), Vector2(2, 10)), ICON_COLOR)
