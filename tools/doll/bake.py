"""How much open air every place sees: the soft shadows in folds, under the chin and between the locks."""
import numpy as np
from mathutils.bvhtree import BVHTree


def shadow(m, Q, rays=36, reach=4.2, seed=3):
    """Also turns every two-sided sheet so that its front is the side that lies open."""
    r = np.random.default_rng(seed); tree = BVHTree.FromPolygons(m.p.tolist(), Q.tolist()); d = r.normal(size=(rays, 3)); d /= np.linalg.norm(d, axis=1, keepdims=True); two = np.zeros(len(m.p), bool); two[m.q[m.two].reshape(-1)] = True

    def seen(which, side, dirs):
        ao = np.ones(len(m.p))
        for i in which:
            n = m.n[i] * side; o = m.p[i] + n * .06; e = dirs + n * 1.02; e /= np.linalg.norm(e, axis=1, keepdims=True); hit = 0.0
            for k in e.tolist():
                h = tree.ray_cast(o, k, reach)[3]
                if h is not None: hit += 1 - h / reach
            ao[i] = 1 - hit / len(dirs)
        return ao

    used = np.unique(Q); some = used[two[used]]; f, g = seen(some, 1, d[:12]), seen(some, -1, d[:12]); part = np.zeros(len(m.p), int); part[m.q.reshape(-1)] = np.repeat(m.part, 4)
    for k in np.unique(part[some]):
        v = some[part[some] == k]
        if m.loose[k] and g[v].mean() > f[v].mean(): m.n[part == k] *= -1
    ao = np.clip(seen(used, 1, d), 0, 1)
    for _ in range(2):  # evens out the noise along the surface
        near = np.zeros(len(ao)); cnt = np.zeros(len(ao))
        for a in range(4): np.add.at(near, Q[:, a], ao[Q[:, (a + 1) % 4]] + ao[Q[:, (a + 3) % 4]]); np.add.at(cnt, Q[:, a], 2)
        ao = np.where(cnt > 0, .5 * ao + .5 * near / np.maximum(cnt, 1), ao)
    return .56 + .44 * np.clip(ao * 1.3, 0, 1)
