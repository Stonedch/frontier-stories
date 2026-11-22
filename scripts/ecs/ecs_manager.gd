class_name ECSManager
extends Node

@export var entities: EntityContainer
@export var systems: SystemContainer
@export var paused := false

func _process(delta: float) -> void:
	if not paused:
		update(delta)

func _physics_process(delta: float) -> void:
	if not paused:
		physics_update(delta)

func update(delta: float) -> void:
	if is_instance_valid(systems) and is_instance_valid(entities):
		systems.update(delta, entities)

func physics_update(delta: float) -> void:
	if is_instance_valid(systems) and is_instance_valid(entities):
		systems.physics_update(delta, entities)
