import sys; sys.path.insert(0, '.')
from head import m
import numpy as np
m.done(); print(len(m.p), 'places', len(m.q), 'faces'); 
for i, n in enumerate(m.names): pass
import collections; c = collections.Counter()
for k in m.part: c[m.names[k]] += 1
print(dict(c)); print(np.isnan(m.p).any(), m.p.min(0), m.p.max(0))
