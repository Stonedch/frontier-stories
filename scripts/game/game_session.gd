extends Node

const SQUAD_UNIT_SCENE := preload("res://scenes/game/squad_unit.tscn")
const GAME_SCENE := "res://scenes/game/game.tscn"
const FIRST_NAMES_PATH := "res://resources/characters/first_names.json"
const LAST_NAMES_PATH := "res://resources/characters/last_names.json"
const RESERVE_COUNT := 5
const VoiceSynth := preload("res://scripts/audio/speech_voice_synth.gd")
const COLOR_PALETTES_PATH := "res://resources/characters/color_palettes.json"
const SQUAD_SIZES := {
	&"outcast": 1,
	&"shared_shift": 3,
	&"under_lock": 2,
	&"cryosleep_awakening": 3,
}

var storyteller: StringName = &""
var scenario: StringName = &""

var _starting_squad: Array[SquadUnit] = []
var _skin_palettes: Dictionary[StringName, Array] = {}
var _eye_palette: Array[Color] = []

func _ready() -> void:
	var file := FileAccess.open(COLOR_PALETTES_PATH, FileAccess.READ)
	if file == null:
		push_warning("Could not read character color palettes")
		return
	var data: Variant = JSON.parse_string(file.get_as_text())
	if not data is Dictionary:
		push_warning("Character color palettes must contain a JSON object")
		return
	var skin: Variant = data.get("skin")
	if skin is Dictionary:
		for species: StringName in SpeciesComponent.SPECIES:
			_skin_palettes[species] = _read_color_palette(skin.get(str(species)))
	_eye_palette = _read_color_palette(data.get("eyes"))

func _read_color_palette(values: Variant) -> Array[Color]:
	var colors: Array[Color] = []
	if values is Array:
		for value in values:
			if value is String and Color.html_is_valid(value):
				colors.append(Color.html(value))
	return colors

func create_squad(selected_scenario: StringName) -> Array[SquadUnit]:
	return _create_members(SQUAD_SIZES.get(selected_scenario, 0), [])

func create_reserves(active_squad: Array[SquadUnit]) -> Array[SquadUnit]:
	return _create_random_members(RESERVE_COUNT, active_squad)

func create_random_member(existing: Array[SquadUnit]) -> SquadUnit:
	return _create_random_members(1, existing)[0]

func randomize_member_field(member: SquadUnit, field: StringName,
		existing: Array[SquadUnit]) -> void:
	match field:
		&"first_name":
			member.personal_data.first_name = _pick_member_name(FIRST_NAMES_PATH, field, existing, member.personal_data.first_name)
		&"last_name":
			member.personal_data.last_name = _pick_member_name(LAST_NAMES_PATH, field, existing, member.personal_data.last_name)
		&"skin_color":
			member.appearance.skin_color = _pick_color(_skin_palettes.get(member.species_data.species, []), member.appearance.skin_color)
		&"eye_color":
			member.appearance.eye_color = _pick_color(_eye_palette, member.appearance.eye_color)

func _pick_member_name(path: String, field: StringName, existing: Array[SquadUnit],
		current: String) -> String:
	var names := _load_name_pool(path)
	for unit in existing:
		names.erase(unit.personal_data.get(field))
	return current if names.is_empty() else names.pick_random()

func _pick_color(palette: Array, current: Color) -> Color:
	var colors := palette.duplicate()
	colors.erase(current)
	return current if colors.is_empty() else colors.pick_random()

func _create_random_members(count: int, existing: Array[SquadUnit]) -> Array[SquadUnit]:
	var members := _create_members(count, existing)
	for member in members:
		member.set_species(SpeciesComponent.SPECIES.pick_random())
		var skin_colors: Array = _skin_palettes.get(member.species_data.species, [])
		if not skin_colors.is_empty():
			member.appearance.skin_color = skin_colors.pick_random()
		if not _eye_palette.is_empty():
			member.appearance.eye_color = _eye_palette.pick_random()
		member.voice.voice_id = randi_range(0, VoiceSynth.PITCHES.size() - 1)
	return members

func _create_members(member_count: int, existing: Array[SquadUnit]) -> Array[SquadUnit]:
	var members: Array[SquadUnit] = []
	if member_count == 0:
		return members
	var first_names := _load_name_pool(FIRST_NAMES_PATH)
	var last_names := _load_name_pool(LAST_NAMES_PATH)
	for member in existing:
		first_names.erase(member.personal_data.first_name)
		last_names.erase(member.personal_data.last_name)
	first_names.shuffle()
	last_names.shuffle()
	for index in range(member_count):
		var unit := SQUAD_UNIT_SCENE.instantiate() as SquadUnit
		unit.personal_data.first_name = first_names[index] if index < first_names.size() else tr("squad.default_name.%d" % (index + 1))
		if index < last_names.size():
			unit.personal_data.last_name = last_names[index]
		members.append(unit)
	return members

func _load_name_pool(path: String) -> Array[String]:
	var names: Array[String] = []
	var file := FileAccess.open(path, FileAccess.READ)
	if file == null:
		push_warning("Could not read squad name pool %s" % path)
		return names
	var data: Variant = JSON.parse_string(file.get_as_text())
	if data is Dictionary:
		var localized: Variant = data.get(Localization.language, data.get("en"))
		if localized is Array:
			for entry in localized:
				if entry is String and not entry.strip_edges().is_empty():
					names.append(entry.strip_edges())
	if names.is_empty():
		push_warning("Squad name pool %s contains no names for %s" % [path, Localization.language])
	return names

func start_new_game(selected_storyteller: StringName, selected_scenario: StringName,
		selected_squad: Array[SquadUnit]) -> Error:
	if selected_storyteller == &"" or not SQUAD_SIZES.has(selected_scenario):
		return ERR_INVALID_PARAMETER
	if selected_squad.size() != SQUAD_SIZES[selected_scenario]:
		return ERR_INVALID_PARAMETER
	var error := SceneLoader.change_scene(GAME_SCENE)
	if error == OK:
		storyteller = selected_storyteller
		scenario = selected_scenario
		for unit in _starting_squad:
			unit.queue_free()
		_starting_squad = selected_squad.duplicate()
		for unit in _starting_squad:
			if unit.get_parent() == null:
				add_child(unit)
			else:
				unit.reparent(self, false)
	return error

func take_starting_squad() -> Array[SquadUnit]:
	var units := _starting_squad
	_starting_squad = []
	for unit in units:
		remove_child(unit)
	return units
