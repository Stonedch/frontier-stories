class_name ECSController
extends Node

signal unit_spoke(speaker: String, message: String)

const PrototypeControllerScript = preload("res://scripts/prototypes/prototype_controller.gd")
const SpriteSystemScript = preload("res://scripts/systems/sprite_system.gd")
const HoverOutlineSystemScript = preload("res://scripts/systems/hover_outline_system.gd")
const PathMovementSystemScript = preload("res://scripts/systems/path_movement_system.gd")
const WanderingSystemScript = preload("res://scripts/systems/wandering_system.gd")
const IdleSpeechSystemScript = preload("res://scripts/systems/idle_speech_system.gd")
const FootstepSystemScript = preload("res://scripts/systems/footstep_system.gd")
const GameClock = preload("res://scripts/time/game_clock.gd")

var entities: EntityManager = EntityManager.new()
var systems: Array[System] = []
@export var prototypes: PrototypeControllerScript
@export var render_root: Node2D
@export var game_clock: GameClock

var _sprite_system: SpriteSystemScript
var _movement_system: PathMovementSystemScript
var _wandering_system: WanderingSystemScript
var _footstep_system: FootstepSystemScript

func _ready() -> void:
	if render_root != null:
		_wandering_system = WanderingSystemScript.new(entities, render_root)
		systems.append(_wandering_system)
		_movement_system = PathMovementSystemScript.new(entities, render_root)
		systems.append(_movement_system)
		_footstep_system = FootstepSystemScript.new(entities)
		_movement_system.entity_moved.connect(_footstep_system.on_entity_moved)
		systems.append(_footstep_system)
		_sprite_system = SpriteSystemScript.new(entities, render_root)
		systems.append(_sprite_system)
		systems.append(HoverOutlineSystemScript.new(entities, render_root, _sprite_system))
		var idle_speech := IdleSpeechSystemScript.new(entities, render_root, _sprite_system)
		idle_speech.unit_spoke.connect(unit_spoke.emit)
		systems.append(idle_speech)

func set_station_floor(floor_layer: TileMapLayer) -> void:
	if _movement_system != null:
		_movement_system.floor_layer = floor_layer
	if _wandering_system != null:
		_wandering_system.floor_layer = floor_layer
	if _footstep_system != null:
		_footstep_system.floor_layer = floor_layer

func set_sprite_ambient_color(color: Color, light_sampler: Callable = Callable()) -> void:
	if _sprite_system != null:
		_sprite_system.ambient_color = color
		_sprite_system.light_sampler = light_sampler

func spawn(prototype_id: String) -> Entity:
	if prototypes == null:
		GameLog.error("ECSController", "A PrototypeController is required to spawn entities")
		return null
	var entity := prototypes.spawn(prototype_id, entities)
	if entity != null:
		GameLog.info("ECSController", "Spawned %s as entity #%d" % [prototype_id, entity.id])
	return entity

func _process(delta: float) -> void:
	var simulation_delta := delta * get_simulation_speed()
	for system in systems:
		system.update(simulation_delta)

func _physics_process(delta: float) -> void:
	var speed := get_simulation_speed()
	if speed == 0.0:
		return
	var steps := ceili(speed)
	var simulation_step := delta * speed / steps
	for index in range(steps):
		for system in systems:
			system.physics_update(simulation_step)

func get_simulation_speed() -> float:
	return game_clock.speed if game_clock != null else 1.0

func _exit_tree() -> void:
	for system in systems:
		GameLog.info("ECSController", "Stopping %s" % system.get_script().get_global_name())
		system.shutdown()
	systems.clear()
	_sprite_system = null
	_movement_system = null
	_wandering_system = null
	_footstep_system = null
