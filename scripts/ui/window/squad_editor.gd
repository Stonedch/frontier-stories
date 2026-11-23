class_name SquadEditor
extends HBoxContainer

const PORTRAIT_SCENE := preload("res://scenes/ui/squad_portrait.tscn")
const VoiceSynth := preload("res://scripts/audio/speech_voice_synth.gd")
const COLOR_POPUP_GAP := 8
const FIELD_BUTTONS := {
	&"first_name": ^"%RandomizeFirstName",
	&"last_name": ^"%RandomizeLastName",
	&"skin_color": ^"%RandomizeSkinColor",
	&"eye_color": ^"%RandomizeEyeColor",
}

var button_sounds: ButtonSounds
var random_member_factory: Callable
var randomize_member_field: Callable
var squad: Array[SquadUnit] = []

var _reserves: Array[SquadUnit] = []
var _selected: SquadPortrait
var _portrait_group := ButtonGroup.new()
var _voice_synth := VoiceSynth.new()

@onready var _draft_units: Node = %DraftUnits
@onready var _portraits: VBoxContainer = %Portraits
@onready var _reserve_portraits: VBoxContainer = %Reserves
@onready var _species: OptionButton = %Species
@onready var _sex: OptionButton = %Sex
@onready var _first_name: LineEdit = %FirstName
@onready var _last_name: LineEdit = %LastName
@onready var _nickname: LineEdit = %Nickname
@onready var _skin: ColorPickerButton = %SkinColor
@onready var _eyes: ColorPickerButton = %EyeColor
@onready var _height_stepper: PercentageStepper = %Height
@onready var _width_stepper: PercentageStepper = %Width
@onready var _voice: OptionButton = %VoiceChoice
@onready var _voice_preview: AudioStreamPlayer = %VoicePreview
@onready var _perk_editor: PerkEditor = %PerkEditor

func _ready() -> void:
	for species: StringName in SpeciesComponent.SPECIES:
		_species.add_item("entity.%s.name" % species)
	for sex: StringName in SpeciesComponent.SEXES:
		_sex.add_item("squad.sex.%s" % sex)
		_sex.set_item_disabled(_sex.item_count - 1, sex != SpeciesComponent.DEFAULT_SEX)
	for voice in range(VoiceSynth.PITCHES.size()):
		_voice.add_item(tr("squad.voice_option") % (voice + 1))

	_species.item_selected.connect(_on_species_selected)
	_sex.item_selected.connect(_on_sex_selected)
	_first_name.text_changed.connect(_on_first_name_changed)
	_last_name.text_changed.connect(_on_last_name_changed)
	_nickname.text_changed.connect(_on_nickname_changed)
	_skin.color_changed.connect(_on_skin_changed)
	_eyes.color_changed.connect(_on_eyes_changed)
	for stepper in [_height_stepper, _width_stepper]:
		stepper.minimum = AppearanceComponent.MIN_BODY_SIZE
		stepper.maximum = AppearanceComponent.MAX_BODY_SIZE
	_height_stepper.value_changed.connect(_on_height_changed)
	_width_stepper.value_changed.connect(_on_width_changed)
	_skin.get_popup().about_to_popup.connect(func(): _position_color_popup.call_deferred(_skin))
	_eyes.get_popup().about_to_popup.connect(func(): _position_color_popup.call_deferred(_eyes))
	_voice.item_selected.connect(_on_voice_selected)
	%PreviewVoice.pressed.connect(_play_voice)
	%Randomize.pressed.connect(_randomize_selected)
	for field: StringName in FIELD_BUTTONS:
		var button := get_node(FIELD_BUTTONS[field]) as Button
		button.pressed.connect(_randomize_field.bind(field))
	visibility_changed.connect(_stop_preview_when_hidden)

func _position_color_popup(picker: ColorPickerButton) -> void:
	var popup := picker.get_popup()
	if not popup.visible:
		return
	var editor_window := get_window()
	var bounds := DisplayServer.screen_get_usable_rect(editor_window.current_screen)
	if popup.is_embedded():
		bounds = Rect2i(editor_window.get_parent().get_viewport().get_visible_rect())

	var right_of_editor := editor_window.position + Vector2i(editor_window.size.x + COLOR_POPUP_GAP, 0)
	var max_position := (bounds.end - popup.size).max(bounds.position)
	popup.position = right_of_editor.clamp(bounds.position, max_position)

func setup(members: Array[SquadUnit], reserves: Array[SquadUnit]) -> void:
	if button_sounds != null:
		button_sounds.bind_buttons(_perk_editor)
	for unit in _draft_units.get_children():
		unit.queue_free()
	squad = members
	_reserves = reserves
	for unit in _all_members():
		_draft_units.add_child(unit)
	_portrait_group = ButtonGroup.new()
	_populate_portraits(_portraits, squad.size())
	_populate_portraits(_reserve_portraits, _reserves.size())
	_select_member(_portraits.get_child(0) as SquadPortrait)
	%Randomize.disabled = not random_member_factory.is_valid()
	for button_path: NodePath in FIELD_BUTTONS.values():
		var button := get_node(button_path) as Button
		button.disabled = not randomize_member_field.is_valid()

func _populate_portraits(container: Container, count: int) -> void:
	for child in container.get_children():
		container.remove_child(child)
		child.queue_free()

	for index in range(count):
		var card := PORTRAIT_SCENE.instantiate() as SquadPortrait
		card.button_group = _portrait_group
		card.allow_reordering = container == _reserve_portraits
		card.pressed.connect(_select_member.bind(card))
		card.portrait_dropped.connect(_on_portrait_dropped.bind(card))
		container.add_child(card)
		if button_sounds != null:
			button_sounds.bind_button(card)
		_update_card(card)

func _select_member(card: SquadPortrait) -> void:
	_selected = card
	_voice_preview.stop()
	card.button_pressed = true
	_show_member_fields(_member(card))

func _show_member_fields(member: SquadUnit) -> void:
	_species.select(SpeciesComponent.SPECIES.find(member.species_data.species))
	_sex.select(SpeciesComponent.SEXES.find(member.species_data.sex))
	_first_name.text = member.personal_data.first_name
	_last_name.text = member.personal_data.last_name
	_nickname.text = member.personal_data.nickname
	_skin.color = member.appearance.skin_color
	_eyes.color = member.appearance.eye_color
	_height_stepper.set_value_no_signal(member.appearance.height_percent)
	_width_stepper.set_value_no_signal(member.appearance.width_percent)
	_voice.select(member.voice.voice_id)
	_perk_editor.show_perks(member.perks)

func _member(card: SquadPortrait) -> SquadUnit:
	return _profiles_for(card)[card.get_index()]

func _profiles_for(card: SquadPortrait) -> Array[SquadUnit]:
	return squad if card.get_parent() == _portraits else _reserves

func _randomize_selected() -> void:
	var replacement: SquadUnit = random_member_factory.call(_all_members())
	_member(_selected).queue_free()
	_draft_units.add_child(replacement)
	_profiles_for(_selected)[_selected.get_index()] = replacement
	_update_card(_selected)
	_select_member(_selected)

func _randomize_field(field: StringName) -> void:
	var member := _member(_selected)
	randomize_member_field.call(member, field, _all_members())
	_update_card(_selected)
	_show_member_fields(member)

func _all_members() -> Array[SquadUnit]:
	var members := squad.duplicate()
	members.append_array(_reserves)
	return members

func _on_portrait_dropped(source: SquadPortrait, target: SquadPortrait) -> void:
	if source.get_parent() == _reserve_portraits and target.get_parent() == _reserve_portraits:
		var target_index := target.get_index()
		var unit := _reserves.pop_at(source.get_index()) as SquadUnit
		_reserves.insert(target_index, unit)
		_reserve_portraits.move_child(source, target_index)
		for card: SquadPortrait in _reserve_portraits.get_children():
			_update_name(card)
		return
	_replace_member(source, target)

func _replace_member(source: SquadPortrait, target: SquadPortrait) -> void:
	var active := source if source.get_parent() == _portraits else target
	var reserve := target if active == source else source
	var outgoing := _member(active)
	squad[active.get_index()] = _member(reserve)
	_reserves[reserve.get_index()] = outgoing
	_update_card(active)
	_update_card(reserve)
	_select_member(active)

func _update_card(card: SquadPortrait) -> void:
	_update_name(card)
	_update_portrait(card)

func _update_name(card: SquadPortrait) -> void:
	var member_name := _member(card).personal_data.display_name()
	card.set_member_name(member_name if not member_name.is_empty() else tr("squad.member") % (card.get_index() + 1))

func _update_portrait(card: SquadPortrait) -> void:
	var member := _member(card)
	card.set_portrait(SquadPortraitRenderer.preview_portrait(member.species_data.species, member.appearance))

func _on_species_selected(index: int) -> void:
	var member := _member(_selected)
	member.set_species(SpeciesComponent.SPECIES[index])
	_skin.color = member.appearance.skin_color
	_eyes.color = member.appearance.eye_color
	_update_portrait(_selected)

func _on_first_name_changed(value: String) -> void:
	_member(_selected).personal_data.first_name = value
	_update_name(_selected)

func _on_sex_selected(index: int) -> void:
	if not _sex.is_item_disabled(index):
		_member(_selected).species_data.sex = SpeciesComponent.SEXES[index]

func _on_last_name_changed(value: String) -> void:
	_member(_selected).personal_data.last_name = value
	_update_name(_selected)

func _on_nickname_changed(value: String) -> void:
	_member(_selected).personal_data.nickname = value
	_update_name(_selected)

func _on_skin_changed(value: Color) -> void:
	_member(_selected).appearance.skin_color = value
	_update_portrait(_selected)

func _on_eyes_changed(value: Color) -> void:
	_member(_selected).appearance.eye_color = value
	_update_portrait(_selected)

func _on_height_changed(value: float) -> void:
	_member(_selected).appearance.height_percent = value
	_update_portrait(_selected)

func _on_width_changed(value: float) -> void:
	_member(_selected).appearance.width_percent = value
	_update_portrait(_selected)

func _on_voice_selected(index: int) -> void:
	_member(_selected).voice.voice_id = index
	_play_voice()

func _play_voice() -> void:
	_voice_preview.stream = _voice_synth.render(tr("squad.voice_sample"), _member(_selected).voice.voice_id)
	_voice_preview.play()

func _stop_preview_when_hidden() -> void:
	if not is_visible_in_tree():
		_voice_preview.stop()

func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready():
		for index in range(_voice.item_count):
			_voice.set_item_text(index, tr("squad.voice_option") % (index + 1))
		for container in [_portraits, _reserve_portraits]:
			for card: SquadPortrait in container.get_children():
				_update_name(card)
