extends UIButton

@export var locale_code: String

func _ready() -> void:
	super()
	text = Localization.language_name(locale_code)
	pressed.connect(_select_language)
	Localization.language_changed.connect(_update_selected)
	_update_selected()

func _select_language() -> void:
	Localization.set_language(locale_code)
	_update_selected()

func _update_selected() -> void:
	set_pressed_no_signal(Localization.language == locale_code)
