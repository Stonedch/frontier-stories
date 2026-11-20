class_name PathMovementComponent
extends Component

const FLOATING_ARRIVAL_DISTANCE := 2.0

var radius: float = 6.0
var collision_mask: int = 1
var path := PackedVector2Array()
var next_point: int = 0
var expected_position: Vector2
var blocked: bool = false
var arrived: bool = false
var is_wandering := false
var is_auto_equipping := false
var manual_path_pending := false
var is_floating := false
var velocity := Vector2.ZERO
var combat_enabled := false:
	set(value):
		combat_enabled = value
		if value and is_wandering:
			stop()

func is_moving() -> bool:
	return next_point < path.size()

func follow_path(points: PackedVector2Array, wandering: bool = false) -> void:
	path = points.duplicate()
	next_point = 1 if not path.is_empty() else 0
	expected_position = path[0] if not path.is_empty() else Vector2.ZERO
	blocked = false
	arrived = path.size() == 1
	is_wandering = wandering
	is_auto_equipping = false
	manual_path_pending = false

func stop() -> void:
	# Cancelling a route leaves free-flight momentum intact.
	path.clear()
	next_point = 0
	blocked = false
	arrived = false
	is_wandering = false
	is_auto_equipping = false
	manual_path_pending = false

func configure(data: Dictionary) -> Error:
	for key in data:
		if key not in ["speed", "radius", "collision_mask"]:
			return ERR_INVALID_DATA
	var new_radius = data.get("radius", 6.0)
	var mask = data.get("collision_mask", 1)
	for value in [new_radius]:
		if not (value is int or value is float) or not is_finite(float(value)) or value <= 0:
			return ERR_INVALID_DATA
	if not (mask is int or mask is float):
		return ERR_INVALID_DATA
	if not is_finite(float(mask)) or mask < 0 or mask > 4294967295 or mask != floor(float(mask)):
		return ERR_INVALID_DATA
	radius = new_radius
	collision_mask = int(mask)
	return OK

func get_configuration() -> Dictionary:
	return {"radius": radius, "collision_mask": collision_mask}
