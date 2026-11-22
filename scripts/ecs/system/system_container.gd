class_name SystemContainer
extends Node

func update(delta: float, entities: EntityContainer) -> void:
	_update_systems(delta, entities, false)

func physics_update(delta: float, entities: EntityContainer) -> void:
	_update_systems(delta, entities, true)

func _update_systems(delta: float, entities: EntityContainer, physics: bool) -> void:
	for child in get_children():
		if child is System and child.get_parent() == self and not child.is_queued_for_deletion() and child.can_process():
			if physics:
				child.physics_update(delta, entities)
			else:
				child.update(delta, entities)
