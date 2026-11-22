extends FloatingWindow

const STORYTELLERS := [&"ida_warden", &"runa_storm", &"kai_wildcard"]
const SCENARIOS := [&"outcast", &"shared_shift", &"under_lock", &"cryosleep_awakening"]
const BUTTON_SCENE := preload("res://scenes/ui/button.tscn")
const CAPTION_SCENE := preload("res://scenes/ui/caption.tscn")
const SCENARIO_EXTRA_HEIGHT := 36

var _storyteller_group := ButtonGroup.new()
var _scenario_group := ButtonGroup.new()
var _choosing_scenario := false
var _scenario_extra_height := 0

@onready var _storytellers: VBoxContainer = %Storytellers
@onready var _scenarios: VBoxContainer = %Scenarios
@onready var _scroll: ScrollContainer = %Scroll
@onready var _back: Button = %Back
@onready var _advance: Button = %Advance

func _ready() -> void:
	super()
	for storyteller: StringName in STORYTELLERS:
		var option := _add_option(_storytellers, _storyteller_group, storyteller, "storyteller")
		option.disabled = storyteller != STORYTELLERS[0]
		if not option.disabled:
			option.button_pressed = true
	for scenario: StringName in SCENARIOS:
		var option := _add_option(_scenarios, _scenario_group, scenario, "scenario")
		option.disabled = scenario != SCENARIOS[0]
		if not option.disabled:
			option.button_pressed = true

func open(caption: String, previous_focus: Control = null) -> void:
	if not visible:
		_show_scenario_step(false)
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

func _show_scenario_step(show_scenarios: bool) -> void:
	if show_scenarios != _choosing_scenario:
		_resize_for_scenario_step(show_scenarios)
	_choosing_scenario = show_scenarios
	_storytellers.visible = not show_scenarios
	_scenarios.visible = show_scenarios
	_scroll.scroll_vertical = 0
	_back.text = "ui.back" if show_scenarios else "ui.cancel"
	_advance.text = "menu.start_game" if show_scenarios else "ui.next"
	_caption = "scenario.choose" if show_scenarios else "storyteller.choose"
	_update_caption()

func _resize_for_scenario_step(show_scenarios: bool) -> void:
	var bounds := DisplayServer.screen_get_usable_rect(current_screen)
	if is_embedded():
		bounds = Rect2i(get_parent().get_viewport().get_visible_rect())
	var previous_height := size.y
	if show_scenarios:
		_scenario_extra_height = clampi(bounds.size.y - previous_height, 0, SCENARIO_EXTRA_HEIGHT)
		size.y += _scenario_extra_height
	else:
		size.y = maxi(min_size.y, previous_height - _scenario_extra_height)
		_scenario_extra_height = 0
	if visible:
		var centered_y := position.y + roundi((previous_height - size.y) / 2.0)
		position.y = clampi(centered_y, bounds.position.y, maxi(bounds.position.y, bounds.end.y - size.y))

func _on_back_pressed() -> void:
	if _choosing_scenario:
		_show_scenario_step(false)
	else:
		_close()

func _on_advance_pressed() -> void:
	if not _choosing_scenario:
		_show_scenario_step(true)
		return
	var storyteller := _storyteller_group.get_pressed_button()
	var scenario := _scenario_group.get_pressed_button()
	if storyteller == null or scenario == null:
		return
	var error := GameSession.start_new_game(storyteller.name, scenario.name)
	if error == OK:
		_close()
	else:
		push_error("Could not start a new game: %s" % error_string(error))
