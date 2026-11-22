extends Node

@export_file("*.tscn") var initial_scene: String

func _ready() -> void:
	if not initial_scene.is_empty():
		_open_initial_scene.call_deferred()

func _open_initial_scene() -> void:
	var error: Error = SceneLoader.change_scene(initial_scene)
	if error != OK:
		push_error("Bootstrap: %s" % error_string(error))
