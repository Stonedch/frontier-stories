extends Node

signal language_changed

const LANGUAGES := {"en": "English", "ru": "Русский"}

var language := "en"

func _ready() -> void:
	var default_language := TranslationServer.get_locale().get_slice("_", 0)
	if not LANGUAGES.has(default_language):
		default_language = "en"

	var saved_language := str(SaveSystem.load_setting("interface", "language", default_language))
	language = saved_language if LANGUAGES.has(saved_language) else default_language
	TranslationServer.set_locale(language)

func language_name(code: String) -> String:
	return LANGUAGES.get(code, code)

func set_language(code: String) -> void:
	if not LANGUAGES.has(code):
		return
	if code != language:
		language = code
		TranslationServer.set_locale(language)
		language_changed.emit()

	SaveSystem.save_setting("interface", "language", language)
