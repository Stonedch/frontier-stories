class_name SpriteComponent
extends Component

var texture: Texture2D

func configure(data: Dictionary) -> Error:
	if data.size() != 1 or not data.get("texture") is String:
		return ERR_INVALID_DATA
	var path: String = data.texture
	if not path.begins_with("res://") or not ResourceLoader.exists(path, "Texture2D"):
		return ERR_INVALID_DATA
	texture = load(path) as Texture2D
	return OK if texture != null else ERR_INVALID_DATA
