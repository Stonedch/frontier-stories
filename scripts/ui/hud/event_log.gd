extends CollapsiblePanel

const MAX_MESSAGES := 100
const SPEAKER_COLOR := Color("#d9c098")
const TIME_COLOR := Color("#a6aab0")

var _follow_latest := true

@onready var _output: RichTextLabel = $Content/Body/Scroll/Items/Output
@onready var _scrollbar: VScrollBar = $Content/Body/Scrollbar

func _ready() -> void:
	super()
	_scrollbar.changed.connect(_on_scroll_range_changed)
	_scrollbar.value_changed.connect(_on_scroll_value_changed)

func append_message(speaker: String, message: String) -> void:
	if _output.get_total_character_count() > 0:
		_output.newline()
	_output.push_color(TIME_COLOR)
	_output.add_text("[%s] " % Time.get_time_string_from_system())
	_output.pop()
	_output.push_color(SPEAKER_COLOR)
	_output.add_text(speaker + ": ")
	_output.pop()
	_output.add_text(message)
	if _output.get_paragraph_count() > MAX_MESSAGES:
		_output.remove_paragraph(0)

func _on_scroll_range_changed() -> void:
	if _follow_latest:
		_scrollbar.value = _scrollbar.max_value - _scrollbar.page

func _on_scroll_value_changed(value: float) -> void:
	_follow_latest = value >= _scrollbar.max_value - _scrollbar.page
