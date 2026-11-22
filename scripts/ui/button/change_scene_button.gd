extends UIButton

@export var target_scene: PackedScene

func _ready() -> void:
	super()
	pressed.connect(_on_pressed)

func _on_pressed() -> void:
	if not await _wait_for_click():
		return
	var error := get_tree().change_scene_to_packed(target_scene)
	if error != OK:
		push_error("%s: %s" % [name, error_string(error)])
