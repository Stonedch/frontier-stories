extends Node

const GAME_SCENE := "res://scenes/game/game.tscn"

var storyteller: StringName = &""
var scenario: StringName = &""

func start_new_game(selected_storyteller: StringName, selected_scenario: StringName) -> Error:
	if selected_storyteller == &"" or selected_scenario == &"":
		return ERR_INVALID_PARAMETER
	var error := SceneLoader.change_scene(GAME_SCENE)
	if error == OK:
		storyteller = selected_storyteller
		scenario = selected_scenario
	return error
