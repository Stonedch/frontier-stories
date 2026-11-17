class_name DebugConsole
extends "res://scripts/ui/game_window.gd"

signal toggled(opened: bool)

const MAX_LINES := 500
const LEVEL_COLORS := {
	"info": Color("#c6d8ec"),
	"warning": Color("#edce78"),
	"error": Color("#ff8075"),
}

var _output: RichTextLabel
var _line_count := 0
var is_open: bool:
	get:
		return visible

func _configure_window() -> void:
	title = "Консоль"
	min_size = Vector2i(440, 240)
	preferred_size = Vector2i(800, 400)
	close_requested.connect(set_open.bind(false))
	visibility_changed.connect(func(): toggled.emit(visible))

func _build_content(body: PanelContainer) -> void:
	var font := SystemFont.new()
	font.font_names = PackedStringArray(["DejaVu Sans Mono", "Liberation Mono", "monospace"])
	_output = RichTextLabel.new()
	_output.name = "Output"
	_output.selection_enabled = true
	_output.scroll_following = true
	_output.bbcode_enabled = false
	_output.add_theme_font_override("normal_font", font)
	_output.add_theme_font_size_override("normal_font_size", 14)
	body.add_child(_output)

func _process(_delta: float) -> void:
	for entry in GameLog.drain():
		write_line("[%.3f] [%s] %s" % [entry.time, entry.level.to_upper(), entry.text],
			LEVEL_COLORS.get(entry.level, Color.WHITE))

func open() -> void:
	set_open(true)

func set_open(opened: bool) -> void:
	if opened:
		if visible:
			bring_to_front()
		else:
			show_centered()
	else:
		hide()

func write_line(message: String, color: Color = Color.WHITE) -> void:
	for line in message.split("\n"):
		_output.push_color(color)
		_output.add_text(line + "\n")
		_output.pop()
		_line_count += 1
		if _line_count > MAX_LINES:
			_output.remove_paragraph(0)
			_line_count -= 1
