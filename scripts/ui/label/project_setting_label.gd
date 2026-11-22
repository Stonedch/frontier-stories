extends Label

@export var setting: String

func _ready() -> void:
	text = str(ProjectSettings.get_setting(setting, text))
