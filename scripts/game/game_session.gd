extends Node

const Scenarios := preload("res://scripts/game/new_game_scenarios.gd")
const GAME_SCENE := "res://scenes/game/game.tscn"

var storyteller: StringName = &""
var scenario: StringName = &""

var _starting_squad: Array[SquadUnit] = []

func start_new_game(selected_storyteller: StringName, selected_scenario: StringName,
		selected_squad: Array[SquadUnit]) -> Error:
	if selected_storyteller == &"" or not Scenarios.SQUAD_SIZES.has(selected_scenario):
		return ERR_INVALID_PARAMETER
	if selected_squad.size() != Scenarios.SQUAD_SIZES[selected_scenario]:
		return ERR_INVALID_PARAMETER
	var error := SceneLoader.change_scene(GAME_SCENE, true)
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
