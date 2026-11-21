class_name ActionBar
extends HBoxContainer

signal action_requested(action_id: String)
signal action_state_changed(action_id: String, active: bool)

const Catalog = preload("res://scripts/prototypes/action_catalog.gd")
const SLOT_SIZE := Vector2(52, 52)

var _buttons: Dictionary[String, Button] = {}
var _icons: Dictionary[String, TextureRect] = {}
var _textures: Dictionary[String, Array] = {}
var _active: Dictionary[String, bool] = {}
var _end_slot: Panel

func _ready() -> void:
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_theme_constant_override("separation", 8)
	for action_id: String in Catalog.ids():
		_add_action(action_id)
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

func _add_action(action_id: String) -> void:
	var definition := Catalog.definition(action_id)
	var button := _add_action_button(action_id)
	_buttons[action_id] = button
	if definition.has("background"):
		var background := TextureRect.new()
		background.texture = load(definition.background) as Texture2D
		background.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
		background.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		background.mouse_filter = Control.MOUSE_FILTER_IGNORE
		button.add_child(background)
		background.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	var icon := _add_action_icon(button)
	_icons[action_id] = icon
	var padding := float(definition.get("padding", 0))
	icon.offset_left = padding
	icon.offset_top = padding
	icon.offset_right = -padding
	icon.offset_bottom = -padding
	var texture := load(definition.icon) as Texture2D
	var active_texture := texture
	if definition.has("active_icon"):
		active_texture = load(definition.active_icon) as Texture2D
	if definition.has("active_overlay"):
		var image := active_texture.get_image()
		var overlay := (load(definition.active_overlay) as Texture2D).get_image()
		image.convert(Image.FORMAT_RGBA8)
		overlay.convert(Image.FORMAT_RGBA8)
		image.blend_rect(overlay, Rect2i(Vector2i.ZERO, overlay.get_size()), Vector2i.ZERO)
		active_texture = ImageTexture.create_from_image(image)
	if definition.get("trim_icon", false):
		texture = _visible_texture(texture)
		active_texture = _visible_texture(active_texture)
	_textures[action_id] = [texture, active_texture]
	button.pressed.connect(action_requested.emit.bind(action_id))
	set_action_state(action_id, false, false)

func is_action_active(action_id: String) -> bool:
	return _active.get(action_id, false)

func set_action_state(action_id: String, available: bool, active: bool) -> void:
	var button := _buttons.get(action_id) as Button
	if button == null:
		return
	var definition := Catalog.definition(action_id)
	button.visible = available
	_icons[action_id].texture = _textures[action_id][int(active)]
	button.tooltip_text = definition.active_tooltip if active else definition.tooltip
	if is_action_active(action_id) != active:
		_active[action_id] = active
		action_state_changed.emit(action_id, active)

func _add_action_button(button_name: String) -> Button:
	var button := Button.new()
	button.name = button_name
	button.custom_minimum_size = SLOT_SIZE
	button.focus_mode = Control.FOCUS_NONE
	for state in ["normal", "hover", "pressed", "hover_pressed", "focus"]:
		button.add_theme_stylebox_override(state, StyleBoxEmpty.new())
	add_child(button)
	return button

func _add_action_icon(button: BaseButton) -> TextureRect:
	var icon := TextureRect.new()
	icon.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	button.add_child(icon)
	icon.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_enable_action_drag(button, icon)
	return icon

func _notification(what: int) -> void:
	if what == NOTIFICATION_DRAG_END and _end_slot != null:
		_end_slot.hide()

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
