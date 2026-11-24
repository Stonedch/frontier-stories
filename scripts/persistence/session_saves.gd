extends Node

signal saves_changed

const Snapshot := preload("res://scripts/persistence/game_snapshot.gd")
const DIRECTORY := "user://saves"
const EXTENSION := ".fssave"
const QUICK_SLOT := "quick.fssave"
const VERSION := 1
const MAX_FILE_SIZE := 8 * 1024 * 1024

var last_error := ""
var _pending: Dictionary = {}

func _ready() -> void:
	SceneLoader.load_failed.connect(func(): _pending.clear())

func save_game(save_name: String, speed: float, slot := "") -> bool:
	last_error = ""
	save_name = save_name.strip_edges()
	if save_name.is_empty():
		return _fail("save.name_required")
	var game := get_tree().current_scene
	if game == null or game.scene_file_path != GameSession.GAME_SCENE:
		return _fail("save.no_map")
	var id := Crypto.new().generate_random_bytes(16).hex_encode()
	if slot.is_empty():
		slot = id + EXTENSION
	elif not _valid_slot(slot):
		return _fail("save.write_failed")
	var directory := ProjectSettings.globalize_path(DIRECTORY)
	if DirAccess.make_dir_recursive_absolute(directory) != OK:
		return _fail("save.write_failed")
	var temporary := directory.path_join(id + ".tmp")
	var file := FileAccess.open(temporary, FileAccess.WRITE)
	if file == null:
		return _fail("save.write_failed")
	var state := Snapshot.capture(game, speed)
	file.store_var({
		"version": VERSION, "name": save_name, "timestamp": Time.get_unix_time_from_system(),
		"scenario": state.scenario, "storyteller": state.storyteller,
	}, false)
	file.store_var(state, false)
	file.flush()
	var written := file.get_error() == OK and file.get_length() <= MAX_FILE_SIZE
	file.close()
	if not written or DirAccess.rename_absolute(temporary, directory.path_join(slot)) != OK:
		DirAccess.remove_absolute(temporary)
		return _fail("save.write_failed")
	saves_changed.emit()
	return true

func quick_save(speed: float) -> bool:
	return save_game(tr("save.quick"), speed, QUICK_SLOT)

func delete_game(slot: String) -> bool:
	last_error = ""
	if not _valid_slot(slot):
		return _fail("save.delete_failed")
	var path := ProjectSettings.globalize_path(DIRECTORY.path_join(slot))
	if not FileAccess.file_exists(path) or DirAccess.remove_absolute(path) != OK:
		return _fail("save.delete_failed")
	saves_changed.emit()
	return true

func list_saves() -> Array[Dictionary]:
	var saves: Array[Dictionary] = []
	var directory := DirAccess.open(DIRECTORY)
	if directory == null:
		return saves
	for slot in directory.get_files():
		var file := _open_save(slot)
		if file == null:
			continue
		var header := _read_header(file)
		if not header.is_empty():
			if not header.get("scenario") is StringName or not header.get("storyteller") is StringName:
				_read_legacy_summary(file, header)
			header["slot"] = slot
			saves.append(header)
	saves.sort_custom(func(a: Dictionary, b: Dictionary) -> bool: return a.timestamp > b.timestamp)
	return saves

func load_latest() -> bool:
	var saves := list_saves()
	for save in saves:
		if load_game(save.slot):
			return true
		if last_error == "save.load_busy":
			return false
	return _fail("save.read_failed")

func load_game(slot: String) -> bool:
	last_error = ""
	var file := _open_save(slot)
	if file == null or _read_header(file).is_empty():
		return _fail("save.read_failed")
	var state: Variant = file.get_var(false)
	if file.get_error() != OK or not Snapshot.is_valid(state):
		return _fail("save.read_failed")
	var error := SceneLoader.change_scene(GameSession.GAME_SCENE, true)
	if error != OK:
		return _fail("save.load_busy" if error == ERR_BUSY else "save.read_failed")
	_pending = state
	return true

func apply_pending(game: Node) -> bool:
	if _pending.is_empty():
		return false
	var state := _pending
	_pending = {}
	Snapshot.restore(game, state)
	return true

func _open_save(slot: String) -> FileAccess:
	if not _valid_slot(slot):
		return null
	var file := FileAccess.open(DIRECTORY.path_join(slot), FileAccess.READ)
	return file if file != null and file.get_length() <= MAX_FILE_SIZE else null

func _read_header(file: FileAccess) -> Dictionary:
	var header: Variant = file.get_var(false)
	if file.get_error() != OK or not header is Dictionary or header.get("version") != VERSION:
		return {}
	if not header.get("name") is String or not header.get("timestamp") is float or not is_finite(header.timestamp):
		return {}
	return header

func _read_legacy_summary(file: FileAccess, header: Dictionary) -> void:
	var state: Variant = file.get_var(false)
	if file.get_error() != OK or not state is Dictionary:
		return
	for key in ["scenario", "storyteller"]:
		if state.get(key) is StringName:
			header[key] = state[key]

func _valid_slot(slot: String) -> bool:
	return slot == slot.get_file() and slot.ends_with(EXTENSION)

func _fail(message: String) -> bool:
	last_error = message
	return false
