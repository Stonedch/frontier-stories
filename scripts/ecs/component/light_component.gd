@tool
class_name LightComponent
extends Component

@export var light_color := Color("#ffdda6")
@export_range(1, 32) var radius := 9
@export_range(0.0, 2.0, 0.1) var intensity := 1.8
