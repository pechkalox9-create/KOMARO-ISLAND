extends CanvasLayer
class_name IslandGameUI

signal mobile_move_changed(axis: Vector2)
signal gather_requested
signal build_requested
signal jump_requested
signal sway_changed(enabled: bool)

var inventory := {"Дерево": 0, "Камень": 0, "Металл": 0}
var active_panel := ""
var joystick_touch := -1
var joystick_center := Vector2.ZERO
var joystick_axis := Vector2.ZERO
var joystick_base: Control
var joystick_knob: Control
var panel: PanelContainer
var panel_body: VBoxContainer
var root: Control

func _ready() -> void:
    layer = 10
    root = Control.new()
    root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    root.mouse_filter = Control.MOUSE_FILTER_PASS
    add_child(root)
    _build_hud()
    _build_panel()

func _make_button(text: String, callback: Callable, parent: Control, min_size := Vector2(0, 48)) -> Button:
    var b := Button.new()
    b.text = text
    b.custom_minimum_size = min_size
    b.add_theme_font_size_override("font_size", 17)
    b.pressed.connect(callback)
    parent.add_child(b)
    return b

func _build_hud() -> void:
    var top := HBoxContainer.new()
    top.set_anchors_and_offsets_preset(Control.PRESET_TOP_WIDE)
    top.offset_left = 18
    top.offset_top = 14
    top.offset_right = -18
    top.offset_bottom = 62
    root.add_child(top)
    var brand := Label.new()
    brand.text = "KOMARO  /  ISLAND"
    brand.add_theme_font_size_override("font_size", 21)
    brand.size_flags_horizontal = Control.SIZE_EXPAND_FILL
    top.add_child(brand)
    _make_button("ИНВЕНТАРЬ", func(): _show_panel("inventory"), top, Vector2(124, 44))
    _make_button("КАРТА", func(): _show_panel("map"), top, Vector2(84, 44))
    _make_button("☰", func(): _show_panel("menu"), top, Vector2(52, 44))

    var status := Label.new()
    status.text = "Здоровье 100     Голод 100     Жажда 100"
    status.position = Vector2(18, 72)
    status.add_theme_font_size_override("font_size", 14)
    root.add_child(status)

    joystick_base = Control.new()
    joystick_base.position = Vector2(26, -206)
    joystick_base.set_anchors_preset(Control.PRESET_BOTTOM_LEFT)
    joystick_base.custom_minimum_size = Vector2(168, 168)
    joystick_base.mouse_filter = Control.MOUSE_FILTER_STOP
    joystick_base.draw.connect(_draw_joystick.bind(joystick_base))
    joystick_base.gui_input.connect(_on_joystick_input)
    root.add_child(joystick_base)

    var actions := VBoxContainer.new()
    actions.set_anchors_preset(Control.PRESET_BOTTOM_RIGHT)
    actions.position = Vector2(-148, -190)
    actions.custom_minimum_size = Vector2(128, 160)
    root.add_child(actions)
    _make_button("СОБРАТЬ", func(): gather_requested.emit(), actions)
    _make_button("ПОСТРОИТЬ", func(): build_requested.emit(), actions)
    _make_button("ПРЫЖОК", func(): jump_requested.emit(), actions)

func _draw_joystick(control: Control) -> void:
    var center := control.size * 0.5
    control.draw_circle(center, 74, Color(0.06, 0.08, 0.07, 0.34))
    control.draw_arc(center, 74, 0, TAU, 48, Color(0.8, 0.84, 0.78, 0.7), 2.0)
    control.draw_circle(center + joystick_axis * 48.0, 27, Color(0.82, 0.86, 0.78, 0.78))

func _on_joystick_input(event: InputEvent) -> void:
    if event is InputEventScreenTouch:
        if event.pressed:
            joystick_touch = event.index
            _set_joystick(event.position)
        elif event.index == joystick_touch:
            joystick_touch = -1
            joystick_axis = Vector2.ZERO
            mobile_move_changed.emit(Vector2.ZERO)
            joystick_base.queue_redraw()
    elif event is InputEventScreenDrag and event.index == joystick_touch:
        _set_joystick(event.position)

func _set_joystick(pos: Vector2) -> void:
    var center := joystick_base.size * 0.5
    joystick_axis = ((pos - center) / 58.0).limit_length(1.0)
    mobile_move_changed.emit(joystick_axis)
    joystick_base.queue_redraw()

func _build_panel() -> void:
    panel = PanelContainer.new()
    panel.set_anchors_preset(Control.PRESET_CENTER)
    panel.position = Vector2(-230, -220)
    panel.custom_minimum_size = Vector2(460, 440)
    panel.visible = false
    root.add_child(panel)
    var outer := VBoxContainer.new()
    outer.add_theme_constant_override("separation", 12)
    panel.add_child(outer)
    var header := HBoxContainer.new()
    outer.add_child(header)
    var heading := Label.new()
    heading.name = "Heading"
    heading.text = "KOMARO"
    heading.add_theme_font_size_override("font_size", 23)
    heading.size_flags_horizontal = Control.SIZE_EXPAND_FILL
    header.add_child(heading)
    _make_button("✕", func(): panel.visible = false, header, Vector2(44, 40))
    panel_body = VBoxContainer.new()
    panel_body.add_theme_constant_override("separation", 10)
    outer.add_child(panel_body)

func _show_panel(which: String) -> void:
    active_panel = which
    panel.visible = true
    var heading: Label = panel.get_node("VBoxContainer/HBoxContainer/Heading")
    heading.text = {"inventory":"ИНВЕНТАРЬ", "map":"КАРТА", "menu":"МЕНЮ", "servers":"СЕРВЕРЫ", "settings":"НАСТРОЙКИ"}.get(which, "KOMARO")
    for child in panel_body.get_children():
        child.queue_free()
    if which == "inventory":
        _label("ПРЕДМЕТЫ", panel_body)
        for item in inventory:
            _label("%s     × %d" % [item, inventory[item]], panel_body)
        _label("СКИНЫ  ·  Витрина будет подключена к магазину после настройки аккаунтов.", panel_body)
    elif which == "map":
        _label("ОСТРОВ 2300 × 2300 м", panel_body)
        var map_view := Control.new()
        map_view.custom_minimum_size = Vector2(400, 270)
        map_view.draw.connect(_draw_world_map.bind(map_view))
        panel_body.add_child(map_view)
    elif which == "menu":
        _make_button("ВЫБРАТЬ СЕРВЕР", func(): _show_panel("servers"), panel_body)
        _make_button("НАСТРОЙКИ", func(): _show_panel("settings"), panel_body)
        _make_button("ВЕРНУТЬСЯ В ИГРУ", func(): panel.visible = false, panel_body)
    elif which == "servers":
        _label("ДОСТУПНЫЕ СЕРВЕРЫ", panel_body)
        _make_button("KOMARO · Official · тестовый", func(): _label("Выбран тестовый сервер", panel_body), panel_body)
        _make_button("KOMARO · Community · скоро", func(): _label("Сервер пока не запущен", panel_body), panel_body)
    elif which == "settings":
        _label("ГРАФИКА", panel_body)
        var quality := OptionButton.new()
        quality.add_item("Низкая · максимум FPS")
        quality.add_item("Средняя")
        quality.add_item("Высокая")
        quality.selected = 1
        quality.item_selected.connect(func(index): _set_quality(index))
        panel_body.add_child(quality)
        _label("ЗВУК", panel_body)
        var volume := HSlider.new()
        volume.min_value = 0
        volume.max_value = 100
        volume.value = 75
        volume.value_changed.connect(func(value): AudioServer.set_bus_volume_linear(0, max(value / 100.0, 0.001)))
        panel_body.add_child(volume)
        var sway := CheckBox.new()
        sway.text = "Покачивание камеры"
        sway.button_pressed = true
        sway.toggled.connect(func(enabled): sway_changed.emit(enabled))
        panel_body.add_child(sway)
        _label("Управление: левый джойстик · свайп справа для обзора.", panel_body)

func _label(text_value: String, parent: Control) -> void:
    var label := Label.new()
    label.text = text_value
    label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
    label.add_theme_font_size_override("font_size", 16)
    parent.add_child(label)

func add_resource(item: String, amount: int = 1) -> void:
    inventory[item] = int(inventory.get(item, 0)) + amount

func _draw_world_map(control: Control) -> void:
    var center := control.size * 0.5
    control.draw_rect(Rect2(Vector2.ZERO, control.size), Color(0.035, 0.09, 0.12))
    control.draw_circle(center, min(control.size.x, control.size.y) * 0.43, Color(0.19, 0.30, 0.19))
    control.draw_circle(center + Vector2(-30, -22), 58, Color(0.24, 0.35, 0.20))
    control.draw_circle(center + Vector2(46, 34), 42, Color(0.22, 0.33, 0.19))
    control.draw_line(center + Vector2(-120, 45), center + Vector2(105, -60), Color(0.55, 0.48, 0.34), 3.0)
    control.draw_circle(center, 5, Color(0.95, 0.82, 0.42))
    control.draw_string(ThemeDB.fallback_font, Vector2(10, 22), "N", HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Color.WHITE)

func _set_quality(level: int) -> void:
    var viewport := get_viewport()
    viewport.scaling_3d_scale = [0.65, 0.82, 1.0][level]
    viewport.msaa_3d = Viewport.MSAA_DISABLED if level == 0 else Viewport.MSAA_2X
