class_name ECSManager
extends Node

const GameClock := preload("res://scripts/time/game_clock.gd")

@export var entities: EntityContainer
@export var systems: SystemContainer
@export var clock: GameClock
@export var paused := false

func _process(delta: float) -> void:
	var speed := _simulation_speed()
	if speed > 0.0:
		update(delta * speed)

func _physics_process(delta: float) -> void:
	var speed := _simulation_speed()
	if speed == 0.0:
		return
	var steps := ceili(speed)
	var step_delta := delta * speed / steps
	for step in range(steps):
		physics_update(step_delta)

func _simulation_speed() -> float:
	if paused:
		return 0.0
	return clock.speed if clock != null else 1.0

func update(delta: float) -> void:
	if is_instance_valid(systems) and is_instance_valid(entities):
		entities.refresh_simulation_chunks()
		systems.update(delta, entities)

func physics_update(delta: float) -> void:
	if is_instance_valid(systems) and is_instance_valid(entities):
		entities.refresh_simulation_chunks()
		systems.physics_update(delta, entities)
