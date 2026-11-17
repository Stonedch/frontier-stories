class_name TransformComponent
extends Component

var speed: float = 96.0
var position: Vector2 = Vector2.ZERO
var rotation: float = 0.0

func configure(data: Dictionary) -> Error:
	for key in data:
		if key not in ["position", "rotation", "speed"]:
			return ERR_INVALID_DATA
	var coordinates = data.get("position", [0, 0])
	if not coordinates is Array or coordinates.size() != 2:
		return ERR_INVALID_DATA
	for value in coordinates:
		if not _is_number(value):
			return ERR_INVALID_DATA
	var angle = data.get("rotation", 0.0)
	if not _is_number(angle):
		return ERR_INVALID_DATA
	position = Vector2(coordinates[0], coordinates[1])
	rotation = angle
	speed = data.get("speed", speed)
	for value in [speed]:
			if not (value is int or value is float) or not is_finite(float(value)) or value <= 0:
				return ERR_INVALID_DATA
	return OK

func _is_number(value: Variant) -> bool:
	return (value is float or value is int) and is_finite(float(value))

func get_configuration() -> Dictionary:
	return {"position": [position.x, position.y], "rotation": rotation, "speed": speed}
