extends OpenWindowButton

func _ready() -> void:
	super()
	Localization.language_changed.connect(_update_language)
	_update_language()

func _update_language() -> void:
	text = Localization.language_name(Localization.language)
