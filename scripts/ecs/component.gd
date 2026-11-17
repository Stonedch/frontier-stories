class_name Component
extends RefCounted

# Override to validate and apply prototype fields. Each call receives a deep copy.
func configure(data: Dictionary) -> Error:
	return OK if data.is_empty() else ERR_INVALID_DATA

# Serializable, editable fields. Runtime state is intentionally separate.
func get_configuration() -> Dictionary:
	return {}
