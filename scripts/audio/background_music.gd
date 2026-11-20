extends AudioStreamPlayer

signal playback_changed

@export var tracks: Array[AudioStream] = []

var _playlist: Array[AudioStream] = []
var _track_index := 0

func _ready() -> void:
	_playlist = tracks.duplicate()
	_playlist.shuffle()
	finished.connect(skip.bind(1))
	if not _playlist.is_empty():
		_play_track(false)

func get_track_title() -> String:
	return stream.resource_path.get_file().get_basename().capitalize() if stream != null else ""

func is_music_playing() -> bool:
	return playing and not stream_paused

func toggle_playback() -> void:
	if stream == null:
		return
	if stream_paused:
		stream_paused = false
	elif playing:
		stream_paused = true
	else:
		play()
	playback_changed.emit()

func skip(direction: int) -> void:
	if _playlist.is_empty():
		return
	_track_index = posmod(_track_index + direction, _playlist.size())
	_play_track(stream_paused)

func _play_track(paused: bool) -> void:
	stop()
	stream = _playlist[_track_index]
	play()
	stream_paused = paused
	playback_changed.emit()
