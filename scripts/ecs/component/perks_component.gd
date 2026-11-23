class_name PerksComponent
extends Component

signal progress_changed

const PerkCatalog := preload("res://scripts/game/perks/perk_catalog.gd")
const BASE_EXPERIENCE := 100
const EXPERIENCE_GROWTH := 1.2
const MAX_INT := 9223372036854775807

@export_storage var _progress: Dictionary[StringName, Dictionary] = {}

func get_level(perk: StringName) -> int:
	return _progress.get(perk, {}).get(&"level", 0)

func get_experience(perk: StringName) -> int:
	return _progress.get(perk, {}).get(&"experience", 0)

func get_experience_required(perk: StringName) -> int:
	return _experience_for_level(get_level(perk))

static func _experience_for_level(level: int) -> int:
	var required := BASE_EXPERIENCE * pow(EXPERIENCE_GROWTH, level)
	return MAX_INT if required >= float(MAX_INT) else ceili(required)

func set_level(perk: StringName, level: int) -> bool:
	if level < 0 or not PerkCatalog.has_perk(perk):
		return false
	var progress: Dictionary = _progress.get_or_add(perk, {&"level": 0, &"experience": 0})
	progress[&"level"] = level
	progress[&"experience"] = mini(progress[&"experience"], _experience_for_level(level) - 1)
	progress_changed.emit()
	return true

func gain_level(perk: StringName) -> void:
	set_level(perk, get_level(perk) + 1)

func add_experience(perk: StringName, amount: int) -> void:
	if amount > 0:
		var current := get_experience(perk)
		set_experience(perk, current + mini(amount, MAX_INT - current))

func set_experience(perk: StringName, experience: int) -> bool:
	if experience < 0 or not PerkCatalog.has_perk(perk):
		return false
	var progress: Dictionary = _progress.get_or_add(perk, {&"level": 0, &"experience": 0})
	var level: int = progress[&"level"]
	var required := _experience_for_level(level)
	while experience >= required and level < MAX_INT:
		experience -= required
		level += 1
		required = _experience_for_level(level)
	progress[&"level"] = level
	progress[&"experience"] = mini(experience, required - 1)
	progress_changed.emit()
	return true
