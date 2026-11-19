class_name ActionBar
extends VBoxContainer

signal combat_mode_changed(enabled: bool)
signal action_visibility_changed(action_id: StringName, enabled: bool)

const AVAILABLE_ACTIONS := {&"combat_mode": "Боевой режим"}

const NORMAL_ICON = preload("res://assets/ui/actions/normal.png")
const COMBAT_ICON = preload("res://assets/ui/actions/combat.png")

var combat_enabled: bool = false
var _mode_button: Button
var _mode_icon: TextureRect
var _normal_texture: AtlasTexture
var _combat_texture: AtlasTexture
var _action_buttons: Dictionary[StringName, BaseButton] = {}

func _ready() -> void:
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	_normal_texture = _visible_texture(NORMAL_ICON)
	_combat_texture = _visible_texture(COMBAT_ICON)
	add_theme_constant_override("separation", 8)
	_mode_button = Button.new()
	_mode_button.name = "CombatMode"
	_mode_button.custom_minimum_size = Vector2(52, 52)
	_mode_button.toggle_mode = true
	_mode_button.focus_mode = Control.FOCUS_NONE
	for state in ["normal", "hover", "pressed", "hover_pressed", "focus"]:
		_mode_button.add_theme_stylebox_override(state, StyleBoxEmpty.new())
	add_child(_mode_button)
	_action_buttons[&"combat_mode"] = _mode_button
	_mode_icon = TextureRect.new()
	_mode_icon.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	_mode_icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	_mode_icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	_mode_icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_mode_button.add_child(_mode_icon)
	_mode_icon.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_mode_button.toggled.connect(_on_mode_toggled)
	_on_mode_toggled(false)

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
		if not child is BaseButton or not child.is_visible_in_tree():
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

func is_action_visible(action_id: StringName) -> bool:
	var button := _action_buttons.get(action_id) as BaseButton
	return button != null and button.visible

func toggle_action_visibility(action_id: StringName) -> void:
	var button := _action_buttons.get(action_id) as BaseButton
	if button == null:
		return
	button.visible = not button.visible
	if button.visible:
		# Newly added actions occupy the next free HUD slot.
		move_child(button, get_child_count() - 1)
	action_visibility_changed.emit(action_id, button.visible)
