class_name SquadSystem
extends System

const MEMBER_SPACING := 36.0

@export var entities: EntityContainer
@export var spawn_origin: Node2D

func _ready() -> void:
	spawn_squad(GameSession.take_starting_squad(), entities.to_local(spawn_origin.global_position))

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
