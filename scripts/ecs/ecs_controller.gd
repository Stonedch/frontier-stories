class_name ECSController
extends Node

var entities: EntityManager = EntityManager.new()
var systems: Array[System] = []

func _process(delta: float) -> void:
	for system in systems:
		system.update(delta)
