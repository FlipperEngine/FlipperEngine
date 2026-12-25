"""Writes the doll for the client: export.py <folder for doll.bin>. Places are turned the way the game holds a player: y down from the neck line, front at -z."""
import sys, os, struct; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np, bpy
from head import m, PIVOT, PARENT
from bake import shadow

m.done(); ao = shadow(m, m.q[~np.isin(m.part, [i for i, n in enumerate(m.names) if n == 'blink'])])
# The lids are as light as the face they lie on
named = np.zeros(len(m.p), int); named[m.q.reshape(-1)] = np.repeat(m.part, 4); lids, face = (np.flatnonzero(named == m.names.index(k)) for k in ('blink', 'face'))
face = face[np.isin(face, m.q)]; ao[lids] = [ao[face[np.argsort(((m.p[face] - m.p[i]) ** 2).sum(1))[:3]]].mean() for i in lids]
used, back = np.unique(m.q, return_inverse=True); q = back.reshape(m.q.shape)
turn = lambda v: v * [1, -1, -1]; p, n = turn(m.p[used]) + [0, 24, 0], turn(m.n[used]); piv = turn(PIVOT) + [0, 24, 0]
name = np.array(m.names)[m.part]; cx = m.p[m.q][:, :, 0].mean(1); arm = np.isin(name, ['sleeve', 'arm', 'hand'])
flags = m.two * 1 + np.isin(name, ['shoe', 'sole', 'heel', 'shoestrap']) * 2 + (name == 'buckle') * 4 + (name == 'blink') * 8 + (arm & (cx < 0)) * 16 + (arm & (cx > 0)) * 32
# Which way the four corners run compared with the light side of the sheet
g = np.cross(p[q[:, 2]] - p[q[:, 0]], p[q[:, 3]] - p[q[:, 1]]); flags = flags + ((g * n[q].mean(1)).sum(1) < 0) * 64
w = np.round(m.weight[used] * 255).astype(int); w[:, 0] += 255 - w.sum(1); b = np.where(w > 0, m.bone[used], 0); c = np.clip(np.round(m.c[used] * ao[used][:, None] * 235), 0, 255).astype(np.uint8)
# Open shapes whose inner side shows here and there; the client leaves away the far side of everything else that has one side
inner = np.isin(name, ['shoe', 'sole', 'heel', 'shoestrap', 'buckle', 'scalp', 'tie', 'bodice', 'waist', 'under', 'sock']); flags = flags + inner * 128
# Neighbours in the list share corners, so the client can reuse what it just worked out
out = struct.pack('<4sHHI', b'DOLL', len(piv), len(p), len(q)) + piv.astype('<f4').tobytes() + PARENT.astype('<i1').tobytes()
out += np.round(p * 1024).astype('<i2').tobytes() + np.round(n * 127).astype('i1').tobytes() + np.round(m.uv[used] * 65535).astype('<u2').tobytes() + c.tobytes() + b.astype('u1').tobytes() + w.astype('u1').tobytes() + q.astype('<u2').tobytes() + flags.astype('u1').tobytes()
open(sys.argv[1] + '/doll.bin', 'wb').write(out); print(len(p), 'places', len(q), 'faces', len(out) // 1024, 'KB', np.abs(p).max(), 'bones each', (w > 0).sum(1).mean())
