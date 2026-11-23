extends FloatingWindow

enum Step { STORYTELLER, SCENARIO, SQUAD }

const STORYTELLERS := [&"ida_warden", &"runa_storm", &"kai_wildcard"]
const Scenarios := preload("res://scripts/game/new_game_scenarios.gd")
const SquadGenerator := preload("res://scripts/game/squad_generator.gd")
const BUTTON_SCENE := preload("res://scenes/ui/button.tscn")
const CAPTION_SCENE := preload("res://scenes/ui/caption.tscn")
const SCENARIO_EXTRA_HEIGHT := 36
const SQUAD_EDITOR_SIZE := Vector2i(960, 690)
const STEP_TITLES := ["storyteller.choose", "scenario.choose", "squad.edit"]

@export var button_sounds: ButtonSounds

var _squad_generator := SquadGenerator.new()
var _storyteller_group := ButtonGroup.new()
var _scenario_group := ButtonGroup.new()
var _step := Step.STORYTELLER
var _scenario_extra_height := 0
var _size_before_squad := Vector2i.ZERO
var _edited_scenario: StringName = &""

@onready var _storytellers: VBoxContainer = %Storytellers
@onready var _scenarios: VBoxContainer = %Scenarios
@onready var _squad_editor: SquadEditor = %SquadEditor
@onready var _scroll: ScrollContainer = %Scroll
@onready var _back: Button = %Back
@onready var _advance: Button = %Advance

func _ready() -> void:
	super()
	_squad_editor.button_sounds = button_sounds
	_squad_editor.random_member_factory = _squad_generator.create_random_member
	_squad_editor.randomize_member_field = _squad_generator.randomize_member_field
	for storyteller: StringName in STORYTELLERS:
		var option := _add_option(_storytellers, _storyteller_group, storyteller, "storyteller")
		option.disabled = storyteller != STORYTELLERS[0]
		if not option.disabled:
			option.button_pressed = true
	var scenarios := Scenarios.SQUAD_SIZES.keys()
	for scenario: StringName in scenarios:
		var option := _add_option(_scenarios, _scenario_group, scenario, "scenario")
		option.disabled = scenario != scenarios[0] and scenario != &"shared_shift"
		if scenario == scenarios[0]:
			option.button_pressed = true

func open(caption: String, previous_focus: Control = null) -> void:
	if not visible:
		_edited_scenario = &""
		_show_step(Step.STORYTELLER)
	super(caption, previous_focus)

func _add_option(list: VBoxContainer, group: ButtonGroup, id: StringName, category: String) -> Button:
	var row := VBoxContainer.new()
	row.add_theme_constant_override("separation", 0)
	list.add_child(row)

	var option := BUTTON_SCENE.instantiate() as Button
	option.name = id
	option.text = "%s.%s.name" % [category, id]
	option.custom_minimum_size.y = 36
	option.toggle_mode = true
	option.button_group = group
	row.add_child(option)

	var description_margin := MarginContainer.new()
	description_margin.add_theme_constant_override("margin_left", 16)
	description_margin.add_theme_constant_override("margin_top", 4)
	description_margin.add_theme_constant_override("margin_bottom", 8)
	row.add_child(description_margin)
	var description := CAPTION_SCENE.instantiate() as Label
	description.text = "%s.%s.description" % [category, id]
	description.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	description_margin.add_child(description)
	return option

func _show_step(step: Step) -> void:
	var previous_step := _step
	_step = step
	_storytellers.visible = step == Step.STORYTELLER
	_scenarios.visible = step == Step.SCENARIO
	%ScrollArea.visible = step != Step.SQUAD
	_squad_editor.visible = step == Step.SQUAD
	_resize_for_step(previous_step)
	_scroll.scroll_vertical = 0
	_back.text = "ui.cancel" if step == Step.STORYTELLER else "ui.back"
	_advance.text = "menu.start_game" if step == Step.SQUAD else "ui.next"
	_caption = STEP_TITLES[step]
	_update_caption()

func _resize_for_step(previous_step: Step) -> void:
	if previous_step == _step:
		return
	var target_size := _size_before_squad if previous_step == Step.SQUAD else size
	if _step == Step.SQUAD:
		_size_before_squad = size
		target_size = size.max(SQUAD_EDITOR_SIZE)
	elif previous_step == Step.STORYTELLER:
		target_size.y += SCENARIO_EXTRA_HEIGHT
	elif _step == Step.STORYTELLER:
		target_size.y -= _scenario_extra_height

	var previous_size := size
	_resize_centered(target_size)
	if previous_step == Step.STORYTELLER:
		_scenario_extra_height = size.y - previous_size.y

func _resize_centered(target_size: Vector2i) -> void:
	var bounds := DisplayServer.screen_get_usable_rect(current_screen)
	if is_embedded():
		bounds = Rect2i(get_parent().get_viewport().get_visible_rect())
	var previous_size := size
	size = target_size.clamp(min_size, bounds.size.max(min_size))
	if visible:
		var centered := position + Vector2i((Vector2(previous_size - size) / 2.0).round())
		position = centered.clamp(bounds.position, (bounds.end - size).max(bounds.position))

func _on_back_pressed() -> void:
	match _step:
		Step.SQUAD:
			_show_step(Step.SCENARIO)
		Step.SCENARIO:
			_show_step(Step.STORYTELLER)
		_:
			_close()

func _on_advance_pressed() -> void:
	if _step == Step.STORYTELLER:
		_show_step(Step.SCENARIO)
		return
	var scenario := _scenario_group.get_pressed_button()
	if _step == Step.SCENARIO and scenario != null:
		if _edited_scenario != scenario.name:
			var squad := _squad_generator.create_squad(scenario.name)
			_squad_editor.setup(squad, _squad_generator.create_reserves(squad))
			_edited_scenario = scenario.name
		_show_step(Step.SQUAD)
		return
	var storyteller := _storyteller_group.get_pressed_button()
	if storyteller == null or scenario == null:
		return
	var error := GameSession.start_new_game(storyteller.name, scenario.name, _squad_editor.squad)
	if error == OK:
		_close()
	else:
		push_error("Could not start a new game: %s" % error_string(error))
