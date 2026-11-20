class_name AutoEquipmentComponent
extends Component

var radius_tiles: int = 6

func configure(data: Dictionary) -> Error:
	for key in data:
		if key != "radius_tiles":
			return ERR_INVALID_DATA
	var radius = data.get("radius_tiles", 6)
	if not (radius is int or radius is float):
		return ERR_INVALID_DATA
	if not is_finite(float(radius)) or radius < 1 or radius > 2147483647 or radius != floor(float(radius)):
		return ERR_INVALID_DATA
	radius_tiles = int(radius)
	return OK

func get_configuration() -> Dictionary:
	return {"radius_tiles": radius_tiles}
