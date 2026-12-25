"""The Christmas look, made in Blender: scene.py <night|hat|balls> <folder> [width] [samples]"""
import sys, math, random
import bpy
from mathutils import Vector, noise

WHAT, OUT = sys.argv[1], sys.argv[2]; WIDE = int(sys.argv[3]) if len(sys.argv) > 3 else 960; SAMPLES = int(sys.argv[4]) if len(sys.argv) > 4 else 24
bpy.ops.wm.read_factory_settings(use_empty=True); S = bpy.context.scene
S.render.engine = 'CYCLES'; S.cycles.device = 'CPU'; S.cycles.samples = SAMPLES; S.cycles.use_denoising = True; S.cycles.max_bounces = 5; S.render.threads_mode = 'FIXED'; S.render.threads = 4
S.view_settings.view_transform = 'Standard'; S.world = bpy.data.worlds.new('w'); S.world.use_nodes = True; R = random.Random(24)


def link(o): S.collection.objects.link(o); return o


def mesh(name, verts, faces, mats, smooth=True, which=None):
    m = bpy.data.meshes.new(name); m.from_pydata(verts, [], faces); [m.materials.append(a) for a in mats]
    for i, p in enumerate(m.polygons):
        p.use_smooth = smooth
        if which: p.material_index = which[i]
    m.update(); return m


def principled(name, color, rough=.6, metal=0., **more):
    m = bpy.data.materials.new(name); m.use_nodes = True; b = m.node_tree.nodes['Principled BSDF']
    b.inputs['Base Color'].default_value = (*color, 1); b.inputs['Roughness'].default_value = rough; b.inputs['Metallic'].default_value = metal
    for k, v in more.items(): b.inputs[k.replace('_', ' ')].default_value = v
    return m


def glow(name, color, power):
    m = bpy.data.materials.new(name); m.use_nodes = True; t = m.node_tree; t.nodes.clear(); e = t.nodes.new('ShaderNodeEmission'); o = t.nodes.new('ShaderNodeOutputMaterial')
    e.inputs[0].default_value = (*color, 1); e.inputs[1].default_value = power; t.links.new(e.outputs[0], o.inputs[0]); return m


def distant(m, fog, near, far, most=.96):
    """Things further away sink into the colour of the air."""
    t = m.node_tree; N = t.nodes; out = N['Material Output']; face = out.inputs[0].links[0].from_socket
    cam = N.new('ShaderNodeCameraData'); r = N.new('ShaderNodeMapRange'); r.inputs[1].default_value = near; r.inputs[2].default_value = far; r.inputs[4].default_value = most
    e = N.new('ShaderNodeEmission'); e.inputs[0].default_value = (*fog, 1); mix = N.new('ShaderNodeMixShader')
    t.links.new(cam.outputs['View Distance'], r.inputs[0]); t.links.new(r.outputs[0], mix.inputs[0]); t.links.new(face, mix.inputs[1]); t.links.new(e.outputs[0], mix.inputs[2]); t.links.new(mix.outputs[0], out.inputs[0])


def snowed(m, snow, edge=.35, soft=.25):
    """Snow lies on whatever faces up."""
    t = m.node_tree; N = t.nodes; b = N['Principled BSDF']; g = N.new('ShaderNodeNewGeometry'); s = N.new('ShaderNodeSeparateXYZ'); n = N.new('ShaderNodeTexNoise'); n.inputs['Scale'].default_value = 7
    a = N.new('ShaderNodeMath'); a.operation = 'MULTIPLY_ADD'; a.inputs[1].default_value = .55; r = N.new('ShaderNodeMapRange'); r.inputs[1].default_value = edge + .27; r.inputs[2].default_value = edge + soft + .27
    mix = N.new('ShaderNodeMix'); mix.data_type = 'RGBA'; mix.inputs[6].default_value = b.inputs['Base Color'].default_value; mix.inputs[7].default_value = (*snow, 1)
    t.links.new(g.outputs['Normal'], s.inputs[0]); t.links.new(n.outputs[0], a.inputs[0]); t.links.new(s.outputs[2], a.inputs[2]); t.links.new(a.outputs[0], r.inputs[0]); t.links.new(r.outputs[0], mix.inputs[0]); t.links.new(mix.outputs[2], b.inputs['Base Color'])


def camera(at, to, lens, w, h, ortho=None):
    c = bpy.data.cameras.new('c'); o = link(bpy.data.objects.new('c', c)); o.location = at; o.rotation_euler = (Vector(to) - Vector(at)).to_track_quat('-Z', 'Y').to_euler(); c.lens = lens
    if ortho: c.type = 'ORTHO'; c.ortho_scale = ortho
    S.camera = o; S.render.resolution_x, S.render.resolution_y = w, h; c.clip_end = 2000


def light(kind, at, to, power, color, size=1.):
    l = bpy.data.lights.new('l', kind); l.energy = power; l.color = color; o = link(bpy.data.objects.new('l', l)); o.location = at; o.rotation_euler = (Vector(to) - Vector(at)).to_track_quat('-Z', 'Y').to_euler()
    if kind == 'AREA': l.size = size
    elif kind == 'SUN': l.angle = size
    else: l.shadow_soft_size = size


def shoot(name, clear):
    S.render.film_transparent = clear; S.render.image_settings.file_format = 'PNG'; S.render.image_settings.color_mode = 'RGBA' if clear else 'RGB'; S.render.image_settings.color_depth = '8'; S.render.filepath = f'{OUT}/{name}.png'; bpy.ops.render.render(write_still=True)


if WHAT == 'night':
    AIR = (.010, .046, .050)
    t = S.world.node_tree; N = t.nodes; bg = N['Background']; g = N.new('ShaderNodeTexCoord'); s = N.new('ShaderNodeSeparateXYZ'); ramp = N.new('ShaderNodeValToRGB')
    e = ramp.color_ramp.elements; e[0].position = .0; e[0].color = (*AIR, 1); e[1].position = .62; e[1].color = (.0013, .0042, .0062, 1); m = ramp.color_ramp.elements.new(.20); m.color = (.0055, .024, .030, 1)
    t.links.new(g.outputs['Generated'], s.inputs[0]); t.links.new(s.outputs[2], ramp.inputs[0]); t.links.new(ramp.outputs[0], bg.inputs[0]); bg.inputs[1].default_value = 1.

    def ground(x, y):
        # A shallow valley: open in the middle, higher at both sides
        return .000085 * x * x * (1 + y * .006) + 2.6 * noise.noise(Vector((x * .021, y * .024, 3.))) + .5 * noise.noise(Vector((x * .09, y * .09, 8.))) + max(0, y - 60) * .035 + 30 * max(0, (abs(x) - 60) / 130) ** 2

    n = 190; verts = [((i / n - .5) * 460, -14 + (j / n) ** 1.6 * 330) for j in range(n + 1) for i in range(n + 1)]; verts = [(x, y, ground(x, y)) for x, y in verts]
    faces = [(j * (n + 1) + i, j * (n + 1) + i + 1, (j + 1) * (n + 1) + i + 1, (j + 1) * (n + 1) + i) for j in range(n) for i in range(n)]
    snow = principled('snow', (.62, .74, .86), .75, Subsurface_Weight=.0); distant(snow, AIR, 45, 300); link(bpy.data.objects.new('ground', mesh('ground', verts, faces, [snow])))
    green = principled('needles', (.006, .030, .022), .8); snowed(green, (.62, .75, .86), .52, .24); distant(green, AIR, 35, 250); bark = principled('bark', (.03, .018, .012), .9); distant(bark, AIR, 35, 250)

    def pine(seed):
        r = random.Random(seed); V, F = [], []; tiers = 11
        for k in range(tiers):
            f = k / (tiers - 1); z = 1.0 + 8.2 * f ** .92; wide = (2.75 * (1 - f) ** .86 + .16) * r.uniform(.92, 1.08); tall = 1.9 * (1 - f * .52); arms = 15 - int(5 * f); turn = r.random() * 6.28; rings = 6; seg = arms * 4; start = len(V)
            reach = [r.uniform(.74, 1.12) for _ in range(arms)]
            for j in range(rings + 1):
                q = j / rings
                for i in range(seg):
                    a = i / seg * math.tau; tip = .5 + .5 * math.cos(a * arms); arm = reach[int((i / seg * arms + .5)) % arms]
                    out = wide * q * (1 - q * .50 * (1 - tip ** .7)) * (1 + (arm - 1) * q); drop = tall * (q ** 1.25) * .62 + q * q * .32 * tip * wide * .35
                    V.append((out * math.cos(a + turn), out * math.sin(a + turn), z + tall * .50 - drop + r.uniform(-.03, .03)))
            F += [(start + j * seg + i, start + j * seg + (i + 1) % seg, start + (j + 1) * seg + (i + 1) % seg, start + (j + 1) * seg + i) for j in range(rings) for i in range(seg)]
        count = len(F); b = len(V); V += [(.24 * math.cos(i * math.tau / 8), .24 * math.sin(i * math.tau / 8), z) for z in (-1.5, 2.6) for i in range(8)]; F += [(b + i, b + (i + 1) % 8, b + 8 + (i + 1) % 8, b + 8 + i) for i in range(8)]
        return mesh('pine', V, F, [green, bark], True, [0] * count + [1] * 8)

    pines = [pine(i) for i in range(5)]

    def plant(x, y, size):
        o = link(bpy.data.objects.new('p', R.choice(pines))); o.location = (x, y, ground(x, y) - .2); o.scale = (size * R.uniform(.88, 1.1),) * 2 + (size * R.uniform(.95, 1.15),); o.rotation_euler = (R.uniform(-.03, .03), R.uniform(-.03, .03), R.random() * 6.28)

    # Two near groups frame the picture, the wood stands behind the clearing
    for x, y, s in ((-15.5, 13, 1.35), (-20, 20, 1.75), (-11.8, 22, .92), (-25, 32, 2.0), (-15, 34, 1.1), (16.5, 12, 1.30), (21, 21, 1.8), (13.5, 27, .85), (28, 34, 2.1), (-32, 47, 2.0), (35, 50, 2.1), (-22, 50, 1.4), (24, 55, 1.45)): plant(x, y, s)
    placed = 0
    while placed < 430:
        y = R.uniform(58, 270); x = R.uniform(-1, 1) * (40 + y * .75)
        if abs(x) < 26 + 5 * math.sin(y) and y < 120: continue
        plant(x, y, R.uniform(.95, 1.9)); placed += 1

    # The cabin
    cx, cy = 12.5, 62; cz = ground(cx, cy) - .1; wood = principled('wood', (.045, .022, .012), .8); distant(wood, AIR, 60, 260); roof = principled('roof', (.62, .74, .86), .8); distant(roof, AIR, 60, 260); lamp = glow('lamp', (1., .50, .15), 13)
    def box(c, d, m, rot=(0, 0, 0)):
        bpy.ops.mesh.primitive_cube_add(size=1, location=c, rotation=rot); o = bpy.context.object; o.scale = d; o.data.materials.append(m); return o
    box((cx, cy, cz + 1.4), (6, 4.6, 2.8), wood)
    V = [(cx - 3, cy - 2.3, cz + 2.8), (cx - 3, cy + 2.3, cz + 2.8), (cx - 3, cy, cz + 4.9), (cx + 3, cy - 2.3, cz + 2.8), (cx + 3, cy + 2.3, cz + 2.8), (cx + 3, cy, cz + 4.9)]; link(bpy.data.objects.new('g', mesh('g', V, [(0, 1, 2), (3, 5, 4), (0, 2, 5, 3), (1, 4, 5, 2)], [wood], False)))
    for side in (-1, 1): box((cx, cy + side * 1.42, cz + 3.95), (7.0, 3.5, .42), roof, (-side * math.atan2(2.1, 2.3), 0, 0))
    box((cx + 1.7, cy + .7, cz + 5.1), (.75, .75, 1.6), wood); box((cx + 1.7, cy + .7, cz + 5.98), (.95, .95, .22), roof)
    for x in (-1.9, 1.9): box((cx + x, cy - 2.33, cz + 1.65), (1.05, .06, 1.05), lamp); box((cx + x, cy - 2.38, cz + 1.65), (.09, .06, 1.1), wood); box((cx + x, cy - 2.38, cz + 1.65), (1.1, .06, .09), wood)
    box((cx, cy - 2.33, cz + 1.05), (1.1, .08, 2.1), principled('door', (.13, .010, .008), .5)); light('POINT', (cx, cy - 4.2, cz + 2.0), (0, 0, 0), 1500, (1., .52, .18), .5); light('POINT', (cx - 1.9, cy - 3.6, cz + 1.4), (0, 0, 0), 500, (1., .52, .18), .5)

    # The tree of the clearing, with lights on it
    tx, ty = -9.5, 50; tz = ground(tx, ty) - .2; o = link(bpy.data.objects.new('tree', pines[1])); o.location = (tx, ty, tz); o.scale = (1.18, 1.18, 1.22)
    bulbs = [glow('b%d' % i, c, 24) for i, c in enumerate(((1., .42, .10), (1., .07, .05), (1., .62, .22), (.12, .75, .28)))]
    for i in range(95):
        f = (i + .5) / 95; a = i * 2.399963; z = 1.3 + 8.6 * f; r = (2.95 * (1 - f) ** .86 + .18) * 1.10
        bpy.ops.mesh.primitive_uv_sphere_add(segments=8, ring_count=6, radius=.085, location=(tx + r * math.cos(a), ty + r * math.sin(a), tz + z * 1.18)); bpy.context.object.data.materials.append(bulbs[i % 4])
    V = [(0, -.12, 0), (0, .12, 0)] + [((.62 if i % 2 == 0 else .26) * math.sin(i * math.pi / 5), 0, (.62 if i % 2 == 0 else .26) * math.cos(i * math.pi / 5)) for i in range(10)]
    o = link(bpy.data.objects.new('star', mesh('star', V, [f for i in range(10) for f in ((0, 2 + i, 2 + (i + 1) % 10), (1, 2 + (i + 1) % 10, 2 + i))], [glow('gold', (1., .62, .20), 16)], False))); o.location = (tx, ty, tz + 12.6)
    for z in (2.5, 6): light('POINT', (tx, ty - 4.4, tz + z), (0, 0, 0), 420, (1., .55, .22), 1.2)

    light('SUN', (0, 90, 130), (0, 25, 0), 1.15, (.60, .82, 1.), .05); light('SUN', (-60, -40, 60), (0, 40, 0), .16, (.55, .75, 1.), .4)
    camera((0, -13, 5.4), (0, 60, 17.5), 26, WIDE, WIDE * 9 // 16); shoot('night', False)

elif WHAT == 'balls':
    # A dark room with a few soft lamps, so that the glass has something to mirror
    t = S.world.node_tree; g = t.nodes.new('ShaderNodeTexCoord'); z = t.nodes.new('ShaderNodeSeparateXYZ'); ramp = t.nodes.new('ShaderNodeValToRGB'); e = ramp.color_ramp.elements
    e[0].position = .30; e[0].color = (.03, .05, .05, 1); e[1].position = .95; e[1].color = (.62, .70, .74, 1); m = e.new(.52); m.color = (.10, .13, .13, 1); m = e.new(.56); m.color = (.40, .42, .42, 1)
    a = t.nodes.new('ShaderNodeMath'); a.operation = 'MULTIPLY_ADD'; a.inputs[1].default_value = .5; a.inputs[2].default_value = .5; t.links.new(g.outputs['Generated'], z.inputs[0]); t.links.new(z.outputs[2], a.inputs[0]); t.links.new(a.outputs[0], ramp.inputs[0]); t.links.new(ramp.outputs[0], t.nodes['Background'].inputs[0])
    light('AREA', (-3, -4, 5), (0, 0, 0), 420, (1, .97, .92), 2.4); light('AREA', (4, -2.5, .5), (0, 0, 0), 120, (.75, .9, 1), 1.2); light('AREA', (0, 3, 4), (0, 0, 0), 260, (1, 1, 1), 3); light('AREA', (0, -3, -4), (0, 0, 0), 70, (1, .75, .5), 2)
    gold = principled('cap', (1., .66, .24), .22, 1.)
    for name, color, rough in (('red', (.62, .012, .016), .10), ('green', (.008, .165, .085), .10), ('gold', (.98, .56, .14), .16), ('dark', (.012, .030, .028), .10)):
        for o in list(S.objects):
            if o.type in ('MESH', 'CAMERA'): bpy.data.objects.remove(o)
        ball = principled(name, color, rough, .55 if name != 'gold' else 1., Coat_Weight=1., Coat_Roughness=.03); bpy.ops.mesh.primitive_uv_sphere_add(segments=96, ring_count=64, radius=1); o = bpy.context.object; o.data.materials.append(ball); bpy.ops.object.shade_smooth()
        bpy.ops.mesh.primitive_cylinder_add(vertices=48, radius=.235, depth=.24, location=(0, 0, 1.06)); o = bpy.context.object; o.data.materials.append(gold); bpy.ops.object.shade_smooth_by_angle()
        bpy.ops.mesh.primitive_torus_add(major_radius=.10, minor_radius=.024, location=(0, 0, 1.25), rotation=(math.pi / 2, 0, 0)); bpy.context.object.data.materials.append(gold)
        camera((0, -10, 0), (0, 0, 0), 50, WIDE, WIDE, 2.8); shoot('ball-' + name, True)

elif WHAT == 'hat':
    S.world.node_tree.nodes['Background'].inputs[0].default_value = (.05, .06, .07, 1)
    light('AREA', (-4, -6, 7), (0, 0, 1), 620, (1, .96, .9), 3); light('AREA', (5, 2, 5), (0, 0, 1), 420, (.7, .88, 1), 2); light('AREA', (0, -6, -1), (0, 0, 1), 90, (1, .8, .6), 3)
    cloth = principled('cloth', (.36, .004, .008), .82, Sheen_Weight=.18, Sheen_Roughness=.4); n = cloth.node_tree.nodes.new('ShaderNodeTexNoise'); n.inputs['Scale'].default_value = 90; bump = cloth.node_tree.nodes.new('ShaderNodeBump'); bump.inputs['Strength'].default_value = .16; cloth.node_tree.links.new(n.outputs[0], bump.inputs['Height']); cloth.node_tree.links.new(bump.outputs[0], cloth.node_tree.nodes['Principled BSDF'].inputs['Normal'])
    # Round a line that rises, leans over and hangs down on the right
    line = [Vector(p) for p in ((0, 0, .1), (.02, 0, .75), (.16, 0, 1.45), (.52, 0, 2.02), (1.08, 0, 2.20), (1.62, 0, 1.92), (1.94, 0, 1.40), (2.05, 0, .92))]; wide = (1.22, 1.13, .95, .72, .50, .33, .20, .12); rows, seg = 64, 72; V = []
    def at(t, k):
        i = min(len(k) - 2, int(t)); f = t - i; a, b, c, d = k[max(0, i - 1)], k[i], k[i + 1], k[min(len(k) - 1, i + 2)]; return .5 * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f * f + (3 * b - a - 3 * c + d) * f ** 3)
    for j in range(rows + 1):
        t = j / rows * 7; p = at(t, line); d = (at(min(7, t + .02), line) - at(max(0, t - .02), line)).normalized(); side = Vector((d.z, 0, -d.x)); w = at(t, wide)
        for i in range(seg):
            a = i / seg * math.tau; fold = 1 + .05 * math.sin(3 * a + t * 2.1) * min(1, t) + .035 * math.sin(7 * a - t * 3.) * min(1, t * .7) + .06 * noise.noise(Vector((math.cos(a) * 1.4, math.sin(a) * 1.4, t * 1.1))); V.append(p + (side * math.cos(a) + Vector((0, 1, 0)) * math.sin(a) * .9) * w * fold)
    F = [(j * seg + i, j * seg + (i + 1) % seg, (j + 1) * seg + (i + 1) % seg, (j + 1) * seg + i) for j in range(rows) for i in range(seg)]; link(bpy.data.objects.new('hat', mesh('hat', V, F, [cloth])))
    white = principled('fur', (.90, .88, .85), .9, Subsurface_Weight=.25, Subsurface_Radius=(.1, .1, .1)); hair = principled('hair', (.96, .94, .92), .75)
    def fur(o, count, length):
        o.data.materials.append(white); o.data.materials.append(hair); bpy.context.view_layer.objects.active = o; bpy.ops.object.shade_smooth(); m = o.modifiers.new('fur', 'PARTICLE_SYSTEM'); s = m.particle_system.settings
        s.type = 'HAIR'; s.count = count; s.hair_length = length; s.brownian_factor = .035; s.child_type = 'INTERPOLATED'; s.rendered_child_count = 14; s.roughness_2 = .05; s.roughness_endpoint = .06; s.clump_factor = .35; s.material = 2; s.root_radius = .5; s.tip_radius = .15; s.radius_scale = .012
    bpy.ops.mesh.primitive_torus_add(major_radius=1.20, minor_radius=.25, major_segments=96, minor_segments=24, location=(0, 0, .12)); o = bpy.context.object; o.scale = (1, .9, 1.05); fur(o, 2600, .11)
    bpy.ops.mesh.primitive_uv_sphere_add(radius=.30, location=(2.07, 0, .72)); fur(bpy.context.object, 1000, .12)
    camera((0, -10, 1.7), (.45, 0, 1.12), 50, WIDE, WIDE * 3 // 4, 4.4); shoot('hat', True)
