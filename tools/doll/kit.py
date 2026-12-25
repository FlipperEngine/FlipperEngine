"""Shapes for the doll: every part is a sheet of four-sided faces with its own place on the texture and its own bones."""
import numpy as np
from scipy.interpolate import PchipInterpolator, CubicSpline

TAU = 2 * np.pi


def curve(table):
    k = sorted(table.items()); return PchipInterpolator([a for a, _ in k], [b for _, b in k], extrapolate=True)


def smooth(a, b, x): t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)


def unit(v): return v / np.maximum(np.linalg.norm(v, axis=-1, keepdims=True), 1e-9)


def spline(points, n):
    """n places along a smooth line through the points, evenly spaced."""
    p = np.asarray(points, float); d = np.r_[0, np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1) ** .5 + 1e-6)]
    c = CubicSpline(d, p, bc_type='natural'); f = c(np.linspace(0, d[-1], 400)); s = np.r_[0, np.cumsum(np.linalg.norm(np.diff(f, axis=0), axis=1))]
    t = np.linspace(0, s[-1], n); return np.stack([np.interp(t, s, f[:, k]) for k in range(p.shape[1])], 1)


class Model:
    def __init__(self): self.p, self.n, self.uv, self.c, self.bone, self.weight, self.q, self.part, self.two, self.count, self.names = [], [], [], [], [], [], [], [], [], 0, []

    def sheet(self, name, P, region, uv, bones, closed=False, flip=False, both=False, tint=(1, 1, 1), keep=None, normals=None, around=None):
        """P: rows x columns x 3. uv: the same grid in 0..1 of the region. bones: a function from places to [(bone, weight), ...]."""
        P = np.asarray(P, float); R, C = P.shape[:2]
        if normals is None:
            if closed: du = np.roll(P[:, :-1], -1, 1) - np.roll(P[:, :-1], 1, 1); du = np.concatenate([du, du[:, :1]], 1)
            else: du = np.gradient(P, axis=1)
            dv = np.gradient(P, axis=0); N = np.cross(du, dv); L = np.linalg.norm(N, axis=-1)
            for r, s in ((0, 1), (R - 1, R - 2)):
                if L[r].max() < 1e-6 or np.linalg.norm(P[r] - P[r][:1], axis=-1).max() < 1e-6: N[r] = unit(N[s].mean(0))
            N = unit(N)
        else: N = unit(np.asarray(normals, float))
        if flip and normals is None: N = -N
        if around is not None:
            c = np.asarray(around, float); flip = float((unit(np.cross(P[1:, :-1] - P[:-1, :-1], P[:-1, 1:] - P[:-1, :-1])) * (P[:-1, :-1] - c)).sum()) > 0
            if normals is None and float((N * (P - c)).sum()) < 0: N = -N
        U = np.stack([np.broadcast_to(np.asarray(k, float), (R, C)) for k in uv], -1).astype(float); x0, y0, x1, y1 = region
        U = np.stack([x0 + (x1 - x0) * U[..., 0], y0 + (y1 - y0) * U[..., 1]], -1)
        idx = np.arange(R * C).reshape(R, C); a, b, c, d = idx[:-1, :-1], idx[:-1, 1:], idx[1:, 1:], idx[1:, :-1]
        Q = np.stack([a, b, c, d] if not flip else [a, d, c, b], -1).reshape(-1, 4)
        if keep is not None: Q = Q[np.asarray(keep).reshape(-1)]
        self._add(name, P.reshape(-1, 3), N.reshape(-1, 3), U.reshape(-1, 2), Q, bones, tint); self.two.append(np.full(len(self.q[-1]), both)); self.loose = getattr(self, 'loose', []) + [both and around is None]

    def _add(self, name, P, N, U, Q, bones, tint):
        used = np.unique(Q); m = -np.ones(len(P), int); m[used] = np.arange(len(used)); P, N, U, Q = P[used], N[used], U[used], m[Q]
        lots = bones(P); W = np.stack([np.broadcast_to(w, len(P)) for _, w in lots], 1).astype(float); B = np.stack([np.broadcast_to(b, len(P)) for b, _ in lots], 1).astype(int)
        o = np.argsort(-W, 1)[:, :4]; W = np.take_along_axis(W, o, 1); B = np.take_along_axis(B, o, 1)
        if W.shape[1] < 4: k = 4 - W.shape[1]; W = np.pad(W, ((0, 0), (0, k))); B = np.pad(B, ((0, 0), (0, k)))
        W /= W.sum(1, keepdims=True); tint = np.asarray(tint, float); tint = tint(P) if callable(tint) else np.broadcast_to(tint, (len(P), 3))
        self.p.append(P); self.n.append(N); self.uv.append(U); self.c.append(tint); self.bone.append(B); self.weight.append(W); self.q.append(Q + self.count)
        self.part.append(np.full(len(Q), len(self.names))); self.names.append(name); self.count += len(P)

    def done(self):
        for k in ('p', 'n', 'uv', 'c', 'bone', 'weight', 'q', 'part', 'two'): setattr(self, k, np.concatenate(getattr(self, k)))
        a = self.p[self.q]; area = np.linalg.norm(np.cross(a[:, 2] - a[:, 0], a[:, 3] - a[:, 1]), axis=1); ok = area > 1e-7; self.q, self.part, self.two = self.q[ok], self.part[ok], self.two[ok]
        return self

    # Shapes ---------------------------------------------------------------------------------------------------------------------------------

    def tube(self, name, path, radius, region, bones, sides=8, up=(0, 0, 1), flat=1.0, uvs=(0, 1, 0, 1), **more):
        """A round (or, with flat below 1, squeezed) tube along a line."""
        path = np.asarray(path, float); r = np.broadcast_to(np.asarray(radius, float), len(path)); T = unit(np.gradient(path, axis=0)); up = np.broadcast_to(np.asarray(up, float), path.shape)
        S = unit(np.cross(T, up)); O = np.cross(S, T); a = np.linspace(0, TAU, sides + 1)
        P = path[:, None] + r[:, None, None] * (S[:, None] * np.cos(a)[None, :, None] + O[:, None] * flat * np.sin(a)[None, :, None])
        self.sheet(name, P, region, (uvs[0] + (uvs[1] - uvs[0]) * (a / TAU)[None], uvs[2] + (uvs[3] - uvs[2]) * np.linspace(0, 1, len(path))[:, None]), bones, closed=True, flip=True, **more)

    def ruffle(self, name, path, out, down, width, region, bones, waves, amp=.12, rows=3, closed=False, per=4, stand=0.0, phase=0.0, omega=.0, both=True, repeat=None, flip=False, **more):
        """A gathered strip: sewn on along the path, wavier towards its loose edge."""
        n = waves * per + 1; path = np.asarray(path, float); s = np.linspace(0, 1, n); k = np.linspace(0, 1, len(path))
        at = lambda A: np.stack([np.interp(s, k, np.broadcast_to(np.asarray(A, float), path.shape)[:, i]) for i in range(3)], 1)
        base, o, d = at(path), unit(at(out)), unit(at(down)); along = unit(np.gradient(base, axis=0)); w = np.interp(s, k, np.broadcast_to(np.asarray(width, float), len(path)))
        ph = TAU * waves * s + phase; P = []
        for r in range(rows + 1):
            t = r / rows; g = t ** 1.2
            P.append(base + d * (w * t)[:, None] + o * (stand * t + amp * g * np.sin(ph))[:, None] + along * (omega * g * np.sin(2 * ph))[:, None] + d * (.10 * w * g * np.cos(2 * ph))[:, None])
        self.sheet(name, np.array(P), region, ((s * (repeat or 1))[None] % 1.0001, np.linspace(0, 1, rows + 1)[:, None]), bones, both=both, flip=flip, **more)

    def ribbon(self, name, path, side, width, region, bones, uvs=(0, 1, 0, 1), **more):
        path = np.asarray(path, float); side = unit(np.broadcast_to(np.asarray(side, float), path.shape)); w = np.broadcast_to(np.asarray(width, float), len(path))[:, None] / 2
        P = np.stack([path - side * w, path + side * w], 1)
        self.sheet(name, P, region, (np.array([[uvs[0], uvs[1]]]), uvs[2] + (uvs[3] - uvs[2]) * np.linspace(0, 1, len(path))[:, None]), bones, both=True, **more)

    def ball(self, name, at, size, region, bones, rows=6, sides=8, turn=None, **more):
        v = np.linspace(0, np.pi, rows + 1)[:, None]; a = np.linspace(0, TAU, sides + 1)[None]
        P = np.stack(np.broadcast_arrays(np.sin(v) * np.cos(a), np.sin(v) * np.sin(a), np.cos(v)), -1) * np.asarray(size)
        if turn is not None: P = P @ np.asarray(turn).T
        self.sheet(name, P + np.asarray(at), region, (a / TAU, v / np.pi), bones, closed=True, flip=True, **more)

    def lock(self, name, points, width, thick, out, region, bones, segs=12, window=(0, .25), length=(0, 1), tip=.0, curl=0.0, slim=False, **more):
        """A strand of hair: a flat, curved body that runs out into a point."""
        path = spline(points, segs + 1); t = np.linspace(0, 1, segs + 1); T = unit(np.gradient(path, axis=0)); out = np.asarray(out, float)
        O = out(path) if False else (np.array([out] * len(path)) if out.ndim == 1 else np.stack([np.interp(t, np.linspace(0, 1, len(out)), out[:, i]) for i in range(3)], 1))
        S = unit(np.cross(T, O)); O = unit(np.cross(S, T)); shape = np.interp(t, *width) if isinstance(width, tuple) else width * np.clip(np.minimum(1, .45 + 2.4 * t) * np.clip(1 - t ** 2.6, 0, 1) ** .72, tip, 1)
        th = thick * shape / max(shape.max(), 1e-6)
        x = np.array([-1, -.45, .45, 1, 0, -1]) if not slim else np.array([-1, 0, 1, 0, -1]); y = np.array([0, 1, 1, 0, -.42, 0]) if not slim else np.array([0, 1, 0, -.4, 0])
        P = path[:, None] + S[:, None] * (x[None] * shape[:, None])[..., None] + O[:, None] * (y[None] * th[:, None])[..., None]
        N = S[:, None] * (x * np.where(np.abs(x) > .9, .9, .5))[None, :, None] + O[:, None] * np.where(np.abs(y) < 1e-6, .25, np.sign(y) * np.sqrt(np.clip(1 - (x * .6) ** 2, .1, 1)))[None, :, None]
        u = window[0] + (window[1] - window[0]) * (x + 1) / 2
        self.sheet(name, P, region, (u[None], length[0] + (length[1] - length[0]) * t[:, None]), bones, closed=True, flip=False, normals=N, **more)
