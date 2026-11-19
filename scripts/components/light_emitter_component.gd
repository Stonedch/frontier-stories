class_name LightEmitterComponent
extends Component

var color := Color("#ffdda6")
var radius := 6
var intensity := 0.9

func configure(data: Dictionary) -> Error:
	for key in data:
		if key not in ["color", "radius", "intensity"]:
			return ERR_INVALID_DATA
	var tint = data.get("color", "#ffdda6")
	var distance = data.get("radius", 6)
	var brightness = data.get("intensity", 0.9)
	if not tint is String or not Color.html_is_valid(tint):
		return ERR_INVALID_DATA
	if not (distance is int or distance is float) or not is_finite(float(distance)):
		return ERR_INVALID_DATA
	if distance < 1 or distance > 32 or distance != floorf(float(distance)):
		return ERR_INVALID_DATA
	if not (brightness is int or brightness is float) or not is_finite(float(brightness)):
		return ERR_INVALID_DATA
	if brightness < 0.0 or brightness > 2.0:
		return ERR_INVALID_DATA
	color = Color.html(tint)
	radius = int(distance)
	intensity = float(brightness)
	return OK

func get_configuration() -> Dictionary:
	return {"color": color.to_html(false), "radius": radius, "intensity": intensity}
