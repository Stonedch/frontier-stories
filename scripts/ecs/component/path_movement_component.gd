class_name PathMovementComponent
extends Component

@export_range(0.1, 16.0) var radius := 6.0
@export_flags_2d_physics var collision_mask := 1

var path := PackedVector2Array()
var next_point := 0
var velocity := Vector2.ZERO
var athletics_distance := 0.0
var eva_distance := 0.0

func is_moving() -> bool:
	return next_point < path.size()

func follow_path(points: PackedVector2Array) -> void:
	path = points
	next_point = 1 if not points.is_empty() else 0

func stop() -> void:
	path.clear()
	next_point = 0
	velocity = Vector2.ZERO
