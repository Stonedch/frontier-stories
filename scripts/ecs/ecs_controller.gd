class_name ECSController
extends Node

const PrototypeControllerScript = preload("res://scripts/prototypes/prototype_controller.gd")
const SpriteSystemScript = preload("res://scripts/systems/sprite_system.gd")
const HoverOutlineSystemScript = preload("res://scripts/systems/hover_outline_system.gd")
const PathMovementSystemScript = preload("res://scripts/systems/path_movement_system.gd")

var entities: EntityManager = EntityManager.new()
var systems: Array[System] = []
@export var prototypes: PrototypeControllerScript
@export var render_root: Node2D

func _ready() -> void:
	if render_root != null:
		systems.append(PathMovementSystemScript.new(entities, render_root))
		var renderer := SpriteSystemScript.new(entities, render_root)
		systems.append(renderer)
		systems.append(HoverOutlineSystemScript.new(entities, render_root, renderer))

func spawn(prototype_id: String) -> Entity:
	if prototypes == null:
		GameLog.error("ECSController", "A PrototypeController is required to spawn entities")
		return null
	var entity := prototypes.spawn(prototype_id, entities)
	if entity != null:
		GameLog.info("ECSController", "Spawned %s as entity #%d" % [prototype_id, entity.id])
	return entity

func _process(delta: float) -> void:
	for system in systems:
		system.update(delta)

func _physics_process(delta: float) -> void:
	for system in systems:
		system.physics_update(delta)

func _exit_tree() -> void:
	for system in systems:
		GameLog.info("ECSController", "Stopping %s" % system.get_script().get_global_name())
		system.shutdown()
	systems.clear()
