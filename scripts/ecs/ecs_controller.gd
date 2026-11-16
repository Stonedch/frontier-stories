class_name ECSController
extends Node

const PrototypeControllerScript = preload("res://scripts/prototypes/prototype_controller.gd")

var entities: EntityManager = EntityManager.new()
var systems: Array[System] = []
@export var prototypes: PrototypeControllerScript

func spawn(prototype_id: String) -> Entity:
	if prototypes == null:
		push_error("ECSController requires a PrototypeController to spawn entities")
		return null
	return prototypes.spawn(prototype_id, entities)

func _process(delta: float) -> void:
	for system in systems:
		system.update(delta)
