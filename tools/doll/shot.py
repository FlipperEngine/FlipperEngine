"""Pictures of the doll with the game's own way of lighting, so they show what she looks like there. shot.py <out> [front back side face ...]"""
import sys, os; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np, bpy, mathutils
from head import m
from kit import unit
D = sys.argv[1]; m.done()
hide = [i for i, n in enumerate(m.names) if n == 'blink']; keep = ~np.isin(m.part, hide); Q = m.q[keep]
from bake import shadow
ao = shadow(m, Q); np.save(D + '/ao.npy', ao)
bpy.ops.wm.read_factory_settings(use_empty=True); sc = bpy.context.scene; me = bpy.data.meshes.new('d'); V = np.stack([m.p[:, 0], -m.p[:, 2], m.p[:, 1]], 1); me.from_pydata(V.tolist(), [], Q.tolist())
uv = me.uv_layers.new(name='uv'); loops = Q.reshape(-1); view = {'front': (0, 0), 'three': (28, 6), 'back': (180, 4), 'side': (90, 0), 'face': (0, 0), 'face3': (32, 8), 'chest': (12, 6), 'shoes': (35, 18), 'backhead': (205, 12), 'low': (20, -12)}
L0, L1 = unit(np.array([.2, 1.0, .7])), unit(np.array([-.2, 1.0, -.7])); two = m.two[keep]
col = me.color_attributes.new(name='c', type='FLOAT_COLOR', domain='CORNER')
img = bpy.data.images.load(D + '/doll.png'); mt = bpy.data.materials.new('d'); mt.use_nodes = True; T = mt.node_tree; T.nodes.clear(); o = T.nodes.new('ShaderNodeOutputMaterial'); e = T.nodes.new('ShaderNodeEmission'); t = T.nodes.new('ShaderNodeTexImage'); t.image = img; a = T.nodes.new('ShaderNodeAttribute'); a.attribute_name = 'c'
x = T.nodes.new('ShaderNodeVectorMath'); x.operation = 'MULTIPLY'; g = T.nodes.new('ShaderNodeGamma'); g.inputs[1].default_value = 1 / 2.2; gg = T.nodes.new('ShaderNodeGamma'); gg.inputs[1].default_value = 2.2
T.links.new(t.outputs[0], g.inputs[0]); T.links.new(g.outputs[0], x.inputs[0]); T.links.new(a.outputs[1], x.inputs[1]); T.links.new(x.outputs[0], gg.inputs[0]); T.links.new(gg.outputs[0], e.inputs[0]); T.links.new(e.outputs[0], o.inputs[0]); me.materials.append(mt)
ob = bpy.data.objects.new('d', me); sc.collection.objects.link(ob); w = bpy.data.worlds.new('w'); sc.world = w; w.use_nodes = True; w.node_tree.nodes['Background'].inputs[0].default_value = (.30, .33, .38, 1)
cam = bpy.data.cameras.new('c'); co = bpy.data.objects.new('c', cam); sc.collection.objects.link(co); sc.camera = co; sc.render.engine = 'CYCLES'; sc.cycles.samples = 12; sc.cycles.use_denoising = False; sc.view_settings.view_transform = 'Standard'; sc.render.threads_mode = 'FIXED'; sc.render.threads = 4; sc.cycles.max_bounces = 0
gloss = np.isin(m.part, [i for i, n in enumerate(m.names) if n in ('shoe', 'sole', 'heel', 'shoestrap', 'buckle')])[keep]
from doll import GLOSS, METAL
metal = np.isin(m.part, [i for i, n in enumerate(m.names) if n == 'buckle'])[keep]
for v in sys.argv[2:]:
    yaw, pitch = np.radians(view[v]); aim, dist, size = ((0, 16, 0), 60, 34.5) if v in ('front', 'three', 'back', 'side', 'low') else {'face': ((0, 28.4, 0), 40, 8.6), 'face3': ((0, 28.2, 0), 40, 9), 'chest': ((0, 22, 0), 40, 9), 'shoes': ((0, 2.6, .3), 40, 7), 'backhead': ((0, 28, 0), 40, 11)}[v]
    d = np.array([np.sin(yaw) * np.cos(pitch), np.sin(pitch), np.cos(yaw) * np.cos(pitch)]); p = np.array(aim) + d * dist; r = unit(np.cross([0, 1., 0], d)); u = np.cross(d, r)
    U = m.uv[loops].copy(); nn = m.n[loops]; away = np.repeat(two & ((np.cross(m.p[Q[:, 2]] - m.p[Q[:, 0]], m.p[Q[:, 3]] - m.p[Q[:, 1]]) * d).sum(1) * (np.cross(m.p[Q[:, 2]] - m.p[Q[:, 0]], m.p[Q[:, 3]] - m.p[Q[:, 1]]) * m.n[Q].mean(1)).sum(1) < 0), 4); nl = unit(np.where(away[:, None], -nn, nn) + [0, .3, 0]); lit = np.minimum(1, .4 + .6 * (np.maximum(0, nl @ L0) + np.maximum(0, nl @ L1))) * np.where(away, .8, 1)
    col.data.foreach_set('color', np.concatenate([(m.c * ao[:, None])[loops] * lit[:, None], np.ones((len(loops), 1))], 1).reshape(-1).astype(np.float32)); sx, sy = nn @ r, nn @ u
    for mask, R in ((gloss & ~metal, GLOSS), (metal, METAL)): k = np.repeat(mask, 4); U[k] = np.stack([(R[0] + R[2]) / 2 + sx[k] * .47 * (R[2] - R[0]), (R[1] + R[3]) / 2 - sy[k] * .47 * (R[3] - R[1])], 1)
    U[:, 1] = 1 - U[:, 1]; uv.data.foreach_set('uv', U.reshape(-1).astype(np.float32)); me.update()
    co.location = (p[0], -p[2], p[1]); co.rotation_euler = mathutils.Vector((d[0], -d[2], d[1])).to_track_quat('Z', 'Y').to_euler(); cam.lens = 36 * dist / size; cam.sensor_width = 36; cam.sensor_fit = 'VERTICAL'; cam.sensor_height = 36; cam.clip_end = 500
    tall = size > 30; sc.render.resolution_x, sc.render.resolution_y = (460, 1000) if tall else (900, 900); sc.render.filepath = D + '/s-' + v + '.png'; bpy.ops.render.render(write_still=True)
