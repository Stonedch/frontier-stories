class_name SquadSystem
extends System

signal active_members_changed

const MEMBER_SPACING := 36.0

@export var entities: EntityContainer
@export var spawn_origin: Node2D

var _active_members: Array[SquadUnit] = []

func _ready() -> void:
	entities.child_exiting_tree.connect(_on_member_exiting)
	spawn_squad(GameSession.take_starting_squad(), entities.to_local(spawn_origin.global_position))

func get_active_members() -> Array[SquadUnit]:
	return _active_members.duplicate()

func get_members() -> Array[SquadUnit]:
	var members: Array[SquadUnit] = []
	for entity in entities.get_entities_with(SquadMemberComponent):
		if entity is SquadUnit:
			members.append(entity)
	return members

func is_active_member(member: SquadUnit) -> bool:
	return member in _active_members

func select_member(member: SquadUnit, extend_selection := false) -> void:
	if member.get_parent() != entities or member.is_queued_for_deletion():
		return
	if extend_selection and is_active_member(member):
		_active_members.erase(member)
		active_members_changed.emit()
	else:
		select_members([member], extend_selection)

func select_members(members: Array[SquadUnit], extend_selection := false) -> void:
	var selection: Array[SquadUnit] = []
	if extend_selection:
		selection.append_array(_active_members)
	for member in members:
		if member.get_parent() == entities and not member.is_queued_for_deletion() and member not in selection:
			selection.append(member)
	if selection != _active_members:
		_active_members = selection
		active_members_changed.emit()

func _on_member_exiting(member: Node) -> void:
	if member is SquadUnit and is_active_member(member):
		_active_members.erase(member)
		active_members_changed.emit()

func spawn_squad(squad: Array[SquadUnit], center: Vector2) -> void:
	for index in range(squad.size()):
		var member := squad[index]
		member.name = "Unit%d" % (index + 1)
		var offset := (index - (squad.size() - 1) / 2.0) * MEMBER_SPACING
		member.position = center + Vector2(offset, 0.0)

		var sprite := member.get_node("Sprite") as Sprite2D
		var appearance := member.appearance
		sprite.texture = SquadPortraitRenderer.portrait(member.species_data.species, appearance)
		sprite.scale = appearance.body_scale()
		entities.add_child(member)
	if _active_members.is_empty() and not squad.is_empty():
		select_member(squad[0])
