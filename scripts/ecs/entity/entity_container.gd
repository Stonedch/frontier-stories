class_name EntityContainer
extends Node2D

func get_entities_with(component_script: Script) -> Array[Entity]:
	var result: Array[Entity] = []
	for child in get_children():
		if child is Entity and not child.is_queued_for_deletion() and child.get_component(component_script) != null:
			result.append(child)
	return result
