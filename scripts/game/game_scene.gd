extends Node2D

signal preparation_finished

const DebrisGenerator := preload("res://scripts/maps/debris_generator.gd")

var _show_preparation := false
var _prepared := false

func _enter_tree() -> void:
	_show_preparation = SceneLoader.is_preparing_scene(scene_file_path)
	if _show_preparation:
		$ECSManager.paused = true
		$GameClock.process_mode = Node.PROCESS_MODE_DISABLED
		$Map.suspend_preparation()
		$Map/Walls.connections_suspended = true
		$Map/Floor.enabled = false
		$Map/Walls.enabled = false

func _ready() -> void:
	var floor_layer := $Map/Floor as StationTileLayer
	var walls := $Map/Walls as WallLayer
	var station_bounds := floor_layer.get_used_rect()
	if _show_preparation:
		await get_tree().process_frame
	var restored := SessionSaves.apply_pending(self)
	var map_end := 0.20 if restored else 0.44
	var index_end := map_end + 0.12
	var walls_end := index_end + 0.12
	if not restored:
		floor_layer.shuttle_anchors = await DebrisGenerator.populate(floor_layer, walls, $Entities,
			_stage_progress(0.0, map_end))
	if _show_preparation:
		_report_progress(1.0, 0.0, map_end)
		await get_tree().process_frame
	floor_layer.debris_by_cell = await DebrisGenerator.index_fragments(floor_layer, station_bounds,
		floor_layer.shuttle_anchors, _stage_progress(map_end, index_end))
	$Entities.refresh_simulation_chunks()
	if _show_preparation:
		_report_progress(1.0, map_end, index_end)
		await get_tree().process_frame
		await walls.update_connections(_stage_progress(index_end, walls_end))
		floor_layer.enabled = true
		walls.enabled = true
		walls.update_internals()
		walls.connections_suspended = false
		_report_progress(1.0, index_end, walls_end)
		await get_tree().process_frame
		await $Map.prepare_lighting(_stage_progress(walls_end, 1.0))
		$ECSManager.paused = false
		$GameClock.process_mode = Node.PROCESS_MODE_INHERIT
	_prepared = true
	preparation_finished.emit()

func is_prepared() -> bool:
	return _prepared

func _stage_progress(start: float, finish: float) -> Callable:
	return _report_progress.bind(start, finish) if _show_preparation else Callable()

func _report_progress(fraction: float, start: float, finish: float) -> void:
	SceneLoader.report_preparation(lerpf(start, finish, fraction))
