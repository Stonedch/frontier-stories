extends HFlowContainer

signal member_clicked(member: SquadUnit, extend_selection: bool, double_click: bool)

const PORTRAIT_SCENE := preload("res://scenes/ui/squad_portrait.tscn")
const CARD_SIZE := Vector2(68, 72)
const MAX_NAME_LENGTH := 6

var _squad: SquadSystem
var _button_sounds: ButtonSounds
var _cards: Dictionary[SquadUnit, SquadPortrait] = {}

func bind_squad(squad: SquadSystem, button_sounds: ButtonSounds) -> void:
	_squad = squad
	_button_sounds = button_sounds
	for member in _squad.get_members():
		_add_card(member)
	_squad.entities.child_entered_tree.connect(_add_card)
	_squad.entities.child_exiting_tree.connect(_remove_card)
	_squad.active_members_changed.connect(_refresh_selection)
	_refresh_selection()

func _add_card(node: Node) -> void:
	var member := node as SquadUnit
	if member == null or _cards.has(member):
		return
	var card := PORTRAIT_SCENE.instantiate() as SquadPortrait
	card.custom_minimum_size = CARD_SIZE
	card.focus_mode = Control.FOCUS_NONE
	card.button_mask = 0
	card.drag_enabled = false
	card.gui_input.connect(_on_card_input.bind(member, card))
	add_child(card)
	_cards[member] = card
	member.personal_data.display_name_changed.connect(_update_card_name.bind(member, card))
	member.appearance_changed.connect(_update_card_portrait.bind(member, card))
	_update_card_name(member, card)
	_update_card_portrait(member, card)
	card.set_pressed_no_signal(_squad.is_active_member(member))
	_button_sounds.bind_button(card)

func _remove_card(node: Node) -> void:
	var member := node as SquadUnit
	if member == null or not _cards.has(member):
		return
	var card := _cards[member]
	member.personal_data.display_name_changed.disconnect(_update_card_name.bind(member, card))
	member.appearance_changed.disconnect(_update_card_portrait.bind(member, card))
	_cards.erase(member)
	remove_child(card)
	card.queue_free()

func _update_card_name(member: SquadUnit, card: SquadPortrait) -> void:
	card.set_member_name(member.get_display_name(), MAX_NAME_LENGTH)

func _update_card_portrait(member: SquadUnit, card: SquadPortrait) -> void:
	card.set_portrait(member.preview_portrait())

func _on_card_input(event: InputEvent, member: SquadUnit, card: SquadPortrait) -> void:
	if not event is InputEventMouseButton or not event.is_action_pressed(&"squad_select"):
		return
	card.accept_event()
	_button_sounds.play_click()
	member_clicked.emit(member, GameSettings.controls.extends_squad_selection(event), event.double_click)

func _refresh_selection() -> void:
	for member: SquadUnit in _cards:
		_cards[member].set_pressed_no_signal(_squad.is_active_member(member))
