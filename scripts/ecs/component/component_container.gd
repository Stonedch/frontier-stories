class_name ComponentContainer
extends Node

func get_component(component_script: Script) -> Component:
	for child in get_children():
		if child is Component and not child.is_queued_for_deletion() and child.get_script() == component_script:
			return child
	return null
