extends FloatingWindow

const ASSETS_PATH := "res://assets"
const PROJECT_CREDITS_PATH := "res://resources/credits.json"
const SECTION_SCENE := preload("res://scenes/ui/collapsible_section.tscn")
const RICH_TEXT_SCENE := preload("res://scenes/ui/rich_text.tscn")
const CAPTION_SCENE := preload("res://scenes/ui/caption.tscn")

@export var button_sounds: ButtonSounds

@onready var _scroll: ScrollContainer = $Panel/Rows/Body/Padding/ScrollArea/Scroll
@onready var _groups: VBoxContainer = _scroll.get_node("Groups")

# Markdown asset rows use a linked filename, optionally followed by an author.
var _markdown_entry := RegEx.create_from_string(
	"^- \\[([^\\]]+\\.[A-Za-z][A-Za-z0-9]*)\\]\\((https?://[^\\s)]+)\\)(?: — (.+))?$"
)
var _markdown_license := RegEx.create_from_string(
	"(?m)^License: \\[([^\\]]+)\\]\\((https?://[^\\s)]+)\\)"
)

func open(caption: String, previous_focus: Control = null) -> void:
	if not visible:
		_load_credits()
	super(caption, previous_focus)

func _load_credits() -> void:
	for child in _groups.get_children():
		_groups.remove_child(child)
		child.queue_free()

	var project_credits := _load_project_credits()
	if not project_credits.is_empty():
		_add_group("Development", project_credits)

	var paths := PackedStringArray()
	_find_attributions(ASSETS_PATH, paths)
	paths.sort()

	var groups := {}
	for path in paths:
		var file := FileAccess.open(path, FileAccess.READ)
		if file == null:
			push_warning("Could not read attribution file %s" % path)
			continue

		var directory := path.get_base_dir()
		var entries: Array[Dictionary] = []
		if groups.has(directory):
			entries = groups[directory]
		else:
			groups[directory] = entries
		var previous_count := entries.size()
		var source := file.get_as_text()
		if path.get_extension().to_lower() == "md":
			_parse_markdown(source, entries)
		else:
			_parse_yaml(source, entries)
		if entries.size() == previous_count and not source.begins_with("<!-- credits: see attributions.yml -->"):
			push_warning("Could not parse any credit entries in %s" % path)

	for directory: String in groups:
		var entries: Array[Dictionary] = groups[directory]
		if not entries.is_empty():
			var group_title := directory.trim_prefix(ASSETS_PATH + "/")
			_add_group(ASSETS_PATH.get_file() if directory == ASSETS_PATH else group_title, entries)

	if _groups.get_child_count() == 0:
		var status := CAPTION_SCENE.instantiate() as Label
		status.text = "menu.credits_unavailable"
		_groups.add_child(status)
	_scroll.scroll_vertical = 0

func _load_project_credits() -> Array[Dictionary]:
	var entries: Array[Dictionary] = []
	var file := FileAccess.open(PROJECT_CREDITS_PATH, FileAccess.READ)
	if file == null:
		push_warning("Could not read project credits")
		return entries

	var authors: Variant = JSON.parse_string(file.get_as_text())
	if not authors is Array:
		push_warning("Project credits must contain a JSON array")
		return entries

	for author in authors:
		if not author is Dictionary:
			continue
		var author_name := str(author.get("name", "")).strip_edges()
		if author_name.is_empty():
			continue
		entries.append({
			"label": author_name,
			"source": str(author.get("url", "")).strip_edges(),
			"role": str(author.get("role", "")).strip_edges(),
		})
	return entries

func _find_attributions(directory: String, paths: PackedStringArray) -> void:
	for filename in DirAccess.get_files_at(directory):
		if filename.to_lower() in ["attribution.md", "attributions.yml"]:
			paths.append(directory.path_join(filename))
	for folder in DirAccess.get_directories_at(directory):
		_find_attributions(directory.path_join(folder), paths)

func _parse_markdown(source: String, entries: Array[Dictionary]) -> void:
	var license_match := _markdown_license.search(source)
	for line in source.split("\n"):
		line = line.strip_edges()
		var entry := _markdown_entry.search(line)
		if entry != null:
			entries.append({
				"label": entry.get_string(1),
				"source": entry.get_string(2),
				"author": entry.get_string(3),
				"license": license_match.get_string(1) if license_match != null else "",
				"license_url": license_match.get_string(2) if license_match != null else "",
			})
		elif line.begins_with("| `"):
			_parse_markdown_asset_row(line, entries)

# Asset tables list filename, source URL, author, license, and license URL.
func _parse_markdown_asset_row(line: String, entries: Array[Dictionary]) -> void:
	var cells := line.trim_prefix("|").trim_suffix("|").split("|")
	if cells.size() != 5:
		return
	var filename := cells[0].strip_edges().trim_prefix("`").trim_suffix("`")
	if filename.is_empty():
		return
	entries.append({
		"label": filename,
		"source": cells[1].strip_edges(),
		"author": cells[2].strip_edges(),
		"license": cells[3].strip_edges(),
		"license_url": cells[4].strip_edges(),
	})

func _parse_yaml(source: String, entries: Array[Dictionary]) -> void:
	var files := PackedStringArray()
	var fields := {}
	for raw_line in source.split("\n"):
		var line := raw_line.strip_edges()
		if line == "- files:":
			_append_yaml_entries(entries, files, fields)
			files.clear()
			fields.clear()
		elif line.begins_with("- "):
			files.append(_yaml_scalar(line.substr(2)))
		elif not line.begins_with("#") and ":" in line:
			var pair := line.split(":", true, 1)
			fields[pair[0]] = _yaml_scalar(pair[1])
	_append_yaml_entries(entries, files, fields)

func _yaml_scalar(value: String) -> String:
	value = value.strip_edges()
	if value.begins_with('"') and value.ends_with('"'):
		var decoded: Variant = JSON.parse_string(value)
		if decoded is String:
			return decoded
	if value.begins_with("'") and value.ends_with("'"):
		return value.substr(1, value.length() - 2).replace("''", "'")
	return value

func _append_yaml_entries(entries: Array[Dictionary], files: PackedStringArray,
		fields: Dictionary) -> void:
	var author: String = fields.get("copyright", "")
	for filename in files:
		entries.append({
			"label": filename,
			"source": fields.get("source", ""),
			"author": author.trim_prefix("Made by "),
			"license": fields.get("license", ""),
		})

func _add_group(group_title: String, entries: Array[Dictionary]) -> void:
	var section := SECTION_SCENE.instantiate() as CollapsibleSection
	section.title = group_title
	section.starts_expanded = true
	_groups.add_child(section)

	var document := RICH_TEXT_SCENE.instantiate() as RichTextLabel
	if button_sounds != null:
		button_sounds.bind_buttons(section)
		document.meta_hover_started.connect(_on_link_hovered)
	document.meta_clicked.connect(_open_source)
	section.content.add_child(document)
	for entry in entries:
		var author: String = entry.get("author", "")
		if not author.is_empty():
			document.add_text(author + " — ")
		_add_link(document, entry.label, entry.source)
		var role: String = entry.get("role", "")
		if not role.is_empty():
			document.add_text(" — " + role)
		var license_name: String = entry.get("license", "")
		if not license_name.is_empty():
			document.add_text(" · ")
			_add_link(document, license_name, entry.get("license_url", ""))
		document.newline()

func _add_link(document: RichTextLabel, label: String, url: String) -> void:
	if url.is_empty():
		document.add_text(label)
		return
	document.push_meta(url)
	document.add_text(label)
	document.pop()

func _open_source(meta: Variant) -> void:
	var url := str(meta)
	if url.begins_with("https://") or url.begins_with("http://"):
		if button_sounds != null:
			button_sounds.play_click()
		OS.shell_open(url)

func _on_link_hovered(_meta: Variant) -> void:
	button_sounds.play_hover()
