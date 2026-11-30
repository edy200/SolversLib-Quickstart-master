"""Acople v3 JAULA para llanta de intake FTC 3.5" (silicona 30A colada en el molde de 12.7 mm).
Replica la operacion de Onshape "Acople llanta intake v3 jaula (REV hub)".
- Anillo exterior con 32 ventanas en rombo (3 filas; la de arriba toca el techo para sacar el aire): la silicona entra, llena el hueco interior y queda remachada.
- Hex 5 mm abajo (caras normales a X, igual que el hub REV y el poste del molde).
- Cavidad arriba para el REV High Strength Hex Hub VOLTEADO + 2 tornillos M3 x 20 pasados con tuerca.
    python3 acople_llanta_intake.py   (requiere: pip install manifold3d numpy)
Imprimir SIN soportes con la cavidad del hub hacia arriba.
"""
import math, struct
import numpy as np
from manifold3d import Manifold

OD = 24.0; W = 12.7; HEX_AF = 5.0; CORE_D = 15.0; FLANGE_T = 1.6; CAGE_T = 1.8
RIB_D = 6.4; WIN_DIAG = 2.6; FLUTE_R = 0.6; VENT_D = 0.0; BOLT_R = 8.0; SCREW_D = 3.4
POCKET_D = 9.3; POCKET_DEPTH = 8.3; STEP_D = 12.3; STEP_DEPTH = 1.1; SEG = 96
R = OD / 2; rc = CORE_D / 2

def cyl(h, r, seg=SEG):
    return Manifold.cylinder(h, r, r, circular_segments=seg)

ring = cyl(W, R) - cyl(W + 2, R - CAGE_T).translate((0, 0, -1))
body = cyl(W, rc) + cyl(FLANGE_T, R) + cyl(FLANGE_T, R).translate((0, 0, W - FLANGE_T)) + ring
for i in range(4):
    a = math.radians(90 * i)
    body += cyl(W, RIB_D / 2, 48).translate((BOLT_R * math.cos(a), BOLT_R * math.sin(a), 0))

band = Manifold.cube((HEX_AF, HEX_AF * 4, W + 2)).translate((-HEX_AF / 2, -HEX_AF * 2, -1))
cuts = [band ^ band.rotate((0, 0, 60)) ^ band.rotate((0, 0, 120))]
cuts.append(cyl(POCKET_DEPTH + 1, POCKET_D / 2).translate((0, 0, W - POCKET_DEPTH)))
cuts.append(cyl(STEP_DEPTH + 1, STEP_D / 2).translate((0, 0, W - STEP_DEPTH)))
for s in (-1, 1):
    cuts.append(cyl(W + 2, SCREW_D / 2, 32).translate((0, s * BOLT_R, -1)))
sd = WIN_DIAG / math.sqrt(2)
z0, z1 = FLANGE_T, W - FLANGE_T
z_low = z0 + WIN_DIAG / 2 - 0.3
z_mid = (z0 + z1) / 2
z_high = z1 - WIN_DIAG / 2 + 0.3
for q in range(4):
    for k, ang in enumerate([27, 45, 63, 36, 54, 27, 45, 63]):
        zc = z_low if k < 3 else (z_mid if k < 5 else z_high)
        win = Manifold.cube((CAGE_T + 2, sd, sd)).translate((R - CAGE_T - 1, -sd / 2, -sd / 2))
        cuts.append(win.rotate((45, 0, 0)).translate((0, 0, zc)).rotate((0, 0, 90 * q + ang)))
for i in range(24):
    cuts.append(cyl(W + 2, FLUTE_R, 16).translate((R, 0, -1)).rotate((0, 0, 7.5 + 15 * i)))
rv = (rc + R - CAGE_T) / 2
if VENT_D > 0:  # solo por la brida de arriba, nunca abajo
    for i in range(4):
        cuts.append(cyl(FLANGE_T + 1.5, VENT_D / 2, 24).translate((rv, 0, W - FLANGE_T - 0.5)).rotate((0, 0, 45 + 90 * i)))
for c in cuts:
    body -= c

mesh = body.to_mesh()
v = np.asarray(mesh.vert_properties)[:, :3]
f = np.asarray(mesh.tri_verts)
out = __file__.replace(".py", ".stl")
with open(out, "wb") as fh:
    fh.write(b"acople llanta intake v3 jaula REV hub".ljust(80, b" "))
    fh.write(struct.pack("<I", len(f)))
    for tri in f:
        p = v[tri]
        n = np.cross(p[1] - p[0], p[2] - p[0]); l = np.linalg.norm(n)
        n = n / l if l else n
        fh.write(struct.pack("<12fH", *n, *p[0], *p[1], *p[2], 0))
print(f"{out}: {len(f)} tri, volumen {body.volume():.0f} mm^3, genus {body.genus()}, comps {len(body.decompose())}")
print("bbox", v.min(0).round(2), v.max(0).round(2))
