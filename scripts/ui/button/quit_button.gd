extends UIButton

func _ready() -> void:
	super()
	pressed.connect(_on_pressed)

func _on_pressed() -> void:
	if await _wait_for_click():
		get_tree().quit()
