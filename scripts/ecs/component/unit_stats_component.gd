class_name UnitStatsComponent
extends Component

signal speed_changed

const MIN_SPEED := 1.0
const MAX_SPEED := 512.0
const DEFAULT_SPEED := 96.0
const GROUND_PERK := &"athletics"
const SPACE_PERK := &"eva"
const SPEED_PER_PERK_LEVEL := 0.25

@export_range(MIN_SPEED, MAX_SPEED) var speed := DEFAULT_SPEED:
	set(value):
		if speed != value:
			speed = value
			speed_changed.emit()

func get_movement_speed(perks: PerksComponent, on_floor: bool, tile_width: float) -> float:
	var perk := GROUND_PERK if on_floor else SPACE_PERK
	return speed + perks.get_level(perk) * SPEED_PER_PERK_LEVEL * tile_width
