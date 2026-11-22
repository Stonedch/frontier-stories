extends CollapsiblePanel

const SECTION_SCENE := preload("res://scenes/ui/collapsible_section.tscn")
const RICH_TEXT_SCENE := preload("res://scenes/ui/rich_text.tscn")
const CAPTION_SCENE := preload("res://scenes/ui/caption.tscn")
const CHANGELOG_PATH := "res://CHANGELOG.md"

@export var section_color := Color.WHITE

func _ready() -> void:
	super()
	_load_changelog()

func _load_changelog() -> void:
	var file := FileAccess.open(CHANGELOG_PATH, FileAccess.READ)
	if file == null:
		var status := CAPTION_SCENE.instantiate() as Label
		status.text = "Список изменений недоступен"
		content.add_child(status)
		return

	var version := ""
	var notes := PackedStringArray()
	for line in file.get_as_text().split("\n"):
		if line.begins_with("## "):
			if not version.is_empty():
				_add_version(version, notes)
			version = line.substr(3).strip_edges()
			notes.clear()
		elif not version.is_empty():
			notes.append(line.strip_edges())
	if not version.is_empty():
		_add_version(version, notes)

func _add_version(version: String, notes: PackedStringArray) -> void:
	var release := SECTION_SCENE.instantiate() as CollapsibleSection
	release.title = version
	release.starts_expanded = content.get_child_count() == 0
	content.add_child(release)

	var document := RICH_TEXT_SCENE.instantiate() as RichTextLabel
	release.content.add_child(document)
	for line in "\n".join(notes).strip_edges().split("\n"):
		if line.begins_with("### "):
			document.push_color(section_color)
			document.add_text(line.substr(4))
			document.pop()
		elif line.begins_with("- "):
			document.add_text("• " + line.substr(2))
		else:
			document.add_text(line)
		document.newline()
