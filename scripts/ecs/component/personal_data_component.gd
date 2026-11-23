class_name PersonalDataComponent
extends Component

signal display_name_changed

@export var first_name := "":
	set(value):
		if first_name != value:
			first_name = value
			display_name_changed.emit()

@export var last_name := "":
	set(value):
		if last_name != value:
			last_name = value
			display_name_changed.emit()

@export var nickname := "":
	set(value):
		if nickname != value:
			nickname = value
			display_name_changed.emit()

func display_name() -> String:
	var alias := nickname.strip_edges()
	if not alias.is_empty():
		return alias
	return ("%s %s" % [first_name.strip_edges(), last_name.strip_edges()]).strip_edges()
