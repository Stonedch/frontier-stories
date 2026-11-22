class_name SpeciesComponent
extends Component

const SPECIES := [&"human", &"reptilian", &"vox"]
const SEXES := [&"male", &"female"]
const DEFAULT_SEX := &"male"

@export var species: StringName = &"human"
@export var sex: StringName = DEFAULT_SEX
