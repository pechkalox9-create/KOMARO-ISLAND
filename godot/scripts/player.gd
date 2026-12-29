extends CharacterBody3D
class_name IslandPlayer

@export var walk_speed := 5.2
@export var look_sensitivity := 0.0025
@export var gravity := 18.0
var pitch := 0.0
var touch_look_id := -1
var move_axis := Vector2.ZERO
var camera: Camera3D
var sway_enabled := true
var walk_clock := 0.0
var jump_requested := false

func _ready() -> void:
    camera = Camera3D.new()
    camera.position = Vector3(0, 1.62, 0)
    camera.current = true
    add_child(camera)
    _create_first_person_arms()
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
        velocity.y = 5.2 if jump_requested else -0.1
    jump_requested = false
    move_and_slide()
    if direction.length() > 0.1:
        walk_clock += delta * 8.0
    var sway := sin(walk_clock) * 0.025 if sway_enabled and direction.length() > 0.1 else 0.0
    camera.position.y = 1.62 + sway
    camera.position.x = sin(walk_clock * 0.5) * 0.012 if sway_enabled else 0.0

func _create_first_person_arms() -> void:
    var sleeve_material := StandardMaterial3D.new()
    sleeve_material.albedo_color = Color(0.20, 0.24, 0.22)
    sleeve_material.roughness = 0.92
    var glove_material := StandardMaterial3D.new()
    glove_material.albedo_color = Color(0.12, 0.13, 0.12)
    glove_material.roughness = 0.85
    for side in [-1.0, 1.0]:
        var arm := MeshInstance3D.new()
        var arm_mesh := CapsuleMesh.new()
        arm_mesh.radius = 0.105
        arm_mesh.height = 0.58
        arm.mesh = arm_mesh
        arm.material_override = sleeve_material
        arm.position = Vector3(side * 0.31, -0.37, -0.48)
        arm.rotation.z = side * -0.48
        camera.add_child(arm)
        var hand := MeshInstance3D.new()
        var hand_mesh := SphereMesh.new()
        hand_mesh.radius = 0.115
        hand_mesh.height = 0.22
        hand.mesh = hand_mesh
        hand.material_override = glove_material
        hand.position = Vector3(side * 0.38, -0.24, -0.67)
        camera.add_child(hand)

func request_jump() -> void:
    jump_requested = true

func set_sway_enabled(enabled: bool) -> void:
    sway_enabled = enabled

func set_mobile_move(axis: Vector2) -> void:
    move_axis = axis.limit_length()
