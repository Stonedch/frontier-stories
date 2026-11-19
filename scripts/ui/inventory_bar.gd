extends GridContainer

signal drop_requested(slot_id: String)

const Camera = preload("res://scripts/render/entity_camera.gd")
const Movement = preload("res://scripts/components/path_movement_component.gd")

const RIGHT_HAND = preload("res://assets/ui/hands/right.png")
const LEFT_HAND = preload("res://assets/ui/hands/left.png")
const POCKET = preload("res://assets/ui/hands/pocket.png")
const PDA = preload("res://assets/ui/hands/pda_slot.png")

const SLOT_SIZE := Vector2(64, 64)

var _item_icons: Dictionary[String, TextureRect] = {}
var _drop_menu: PopupMenu
var _drop_slot := ""

@export var camera: Camera
@export var menu_button: Button

func _ready() -> void:
	_drop_menu = PopupMenu.new()
	_drop_menu.add_item("Выбросить")
	_drop_menu.id_pressed.connect(func(_id: int): drop_requested.emit(_drop_slot))
	add_child(_drop_menu, false, Node.INTERNAL_MODE_BACK)
	_add_empty_slot(preload("res://assets/ui/equipment/head.png"), "inventory.head")
	_add_empty_slot(preload("res://assets/ui/equipment/glasses.png"), "inventory.glasses")
	_add_empty_slot(preload("res://assets/ui/equipment/mask.png"), "inventory.mask")
	_add_empty_slot(preload("res://assets/ui/equipment/ears.png"), "inventory.ears")
	_add_empty_slot(preload("res://assets/ui/equipment/neck.png"), "inventory.neck")
	_add_equipment_slot(preload("res://assets/ui/equipment/uniform.png"), "uniform")
	_add_empty_slot(preload("res://assets/ui/equipment/suit.png"), "inventory.suit")
	_add_empty_slot(preload("res://assets/ui/equipment/gloves.png"), "inventory.gloves")
	_add_empty_slot(preload("res://assets/ui/equipment/shoes.png"), "inventory.shoes")
	_add_empty_slot(preload("res://assets/ui/equipment/back.png"), "inventory.back")
	_add_empty_slot(preload("res://assets/ui/equipment/belt.png"), "inventory.belt")
	_add_equipment_slot(PDA, "pda")
	_add_empty_slot(POCKET, "inventory.left_pocket")
	_add_empty_slot(RIGHT_HAND, "inventory.right_hand")
	_add_empty_slot(LEFT_HAND, "inventory.left_hand")
	_add_empty_slot(POCKET, "inventory.right_pocket")
	menu_button.toggled.connect(_on_menu_toggled)
	camera.target_entity_changed.connect(_refresh)
	camera.ecs.entities.entity_deleted.connect(_on_entity_deleted)
	_refresh(camera.target_entity_id)

func _add_empty_slot(icon: Texture2D, label: String) -> TextureRect:
	var visible_icon := AtlasTexture.new()
	visible_icon.atlas = icon
	visible_icon.region = Rect2(icon.get_image().get_used_rect())
	visible_icon.filter_clip = true
	var slot := TextureRect.new()
	slot.custom_minimum_size = SLOT_SIZE
	slot.texture = visible_icon
	slot.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	slot.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	slot.tooltip_text = label
	slot.mouse_filter = Control.MOUSE_FILTER_STOP
	add_child(slot)
	return slot

func _add_equipment_slot(background: Texture2D, slot_id: String) -> void:
	var slot := _add_empty_slot(background, "inventory." + slot_id)
	slot.gui_input.connect(_on_equipment_slot_input.bind(slot_id))
	var item_icon := TextureRect.new()
	item_icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	item_icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	item_icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	slot.add_child(item_icon)
	item_icon.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	item_icon.offset_left = 8
	item_icon.offset_top = 8
	item_icon.offset_right = -8
	item_icon.offset_bottom = -8
	_item_icons[slot_id] = item_icon

func set_equipment_icon(slot_id: String, icon: Texture2D) -> void:
	_drop_menu.hide()
	_item_icons[slot_id].texture = icon

func _on_equipment_slot_input(event: InputEvent, slot_id: String) -> void:
	if _item_icons[slot_id].texture == null or GameSettings.is_rebinding():
		return
	if event is InputEventMouseButton and event.pressed and event.button_index == MOUSE_BUTTON_RIGHT:
		_drop_slot = slot_id
		_drop_menu.position = Vector2i(get_screen_transform() * get_local_mouse_position())
		_drop_menu.popup()
		accept_event()

func _on_menu_toggled(_opened: bool) -> void:
	_refresh(camera.target_entity_id)

func _refresh(entity_id: int) -> void:
	var entity := camera.ecs.entities.get_entity(entity_id)
	menu_button.disabled = entity == null or not entity.has_component(Movement)
	if menu_button.disabled:
		menu_button.set_pressed_no_signal(false)
	visible = menu_button.button_pressed
	if not visible:
		_drop_menu.hide()

func _on_entity_deleted(entity_id: int) -> void:
	if entity_id == camera.target_entity_id:
		_refresh(entity_id)
