extends UIButton

@export_file("*.tscn") var target_scene: String

func _ready() -> void:
	super()
	pressed.connect(_on_pressed)

func _on_pressed() -> void:
	if not await _wait_for_click():
		return
	var error: Error = SceneLoader.change_scene(target_scene)
	if error != OK:
		push_error("%s: %s" % [name, error_string(error)])
