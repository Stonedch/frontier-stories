class_name PersonalDataComponent
extends Component

var first_name: String = ""
var last_name: String = ""
var age: int = 0

func get_full_name() -> String:
	return (first_name + " " + last_name).strip_edges()

func configure(data: Dictionary) -> Error:
	for key in data:
		if key not in ["first_name", "last_name", "age"]:
			return ERR_INVALID_DATA
	var given_name = data.get("first_name", "")
	var family_name = data.get("last_name", "")
	var years = data.get("age", 0)
	if not given_name is String or not family_name is String:
		return ERR_INVALID_DATA
	# JSON numbers arrive as floats; accept only whole, nonnegative ages.
	if not (years is int or years is float):
		return ERR_INVALID_DATA
	if not is_finite(float(years)) or years < 0 or years > 2147483647 or years != floor(float(years)):
		return ERR_INVALID_DATA
	first_name = given_name.strip_edges()
	last_name = family_name.strip_edges()
	age = int(years)
	return OK

func get_configuration() -> Dictionary:
	return {"first_name": first_name, "last_name": last_name, "age": age}
