class_name ItemCatalog
extends RefCounted

const SLOTS := [
	&"head", &"glasses", &"mask", &"ears", &"neck", &"uniform", &"suit", &"gloves",
	&"shoes", &"back", &"belt", &"pda", &"right_hand", &"left_hand",
]
const ITEMS := {
	&"passenger_jumpsuit": {
		"scene": preload("res://scenes/game/items/passenger_jumpsuit.tscn"),
		"name": "entity.passenger_jumpsuit.name", "description": "entity.passenger_jumpsuit.description",
		"icon": preload("res://assets/sprites/items/clothing/passenger_jumpsuit/icon.png"),
		"weight_grams": 500,
		"slots": [&"uniform"],
	},
	&"pda": {
		"scene": preload("res://scenes/game/items/pda.tscn"),
		"name": "inventory.pda", "description": "entity.pda.description",
		"icon": preload("res://assets/sprites/pda/pda.png"),
		"weight_grams": 250,
		"slots": [&"pda"],
	},
	&"wrench": {
		"scene": preload("res://scenes/game/items/wrench.tscn"),
		"name": "entity.wrench.name", "description": "entity.wrench.description",
		"icon": preload("res://assets/sprites/items/tools/wrench/icon.png"),
		"weight_grams": 1500,
		"slots": [&"right_hand", &"left_hand"],
	},
	# Head
	&"brown_flat_cap": {
		"scene": preload("res://scenes/game/items/brown_flat_cap.tscn"),
		"name": "entity.brown_flat_cap.name", "weight_grams": 150, "slots": [&"head"],
		"icon": preload("res://assets/sprites/items/station_supplies/brown_flat_cap.png"),
	},
	&"beret": {
		"scene": preload("res://scenes/game/items/beret.tscn"),
		"name": "entity.beret.name", "weight_grams": 180, "slots": [&"head"],
		"icon": preload("res://assets/sprites/items/station_supplies/beret.png"),
	},
	&"bowler_hat": {
		"scene": preload("res://scenes/game/items/bowler_hat.tscn"),
		"name": "entity.bowler_hat.name", "weight_grams": 250, "slots": [&"head"],
		"icon": preload("res://assets/sprites/items/station_supplies/bowler_hat.png"),
	},
	&"blue_hardhat": {
		"scene": preload("res://scenes/game/items/blue_hardhat.tscn"),
		"name": "entity.blue_hardhat.name", "weight_grams": 600, "slots": [&"head"],
		"icon": preload("res://assets/sprites/items/station_supplies/blue_hardhat.png"),
	},
	&"gray_cap": {
		"scene": preload("res://scenes/game/items/gray_cap.tscn"),
		"name": "entity.gray_cap.name", "weight_grams": 120, "slots": [&"head"],
		"icon": preload("res://assets/sprites/items/station_supplies/gray_cap.png"),
	},
	# Glasses
	&"prescription_glasses": {
		"scene": preload("res://scenes/game/items/prescription_glasses.tscn"),
		"name": "entity.prescription_glasses.name", "weight_grams": 50, "slots": [&"glasses"],
		"icon": preload("res://assets/sprites/items/station_supplies/prescription_glasses.png"),
	},
	&"sunglasses": {
		"scene": preload("res://scenes/game/items/sunglasses.tscn"),
		"name": "entity.sunglasses.name", "weight_grams": 60, "slots": [&"glasses"],
		"icon": preload("res://assets/sprites/items/station_supplies/sunglasses.png"),
	},
	&"safety_glasses": {
		"scene": preload("res://scenes/game/items/safety_glasses.tscn"),
		"name": "entity.safety_glasses.name", "weight_grams": 90, "slots": [&"glasses"],
		"icon": preload("res://assets/sprites/items/station_supplies/safety_glasses.png"),
	},
	&"meson_goggles": {
		"scene": preload("res://scenes/game/items/meson_goggles.tscn"),
		"name": "entity.meson_goggles.name", "weight_grams": 180, "slots": [&"glasses"],
		"icon": preload("res://assets/sprites/items/station_supplies/meson_goggles.png"),
	},
	&"jamjar_glasses": {
		"scene": preload("res://scenes/game/items/jamjar_glasses.tscn"),
		"name": "entity.jamjar_glasses.name", "weight_grams": 90, "slots": [&"glasses"],
		"icon": preload("res://assets/sprites/items/station_supplies/jamjar_glasses.png"),
	},
	# Mask
	&"breath_mask": {
		"scene": preload("res://scenes/game/items/breath_mask.tscn"),
		"name": "entity.breath_mask.name", "weight_grams": 200, "slots": [&"mask"],
		"icon": preload("res://assets/sprites/items/station_supplies/breath_mask.png"),
	},
	&"gas_mask": {
		"scene": preload("res://scenes/game/items/gas_mask.tscn"),
		"name": "entity.gas_mask.name", "weight_grams": 450, "slots": [&"mask"],
		"icon": preload("res://assets/sprites/items/station_supplies/gas_mask.png"),
	},
	&"sterile_mask": {
		"scene": preload("res://scenes/game/items/sterile_mask.tscn"),
		"name": "entity.sterile_mask.name", "weight_grams": 20, "slots": [&"mask"],
		"icon": preload("res://assets/sprites/items/station_supplies/sterile_mask.png"),
	},
	&"neck_gaiter": {
		"scene": preload("res://scenes/game/items/neck_gaiter.tscn"),
		"name": "entity.neck_gaiter.name", "weight_grams": 60, "slots": [&"mask"],
		"icon": preload("res://assets/sprites/items/station_supplies/neck_gaiter.png"),
	},
	&"fox_mask": {
		"scene": preload("res://scenes/game/items/fox_mask.tscn"),
		"name": "entity.fox_mask.name", "weight_grams": 160, "slots": [&"mask"],
		"icon": preload("res://assets/sprites/items/station_supplies/fox_mask.png"),
	},
	# Ears
	&"cargo_headset": {
		"scene": preload("res://scenes/game/items/cargo_headset.tscn"),
		"name": "entity.cargo_headset.name", "weight_grams": 120, "slots": [&"ears"],
		"icon": preload("res://assets/sprites/items/station_supplies/cargo_headset.png"),
	},
	&"engineering_headset": {
		"scene": preload("res://scenes/game/items/engineering_headset.tscn"),
		"name": "entity.engineering_headset.name", "weight_grams": 120, "slots": [&"ears"],
		"icon": preload("res://assets/sprites/items/station_supplies/engineering_headset.png"),
	},
	&"medical_headset": {
		"scene": preload("res://scenes/game/items/medical_headset.tscn"),
		"name": "entity.medical_headset.name", "weight_grams": 120, "slots": [&"ears"],
		"icon": preload("res://assets/sprites/items/station_supplies/medical_headset.png"),
	},
	&"science_headset": {
		"scene": preload("res://scenes/game/items/science_headset.tscn"),
		"name": "entity.science_headset.name", "weight_grams": 120, "slots": [&"ears"],
		"icon": preload("res://assets/sprites/items/station_supplies/science_headset.png"),
	},
	&"service_headset": {
		"scene": preload("res://scenes/game/items/service_headset.tscn"),
		"name": "entity.service_headset.name", "weight_grams": 120, "slots": [&"ears"],
		"icon": preload("res://assets/sprites/items/station_supplies/service_headset.png"),
	},
	# Neck
	&"black_scarf": {
		"scene": preload("res://scenes/game/items/black_scarf.tscn"),
		"name": "entity.black_scarf.name", "weight_grams": 150, "slots": [&"neck"],
		"icon": preload("res://assets/sprites/items/station_supplies/black_scarf.png"),
	},
	&"blue_scarf": {
		"scene": preload("res://scenes/game/items/blue_scarf.tscn"),
		"name": "entity.blue_scarf.name", "weight_grams": 150, "slots": [&"neck"],
		"icon": preload("res://assets/sprites/items/station_supplies/blue_scarf.png"),
	},
	&"zebra_scarf": {
		"scene": preload("res://scenes/game/items/zebra_scarf.tscn"),
		"name": "entity.zebra_scarf.name", "weight_grams": 150, "slots": [&"neck"],
		"icon": preload("res://assets/sprites/items/station_supplies/zebra_scarf.png"),
	},
	&"red_tie": {
		"scene": preload("res://scenes/game/items/red_tie.tscn"),
		"name": "entity.red_tie.name", "weight_grams": 60, "slots": [&"neck"],
		"icon": preload("res://assets/sprites/items/station_supplies/red_tie.png"),
	},
	&"stethoscope": {
		"scene": preload("res://scenes/game/items/stethoscope.tscn"),
		"name": "entity.stethoscope.name", "weight_grams": 200, "slots": [&"neck"],
		"icon": preload("res://assets/sprites/items/station_supplies/stethoscope.png"),
	},
	# Uniform
	&"cargo_jumpsuit": {
		"scene": preload("res://scenes/game/items/cargo_jumpsuit.tscn"),
		"name": "entity.cargo_jumpsuit.name", "weight_grams": 500, "slots": [&"uniform"],
		"icon": preload("res://assets/sprites/items/station_supplies/cargo_jumpsuit.png"),
	},
	&"engineering_jumpsuit": {
		"scene": preload("res://scenes/game/items/engineering_jumpsuit.tscn"),
		"name": "entity.engineering_jumpsuit.name", "weight_grams": 550, "slots": [&"uniform"],
		"icon": preload("res://assets/sprites/items/station_supplies/engineering_jumpsuit.png"),
	},
	&"medical_jumpsuit": {
		"scene": preload("res://scenes/game/items/medical_jumpsuit.tscn"),
		"name": "entity.medical_jumpsuit.name", "weight_grams": 500, "slots": [&"uniform"],
		"icon": preload("res://assets/sprites/items/station_supplies/medical_jumpsuit.png"),
	},
	&"scientist_jumpsuit": {
		"scene": preload("res://scenes/game/items/scientist_jumpsuit.tscn"),
		"name": "entity.scientist_jumpsuit.name", "weight_grams": 500, "slots": [&"uniform"],
		"icon": preload("res://assets/sprites/items/station_supplies/scientist_jumpsuit.png"),
	},
	&"janitor_jumpsuit": {
		"scene": preload("res://scenes/game/items/janitor_jumpsuit.tscn"),
		"name": "entity.janitor_jumpsuit.name", "weight_grams": 500, "slots": [&"uniform"],
		"icon": preload("res://assets/sprites/items/station_supplies/janitor_jumpsuit.png"),
	},
	# Suit
	&"bomber_jacket": {
		"scene": preload("res://scenes/game/items/bomber_jacket.tscn"),
		"name": "entity.bomber_jacket.name", "weight_grams": 850, "slots": [&"suit"],
		"icon": preload("res://assets/sprites/items/station_supplies/bomber_jacket.png"),
	},
	&"lab_coat": {
		"scene": preload("res://scenes/game/items/lab_coat.tscn"),
		"name": "entity.lab_coat.name", "weight_grams": 550, "slots": [&"suit"],
		"icon": preload("res://assets/sprites/items/station_supplies/lab_coat.png"),
	},
	&"detective_coat": {
		"scene": preload("res://scenes/game/items/detective_coat.tscn"),
		"name": "entity.detective_coat.name", "weight_grams": 1100, "slots": [&"suit"],
		"icon": preload("res://assets/sprites/items/station_supplies/detective_coat.png"),
	},
	&"trench_coat": {
		"scene": preload("res://scenes/game/items/trench_coat.tscn"),
		"name": "entity.trench_coat.name", "weight_grams": 1200, "slots": [&"suit"],
		"icon": preload("res://assets/sprites/items/station_supplies/trench_coat.png"),
	},
	&"winter_coat": {
		"scene": preload("res://scenes/game/items/winter_coat.tscn"),
		"name": "entity.winter_coat.name", "weight_grams": 1250, "slots": [&"suit"],
		"icon": preload("res://assets/sprites/items/station_supplies/winter_coat.png"),
	},
	# Gloves
	&"black_gloves": {
		"scene": preload("res://scenes/game/items/black_gloves.tscn"),
		"name": "entity.black_gloves.name", "weight_grams": 100, "slots": [&"gloves"],
		"icon": preload("res://assets/sprites/items/station_supplies/black_gloves.png"),
	},
	&"insulated_gloves": {
		"scene": preload("res://scenes/game/items/insulated_gloves.tscn"),
		"name": "entity.insulated_gloves.name", "weight_grams": 200, "slots": [&"gloves"],
		"icon": preload("res://assets/sprites/items/station_supplies/insulated_gloves.png"),
	},
	&"latex_gloves": {
		"scene": preload("res://scenes/game/items/latex_gloves.tscn"),
		"name": "entity.latex_gloves.name", "weight_grams": 30, "slots": [&"gloves"],
		"icon": preload("res://assets/sprites/items/station_supplies/latex_gloves.png"),
	},
	&"nitrile_gloves": {
		"scene": preload("res://scenes/game/items/nitrile_gloves.tscn"),
		"name": "entity.nitrile_gloves.name", "weight_grams": 35, "slots": [&"gloves"],
		"icon": preload("res://assets/sprites/items/station_supplies/nitrile_gloves.png"),
	},
	&"leather_gloves": {
		"scene": preload("res://scenes/game/items/leather_gloves.tscn"),
		"name": "entity.leather_gloves.name", "weight_grams": 150, "slots": [&"gloves"],
		"icon": preload("res://assets/sprites/items/station_supplies/leather_gloves.png"),
	},
	# Shoes
	&"jackboots": {
		"scene": preload("res://scenes/game/items/jackboots.tscn"),
		"name": "entity.jackboots.name", "weight_grams": 1250, "slots": [&"shoes"],
		"icon": preload("res://assets/sprites/items/station_supplies/jackboots.png"),
	},
	&"winter_boots": {
		"scene": preload("res://scenes/game/items/winter_boots.tscn"),
		"name": "entity.winter_boots.name", "weight_grams": 1100, "slots": [&"shoes"],
		"icon": preload("res://assets/sprites/items/station_supplies/winter_boots.png"),
	},
	&"brown_cowboy_boots": {
		"scene": preload("res://scenes/game/items/brown_cowboy_boots.tscn"),
		"name": "entity.brown_cowboy_boots.name", "weight_grams": 1000, "slots": [&"shoes"],
		"icon": preload("res://assets/sprites/items/station_supplies/brown_cowboy_boots.png"),
	},
	&"leather_shoes": {
		"scene": preload("res://scenes/game/items/leather_shoes.tscn"),
		"name": "entity.leather_shoes.name", "weight_grams": 650, "slots": [&"shoes"],
		"icon": preload("res://assets/sprites/items/station_supplies/leather_shoes.png"),
	},
	&"sandals": {
		"scene": preload("res://scenes/game/items/sandals.tscn"),
		"name": "entity.sandals.name", "weight_grams": 400, "slots": [&"shoes"],
		"icon": preload("res://assets/sprites/items/station_supplies/sandals.png"),
	},
	# Back
	&"backpack": {
		"scene": preload("res://scenes/game/items/backpack.tscn"),
		"name": "entity.backpack.name", "weight_grams": 700, "slots": [&"back"],
		"icon": preload("res://assets/sprites/items/station_supplies/backpack.png"),
	},
	&"cargo_backpack": {
		"scene": preload("res://scenes/game/items/cargo_backpack.tscn"),
		"name": "entity.cargo_backpack.name", "weight_grams": 800, "slots": [&"back"],
		"icon": preload("res://assets/sprites/items/station_supplies/cargo_backpack.png"),
	},
	&"engineering_backpack": {
		"scene": preload("res://scenes/game/items/engineering_backpack.tscn"),
		"name": "entity.engineering_backpack.name", "weight_grams": 900, "slots": [&"back"],
		"icon": preload("res://assets/sprites/items/station_supplies/engineering_backpack.png"),
	},
	&"medical_backpack": {
		"scene": preload("res://scenes/game/items/medical_backpack.tscn"),
		"name": "entity.medical_backpack.name", "weight_grams": 750, "slots": [&"back"],
		"icon": preload("res://assets/sprites/items/station_supplies/medical_backpack.png"),
	},
	&"chemistry_backpack": {
		"scene": preload("res://scenes/game/items/chemistry_backpack.tscn"),
		"name": "entity.chemistry_backpack.name", "weight_grams": 800, "slots": [&"back"],
		"icon": preload("res://assets/sprites/items/station_supplies/chemistry_backpack.png"),
	},
	# Belt
	&"utility_belt": {
		"scene": preload("res://scenes/game/items/utility_belt.tscn"),
		"name": "entity.utility_belt.name", "weight_grams": 450, "slots": [&"belt"],
		"icon": preload("res://assets/sprites/items/station_supplies/utility_belt.png"),
	},
	&"janitorial_belt": {
		"scene": preload("res://scenes/game/items/janitorial_belt.tscn"),
		"name": "entity.janitorial_belt.name", "weight_grams": 400, "slots": [&"belt"],
		"icon": preload("res://assets/sprites/items/station_supplies/janitorial_belt.png"),
	},
	&"medical_belt": {
		"scene": preload("res://scenes/game/items/medical_belt.tscn"),
		"name": "entity.medical_belt.name", "weight_grams": 400, "slots": [&"belt"],
		"icon": preload("res://assets/sprites/items/station_supplies/medical_belt.png"),
	},
	&"chef_belt": {
		"scene": preload("res://scenes/game/items/chef_belt.tscn"),
		"name": "entity.chef_belt.name", "weight_grams": 400, "slots": [&"belt"],
		"icon": preload("res://assets/sprites/items/station_supplies/chef_belt.png"),
	},
	&"waist_bag": {
		"scene": preload("res://scenes/game/items/waist_bag.tscn"),
		"name": "entity.waist_bag.name", "weight_grams": 250, "slots": [&"belt"],
		"icon": preload("res://assets/sprites/items/station_supplies/waist_bag.png"),
	},
	# Pda
	&"cargo_pda": {
		"scene": preload("res://scenes/game/items/cargo_pda.tscn"),
		"name": "entity.cargo_pda.name", "weight_grams": 250, "slots": [&"pda"],
		"icon": preload("res://assets/sprites/items/station_supplies/cargo_pda.png"),
	},
	&"engineering_pda": {
		"scene": preload("res://scenes/game/items/engineering_pda.tscn"),
		"name": "entity.engineering_pda.name", "weight_grams": 250, "slots": [&"pda"],
		"icon": preload("res://assets/sprites/items/station_supplies/engineering_pda.png"),
	},
	&"medical_pda": {
		"scene": preload("res://scenes/game/items/medical_pda.tscn"),
		"name": "entity.medical_pda.name", "weight_grams": 250, "slots": [&"pda"],
		"icon": preload("res://assets/sprites/items/station_supplies/medical_pda.png"),
	},
	&"science_pda": {
		"scene": preload("res://scenes/game/items/science_pda.tscn"),
		"name": "entity.science_pda.name", "weight_grams": 250, "slots": [&"pda"],
		"icon": preload("res://assets/sprites/items/station_supplies/science_pda.png"),
	},
	&"janitor_pda": {
		"scene": preload("res://scenes/game/items/janitor_pda.tscn"),
		"name": "entity.janitor_pda.name", "weight_grams": 250, "slots": [&"pda"],
		"icon": preload("res://assets/sprites/items/station_supplies/janitor_pda.png"),
	},
	# Small items
	&"pen": {
		"scene": preload("res://scenes/game/items/pen.tscn"),
		"name": "entity.pen.name", "weight_grams": 20, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/pen.png"),
	},
	&"iron_coin": {
		"scene": preload("res://scenes/game/items/iron_coin.tscn"),
		"name": "entity.iron_coin.name", "weight_grams": 10, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/iron_coin.png"),
	},
	&"glowstick": {
		"scene": preload("res://scenes/game/items/glowstick.tscn"),
		"name": "entity.glowstick.name", "weight_grams": 50, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/glowstick.png"),
	},
	&"compact_disc": {
		"scene": preload("res://scenes/game/items/compact_disc.tscn"),
		"name": "entity.compact_disc.name", "weight_grams": 20, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/compact_disc.png"),
	},
	&"approval_stamp": {
		"scene": preload("res://scenes/game/items/approval_stamp.tscn"),
		"name": "entity.approval_stamp.name", "weight_grams": 80, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/approval_stamp.png"),
	},
	&"silver_coin": {
		"scene": preload("res://scenes/game/items/silver_coin.tscn"),
		"name": "entity.silver_coin.name", "weight_grams": 10, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/silver_coin.png"),
	},
	&"gold_coin": {
		"scene": preload("res://scenes/game/items/gold_coin.tscn"),
		"name": "entity.gold_coin.name", "weight_grams": 15, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/gold_coin.png"),
	},
	&"flare": {
		"scene": preload("res://scenes/game/items/flare.tscn"),
		"name": "entity.flare.name", "weight_grams": 100, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/flare.png"),
	},
	&"sample_tube": {
		"scene": preload("res://scenes/game/items/sample_tube.tscn"),
		"name": "entity.sample_tube.name", "weight_grams": 60, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/sample_tube.png"),
	},
	&"denial_stamp": {
		"scene": preload("res://scenes/game/items/denial_stamp.tscn"),
		"name": "entity.denial_stamp.name", "weight_grams": 80, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/denial_stamp.png"),
	},
	# Right hand
	&"crowbar": {
		"scene": preload("res://scenes/game/items/crowbar.tscn"),
		"name": "entity.crowbar.name", "weight_grams": 1100, "slots": [&"right_hand", &"left_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/crowbar.png"),
	},
	&"screwdriver": {
		"scene": preload("res://scenes/game/items/screwdriver.tscn"),
		"name": "entity.screwdriver.name", "weight_grams": 200, "slots": [&"right_hand", &"left_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/screwdriver.png"),
	},
	&"wirecutters": {
		"scene": preload("res://scenes/game/items/wirecutters.tscn"),
		"name": "entity.wirecutters.name", "weight_grams": 300, "slots": [&"right_hand", &"left_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/wirecutters.png"),
	},
	&"welder": {
		"scene": preload("res://scenes/game/items/welder.tscn"),
		"name": "entity.welder.name", "weight_grams": 900, "slots": [&"right_hand", &"left_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/welder.png"),
	},
	&"multitool": {
		"scene": preload("res://scenes/game/items/multitool.tscn"),
		"name": "entity.multitool.name", "weight_grams": 250, "slots": [&"right_hand", &"left_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/multitool.png"),
	},
	# Left hand
	&"flashlight": {
		"scene": preload("res://scenes/game/items/flashlight.tscn"),
		"name": "entity.flashlight.name", "weight_grams": 350, "slots": [&"left_hand", &"right_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/flashlight.png"),
	},
	&"binoculars": {
		"scene": preload("res://scenes/game/items/binoculars.tscn"),
		"name": "entity.binoculars.name", "weight_grams": 600, "slots": [&"left_hand", &"right_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/binoculars.png"),
	},
	&"geiger_counter": {
		"scene": preload("res://scenes/game/items/geiger_counter.tscn"),
		"name": "entity.geiger_counter.name", "weight_grams": 400, "slots": [&"left_hand", &"right_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/geiger_counter.png"),
	},
	&"scissors": {
		"scene": preload("res://scenes/game/items/scissors.tscn"),
		"name": "entity.scissors.name", "weight_grams": 150, "slots": [&"left_hand", &"right_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/scissors.png"),
	},
	&"rolling_pin": {
		"scene": preload("res://scenes/game/items/rolling_pin.tscn"),
		"name": "entity.rolling_pin.name", "weight_grams": 300, "slots": [&"left_hand", &"right_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/rolling_pin.png"),
	},
}

static func has_item(id: Variant) -> bool:
	return (id is StringName or id is String) and ITEMS.has(id)

static func fits_slot(id: StringName, slot: StringName) -> bool:
	return slot in ITEMS[id].slots
