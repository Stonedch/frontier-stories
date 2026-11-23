class_name SpaceBackdrop
extends Node2D

const GameClock := preload("res://scripts/time/game_clock.gd")

@export var clock: GameClock
@export_range(1.0, 120.0, 1.0) var redraw_rate := 24.0

@export_group("Blur")
@export_range(0.0, 5.0, 0.1) var blur_amount := 0.0

@export_group("Base Layer")
@export var base_texture: Texture2D = preload("res://assets/sprites/backgrounds/space.png")
@export_range(0.0, 1.0, 0.000001) var base_slowness := 0.998046875

@export_group("Dust")
@export_range(0.0, 1.0, 0.000001) var dust_slowness := 0.94
@export var dust_drift := Vector2(5, -1)

@export_group("Stars")
@export var star_layers: Array[Dictionary] = [
	{"slowness": 0.996625, "seed": 3472, "mask": 3551, "dim": false, "galaxies": true, "pulsars": true},
	{"slowness": 0.989375, "seed": 3909, "mask": 3551, "dim": true, "solar_systems": true},
	{"slowness": 0.987265625, "seed": 4810, "mask": 3551, "dim": false},
	{"slowness": 0.984352, "seed": 4920, "mask": 6734, "dim": true, "binary_stars": true},
]
@export var binary_star_grid := Vector2i(4, 4)
@export var binary_star_seed := 19373
@export var pulsar_grid := Vector2i(2, 1)
@export var pulsar_seed := 52741

var animation_time := 0.0

@onready var _dust_material := $BackgroundDustOverlay.material as ShaderMaterial

func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	var blur := $BackgroundBlur as Node2D
	blur.visible = blur_amount > 0.0
	if blur.visible:
		var blur_material := blur.material as ShaderMaterial
		blur_material.set_shader_parameter(&"blur_amount", blur_amount)

func _process(delta: float) -> void:
	var speed := clock.speed if clock != null else 1.0
	if speed > 0.0:
		animation_time += delta * speed
		_dust_material.set_shader_parameter(&"animation_time", animation_time)
