class_name Entity
extends Node2D

@export var components: ComponentContainer

func get_component(component_script: Script) -> Component:
	return components.get_component(component_script) if components != null else null
