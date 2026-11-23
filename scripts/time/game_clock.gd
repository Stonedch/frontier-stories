extends Node

signal hour_changed
signal speed_changed(multiplier: float)

const START_YEAR := 2900
const HOURS_PER_DAY := 24
const DAYS_PER_SEASON := 7
const SEASONS := ["calendar.thaw", "calendar.zenith", "calendar.leaf_fall", "calendar.long_night"]
const SPEEDS := [0.0, 0.5, 1.0, 2.0, 3.0, 5.0, 10.0]

@export_range(1.0, 300.0, 1.0) var seconds_per_hour := 5.0

var elapsed_hours := 0.0
var speed := 1.0
var _resume_speed := 1.0

func _process(delta: float) -> void:
	restore_elapsed_hours(elapsed_hours + delta * speed / seconds_per_hour)

func set_speed(multiplier: float) -> void:
	if multiplier in SPEEDS and multiplier != speed:
		if multiplier > 0.0:
			_resume_speed = multiplier
		speed = multiplier
		speed_changed.emit(speed)

func get_resume_speed() -> float:
	return _resume_speed

func toggle_pause() -> void:
	set_speed(_resume_speed if speed == 0.0 else 0.0)

func restore_elapsed_hours(value: float) -> void:
	var previous_hour := floori(elapsed_hours)
	elapsed_hours = value
	if floori(elapsed_hours) != previous_hour:
		hour_changed.emit()

@warning_ignore_start("integer_division")
func get_calendar() -> Dictionary:
	var hours := floori(elapsed_hours)
	var days := hours / HOURS_PER_DAY
	var seasons := days / DAYS_PER_SEASON
	return {
		"year": START_YEAR + seasons / SEASONS.size(),
		"season": SEASONS[seasons % SEASONS.size()],
		"day": days % DAYS_PER_SEASON + 1,
		"hour": hours % HOURS_PER_DAY,
	}
@warning_ignore_restore("integer_division")
