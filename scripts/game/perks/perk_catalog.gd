extends RefCounted

const GROUPS := {
	&"attributes": [&"strength", &"dexterity", &"toughness", &"perception"],
	&"movement": [&"athletics", &"eva"],
	&"combat": [
		&"melee_attack", &"melee_defence", &"dodge",
		&"ballistic_weapons", &"laser_weapons", &"pulse_weapons", &"disablers",
	],
	&"security": [&"stealth", &"access_systems", &"investigation"],
	&"engineering": [&"engineering", &"power_systems", &"atmospherics", &"fabrication"],
	&"medical": [&"field_medic", &"surgery", &"chemistry"],
	&"science": [&"research", &"robotics", &"anomalies"],
	&"cargo": [&"logistics", &"salvage", &"piloting"],
	&"service": [&"cooking", &"farming"],
}

static func ids() -> Array[StringName]:
	var perks: Array[StringName] = []
	for group: Array in GROUPS.values():
		perks.append_array(group)
	return perks

static func has_perk(perk: StringName) -> bool:
	for group: Array in GROUPS.values():
		if perk in group:
			return true
	return false
