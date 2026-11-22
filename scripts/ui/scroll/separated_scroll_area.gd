extends HBoxContainer

@export var scroll: ScrollContainer
@export var scrollbar: VScrollBar

func _ready() -> void:
	scroll.get_v_scroll_bar().share(scrollbar)
	scroll.gui_input.connect(_on_scroll_input)

func _on_scroll_input(event: InputEvent) -> void:
	if not event is InputEventMouseButton or not event.pressed:
		return
	var distance := roundf(maxf(24.0, scrollbar.page / 8.0) * event.factor)
	match event.button_index:
		MOUSE_BUTTON_WHEEL_UP:
			scrollbar.value -= distance
		MOUSE_BUTTON_WHEEL_DOWN:
			scrollbar.value += distance
		_:
			return
	scroll.accept_event()
