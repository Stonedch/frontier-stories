class_name AppearanceComponent
extends Component

const MIN_BODY_SIZE := 75.0
const MAX_BODY_SIZE := 125.0
const SKIN_DEFAULTS := {&"human": Color("ffca95"), &"reptilian": Color("b6b6b6"), &"vox": Color("6c741d")}
const EYE_DEFAULTS := {&"human": Color("339900"), &"reptilian": Color.WHITE, &"vox": Color("17fdfb")}

@export var skin_color: Color = SKIN_DEFAULTS[&"human"]
@export var eye_color: Color = EYE_DEFAULTS[&"human"]
@export_range(75.0, 125.0, 5.0) var height_percent := 100.0
@export_range(75.0, 125.0, 5.0) var width_percent := 100.0

func reset_colors(species: StringName) -> void:
	skin_color = SKIN_DEFAULTS[species]
	eye_color = EYE_DEFAULTS[species]

func body_scale() -> Vector2:
	return Vector2(width_percent, height_percent) / 100.0
