class_name FootstepSystem
extends System

const Footsteps = preload("res://scripts/components/footsteps_component.gd")
# Per-clip gain in dB brings the source samples to approximately -9 dBFS peak.
const STEEL_SOUNDS: Dictionary[AudioStream, float] = {
	preload("res://assets/audio/footsteps/floor1.ogg"): 5.6,
	preload("res://assets/audio/footsteps/floor2.ogg"): 12.4,
	preload("res://assets/audio/footsteps/floor3.ogg"): 9.4,
	preload("res://assets/audio/footsteps/floor4.ogg"): 11.6,
	preload("res://assets/audio/footsteps/floor5.ogg"): 9.7,
}
const GLASS_SOUNDS: Dictionary[AudioStream, float] = {
	preload("res://assets/audio/footsteps/tile1.ogg"): 3.2,
	preload("res://assets/audio/footsteps/tile2.ogg"): 0.7,
	preload("res://assets/audio/footsteps/tile3.ogg"): 3.3,
}
const STEP_INTERVAL_TILES := 1.5
const HEARING_DISTANCE := 960.0

var floor_layer: TileMapLayer

func on_entity_moved(entity: Entity, start: Vector2, finish: Vector2) -> void:
	var steps := entity.get_component(Footsteps) as Footsteps
	if steps == null:
		return
	if not is_instance_valid(floor_layer) or not floor_layer.enabled or floor_layer.tile_set == null:
		steps.distance_to_next_step = -1.0
		return
	var local_start := floor_layer.to_local(start)
	var local_finish := floor_layer.to_local(finish)
	var distance := local_start.distance_to(local_finish)
	if is_zero_approx(distance):
		return
	if _source_at(local_finish) == null:
		steps.distance_to_next_step = -1.0
		return

	var tile_width := float(floor_layer.tile_set.tile_size.x)
	if steps.distance_to_next_step < 0.0 or _source_at(local_start) == null:
		steps.distance_to_next_step = tile_width * 0.5
	steps.distance_to_next_step -= distance
	if steps.distance_to_next_step > 0.0:
		return
	var interval := tile_width * STEP_INTERVAL_TILES
	var remainder := fposmod(-steps.distance_to_next_step, interval)
	steps.distance_to_next_step = interval - remainder
	var contact := local_start.lerp(local_finish, 1.0 - remainder / distance)
	var surface := _source_at(contact)
	if surface != null:
		_play_step(contact, surface.get_meta("prototype_id", "") == "GlassFloor")

func _source_at(local_position: Vector2) -> TileSetSource:
	var source_id := floor_layer.get_cell_source_id(floor_layer.local_to_map(local_position))
	return floor_layer.tile_set.get_source(source_id) if floor_layer.tile_set.has_source(source_id) else null

func _play_step(local_position: Vector2, glass: bool) -> void:
	var sounds := GLASS_SOUNDS if glass else STEEL_SOUNDS
	var stream: AudioStream = sounds.keys().pick_random()
	var player := AudioStreamPlayer2D.new()
	player.name = "Footstep"
	player.stream = stream
	player.bus = &"Footsteps"
	player.position = local_position
	player.volume_db = sounds[stream]
	player.pitch_scale = randf_range(0.94, 1.06)
	player.max_distance = HEARING_DISTANCE
	floor_layer.add_child(player)
	player.finished.connect(player.queue_free)
	player.play()
