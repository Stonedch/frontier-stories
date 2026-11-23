class_name FloatingWindowStack
extends Node

var _open_windows: Array[Window] = []

func _ready() -> void:
	for child in get_children():
		_register_window(child)
	child_entered_tree.connect(_register_window)
	child_exiting_tree.connect(_unregister_window)

func _register_window(child: Node) -> void:
	if child is Window:
		child.visibility_changed.connect(_update_order.bind(child))
		child.focus_entered.connect(_update_order.bind(child))
		_update_order(child)

func _unregister_window(child: Node) -> void:
	if child is Window:
		child.visibility_changed.disconnect(_update_order.bind(child))
		child.focus_entered.disconnect(_update_order.bind(child))
		_open_windows.erase(child)

func _update_order(window: Window) -> void:
	_open_windows.erase(window)
	if window.visible:
		_open_windows.append(window)

func focus_top_window() -> bool:
	if _open_windows.is_empty():
		return false
	_focus_top_window.call_deferred()
	return true

func _focus_top_window() -> void:
	if not _open_windows.is_empty():
		_open_windows.back().grab_focus()

func close_top_window() -> bool:
	if _open_windows.is_empty():
		return false
	_open_windows.back().close_requested.emit()
	return true

func _unhandled_key_input(event: InputEvent) -> void:
	if event.is_action_pressed("ui_cancel") and not event.is_echo() and close_top_window():
		get_viewport().set_input_as_handled()
