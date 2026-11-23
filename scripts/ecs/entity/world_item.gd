class_name WorldItem
extends Entity

@export var item_id: StringName

func _ready() -> void:
	var item := get_component(ItemComponent) as ItemComponent
	item.id = item_id
	$Sprite.texture = ItemCatalog.ITEMS[item_id].icon
