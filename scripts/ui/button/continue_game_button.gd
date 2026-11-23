extends UIButton

@export var feedback: FloatingWindow

func _ready() -> void:
	super()
	SessionSaves.saves_changed.connect(_refresh)
	pressed.connect(_continue_game)
	_refresh()

func _refresh() -> void:
	disabled = SessionSaves.list_saves().is_empty()

func _continue_game() -> void:
	if not SessionSaves.load_latest() and feedback != null:
		feedback.get_node("%Message").text = SessionSaves.last_error
		feedback.open("menu.continue", self)
