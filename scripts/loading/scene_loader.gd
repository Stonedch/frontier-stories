extends CanvasLayer

signal load_failed

const RESOURCE_PROGRESS_SHARE := 0.25
const PROGRESS_ANIMATION_DURATION := 0.10

@export_range(0.0, 10.0, 0.1, "or_greater") var minimum_duration := 0.25
@export_range(0.0, 1.0, 0.01) var fade_duration := 0.24

var _scene_path := ""
var _started_at := 0
var _fade: Tween
var _progress_target := 0.0
var _progress_origin := 0.0
var _progress_elapsed := 0.0
var _expects_preparation := false
var _scene_open := false

@onready var _background: ColorRect = $Background
@onready var _progress_bar: ProgressBar = %ProgressBar
@onready var _percent: Label = %Percent

func _ready() -> void:
	_finish_loading()

func change_scene(scene_path: String, expects_preparation := false) -> Error:
	if not _scene_path.is_empty():
		return ERR_BUSY
	if scene_path.is_empty() or not ResourceLoader.exists(scene_path, "PackedScene"):
		return ERR_FILE_NOT_FOUND

	var error := ResourceLoader.load_threaded_request(scene_path, "PackedScene")
	if error != OK:
		return error

	_scene_path = scene_path
	_expects_preparation = expects_preparation
	_started_at = Time.get_ticks_msec()
	_set_progress(0.0, true)
	show()
	_fade_to(1.0)
	set_process(true)
	set_process_input(true)
	return OK

func _process(delta: float) -> void:
	_animate_progress(delta)
	if _scene_open:
		return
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
	var resource_share := RESOURCE_PROGRESS_SHARE if _expects_preparation else 1.0
	_set_progress(minf(load_progress, time_progress) * resource_share)
	if status == ResourceLoader.THREAD_LOAD_LOADED and time_progress == 1.0 and is_equal_approx(_background.modulate.a, 1.0):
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
	_scene_open = true
	get_tree().scene_changed.connect(_finish_scene_change, CONNECT_ONE_SHOT)

func is_preparing_scene(scene_path: String) -> bool:
	return _expects_preparation and _scene_path == scene_path

func report_preparation(fraction: float) -> void:
	if _expects_preparation:
		_set_progress(lerpf(RESOURCE_PROGRESS_SHARE, 1.0, clampf(fraction, 0.0, 1.0)))

func _finish_scene_change() -> void:
	var scene := get_tree().current_scene
	if _expects_preparation and not scene.is_prepared():
		await scene.preparation_finished
	_set_progress(1.0)
	while _progress_bar.value < 100.0:
		await get_tree().process_frame
	await get_tree().process_frame
	_fade_out()

func _set_progress(fraction: float, immediate := false) -> void:
	var target := fraction * 100.0
	if not immediate and target <= _progress_target:
		return
	_progress_target = target
	if immediate:
		_display_progress(target)
	_progress_origin = _progress_bar.value
	_progress_elapsed = 0.0

func _animate_progress(delta: float) -> void:
	if _progress_bar.value == _progress_target:
		return
	_progress_elapsed += delta
	var fraction := minf(_progress_elapsed / PROGRESS_ANIMATION_DURATION, 1.0)
	_display_progress(lerpf(_progress_origin, _progress_target, fraction))

func _display_progress(percent: float) -> void:
	_progress_bar.value = percent
	_percent.text = "%d%%" % floori(percent)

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
	_expects_preparation = false
	_scene_open = false
	_background.modulate.a = 0.0
	_fade = null
	hide()
	set_process(false)
	set_process_input(false)

func _fail_loading(error: Error) -> void:
	load_failed.emit()
	push_error("SceneLoader: %s: %s" % [_scene_path, error_string(error)])
	_fade_out()
