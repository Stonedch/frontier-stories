extends "res://scripts/ui/game_window.gd"

var _tabs: TabContainer

func _configure_window() -> void:
	title = "Настройки"
	min_size = Vector2i(440, 300)
	preferred_size = Vector2i(640, 440)
	close_requested.connect(close_window)
	window_input.connect(_on_window_input)

func _build_content(body: PanelContainer) -> void:
	var background := body.get_theme_stylebox("panel").duplicate() as StyleBox
	background.set_content_margin_all(0)
	body.add_theme_stylebox_override("panel", background)
	_tabs = TabContainer.new()
	_tabs.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_tabs.tab_alignment = TabBar.ALIGNMENT_LEFT
	_tabs.add_theme_constant_override("side_margin", 0)
	_tabs.add_theme_stylebox_override("panel", StyleBoxEmpty.new())
	var strip := StyleBoxFlat.new()
	strip.bg_color = Color(0.12, 0.13, 0.14, 0.98)
	strip.border_width_bottom = 1
	strip.border_color = Color(0.38, 0.39, 0.36, 1)
	strip.set_content_margin_all(0)
	_tabs.add_theme_stylebox_override("tabbar_background", strip)
	var tab_colors := {
		"tab_unselected": Color(0.12, 0.13, 0.14, 0.98),
		"tab_selected": Color(0.20, 0.21, 0.22, 1),
		"tab_hovered": Color(0.18, 0.19, 0.20, 1),
		"tab_disabled": Color(0.12, 0.13, 0.14, 0.98),
	}
	for state in tab_colors:
		var style := StyleBoxFlat.new()
		style.bg_color = tab_colors[state]
		style.border_width_right = 1
		style.border_width_bottom = 1
		style.border_color = Color(0.38, 0.39, 0.36, 1)
		style.content_margin_left = 14
		style.content_margin_right = 14
		style.content_margin_top = 10
		style.content_margin_bottom = 10
		_tabs.add_theme_stylebox_override(state, style)
	_tabs.add_theme_stylebox_override("tab_focus", StyleBoxEmpty.new())
	_tabs.add_theme_color_override("font_selected_color", Color(0.94, 0.93, 0.86, 1))
	_tabs.add_theme_color_override("font_unselected_color", Color(0.94, 0.93, 0.86, 0.75))
	_tabs.add_theme_color_override("font_hovered_color", Color.WHITE)
	body.add_child(_tabs)
	for caption in ["Общие", "Управление", "Видео", "Звук", "Интерфейс"]:
		var page := Control.new()
		page.name = caption
		_tabs.add_child(page)

func open() -> void:
	if menu_audio != null:
		menu_audio.play_click()
	show_centered()

func close_window() -> void:
	if menu_audio != null:
		menu_audio.play_click()
	hide()

func _on_window_input(event: InputEvent) -> void:
	if event.is_action_pressed("ui_cancel") and not event.is_echo():
		set_input_as_handled()
		close_window()
