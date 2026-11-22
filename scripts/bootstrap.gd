extends Node

@export var initial_scene: PackedScene

func _ready() -> void:
	if initial_scene != null:
		_open_initial_scene.call_deferred()

func _open_initial_scene() -> void:
	var error := get_tree().change_scene_to_packed(initial_scene)
	if error != OK:
		push_error("Bootstrap: %s" % error_string(error))
