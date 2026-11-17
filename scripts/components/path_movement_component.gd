class_name PathMovementComponent
extends Component

var speed: float = 96.0
var radius: float = 6.0
var collision_mask: int = 1
var path := PackedVector2Array()
var next_point: int = 0
var expected_position: Vector2
var blocked: bool = false
var arrived: bool = false

func is_moving() -> bool:
	return next_point < path.size()

func follow_path(points: PackedVector2Array) -> void:
	path = points.duplicate()
	next_point = 1 if not path.is_empty() else 0
	expected_position = path[0] if not path.is_empty() else Vector2.ZERO
	blocked = false
	arrived = path.size() == 1

func stop() -> void:
	path.clear()
	next_point = 0
	blocked = false
	arrived = false

func configure(data: Dictionary) -> Error:
	for key in data:
		if key not in ["speed", "radius", "collision_mask"]:
			return ERR_INVALID_DATA
	var new_speed = data.get("speed", 96.0)
	var new_radius = data.get("radius", 6.0)
	var mask = data.get("collision_mask", 1)
	for value in [new_speed, new_radius]:
		if not (value is int or value is float) or not is_finite(float(value)) or value <= 0:
			return ERR_INVALID_DATA
	if not (mask is int or mask is float):
		return ERR_INVALID_DATA
	if not is_finite(float(mask)) or mask < 0 or mask > 4294967295 or mask != floor(float(mask)):
		return ERR_INVALID_DATA
	speed = new_speed
	radius = new_radius
	collision_mask = int(mask)
	return OK

func get_configuration() -> Dictionary:
	return {"speed": speed, "radius": radius, "collision_mask": collision_mask}
