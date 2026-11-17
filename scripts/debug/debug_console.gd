class_name DebugConsole
extends Control

signal toggled(opened: bool)
signal bottom_changed(bottom: float)

const SCREEN_RATIO := 0.35
const ANIMATION_SECONDS := 0.15
const MAX_LINES := 500
const LEVEL_COLORS := {
	"info": Color("#c6d8ec"),
	"warning": Color("#edce78"),
	"error": Color("#ff8075"),
}

var is_open := false
var _title: Label
var _panel: PanelContainer
var _output: RichTextLabel
var _animation: Tween
var _line_count := 0
var _last_bottom := 0.0

func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	clip_contents = true
	_build_ui()
	GameSettings.bindings_changed.connect(_refresh_title)
	_refresh_title()
	visible = false

func _build_ui() -> void:
	var font := SystemFont.new()
	font.font_names = PackedStringArray(["DejaVu Sans Mono", "Liberation Mono", "monospace"])
	add_theme_font_override("font", font)
	add_theme_font_size_override("font_size", 14)
	_panel = PanelContainer.new()
	_panel.name = "Panel"
	add_child(_panel)
	_panel.set_anchors_and_offsets_preset(Control.PRESET_TOP_WIDE)
	_panel.anchor_top = -SCREEN_RATIO
	_panel.anchor_bottom = 0.0
	var style := StyleBoxFlat.new()
	style.bg_color = Color("#25252aee")
	style.border_color = Color("#657383")
	style.border_width_bottom = 1
	style.content_margin_left = 6
	style.content_margin_right = 6
	style.content_margin_top = 5
	style.content_margin_bottom = 5
	_panel.add_theme_stylebox_override("panel", style)
	var contents := VBoxContainer.new()
	contents.add_theme_constant_override("separation", 4)
	_panel.add_child(contents)
	_title = Label.new()
	var title := _title
	title.add_theme_color_override("font_color", Color("#aebdce"))
	title.add_theme_font_size_override("font_size", 12)
	title.clip_text = true
	contents.add_child(title)
	_output = RichTextLabel.new()
	_output.name = "Output"
	_output.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_output.selection_enabled = true
	_output.scroll_following = true
	_output.bbcode_enabled = false
	_output.add_theme_font_override("normal_font", font)
	_output.add_theme_font_size_override("normal_font_size", 14)
	contents.add_child(_output)

func _input(event: InputEvent) -> void:
	if GameSettings.is_rebinding():
		return
	if event.is_action("toggle_debug_console"):
		if event.is_pressed() and not event.is_echo():
			set_open(not is_open)
		get_viewport().set_input_as_handled()
	elif is_open and event is InputEventKey and event.pressed and event.keycode == KEY_ESCAPE:
		set_open(false)
		get_viewport().set_input_as_handled()

func _process(_delta: float) -> void:
	for entry in GameLog.drain():
		write_line("[%.3f] [%s] %s" % [entry.time, entry.level.to_upper(), entry.text],
			LEVEL_COLORS.get(entry.level, Color.WHITE))
	_update_bottom()

func set_open(opened: bool) -> void:
	if is_open == opened:
		return
	is_open = opened
	if _animation != null:
		_animation.kill()
	if opened:
		visible = true
	_animation = create_tween().set_parallel(true)
	_animation.set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	var top := 0.0 if opened else -SCREEN_RATIO
	_animation.tween_property(_panel, "anchor_top", top, ANIMATION_SECONDS)
	_animation.tween_property(_panel, "anchor_bottom", top + SCREEN_RATIO, ANIMATION_SECONDS)
	_animation.finished.connect(_finish_animation)
	toggled.emit(opened)

func _finish_animation() -> void:
	if not is_open:
		visible = false
	_update_bottom()

func _update_bottom() -> void:
	var bottom := maxf(0.0, _panel.position.y + _panel.size.y) if visible else 0.0
	if not is_equal_approx(bottom, _last_bottom):
		_last_bottom = bottom
		bottom_changed.emit(bottom)

func write_line(message: String, color: Color = Color.WHITE) -> void:
	for line in message.split("\n"):
		_output.push_color(color)
		_output.add_text(line + "\n")
		_output.pop()
		_line_count += 1
		if _line_count > MAX_LINES:
			_output.remove_paragraph(0)
			_line_count -= 1

func _refresh_title() -> void:
	_title.text = "GodotStation logs | INFO / WARNING / ERROR | %s / Esc — закрыть" % GameSettings.binding_text("toggle_debug_console")
