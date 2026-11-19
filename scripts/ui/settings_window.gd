extends "res://scripts/ui/game_window.gd"

var _tabs: TabContainer
var _binding_buttons: Dictionary[StringName, Button] = {}
var _capture_status: Label
var _language_selector: OptionButton
var _developer_checkbox: CheckBox
var _audio_sliders: Dictionary[StringName, HSlider] = {}
var _audio_values: Dictionary[StringName, Label] = {}

func _configure_window() -> void:
	title = "Настройки"
	min_size = Vector2i(440, 300)
	preferred_size = Vector2i(640, 440)
	close_requested.connect(close_window)

func _build_content(body: PanelContainer) -> void:
	var background := body.get_theme_stylebox("panel").duplicate() as StyleBox
	background.set_content_margin_all(0)
	body.add_theme_stylebox_override("panel", background)
	var layout := VBoxContainer.new()
	layout.add_theme_constant_override("separation", 0)
	body.add_child(layout)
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
	layout.add_child(_tabs)
	for caption in ["Общие", "Управление", "Видео", "Звук", "Интерфейс"]:
		var page := Control.new()
		page.name = caption
		_tabs.add_child(page)
	_build_general(_tabs.get_child(0))
	_build_controls(_tabs.get_child(1))
	_build_audio(_tabs.get_child(3))
	_build_interface(_tabs.get_child(4))
	_build_footer(layout)
	GameSettings.bindings_changed.connect(_refresh_bindings)
	GameSettings.binding_drafts_changed.connect(_refresh_bindings)
	GameSettings.audio_drafts_changed.connect(_refresh_audio)
	GameSettings.capture_changed.connect(_on_capture_changed)
	GameSettings.capture_message_changed.connect(func(message: String): _capture_status.text = message)
	_tabs.tab_changed.connect(func(_index: int): GameSettings.cancel_capture())
	visibility_changed.connect(func():
		if not visible:
			GameSettings.begin_edit()
	)

func open() -> void:
	GameSettings.begin_edit()
	_developer_checkbox.set_pressed_no_signal(GameSettings.developer_mode)
	_select_language(GameSettings.current_language())
	if menu_audio != null:
		menu_audio.play_click()
	show_centered()

func close_window() -> void:
	if menu_audio != null:
		menu_audio.play_click()
	hide()

func _page_contents(page: Control) -> VBoxContainer:
	var scroll := ScrollContainer.new()
	page.add_child(scroll)
	scroll.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	var margin := MarginContainer.new()
	margin.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	for side in ["left", "right", "top", "bottom"]:
		margin.add_theme_constant_override("margin_" + side, 12)
	scroll.add_child(margin)
	var column := VBoxContainer.new()
	column.add_theme_constant_override("separation", 8)
	margin.add_child(column)
	return column

func _build_general(page: Control) -> void:
	var column := _page_contents(page)
	_developer_checkbox = CheckBox.new()
	_developer_checkbox.text = "Режим разработчика"
	_developer_checkbox.button_pressed = GameSettings.developer_mode
	_developer_checkbox.focus_mode = Control.FOCUS_NONE
	column.add_child(_developer_checkbox)

func _build_controls(page: Control) -> void:
	var column := _page_contents(page)
	for action: StringName in GameSettings.CONTROL_ACTIONS:
		var row := HBoxContainer.new()
		row.add_theme_constant_override("separation", 12)
		column.add_child(row)
		var label := Label.new()
		label.text = GameSettings.CONTROL_ACTIONS[action]
		label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		row.add_child(label)
		var binding := Button.new()
		binding.custom_minimum_size = Vector2(200, 30)
		binding.clip_text = true
		binding.focus_mode = Control.FOCUS_NONE
		binding.pressed.connect(GameSettings.begin_capture.bind(action))
		row.add_child(binding)
		menu_audio.bind_hover(binding)
		_binding_buttons[action] = binding
	_capture_status = Label.new()
	_capture_status.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_capture_status.custom_minimum_size.y = 36
	column.add_child(_capture_status)
	_refresh_bindings()

func _refresh_bindings() -> void:
	for action in _binding_buttons:
		_binding_buttons[action].text = GameSettings.binding_text(action, true)
		_binding_buttons[action].tooltip_text = _binding_buttons[action].text

func _on_capture_changed(_active: bool) -> void:
	_refresh_bindings()
	if GameSettings.is_rebinding():
		_binding_buttons[GameSettings.pending_action].text = tr("Нажмите клавишу…")

func _build_footer(layout: VBoxContainer) -> void:
	var footer := PanelContainer.new()
	footer.name = "Footer"
	footer.custom_minimum_size.y = 42
	var background := StyleBoxFlat.new()
	background.bg_color = Color(0.12, 0.13, 0.14, 0.98)
	background.border_width_top = 1
	background.border_color = Color(0.38, 0.39, 0.36, 1)
	background.set_content_margin_all(0)
	footer.add_theme_stylebox_override("panel", background)
	layout.add_child(footer)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 0)
	footer.add_child(row)
	var spacer := Control.new()
	spacer.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	spacer.mouse_filter = Control.MOUSE_FILTER_IGNORE
	row.add_child(spacer)
	for caption in ["Сбросить", "Сохранить"]:
		var button := Button.new()
		button.name = "Reset" if caption == "Сбросить" else "Save"
		button.text = caption
		button.focus_mode = Control.FOCUS_NONE
		button.custom_minimum_size.x = 110
		for state in ["normal", "hover", "pressed"]:
			var style := StyleBoxFlat.new()
			style.bg_color = Color.TRANSPARENT
			if state == "hover":
				style.bg_color = Color(1, 1, 1, 0.06)
			elif state == "pressed":
				style.bg_color = Color(1, 1, 1, 0.09)
			style.border_width_left = 1
			style.border_color = background.border_color
			style.content_margin_left = 14
			style.content_margin_right = 14
			button.add_theme_stylebox_override(state, style)
		button.add_theme_stylebox_override("focus", StyleBoxEmpty.new())
		button.add_theme_color_override("font_color", Color(0.94, 0.93, 0.86, 0.85))
		row.add_child(button)
		menu_audio.bind_hover(button)
		if caption == "Сбросить":
			button.pressed.connect(_reset_current_tab)
		else:
			button.pressed.connect(_save_current_tab)

func _reset_current_tab() -> void:
	match _tabs.current_tab:
		0:
			_developer_checkbox.set_pressed_no_signal(true)
		1:
			GameSettings.reset_bindings()
		3:
			GameSettings.reset_audio()
		4:
			_select_language(GameSettings.default_language)

func _save_current_tab() -> void:
	match _tabs.current_tab:
		0:
			GameSettings.developer_mode = _developer_checkbox.button_pressed
		1:
			GameSettings.save_bindings()
		3:
			GameSettings.save_audio()
		4:
			GameSettings.set_language(_language_selector.get_selected_metadata())

func _build_audio(page: Control) -> void:
	var column := _page_contents(page)
	var grid := GridContainer.new()
	grid.columns = 3
	grid.add_theme_constant_override("h_separation", 12)
	grid.add_theme_constant_override("v_separation", 8)
	column.add_child(grid)
	for channel: StringName in GameSettings.AUDIO_CHANNELS:
		var label := Label.new()
		label.text = GameSettings.AUDIO_CHANNELS[channel]
		grid.add_child(label)

		var slider := HSlider.new()
		slider.name = channel
		slider.max_value = 100.0
		slider.step = 1.0
		slider.custom_minimum_size = Vector2(100, 24)
		slider.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		slider.value_changed.connect(GameSettings.set_audio_draft.bind(channel))
		grid.add_child(slider)
		_audio_sliders[channel] = slider

		var value := Label.new()
		value.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
		value.custom_minimum_size.x = 45.0
		grid.add_child(value)
		_audio_values[channel] = value
	_refresh_audio()

func _refresh_audio() -> void:
	for channel in _audio_sliders:
		var value := GameSettings.audio_volume(channel)
		_audio_sliders[channel].set_value_no_signal(value)
		_audio_values[channel].text = "%d%%" % roundi(value)

func _build_interface(page: Control) -> void:
	var column := _page_contents(page)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 12)
	column.add_child(row)
	var label := Label.new()
	label.text = "Язык"
	label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	row.add_child(label)
	_language_selector = OptionButton.new()
	_language_selector.name = "Language"
	_language_selector.custom_minimum_size = Vector2(200, 30)
	_language_selector.focus_mode = Control.FOCUS_NONE
	for language in GameSettings.LANGUAGES:
		_language_selector.add_item(GameSettings.LANGUAGES[language])
		_language_selector.set_item_metadata(_language_selector.item_count - 1, language)
	row.add_child(_language_selector)
	_select_language(GameSettings.current_language())

func _select_language(language: String) -> void:
	for index in range(_language_selector.item_count):
		if _language_selector.get_item_metadata(index) == language:
			_language_selector.select(index)
			return
