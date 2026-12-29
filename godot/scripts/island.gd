extends Node3D

const WORLD_SIZE := 2300.0
const GRID := 128
const TREE_COUNT := 700
const ROCK_COUNT := 220

var rng := RandomNumberGenerator.new()
var player: IslandPlayer
var game_ui: IslandGameUI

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
    var ocean := MeshInstance3D.new()
    var ocean_mesh := PlaneMesh.new()
    ocean_mesh.size = Vector2(3600.0, 3600.0)
    ocean.mesh = ocean_mesh
    ocean.position.y = -2.2
    var ocean_mat := StandardMaterial3D.new()
    ocean_mat.albedo_color = Color(0.035, 0.19, 0.25)
    ocean_mat.roughness = 0.28
    ocean_mat.metallic = 0.12
    ocean.material_override = ocean_mat
    add_child(ocean)
    var world := WorldEnvironment.new()
    var env := Environment.new()
    env.background_mode = Environment.BG_SKY
    env.sky = Sky.new()
    var sky_material := ProceduralSkyMaterial.new()
    sky_material.sky_top_color = Color(0.10, 0.22, 0.38)
    sky_material.sky_horizon_color = Color(0.58, 0.68, 0.72)
    sky_material.ground_bottom_color = Color(0.08, 0.10, 0.09)
    sky_material.ground_horizon_color = Color(0.38, 0.43, 0.40)
    env.sky.sky_material = sky_material
    env.ambient_light_source = Environment.AMBIENT_SOURCE_SKY
    env.tonemap_mode = Environment.TONE_MAPPER_FILMIC
    env.ssao_enabled = true
    env.ssil_enabled = false
    world.environment = env
    add_child(world)

func _height_at(x: float, z: float) -> float:
    var nx := x / (WORLD_SIZE * 0.5)
    var nz := z / (WORLD_SIZE * 0.5)
    var radius := sqrt(nx * nx + nz * nz)
    var island: float = clampf((1.0 - radius) / 0.32, 0.0, 1.0)
    island = island * island * (3.0 - 2.0 * island)
    var hills := sin(x * 0.006) * 10.0 + cos(z * 0.0045) * 12.0
    var ridges := sin((x + z) * 0.012) * cos(z * 0.009) * 9.0
    var mountain := pow(max(0.0, 1.0 - sqrt(pow((x - 280.0) / 510.0, 2.0) + pow((z + 180.0) / 470.0, 2.0))), 1.6) * 48.0
    return max(-3.0, island * (15.0 + hills + ridges + mountain) - 5.0)

func _create_terrain() -> void:
    var st := SurfaceTool.new()
    st.begin(Mesh.PRIMITIVE_TRIANGLES)
    for iz in range(GRID):
        for ix in range(GRID):
            var x0 := -WORLD_SIZE * 0.5 + WORLD_SIZE * float(ix) / GRID
            var z0 := -WORLD_SIZE * 0.5 + WORLD_SIZE * float(iz) / GRID
            var x1 := -WORLD_SIZE * 0.5 + WORLD_SIZE * float(ix + 1) / GRID
            var z1 := -WORLD_SIZE * 0.5 + WORLD_SIZE * float(iz + 1) / GRID
            _terrain_triangle(st, Vector3(x0, _height_at(x0,z0), z0), Vector3(x1, _height_at(x1,z1), z1), Vector3(x1, _height_at(x1,z0), z0))
            _terrain_triangle(st, Vector3(x0, _height_at(x0,z0), z0), Vector3(x0, _height_at(x0,z1), z1), Vector3(x1, _height_at(x1,z1), z1))
    st.generate_normals()
    var mesh_instance := MeshInstance3D.new()
    mesh_instance.mesh = st.commit()
    var material := StandardMaterial3D.new()
    material.vertex_color_use_as_albedo = true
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
    for vertex in [a, b, c]:
        st.set_color(_terrain_color(vertex.y))
        st.add_vertex(vertex)

func _terrain_color(height: float) -> Color:
    if height < 1.0:
        return Color(0.68, 0.61, 0.43)
    if height > 31.0:
        return Color(0.72, 0.75, 0.76)
    if height > 21.0:
        return Color(0.35, 0.36, 0.34)
    if height > 13.0:
        return Color(0.23, 0.29, 0.18)
    return Color(0.25, 0.36, 0.20)

func _scatter_props() -> void:
    # MultiMesh keeps foliage cheap on mid-range Android hardware.
    var trunk_mesh := CylinderMesh.new()
    trunk_mesh.top_radius = 0.18
    trunk_mesh.bottom_radius = 0.32
    trunk_mesh.height = 3.2
    var trunk_mat := StandardMaterial3D.new()
    trunk_mat.albedo_color = Color(0.25, 0.16, 0.10)
    trunk_mat.roughness = 1.0
    trunk_mesh.material = trunk_mat

    var crown_mesh := SphereMesh.new()
    crown_mesh.radius = 1.9
    crown_mesh.height = 3.8
    var crown_mat := StandardMaterial3D.new()
    crown_mat.albedo_color = Color(0.12, 0.26, 0.13)
    crown_mat.roughness = 1.0
    crown_mesh.material = crown_mat

    var trunk_mm := MultiMesh.new()
    trunk_mm.transform_format = MultiMesh.TRANSFORM_3D
    trunk_mm.mesh = trunk_mesh
    trunk_mm.instance_count = TREE_COUNT
    var crown_mm := MultiMesh.new()
    crown_mm.transform_format = MultiMesh.TRANSFORM_3D
    crown_mm.mesh = crown_mesh
    crown_mm.instance_count = TREE_COUNT

    var placed := 0
    var attempts := 0
    while placed < TREE_COUNT and attempts < TREE_COUNT * 4:
        attempts += 1
        var x := rng.randf_range(-WORLD_SIZE * 0.46, WORLD_SIZE * 0.46)
        var z := rng.randf_range(-WORLD_SIZE * 0.46, WORLD_SIZE * 0.46)
        if abs(x) < 48.0 and abs(z) < 48.0:
            continue
        var y := _height_at(x, z)
        if y < 1.0:
            continue
        var yaw := rng.randf_range(0.0, TAU)
        var scale := rng.randf_range(0.75, 1.35)
        var base := Transform3D(Basis(Vector3.UP, yaw).scaled(Vector3.ONE * scale), Vector3(x, y + 1.6 * scale, z))
        trunk_mm.set_instance_transform(placed, base)
        var crown_transform := Transform3D(Basis(Vector3.UP, yaw).scaled(Vector3(scale, scale * rng.randf_range(0.85, 1.25), scale)), Vector3(x, y + 3.7 * scale, z))
        crown_mm.set_instance_transform(placed, crown_transform)
        placed += 1
    trunk_mm.instance_count = placed
    crown_mm.instance_count = placed
    var trunks := MultiMeshInstance3D.new()
    trunks.multimesh = trunk_mm
    add_child(trunks)
    var crowns := MultiMeshInstance3D.new()
    crowns.multimesh = crown_mm
    add_child(crowns)

    var grass_mesh := CylinderMesh.new()
    grass_mesh.top_radius = 0.015
    grass_mesh.bottom_radius = 0.07
    grass_mesh.height = 0.48
    var grass_mat := StandardMaterial3D.new()
    grass_mat.albedo_color = Color(0.28, 0.39, 0.19)
    grass_mat.roughness = 1.0
    grass_mesh.material = grass_mat
    var grass_mm := MultiMesh.new()
    grass_mm.transform_format = MultiMesh.TRANSFORM_3D
    grass_mm.mesh = grass_mesh
    grass_mm.instance_count = 5000
    for i in range(5000):
        var x := rng.randf_range(-WORLD_SIZE * 0.44, WORLD_SIZE * 0.44)
        var z := rng.randf_range(-WORLD_SIZE * 0.44, WORLD_SIZE * 0.44)
        var y := _height_at(x, z)
        var s := rng.randf_range(0.6, 1.7)
        var transform := Transform3D(Basis(Vector3.UP, rng.randf_range(0.0, TAU)).scaled(Vector3(s, s, s)), Vector3(x, y + 0.22 * s, z))
        grass_mm.set_instance_transform(i, transform)
    var grass := MultiMeshInstance3D.new()
    grass.multimesh = grass_mm
    add_child(grass)

    var rock_mesh := SphereMesh.new()
    rock_mesh.radius = 1.4
    rock_mesh.height = 1.8
    var rock_mat := StandardMaterial3D.new()
    rock_mat.albedo_color = Color(0.34, 0.36, 0.35)
    rock_mat.roughness = 0.92
    rock_mesh.material = rock_mat
    var rocks_mm := MultiMesh.new()
    rocks_mm.transform_format = MultiMesh.TRANSFORM_3D
    rocks_mm.mesh = rock_mesh
    rocks_mm.instance_count = ROCK_COUNT
    for i in range(ROCK_COUNT):
        var x := rng.randf_range(-WORLD_SIZE * 0.47, WORLD_SIZE * 0.47)
        var z := rng.randf_range(-WORLD_SIZE * 0.47, WORLD_SIZE * 0.47)
        var y := _height_at(x, z)
        var scale := Vector3(rng.randf_range(0.8, 2.0), rng.randf_range(0.5, 1.0), rng.randf_range(0.8, 1.8))
        rocks_mm.set_instance_transform(i, Transform3D(Basis.from_euler(Vector3(rng.randf(), rng.randf(), rng.randf()) * TAU).scaled(scale), Vector3(x, y + 0.65, z)))
    var rocks := MultiMeshInstance3D.new()
    rocks.multimesh = rocks_mm
    add_child(rocks)

    # Mine entrance landmark and visible ore nodes with simple collision.
    _create_mine_entrance(Vector3(310, _height_at(310, -260), -260))
    for i in range(55):
        var x := rng.randf_range(-WORLD_SIZE * 0.42, WORLD_SIZE * 0.42)
        var z := rng.randf_range(-WORLD_SIZE * 0.42, WORLD_SIZE * 0.42)
        var y := _height_at(x, z)
        if y < 5.0:
            continue
        var ore := StaticBody3D.new()
        ore.add_to_group("gatherable")
        ore.position = Vector3(x, y + 0.9, z)
        var ore_mesh := MeshInstance3D.new()
        var ore_shape := SphereMesh.new()
        ore_shape.radius = 1.0
        ore_shape.height = 1.6
        ore_mesh.mesh = ore_shape
        var ore_material := StandardMaterial3D.new()
        ore_material.albedo_color = Color(0.38, 0.43, 0.45) if i % 2 == 0 else Color(0.48, 0.29, 0.16)
        ore_material.metallic = 0.25
        ore_material.roughness = 0.72
        ore_mesh.material_override = ore_material
        ore.add_child(ore_mesh)
        var collision := CollisionShape3D.new()
        var sphere := SphereShape3D.new()
        sphere.radius = 1.0
        collision.shape = sphere
        ore.add_child(collision)
        add_child(ore)

func _create_mine_entrance(origin: Vector3) -> void:
    var stone := StandardMaterial3D.new()
    stone.albedo_color = Color(0.22, 0.24, 0.23)
    stone.roughness = 1.0
    for side in [-1.0, 1.0]:
        var pillar := MeshInstance3D.new()
        var mesh := BoxMesh.new()
        mesh.size = Vector3(3.0, 5.0, 4.0)
        pillar.mesh = mesh
        pillar.material_override = stone
        pillar.position = origin + Vector3(side * 4.0, 2.5, 0)
        add_child(pillar)
    var lintel := MeshInstance3D.new()
    var lintel_mesh := BoxMesh.new()
    lintel_mesh.size = Vector3(11.0, 2.2, 4.0)
    lintel.mesh = lintel_mesh
    lintel.material_override = stone
    lintel.position = origin + Vector3(0, 5.4, 0)
    add_child(lintel)
    var darkness := MeshInstance3D.new()
    var opening := PlaneMesh.new()
    opening.size = Vector2(5.0, 5.0)
    darkness.mesh = opening
    var dark_mat := StandardMaterial3D.new()
    dark_mat.albedo_color = Color(0.015, 0.018, 0.016)
    dark_mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
    darkness.material_override = dark_mat
    darkness.position = origin + Vector3(0, 2.5, -0.5)
    add_child(darkness)

func _create_player() -> void:
    player = IslandPlayer.new()
    player.position = Vector3(0, _height_at(0, 0) + 3.0, 0)

    var collision := CollisionShape3D.new()
    var capsule := CapsuleShape3D.new()
    capsule.radius = 0.36
    capsule.height = 1.8
    collision.shape = capsule
    collision.position = Vector3(0, 0.9, 0)

    player.add_child(collision)
    add_child(player)

func _create_ui() -> void:
    game_ui = IslandGameUI.new()
    add_child(game_ui)

    game_ui.mobile_move_changed.connect(player.set_mobile_move)
    game_ui.gather_requested.connect(_gather_nearest_resource)
    game_ui.build_requested.connect(_show_build_notice)
    game_ui.jump_requested.connect(player.request_jump)
    game_ui.sway_changed.connect(player.set_sway_enabled)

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
        game_ui.add_resource("Камень", 1)
        target.queue_free()

func _show_build_notice() -> void:
    print("Build mode: construction system is the next gameplay module.")
