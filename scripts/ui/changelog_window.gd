extends "res://scripts/ui/game_window.gd"

const DisclosureHeader = preload("res://scripts/ui/disclosure_header.gd")
const CHANGELOG_PATH := "res://CHANGELOG.md"
const SECTION_COLOR := Color("#b4b5c4")

var _scroll: ScrollContainer
var _versions: VBoxContainer

func _configure_window() -> void:
	title = "Обновления"
	min_size = Vector2i(360, 240)
	preferred_size = Vector2i(600, 500)
	close_requested.connect(hide)

func _build_content(body: PanelContainer) -> void:
	_scroll = ScrollContainer.new()
	_scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	body.add_child(_scroll)
	var margin := MarginContainer.new()
	margin.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	margin.add_theme_constant_override("margin_right", 8)
	_scroll.add_child(margin)
	_versions = VBoxContainer.new()
	_versions.name = "Versions"
	_versions.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
	_versions.add_theme_constant_override("separation", 8)
	margin.add_child(_versions)

func open() -> void:
	menu_audio.play_click()
	if visible:
		bring_to_front()
		return
	_render_changelog()
	_scroll.scroll_vertical = 0
	show_centered()

func _render_changelog() -> void:
	for child in _versions.get_children():
		_versions.remove_child(child)
		child.queue_free()
	var file := FileAccess.open(CHANGELOG_PATH, FileAccess.READ)
	if file == null:
		var status := Label.new()
		status.text = "Could not open CHANGELOG.md."
		_versions.add_child(status)
		return
	var version := ""
	var lines := PackedStringArray()
	for raw_line in file.get_as_text().split("\n"):
		var line := raw_line.strip_edges()
		if line.begins_with("## "):
			if not version.is_empty():
				_add_version(version, "\n".join(lines).strip_edges())
			version = line.substr(3)
			lines.clear()
		elif not version.is_empty():
			lines.append(line)
	if not version.is_empty():
		_add_version(version, "\n".join(lines).strip_edges())

func _add_version(version: String, notes: String) -> void:
	var expanded := _versions.get_child_count() == 0
	var group := VBoxContainer.new()
	group.add_theme_constant_override("separation", 4)
	_versions.add_child(group)
	var header := DisclosureHeader.create(version)
	group.add_child(header)
	var indicator := DisclosureHeader.add_indicator(header)
	menu_audio.bind_hover(header)
	var document := RichTextLabel.new()
	document.selection_enabled = true
	document.fit_content = true
	document.scroll_active = false
	document.add_theme_font_override("normal_font", FONT)
	document.add_theme_font_override("bold_font", BOLD_FONT)
	document.add_theme_font_size_override("normal_font_size", 13)
	document.add_theme_color_override("default_color", Color("#efeddb"))
	document.add_theme_constant_override("line_separation", 3)
	var margin := MarginContainer.new()
	margin.add_theme_constant_override("margin_left", 8)
	margin.add_theme_constant_override("margin_right", 8)
	margin.add_child(document)
	group.add_child(margin)
	_render_notes(document, notes)
	header.set_pressed_no_signal(expanded)
	indicator.text = "−" if expanded else "+"
	margin.visible = expanded
	header.toggled.connect(func(opened: bool):
		indicator.text = "−" if opened else "+"
		margin.visible = opened
	)

func _render_notes(document: RichTextLabel, notes: String) -> void:
	var in_list := false
	for line in notes.split("\n"):
		if line.begins_with("- "):
			if not in_list:
				document.push_list(1, RichTextLabel.LIST_DOTS, false)
				in_list = true
			document.add_text(line.substr(2))
			document.newline()
			continue
		if in_list:
			document.pop()
			in_list = false
		if line.begins_with("### "):
			document.push_color(SECTION_COLOR)
			document.push_font(BOLD_FONT, 14)
			document.add_text(line.substr(4))
			document.pop()
			document.pop()
		else:
			document.add_text(line)
		document.newline()
	if in_list:
		document.pop()
