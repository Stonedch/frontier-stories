@tool
class_name LightComponent
extends Component

const DEFAULT_COLOR := Color("#ffdda6")
const DEFAULT_RADIUS := 9
const DEFAULT_INTENSITY := 1.8

@export var light_color := DEFAULT_COLOR
@export_range(1, 32) var radius := DEFAULT_RADIUS
@export_range(0.0, 2.0, 0.1) var intensity := DEFAULT_INTENSITY
