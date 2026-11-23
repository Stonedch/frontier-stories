extends RefCounted

const WORN := {
	&"passenger_jumpsuit": {&"default": preload("res://assets/sprites/items/clothing/passenger_jumpsuit/equipped.png")},
	&"brown_flat_cap": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/brown_flat_cap.png"),
	},
	&"beret": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/beret.png"),
	},
	&"bowler_hat": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/bowler_hat.png"),
	},
	&"blue_hardhat": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/blue_hardhat.png"),
	},
	&"gray_cap": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/gray_cap.png"),
	},
	&"prescription_glasses": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/prescription_glasses.png"),
	},
	&"sunglasses": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/sunglasses.png"),
	},
	&"safety_glasses": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/safety_glasses.png"),
	},
	&"meson_goggles": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/meson_goggles.png"),
	},
	&"jamjar_glasses": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/jamjar_glasses.png"),
	},
	&"breath_mask": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/breath_mask.png"),
		&"reptilian": preload("res://assets/sprites/items/station_supplies/worn/breath_mask-reptilian.png"),
		&"vox": preload("res://assets/sprites/items/station_supplies/worn/breath_mask-vox.png"),
	},
	&"gas_mask": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/gas_mask.png"),
		&"reptilian": preload("res://assets/sprites/items/station_supplies/worn/gas_mask-reptilian.png"),
		&"vox": preload("res://assets/sprites/items/station_supplies/worn/gas_mask-vox.png"),
	},
	&"sterile_mask": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/sterile_mask.png"),
		&"reptilian": preload("res://assets/sprites/items/station_supplies/worn/sterile_mask-reptilian.png"),
		&"vox": preload("res://assets/sprites/items/station_supplies/worn/sterile_mask-vox.png"),
	},
	&"neck_gaiter": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/neck_gaiter.png"),
		&"reptilian": preload("res://assets/sprites/items/station_supplies/worn/neck_gaiter-reptilian.png"),
		&"vox": preload("res://assets/sprites/items/station_supplies/worn/neck_gaiter-vox.png"),
	},
	&"fox_mask": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/fox_mask.png"),
		&"reptilian": preload("res://assets/sprites/items/station_supplies/worn/fox_mask-reptilian.png"),
	},
	&"cargo_headset": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/cargo_headset.png"),
	},
	&"engineering_headset": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/engineering_headset.png"),
	},
	&"medical_headset": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/medical_headset.png"),
	},
	&"science_headset": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/science_headset.png"),
	},
	&"service_headset": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/service_headset.png"),
	},
	&"black_scarf": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/black_scarf.png"),
	},
	&"blue_scarf": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/blue_scarf.png"),
	},
	&"zebra_scarf": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/zebra_scarf.png"),
	},
	&"red_tie": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/red_tie.png"),
	},
	&"stethoscope": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/stethoscope.png"),
	},
	&"cargo_jumpsuit": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/cargo_jumpsuit.png"),
	},
	&"engineering_jumpsuit": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/engineering_jumpsuit.png"),
	},
	&"medical_jumpsuit": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/medical_jumpsuit.png"),
	},
	&"scientist_jumpsuit": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/scientist_jumpsuit.png"),
	},
	&"janitor_jumpsuit": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/janitor_jumpsuit.png"),
	},
	&"bomber_jacket": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/bomber_jacket.png"),
	},
	&"lab_coat": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/lab_coat.png"),
		&"reptilian": preload("res://assets/sprites/items/station_supplies/worn/lab_coat-reptilian.png"),
		&"vox": preload("res://assets/sprites/items/station_supplies/worn/lab_coat-vox.png"),
	},
	&"detective_coat": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/detective_coat.png"),
		&"vox": preload("res://assets/sprites/items/station_supplies/worn/detective_coat-vox.png"),
	},
	&"trench_coat": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/trench_coat.png"),
	},
	&"winter_coat": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/winter_coat.png"),
		&"vox": preload("res://assets/sprites/items/station_supplies/worn/winter_coat-vox.png"),
	},
	&"black_gloves": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/black_gloves.png"),
	},
	&"insulated_gloves": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/insulated_gloves.png"),
	},
	&"latex_gloves": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/latex_gloves.png"),
	},
	&"nitrile_gloves": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/nitrile_gloves.png"),
	},
	&"leather_gloves": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/leather_gloves.png"),
	},
	&"jackboots": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/jackboots.png"),
		&"vox": preload("res://assets/sprites/items/station_supplies/worn/jackboots-vox.png"),
	},
	&"winter_boots": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/winter_boots.png"),
	},
	&"brown_cowboy_boots": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/brown_cowboy_boots.png"),
	},
	&"leather_shoes": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/leather_shoes.png"),
	},
	&"sandals": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/sandals.png"),
		&"vox": preload("res://assets/sprites/items/station_supplies/worn/sandals-vox.png"),
	},
	&"backpack": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/backpack.png"),
	},
	&"cargo_backpack": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/cargo_backpack.png"),
	},
	&"engineering_backpack": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/engineering_backpack.png"),
	},
	&"medical_backpack": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/medical_backpack.png"),
	},
	&"chemistry_backpack": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/chemistry_backpack.png"),
	},
	&"utility_belt": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/utility_belt.png"),
	},
	&"janitorial_belt": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/janitorial_belt.png"),
	},
	&"medical_belt": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/medical_belt.png"),
	},
	&"chef_belt": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/chef_belt.png"),
	},
	&"waist_bag": {
		&"default": preload("res://assets/sprites/items/station_supplies/worn/waist_bag.png"),
	},
}

# In-hand sheets are stored in left, right order.
const HELD := {
	&"crowbar": [
		preload("res://assets/sprites/items/station_supplies/held/crowbar-left.png"),
		preload("res://assets/sprites/items/station_supplies/held/crowbar-right.png"),
	],
	&"screwdriver": [
		preload("res://assets/sprites/items/station_supplies/held/screwdriver-left.png"),
		preload("res://assets/sprites/items/station_supplies/held/screwdriver-right.png"),
	],
	&"wirecutters": [
		preload("res://assets/sprites/items/station_supplies/held/wirecutters-left.png"),
		preload("res://assets/sprites/items/station_supplies/held/wirecutters-right.png"),
	],
	&"welder": [
		preload("res://assets/sprites/items/station_supplies/held/welder-left.png"),
		preload("res://assets/sprites/items/station_supplies/held/welder-right.png"),
	],
	&"multitool": [
		preload("res://assets/sprites/items/station_supplies/held/multitool-left.png"),
		preload("res://assets/sprites/items/station_supplies/held/multitool-right.png"),
	],
	&"flashlight": [
		preload("res://assets/sprites/items/station_supplies/held/flashlight-left.png"),
		preload("res://assets/sprites/items/station_supplies/held/flashlight-right.png"),
	],
	&"binoculars": [
		preload("res://assets/sprites/items/station_supplies/held/binoculars-left.png"),
		preload("res://assets/sprites/items/station_supplies/held/binoculars-right.png"),
	],
	&"geiger_counter": [
		preload("res://assets/sprites/items/station_supplies/held/geiger_counter-left.png"),
		preload("res://assets/sprites/items/station_supplies/held/geiger_counter-right.png"),
	],
	&"scissors": [
		preload("res://assets/sprites/items/station_supplies/held/scissors-left.png"),
		preload("res://assets/sprites/items/station_supplies/held/scissors-right.png"),
	],
	&"rolling_pin": [
		preload("res://assets/sprites/items/station_supplies/held/rolling_pin-left.png"),
		preload("res://assets/sprites/items/station_supplies/held/rolling_pin-right.png"),
	],
	&"wrench": [
		preload("res://assets/sprites/items/station_supplies/held/wrench-left.png"),
		preload("res://assets/sprites/items/station_supplies/held/wrench-right.png"),
	],
}

static func worn_sheet(item_id: StringName, species: StringName) -> Texture2D:
	var sheets: Dictionary = WORN.get(item_id, {})
	return sheets.get(species, sheets.get(&"default"))

static func held_sheet(item_id: StringName, right_hand: bool) -> Texture2D:
	var sheets: Array = HELD.get(item_id, [])
	return sheets[int(right_hand)] if not sheets.is_empty() else null
