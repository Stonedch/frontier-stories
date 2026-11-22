class_name PersonalDataComponent
extends Component

@export var first_name := ""
@export var last_name := ""
@export var nickname := ""

func display_name() -> String:
	var alias := nickname.strip_edges()
	if not alias.is_empty():
		return alias
	return ("%s %s" % [first_name.strip_edges(), last_name.strip_edges()]).strip_edges()
