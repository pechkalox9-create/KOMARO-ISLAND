extends CharacterBody3D

@export var walk_speed := 5.2
@export var look_sensitivity := 0.0025
@export var gravity := 18.0
var pitch := 0.0
var touch_look_id := -1
var move_axis := Vector2.ZERO
var camera: Camera3D

func _ready() -> void:
    camera = Camera3D.new()
    camera.position = Vector3(0, 1.62, 0)
    camera.current = true
    add_child(camera)
    if not OS.has_feature("mobile"):
        Input.mouse_mode = Input.MOUSE_MODE_CAPTURED

func _unhandled_input(event: InputEvent) -> void:
    if event is InputEventMouseMotion and Input.mouse_mode == Input.MOUSE_MODE_CAPTURED:
        rotate_y(-event.relative.x * look_sensitivity)
        pitch = clamp(pitch - event.relative.y * look_sensitivity, -1.35, 1.35)
        camera.rotation.x = pitch
    elif event is InputEventScreenTouch:
        if event.pressed and event.position.x > get_viewport().size.x * 0.38:
            touch_look_id = event.index
        elif not event.pressed and event.index == touch_look_id:
            touch_look_id = -1
    elif event is InputEventScreenDrag and event.index == touch_look_id:
        rotate_y(-event.relative.x * look_sensitivity)
        pitch = clamp(pitch - event.relative.y * look_sensitivity, -1.35, 1.35)
        camera.rotation.x = pitch
    elif event.is_action_pressed("ui_cancel") and not OS.has_feature("mobile"):
        Input.mouse_mode = Input.MOUSE_MODE_VISIBLE

func _physics_process(delta: float) -> void:
    var input_dir := Input.get_vector("move_left", "move_right", "move_forward", "move_back")
    input_dir += move_axis
    input_dir = input_dir.limit_length()
    var direction := (global_transform.basis * Vector3(input_dir.x, 0, input_dir.y)).normalized()
    velocity.x = direction.x * walk_speed
    velocity.z = direction.z * walk_speed
    if not is_on_floor():
        velocity.y -= gravity * delta
    else:
        velocity.y = -0.1
    move_and_slide()

func set_mobile_move(axis: Vector2) -> void:
    move_axis = axis.limit_length()
