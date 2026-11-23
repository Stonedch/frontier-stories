class_name ItemCatalog
extends RefCounted

const SLOTS := [
	&"head", &"glasses", &"mask", &"ears", &"neck", &"uniform", &"suit", &"gloves",
	&"shoes", &"back", &"belt", &"pda", &"right_hand", &"left_hand",
]
const ITEMS := {
	&"passenger_jumpsuit": {
		"name": "entity.passenger_jumpsuit.name", "description": "entity.passenger_jumpsuit.description",
		"icon": preload("res://assets/sprites/items/clothing/passenger_jumpsuit/icon.png"),
		"weight_grams": 500,
		"slots": [&"uniform"],
	},
	&"pda": {
		"name": "inventory.pda", "description": "entity.pda.description",
		"icon": preload("res://assets/sprites/pda/pda.png"),
		"weight_grams": 250,
		"slots": [&"pda"],
	},
	&"wrench": {
		"name": "entity.wrench.name", "description": "entity.wrench.description",
		"icon": preload("res://assets/sprites/items/tools/wrench/icon.png"),
		"weight_grams": 1500,
		"slots": [&"right_hand", &"left_hand"],
	},
	# Head
	&"brown_flat_cap": {
		"name": "entity.brown_flat_cap.name", "weight_grams": 150, "slots": [&"head"],
		"icon": preload("res://assets/sprites/items/station_supplies/brown_flat_cap.png"),
	},
	&"beret": {
		"name": "entity.beret.name", "weight_grams": 180, "slots": [&"head"],
		"icon": preload("res://assets/sprites/items/station_supplies/beret.png"),
	},
	&"bowler_hat": {
		"name": "entity.bowler_hat.name", "weight_grams": 250, "slots": [&"head"],
		"icon": preload("res://assets/sprites/items/station_supplies/bowler_hat.png"),
	},
	&"blue_hardhat": {
		"name": "entity.blue_hardhat.name", "weight_grams": 600, "slots": [&"head"],
		"icon": preload("res://assets/sprites/items/station_supplies/blue_hardhat.png"),
	},
	&"gray_cap": {
		"name": "entity.gray_cap.name", "weight_grams": 120, "slots": [&"head"],
		"icon": preload("res://assets/sprites/items/station_supplies/gray_cap.png"),
	},
	# Glasses
	&"prescription_glasses": {
		"name": "entity.prescription_glasses.name", "weight_grams": 50, "slots": [&"glasses"],
		"icon": preload("res://assets/sprites/items/station_supplies/prescription_glasses.png"),
	},
	&"sunglasses": {
		"name": "entity.sunglasses.name", "weight_grams": 60, "slots": [&"glasses"],
		"icon": preload("res://assets/sprites/items/station_supplies/sunglasses.png"),
	},
	&"safety_glasses": {
		"name": "entity.safety_glasses.name", "weight_grams": 90, "slots": [&"glasses"],
		"icon": preload("res://assets/sprites/items/station_supplies/safety_glasses.png"),
	},
	&"meson_goggles": {
		"name": "entity.meson_goggles.name", "weight_grams": 180, "slots": [&"glasses"],
		"icon": preload("res://assets/sprites/items/station_supplies/meson_goggles.png"),
	},
	&"jamjar_glasses": {
		"name": "entity.jamjar_glasses.name", "weight_grams": 90, "slots": [&"glasses"],
		"icon": preload("res://assets/sprites/items/station_supplies/jamjar_glasses.png"),
	},
	# Mask
	&"breath_mask": {
		"name": "entity.breath_mask.name", "weight_grams": 200, "slots": [&"mask"],
		"icon": preload("res://assets/sprites/items/station_supplies/breath_mask.png"),
	},
	&"gas_mask": {
		"name": "entity.gas_mask.name", "weight_grams": 450, "slots": [&"mask"],
		"icon": preload("res://assets/sprites/items/station_supplies/gas_mask.png"),
	},
	&"sterile_mask": {
		"name": "entity.sterile_mask.name", "weight_grams": 20, "slots": [&"mask"],
		"icon": preload("res://assets/sprites/items/station_supplies/sterile_mask.png"),
	},
	&"neck_gaiter": {
		"name": "entity.neck_gaiter.name", "weight_grams": 60, "slots": [&"mask"],
		"icon": preload("res://assets/sprites/items/station_supplies/neck_gaiter.png"),
	},
	&"fox_mask": {
		"name": "entity.fox_mask.name", "weight_grams": 160, "slots": [&"mask"],
		"icon": preload("res://assets/sprites/items/station_supplies/fox_mask.png"),
	},
	# Ears
	&"cargo_headset": {
		"name": "entity.cargo_headset.name", "weight_grams": 120, "slots": [&"ears"],
		"icon": preload("res://assets/sprites/items/station_supplies/cargo_headset.png"),
	},
	&"engineering_headset": {
		"name": "entity.engineering_headset.name", "weight_grams": 120, "slots": [&"ears"],
		"icon": preload("res://assets/sprites/items/station_supplies/engineering_headset.png"),
	},
	&"medical_headset": {
		"name": "entity.medical_headset.name", "weight_grams": 120, "slots": [&"ears"],
		"icon": preload("res://assets/sprites/items/station_supplies/medical_headset.png"),
	},
	&"science_headset": {
		"name": "entity.science_headset.name", "weight_grams": 120, "slots": [&"ears"],
		"icon": preload("res://assets/sprites/items/station_supplies/science_headset.png"),
	},
	&"service_headset": {
		"name": "entity.service_headset.name", "weight_grams": 120, "slots": [&"ears"],
		"icon": preload("res://assets/sprites/items/station_supplies/service_headset.png"),
	},
	# Neck
	&"black_scarf": {
		"name": "entity.black_scarf.name", "weight_grams": 150, "slots": [&"neck"],
		"icon": preload("res://assets/sprites/items/station_supplies/black_scarf.png"),
	},
	&"blue_scarf": {
		"name": "entity.blue_scarf.name", "weight_grams": 150, "slots": [&"neck"],
		"icon": preload("res://assets/sprites/items/station_supplies/blue_scarf.png"),
	},
	&"zebra_scarf": {
		"name": "entity.zebra_scarf.name", "weight_grams": 150, "slots": [&"neck"],
		"icon": preload("res://assets/sprites/items/station_supplies/zebra_scarf.png"),
	},
	&"red_tie": {
		"name": "entity.red_tie.name", "weight_grams": 60, "slots": [&"neck"],
		"icon": preload("res://assets/sprites/items/station_supplies/red_tie.png"),
	},
	&"stethoscope": {
		"name": "entity.stethoscope.name", "weight_grams": 200, "slots": [&"neck"],
		"icon": preload("res://assets/sprites/items/station_supplies/stethoscope.png"),
	},
	# Uniform
	&"cargo_jumpsuit": {
		"name": "entity.cargo_jumpsuit.name", "weight_grams": 500, "slots": [&"uniform"],
		"icon": preload("res://assets/sprites/items/station_supplies/cargo_jumpsuit.png"),
	},
	&"engineering_jumpsuit": {
		"name": "entity.engineering_jumpsuit.name", "weight_grams": 550, "slots": [&"uniform"],
		"icon": preload("res://assets/sprites/items/station_supplies/engineering_jumpsuit.png"),
	},
	&"medical_jumpsuit": {
		"name": "entity.medical_jumpsuit.name", "weight_grams": 500, "slots": [&"uniform"],
		"icon": preload("res://assets/sprites/items/station_supplies/medical_jumpsuit.png"),
	},
	&"scientist_jumpsuit": {
		"name": "entity.scientist_jumpsuit.name", "weight_grams": 500, "slots": [&"uniform"],
		"icon": preload("res://assets/sprites/items/station_supplies/scientist_jumpsuit.png"),
	},
	&"janitor_jumpsuit": {
		"name": "entity.janitor_jumpsuit.name", "weight_grams": 500, "slots": [&"uniform"],
		"icon": preload("res://assets/sprites/items/station_supplies/janitor_jumpsuit.png"),
	},
	# Suit
	&"bomber_jacket": {
		"name": "entity.bomber_jacket.name", "weight_grams": 850, "slots": [&"suit"],
		"icon": preload("res://assets/sprites/items/station_supplies/bomber_jacket.png"),
	},
	&"lab_coat": {
		"name": "entity.lab_coat.name", "weight_grams": 550, "slots": [&"suit"],
		"icon": preload("res://assets/sprites/items/station_supplies/lab_coat.png"),
	},
	&"detective_coat": {
		"name": "entity.detective_coat.name", "weight_grams": 1100, "slots": [&"suit"],
		"icon": preload("res://assets/sprites/items/station_supplies/detective_coat.png"),
	},
	&"trench_coat": {
		"name": "entity.trench_coat.name", "weight_grams": 1200, "slots": [&"suit"],
		"icon": preload("res://assets/sprites/items/station_supplies/trench_coat.png"),
	},
	&"winter_coat": {
		"name": "entity.winter_coat.name", "weight_grams": 1250, "slots": [&"suit"],
		"icon": preload("res://assets/sprites/items/station_supplies/winter_coat.png"),
	},
	# Gloves
	&"black_gloves": {
		"name": "entity.black_gloves.name", "weight_grams": 100, "slots": [&"gloves"],
		"icon": preload("res://assets/sprites/items/station_supplies/black_gloves.png"),
	},
	&"insulated_gloves": {
		"name": "entity.insulated_gloves.name", "weight_grams": 200, "slots": [&"gloves"],
		"icon": preload("res://assets/sprites/items/station_supplies/insulated_gloves.png"),
	},
	&"latex_gloves": {
		"name": "entity.latex_gloves.name", "weight_grams": 30, "slots": [&"gloves"],
		"icon": preload("res://assets/sprites/items/station_supplies/latex_gloves.png"),
	},
	&"nitrile_gloves": {
		"name": "entity.nitrile_gloves.name", "weight_grams": 35, "slots": [&"gloves"],
		"icon": preload("res://assets/sprites/items/station_supplies/nitrile_gloves.png"),
	},
	&"leather_gloves": {
		"name": "entity.leather_gloves.name", "weight_grams": 150, "slots": [&"gloves"],
		"icon": preload("res://assets/sprites/items/station_supplies/leather_gloves.png"),
	},
	# Shoes
	&"jackboots": {
		"name": "entity.jackboots.name", "weight_grams": 1250, "slots": [&"shoes"],
		"icon": preload("res://assets/sprites/items/station_supplies/jackboots.png"),
	},
	&"winter_boots": {
		"name": "entity.winter_boots.name", "weight_grams": 1100, "slots": [&"shoes"],
		"icon": preload("res://assets/sprites/items/station_supplies/winter_boots.png"),
	},
	&"brown_cowboy_boots": {
		"name": "entity.brown_cowboy_boots.name", "weight_grams": 1000, "slots": [&"shoes"],
		"icon": preload("res://assets/sprites/items/station_supplies/brown_cowboy_boots.png"),
	},
	&"leather_shoes": {
		"name": "entity.leather_shoes.name", "weight_grams": 650, "slots": [&"shoes"],
		"icon": preload("res://assets/sprites/items/station_supplies/leather_shoes.png"),
	},
	&"sandals": {
		"name": "entity.sandals.name", "weight_grams": 400, "slots": [&"shoes"],
		"icon": preload("res://assets/sprites/items/station_supplies/sandals.png"),
	},
	# Back
	&"backpack": {
		"name": "entity.backpack.name", "weight_grams": 700, "slots": [&"back"],
		"icon": preload("res://assets/sprites/items/station_supplies/backpack.png"),
	},
	&"cargo_backpack": {
		"name": "entity.cargo_backpack.name", "weight_grams": 800, "slots": [&"back"],
		"icon": preload("res://assets/sprites/items/station_supplies/cargo_backpack.png"),
	},
	&"engineering_backpack": {
		"name": "entity.engineering_backpack.name", "weight_grams": 900, "slots": [&"back"],
		"icon": preload("res://assets/sprites/items/station_supplies/engineering_backpack.png"),
	},
	&"medical_backpack": {
		"name": "entity.medical_backpack.name", "weight_grams": 750, "slots": [&"back"],
		"icon": preload("res://assets/sprites/items/station_supplies/medical_backpack.png"),
	},
	&"chemistry_backpack": {
		"name": "entity.chemistry_backpack.name", "weight_grams": 800, "slots": [&"back"],
		"icon": preload("res://assets/sprites/items/station_supplies/chemistry_backpack.png"),
	},
	# Belt
	&"utility_belt": {
		"name": "entity.utility_belt.name", "weight_grams": 450, "slots": [&"belt"],
		"icon": preload("res://assets/sprites/items/station_supplies/utility_belt.png"),
	},
	&"janitorial_belt": {
		"name": "entity.janitorial_belt.name", "weight_grams": 400, "slots": [&"belt"],
		"icon": preload("res://assets/sprites/items/station_supplies/janitorial_belt.png"),
	},
	&"medical_belt": {
		"name": "entity.medical_belt.name", "weight_grams": 400, "slots": [&"belt"],
		"icon": preload("res://assets/sprites/items/station_supplies/medical_belt.png"),
	},
	&"chef_belt": {
		"name": "entity.chef_belt.name", "weight_grams": 400, "slots": [&"belt"],
		"icon": preload("res://assets/sprites/items/station_supplies/chef_belt.png"),
	},
	&"waist_bag": {
		"name": "entity.waist_bag.name", "weight_grams": 250, "slots": [&"belt"],
		"icon": preload("res://assets/sprites/items/station_supplies/waist_bag.png"),
	},
	# Pda
	&"cargo_pda": {
		"name": "entity.cargo_pda.name", "weight_grams": 250, "slots": [&"pda"],
		"icon": preload("res://assets/sprites/items/station_supplies/cargo_pda.png"),
	},
	&"engineering_pda": {
		"name": "entity.engineering_pda.name", "weight_grams": 250, "slots": [&"pda"],
		"icon": preload("res://assets/sprites/items/station_supplies/engineering_pda.png"),
	},
	&"medical_pda": {
		"name": "entity.medical_pda.name", "weight_grams": 250, "slots": [&"pda"],
		"icon": preload("res://assets/sprites/items/station_supplies/medical_pda.png"),
	},
	&"science_pda": {
		"name": "entity.science_pda.name", "weight_grams": 250, "slots": [&"pda"],
		"icon": preload("res://assets/sprites/items/station_supplies/science_pda.png"),
	},
	&"janitor_pda": {
		"name": "entity.janitor_pda.name", "weight_grams": 250, "slots": [&"pda"],
		"icon": preload("res://assets/sprites/items/station_supplies/janitor_pda.png"),
	},
	# Small items
	&"pen": {
		"name": "entity.pen.name", "weight_grams": 20, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/pen.png"),
	},
	&"iron_coin": {
		"name": "entity.iron_coin.name", "weight_grams": 10, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/iron_coin.png"),
	},
	&"glowstick": {
		"name": "entity.glowstick.name", "weight_grams": 50, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/glowstick.png"),
	},
	&"compact_disc": {
		"name": "entity.compact_disc.name", "weight_grams": 20, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/compact_disc.png"),
	},
	&"approval_stamp": {
		"name": "entity.approval_stamp.name", "weight_grams": 80, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/approval_stamp.png"),
	},
	&"silver_coin": {
		"name": "entity.silver_coin.name", "weight_grams": 10, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/silver_coin.png"),
	},
	&"gold_coin": {
		"name": "entity.gold_coin.name", "weight_grams": 15, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/gold_coin.png"),
	},
	&"flare": {
		"name": "entity.flare.name", "weight_grams": 100, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/flare.png"),
	},
	&"sample_tube": {
		"name": "entity.sample_tube.name", "weight_grams": 60, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/sample_tube.png"),
	},
	&"denial_stamp": {
		"name": "entity.denial_stamp.name", "weight_grams": 80, "slots": [],
		"icon": preload("res://assets/sprites/items/station_supplies/denial_stamp.png"),
	},
	# Right hand
	&"crowbar": {
		"name": "entity.crowbar.name", "weight_grams": 1100, "slots": [&"right_hand", &"left_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/crowbar.png"),
	},
	&"screwdriver": {
		"name": "entity.screwdriver.name", "weight_grams": 200, "slots": [&"right_hand", &"left_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/screwdriver.png"),
	},
	&"wirecutters": {
		"name": "entity.wirecutters.name", "weight_grams": 300, "slots": [&"right_hand", &"left_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/wirecutters.png"),
	},
	&"welder": {
		"name": "entity.welder.name", "weight_grams": 900, "slots": [&"right_hand", &"left_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/welder.png"),
	},
	&"multitool": {
		"name": "entity.multitool.name", "weight_grams": 250, "slots": [&"right_hand", &"left_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/multitool.png"),
	},
	# Left hand
	&"flashlight": {
		"name": "entity.flashlight.name", "weight_grams": 350, "slots": [&"left_hand", &"right_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/flashlight.png"),
	},
	&"binoculars": {
		"name": "entity.binoculars.name", "weight_grams": 600, "slots": [&"left_hand", &"right_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/binoculars.png"),
	},
	&"geiger_counter": {
		"name": "entity.geiger_counter.name", "weight_grams": 400, "slots": [&"left_hand", &"right_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/geiger_counter.png"),
	},
	&"scissors": {
		"name": "entity.scissors.name", "weight_grams": 150, "slots": [&"left_hand", &"right_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/scissors.png"),
	},
	&"rolling_pin": {
		"name": "entity.rolling_pin.name", "weight_grams": 300, "slots": [&"left_hand", &"right_hand"],
		"icon": preload("res://assets/sprites/items/station_supplies/rolling_pin.png"),
	},
}

static func has_item(id: Variant) -> bool:
	return (id is StringName or id is String) and ITEMS.has(id)

static func fits_slot(id: StringName, slot: StringName) -> bool:
	return slot in ITEMS[id].slots
