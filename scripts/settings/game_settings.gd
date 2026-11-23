extends Node

signal developer_mode_changed(enabled: bool)
signal interface_scale_changed

const ControlBindings := preload("res://scripts/settings/control_bindings.gd")
const DEFAULT_DEVELOPER_MODE := false
const DEFAULT_VOLUME := 100.0
const DEFAULT_INTERFACE_SCALE := 100
const MIN_INTERFACE_SCALE := 25
const MAX_INTERFACE_SCALE := 120
const AUDIO_CHANNELS := {
	&"Master": "Общая громкость",
	&"Music": "Фоновая музыка",
	&"Voice": "Реплики",
	&"UI": "Звуки интерфейса",
}

var developer_mode := DEFAULT_DEVELOPER_MODE:
	set(value):
		if developer_mode == value:
			return
		developer_mode = value
		developer_mode_changed.emit(value)

var _saved_audio: Dictionary[StringName, float] = {}
var _interface_scale := DEFAULT_INTERFACE_SCALE
var controls := ControlBindings.new()

func _ready() -> void:
	controls.load_bindings()
	var saved_scale: Variant = SaveSystem.load_setting("interface", "scale_percent", DEFAULT_INTERFACE_SCALE)
	var scale_percent := clampi(saved_scale, MIN_INTERFACE_SCALE, MAX_INTERFACE_SCALE) if saved_scale is int else DEFAULT_INTERFACE_SCALE
	_apply_interface_scale(scale_percent)
	var saved_mode: Variant = SaveSystem.load_setting("general", "developer_mode", DEFAULT_DEVELOPER_MODE)
	if saved_mode is bool:
		developer_mode = saved_mode
	var saved: Variant = SaveSystem.load_setting("audio", "volumes", {})
	for channel: StringName in AUDIO_CHANNELS:
		var value: Variant = saved.get(str(channel), DEFAULT_VOLUME) if saved is Dictionary else DEFAULT_VOLUME
		var volume := DEFAULT_VOLUME
		if (value is int or value is float) and is_finite(float(value)):
			volume = clampf(float(value), 0.0, DEFAULT_VOLUME)
		_saved_audio[channel] = volume
		preview_volume(channel, volume)

func save_developer_mode(enabled: bool) -> Error:
	var error := SaveSystem.save_setting("general", "developer_mode", enabled)
	if error == OK:
		developer_mode = enabled
	return error

func interface_scale_percent() -> int:
	return _interface_scale

func save_interface_scale(percent: int) -> Error:
	var scale_percent := clampi(percent, MIN_INTERFACE_SCALE, MAX_INTERFACE_SCALE)
	var error := SaveSystem.save_setting("interface", "scale_percent", scale_percent)
	if error == OK:
		_apply_interface_scale(scale_percent)
	return error

func _apply_interface_scale(percent: int) -> void:
	_interface_scale = percent
	get_tree().root.content_scale_factor = percent / 100.0
	interface_scale_changed.emit()

func audio_volumes() -> Dictionary[StringName, float]:
	return _saved_audio.duplicate()

func save_audio(volumes: Dictionary[StringName, float]) -> Error:
	var error := SaveSystem.save_setting("audio", "volumes", volumes)
	if error == OK:
		_saved_audio = volumes.duplicate()
	return error

func preview_volume(channel: StringName, percent: float) -> void:
	var bus := AudioServer.get_bus_index(channel)
	if bus < 0:
		return
	AudioServer.set_bus_volume_db(bus, linear_to_db(maxf(percent / 100.0, 0.0001)))
	AudioServer.set_bus_mute(bus, percent == 0.0)
