extends Node

const MAX_PENDING := 500

# Engine callbacks can arrive from worker threads; UI reads on the main thread.
class Capture extends Logger:
	var mutex := Mutex.new()
	var pending: Array[Dictionary] = []

	func append(message: String, level: String) -> void:
		var entry := {"text": message.left(8192).strip_edges(), "level": level,
			"time": Time.get_ticks_msec() / 1000.0}
		mutex.lock()
		pending.append(entry)
		if pending.size() > MAX_PENDING:
			pending.pop_front()
		mutex.unlock()

	func _log_message(message: String, error: bool) -> void:
		append(message, "error" if error else "info")

	func _log_error(function: String, file: String, line: int, code: String,
			rationale: String, _editor_notify: bool, error_type: int,
			_script_backtraces: Array[ScriptBacktrace]) -> void:
		var message := rationale if not rationale.is_empty() else code
		append("%s\n  %s:%d (%s)" % [message, file, line, function],
			"warning" if error_type == Logger.ERROR_TYPE_WARNING else "error")

	func drain() -> Array[Dictionary]:
		mutex.lock()
		var result := pending
		pending = []
		mutex.unlock()
		return result

var _capture := Capture.new()

func _enter_tree() -> void:
	OS.add_logger(_capture)

func _exit_tree() -> void:
	OS.remove_logger(_capture)

func info(source: String, message: String) -> void:
	print("[%s] %s" % [source, message])

func warning(source: String, message: String) -> void:
	push_warning("[%s] %s" % [source, message])

func error(source: String, message: String) -> void:
	push_error("[%s] %s" % [source, message])

func drain() -> Array[Dictionary]:
	return _capture.drain()
