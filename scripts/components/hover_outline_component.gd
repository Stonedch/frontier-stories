class_name HoverOutlineComponent
extends Component

var color: Color = Color.RED
var width: int = 1

func configure(data: Dictionary) -> Error:
	for key in data:
		if key not in ["color", "width"]:
			return ERR_INVALID_DATA
	var html = data.get("color", "#ff0000")
	var pixels = data.get("width", 1)
	if not html is String or not Color.html_is_valid(html):
		return ERR_INVALID_DATA
	if not (pixels is int or pixels is float):
		return ERR_INVALID_DATA
	if not is_finite(float(pixels)) or pixels < 1 or pixels > 4 or pixels != floor(float(pixels)):
		return ERR_INVALID_DATA
	color = Color.html(html)
	width = int(pixels)
	return OK
