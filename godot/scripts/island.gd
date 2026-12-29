extends Node3D

const WORLD_SIZE := 2300.0
const GRID := 128
const TREE_COUNT := 700
const ROCK_COUNT := 220

var rng := RandomNumberGenerator.new()
var player: CharacterBody3D
var game_ui: CanvasLayer

func _ready() -> void:
    rng.randomize()
    _setup_environment()
    _create_terrain()
    _scatter_props()
    _create_player()
    _create_ui()

func _setup_environment() -> void:
    var sun := DirectionalLight3D.new()
    sun.rotation_degrees = Vector3(-48, -32, 0)
    sun.light_energy = 1.15
    sun.shadow_enabled = true
    add_child(sun)
    var world := WorldEnvironment.new()
    var env := Environment.new()
    env.background_mode = Environment.BG_SKY
    env.sky = Sky.new()
    env.ambient_light_source = Environment.AMBIENT_SOURCE_SKY
    env.tonemap_mode = Environment.TONE_MAPPER_FILMIC
    env.ssao_enabled = true
    env.ssil_enabled = false
    world.environment = env
    add_child(world)

func _height_at(x: float, z: float) -> float:
    var nx := x / (WORLD_SIZE * 0.5)
    var nz := z / (WORLD_SIZE * 0.5)
    var edge := max(abs(nx), abs(nz))
    var island := clamp(1.0 - edge * edge, 0.0, 1.0)
    var hills := sin(x * 0.006) * 13.0 + cos(z * 0.0045) * 17.0
    var ridges := sin((x + z) * 0.012) * cos(z * 0.009) * 8.0
    return max(-3.0, island * (24.0 + hills + ridges) - 5.0)

func _create_terrain() -> void:
    var st := SurfaceTool.new()
    st.begin(Mesh.PRIMITIVE_TRIANGLES)
    for iz in range(GRID):
        for ix in range(GRID):
            var x0 := -WORLD_SIZE * 0.5 + WORLD_SIZE * float(ix) / GRID
            var z0 := -WORLD_SIZE * 0.5 + WORLD_SIZE * float(iz) / GRID
            var x1 := -WORLD_SIZE * 0.5 + WORLD_SIZE * float(ix + 1) / GRID
            var z1 := -WORLD_SIZE * 0.5 + WORLD_SIZE * float(iz + 1) / GRID
            _terrain_triangle(st, Vector3(x0, _height_at(x0,z0), z0), Vector3(x1, _height_at(x1,z0), z0), Vector3(x1, _height_at(x1,z1), z1))
            _terrain_triangle(st, Vector3(x0, _height_at(x0,z0), z0), Vector3(x1, _height_at(x1,z1), z1), Vector3(x0, _height_at(x0,z1), z1))
    st.generate_normals()
    var mesh_instance := MeshInstance3D.new()
    mesh_instance.mesh = st.commit()
    var material := StandardMaterial3D.new()
    material.albedo_color = Color(0.22, 0.31, 0.19)
    material.roughness = 1.0
    mesh_instance.material_override = material
    add_child(mesh_instance)
    var body := StaticBody3D.new()
    var collision := CollisionShape3D.new()
    var shape := ConcavePolygonShape3D.new()
    shape.set_faces(mesh_instance.mesh.get_faces())
    collision.shape = shape
    body.add_child(collision)
    add_child(body)

func _terrain_triangle(st: SurfaceTool, a: Vector3, b: Vector3, c: Vector3) -> void:
    st.add_vertex(a)
    st.add_vertex(b)
    st.add_vertex(c)

func _scatter_props() -> void:
    var tree_mesh := CylinderMesh.new()
    tree_mesh.top_radius = 0.18
    tree_mesh.bottom_radius = 0.34
    tree_mesh.height = 3.2
    var trunk_mat := StandardMaterial3D.new()
    trunk_mat.albedo_color = Color(0.24, 0.15, 0.09)
    tree_mesh.material = trunk_mat
    var crown_mesh := SphereMesh.new()
    crown_mesh.radius = 1.8
    crown_mesh.height = 3.6
    var crown_mat := StandardMaterial3D.new()
    crown_mat.albedo_color = Color(0.12, 0.25, 0.12)
    crown_mesh.material = crown_mat
    var rock_mesh := SphereMesh.new()
    rock_mesh.radius = 1.4
    rock_mesh.height = 1.8
    var rock_mat := StandardMaterial3D.new()
    rock_mat.albedo_color = Color(0.34, 0.36, 0.35)
    rock_mesh.material = rock_mat
    for i in range(TREE_COUNT):
        var x := rng.randf_range(-WORLD_SIZE * 0.46, WORLD_SIZE * 0.46)
        var z := rng.randf_range(-WORLD_SIZE * 0.46, WORLD_SIZE * 0.46)
        if abs(x) < 35.0 and abs(z) < 35.0:
            continue
        var y := _height_at(x, z)
        if y < 1.0:
            continue
        var tree := Node3D.new()
        tree.position = Vector3(x, y, z)
        tree.rotation.y = rng.randf_range(0.0, TAU)
        var trunk := MeshInstance3D.new()
        trunk.mesh = tree_mesh
        trunk.position.y = 1.6
        tree.add_child(trunk)
        var crown := MeshInstance3D.new()
        crown.mesh = crown_mesh
        crown.position.y = 3.7
        crown.scale = Vector3(1.0, rng.randf_range(0.85, 1.25), 1.0)
        tree.add_child(crown)
        add_child(tree)
    for i in range(ROCK_COUNT):
        var x := rng.randf_range(-WORLD_SIZE * 0.47, WORLD_SIZE * 0.47)
        var z := rng.randf_range(-WORLD_SIZE * 0.47, WORLD_SIZE * 0.47)
        var y := _height_at(x, z)
        if y < 4.0:
            continue
        var rock := MeshInstance3D.new()
        rock.mesh = rock_mesh
        rock.position = Vector3(x, y + 0.65, z)
        rock.scale = Vector3(rng.randf_range(0.8, 2.0), rng.randf_range(0.5, 1.0), rng.randf_range(0.8, 1.8))
        add_child(rock)

func _create_player() -> void:
    player = CharacterBody3D.new()
    player.set_script(load("res://scripts/player.gd"))
    player.position = Vector3(0, _height_at(0, 0) + 3.0, 0)
    add_child(player)

func _create_ui() -> void:
    game_ui = CanvasLayer.new()
    game_ui.set_script(load("res://scripts/game_ui.gd"))
    add_child(game_ui)
    game_ui.mobile_move_changed.connect(player.set_mobile_move)
    game_ui.gather_requested.connect(_gather_nearest_resource)
    game_ui.build_requested.connect(_show_build_notice)

func _gather_nearest_resource() -> void:
    var space := get_world_3d().direct_space_state
    var from := player.global_position + Vector3.UP * 1.4
    var to := from + -player.global_transform.basis.z * 5.0
    var query := PhysicsRayQueryParameters3D.create(from, to)
    query.exclude = [player.get_rid()]
    var hit := space.intersect_ray(query)
    if hit.is_empty():
        return
    var target: Node = hit.collider
    if target.is_in_group("gatherable"):
        target.queue_free()

func _show_build_notice() -> void:
    print("Build mode: construction system is the next gameplay module.")
