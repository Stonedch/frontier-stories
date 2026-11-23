class_name UnitStatsComponent
extends Component

signal speed_changed
signal carry_limit_changed

const MIN_SPEED := 1.0
const MAX_SPEED := 512.0
const DEFAULT_SPEED := 96.0
const GROUND_PERK := &"athletics"
const SPACE_PERK := &"eva"
const SPEED_PER_PERK_LEVEL := 0.25
const DEFAULT_CARRY_LIMIT_GRAMS := 10_000
const MAX_CARRY_LIMIT_GRAMS := 100_000

@export_range(MIN_SPEED, MAX_SPEED) var speed := DEFAULT_SPEED:
	set(value):
		if speed != value:
			speed = value
			speed_changed.emit()

@export_range(0, MAX_CARRY_LIMIT_GRAMS, 250) var carry_limit_grams := DEFAULT_CARRY_LIMIT_GRAMS:
	set(value):
		if carry_limit_grams != value:
			carry_limit_grams = value
			carry_limit_changed.emit()

@export var inventory: InventoryComponent

var carried_weight_grams: int:
	get:
		return inventory.weight_grams()

func get_movement_speed(perks: PerksComponent, on_floor: bool, tile_width: float) -> float:
	var perk := GROUND_PERK if on_floor else SPACE_PERK
	return speed + perks.get_level(perk) * SPEED_PER_PERK_LEVEL * tile_width
