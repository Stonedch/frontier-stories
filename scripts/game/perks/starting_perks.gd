extends RefCounted

const PerkCatalog := preload("res://scripts/game/perks/perk_catalog.gd")
const POINT_BUDGET := 16

static func remaining_points(perks: PerksComponent) -> int:
	var remaining := POINT_BUDGET
	for perk in PerkCatalog.ids():
		remaining -= perks.get_level(perk)
	return maxi(0, remaining)

static func set_level(perks: PerksComponent, perk: StringName, level: int) -> bool:
	if level - perks.get_level(perk) > remaining_points(perks):
		return false
	return perks.set_level(perk, level)

static func randomize_allocation(perks: PerksComponent) -> void:
	var perk_ids := PerkCatalog.ids()
	var allocation: Dictionary[StringName, int] = {}
	for point in range(POINT_BUDGET):
		var perk: StringName = perk_ids.pick_random()
		allocation[perk] = allocation.get(perk, 0) + 1
	for perk in perk_ids:
		perks.set_level(perk, allocation.get(perk, 0))
