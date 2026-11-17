class_name DescriptionComponent
extends Component

var text: String = ""

func get_text() -> String:
	return TranslationServer.translate(text)

func configure(data: Dictionary) -> Error:
	for key in data:
		if key != "text":
			return ERR_INVALID_DATA
	if not data.get("text", "") is String:
		return ERR_INVALID_DATA
	text = data.get("text", "")
	return OK

func get_configuration() -> Dictionary:
	return {"text": text}
