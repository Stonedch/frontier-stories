extends CanvasLayer

signal load_failed

@export_range(0.0, 10.0, 0.1, "or_greater") var minimum_duration := 0.25
@export_range(0.0, 1.0, 0.01) var fade_duration := 0.24

var _scene_path := ""
var _started_at := 0
var _fade: Tween

@onready var _background: ColorRect = $Background
@onready var _progress_bar: ProgressBar = %ProgressBar
@onready var _percent: Label = %Percent

func _ready() -> void:
	_finish_loading()

func change_scene(scene_path: String) -> Error:
	if not _scene_path.is_empty():
		return ERR_BUSY
	if scene_path.is_empty() or not ResourceLoader.exists(scene_path, "PackedScene"):
		return ERR_FILE_NOT_FOUND

	var error := ResourceLoader.load_threaded_request(scene_path, "PackedScene")
	if error != OK:
		return error

	_scene_path = scene_path
	_started_at = Time.get_ticks_msec()
	_set_progress(0.0)
	show()
	_fade_to(1.0)
	set_process(true)
	set_process_input(true)
	return OK

func _process(_delta: float) -> void:
	var progress: Array = []
	var status := ResourceLoader.load_threaded_get_status(_scene_path, progress)
	if status == ResourceLoader.THREAD_LOAD_FAILED:
		ResourceLoader.load_threaded_get(_scene_path)
		_fail_loading(ERR_CANT_OPEN)
		return
	if status == ResourceLoader.THREAD_LOAD_INVALID_RESOURCE:
		_fail_loading(ERR_INVALID_DATA)
		return

	var elapsed := (Time.get_ticks_msec() - _started_at) / 1000.0
	var time_progress := clampf(elapsed / minimum_duration, 0.0, 1.0) if minimum_duration > 0.0 else 1.0
	var load_progress := 1.0 if status == ResourceLoader.THREAD_LOAD_LOADED else float(progress[0])
	_set_progress(minf(load_progress, time_progress))
	if status == ResourceLoader.THREAD_LOAD_LOADED and time_progress == 1.0 and _background.modulate.a == 1.0:
		_open_loaded_scene()

func _input(_event: InputEvent) -> void:
	get_viewport().set_input_as_handled()

func _open_loaded_scene() -> void:
	var scene := ResourceLoader.load_threaded_get(_scene_path) as PackedScene
	if scene == null:
		_fail_loading(ERR_INVALID_DATA)
		return
	var error := get_tree().change_scene_to_packed(scene)
	if error != OK:
		_fail_loading(error)
		return
	set_process(false)
	get_tree().scene_changed.connect(_fade_out, CONNECT_ONE_SHOT)

func _set_progress(fraction: float) -> void:
	var percent := floori(fraction * 100.0)
	_progress_bar.value = percent
	_percent.text = "%d%%" % percent

func _fade_to(opacity: float) -> void:
	if _fade != null and _fade.is_valid():
		_fade.kill()
	_fade = null
	if fade_duration <= 0.0:
		_background.modulate.a = opacity
		return
	_fade = create_tween().set_ignore_time_scale(true)
	_fade.tween_property(_background, "modulate:a", opacity, fade_duration).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)

func _fade_out() -> void:
	set_process(false)
	_fade_to(0.0)
	if _fade == null:
		_finish_loading()
	else:
		_fade.finished.connect(_finish_loading)

func _finish_loading() -> void:
	_scene_path = ""
	_background.modulate.a = 0.0
	_fade = null
	hide()
	set_process(false)
	set_process_input(false)

func _fail_loading(error: Error) -> void:
	load_failed.emit()
	push_error("SceneLoader: %s: %s" % [_scene_path, error_string(error)])
	_fade_out()
