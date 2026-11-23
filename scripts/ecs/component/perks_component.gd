class_name PerksComponent
extends Component

const PerkCatalog := preload("res://scripts/game/perks/perk_catalog.gd")

@export_storage var _progress: Dictionary[StringName, Dictionary] = {}

func get_level(perk: StringName) -> int:
	return _progress.get(perk, {}).get(&"level", 0)

func get_experience(perk: StringName) -> int:
	return _progress.get(perk, {}).get(&"experience", 0)

func set_level(perk: StringName, level: int) -> bool:
	if level < 0 or not PerkCatalog.has_perk(perk):
		return false
	var progress: Dictionary = _progress.get_or_add(perk, {&"level": 0, &"experience": 0})
	progress[&"level"] = level
	return true

func gain_level(perk: StringName) -> void:
	set_level(perk, get_level(perk) + 1)

func add_experience(perk: StringName, amount: int) -> void:
	if amount > 0 and PerkCatalog.has_perk(perk):
		var progress: Dictionary = _progress.get_or_add(perk, {&"level": 0, &"experience": 0})
		progress[&"experience"] += amount
