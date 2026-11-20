class_name ActionBar
extends HBoxContainer

signal combat_mode_changed(enabled: bool)

const NORMAL_ICON = preload("res://assets/ui/actions/normal.png")
const COMBAT_ICON = preload("res://assets/ui/actions/combat.png")
const SLOT_SIZE := Vector2(52, 52)

var combat_enabled: bool = false
var _mode_button: Button
var _mode_icon: TextureRect
var _normal_texture: AtlasTexture
var _combat_texture: AtlasTexture
var _end_slot: Panel

func _ready() -> void:
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	_normal_texture = _visible_texture(NORMAL_ICON)
	_combat_texture = _visible_texture(COMBAT_ICON)
	add_theme_constant_override("separation", 8)
	_mode_button = Button.new()
	_mode_button.name = "CombatMode"
	_mode_button.custom_minimum_size = SLOT_SIZE
	_mode_button.toggle_mode = true
	_mode_button.focus_mode = Control.FOCUS_NONE
	for state in ["normal", "hover", "pressed", "hover_pressed", "focus"]:
		_mode_button.add_theme_stylebox_override(state, StyleBoxEmpty.new())
	add_child(_mode_button)
	_mode_icon = TextureRect.new()
	_mode_icon.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	_mode_icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	_mode_icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	_mode_icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_mode_button.add_child(_mode_icon)
	_mode_icon.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_enable_action_drag(_mode_button, _mode_icon)
	_mode_button.toggled.connect(_on_mode_toggled)
	_on_mode_toggled(false)
	_end_slot = Panel.new()
	_end_slot.custom_minimum_size = SLOT_SIZE
	var style := StyleBoxFlat.new()
	style.bg_color = Color(0.12, 0.13, 0.17, 0.55)
	style.border_color = Color(0.8, 0.8, 0.8, 0.45)
	style.set_border_width_all(1)
	_end_slot.add_theme_stylebox_override("panel", style)
	_end_slot.set_drag_forwarding(Callable(), _can_drop_action.bind(_end_slot), _drop_at_end)
	_end_slot.hide()
	add_child(_end_slot)

func _notification(what: int) -> void:
	if what == NOTIFICATION_DRAG_END and _end_slot != null:
		_end_slot.hide()

func _on_mode_toggled(enabled: bool) -> void:
	combat_enabled = enabled
	_mode_icon.texture = _combat_texture if enabled else _normal_texture
	_mode_button.tooltip_text = "Боевой режим" if enabled else "Обычный режим"
	combat_mode_changed.emit(enabled)

func set_combat_enabled(enabled: bool) -> void:
	_mode_button.button_pressed = enabled

func _visible_texture(source: Texture2D) -> AtlasTexture:
	var texture := AtlasTexture.new()
	texture.atlas = source
	texture.region = Rect2(source.get_image().get_used_rect())
	texture.filter_clip = true
	return texture

func _unhandled_input(event: InputEvent) -> void:
	if GameSettings.is_rebinding() or event.is_echo():
		return
	for slot in range(GameSettings.HUD_SLOT_COUNT):
		if event.is_action_pressed("hud_action_%d" % (slot + 1), false, true):
			if activate_slot(slot):
				get_viewport().set_input_as_handled()
			return

func activate_slot(slot: int) -> bool:
	# Read the current visual order so new/reordered buttons work automatically.
	var index := 0
	for child in get_children():
		if not child is BaseButton or not child.visible:
			continue
		if index != slot:
			index += 1
			continue
		if child.disabled:
			return false
		if child.toggle_mode:
			child.button_pressed = not child.button_pressed
		child.pressed.emit()
		return true
	return false

func _enable_action_drag(button: BaseButton, icon: TextureRect) -> void:
	button.set_drag_forwarding(
		_start_action_drag.bind(button, icon),
		_can_drop_action.bind(button),
		_drop_action.bind(button)
	)

func _start_action_drag(_position: Vector2, button: BaseButton, icon: TextureRect) -> BaseButton:
	var preview := TextureRect.new()
	preview.texture = icon.texture
	preview.texture_filter = icon.texture_filter
	preview.expand_mode = icon.expand_mode
	preview.stretch_mode = icon.stretch_mode
	preview.mouse_filter = Control.MOUSE_FILTER_IGNORE
	preview.size = icon.size
	button.set_drag_preview(preview)
	move_child(_end_slot, -1)
	_end_slot.show()
	return button

func _can_drop_action(_position: Vector2, data: Variant, target: Control) -> bool:
	return data is BaseButton and is_instance_valid(data) and data != target and data.get_parent() == self

func _drop_action(_position: Vector2, source: BaseButton, target: BaseButton) -> void:
	move_child(source, target.get_index())

func _drop_at_end(_position: Vector2, source: BaseButton) -> void:
	move_child(source, _end_slot.get_index() - 1)
