"""Acople v4 LOBULADO para llanta de intake FTC 3.5" (silicona 30A colada en el molde de 12.7 mm).
Replica la operacion de Onshape "Acople llanta intake v4 lobulado (REV hub)".

Idea mecanica:
- 12 lobulos redondeados alineados con los 12 rayos del molde: al girar, la silicona trabaja a COMPRESION
  contra los lobulos (como mejor aguanta un elastomero) y el empuje va directo a cada rayo.
- Todo redondeado (sin esquinas filosas donde se inicie un desgarre en la silicona).
- Brida abajo + techo en cono a 45 grados arriba + ranura en V a media altura: la llanta no se sale de lado;
  el techo inclinado deja salir el aire (sin burbujas) y se imprime sin soportes.
- Sin huecos internos: no hay caminos de fuga ni aire atrapado.
- Hex 5 mm abajo con chaflan, cavidad del REV hub volteado arriba con chaflan, 2 tornillos M3 pasados
  con avellanado para rondana abajo.
Imprimir SIN soportes con la cavidad del hub hacia arriba.
    python3 acople_v4_lobulado.py   (requiere: pip install manifold3d numpy)
"""
import math, struct
import numpy as np
from manifold3d import Manifold, CrossSection, JoinType

OD = 24.0; W = 12.7; HEX_AF = 5.0; HEX_CHAMFER = 0.4
N_LOBES = 12; LOBE_PHASE = 1.75          # grados: lobulos alineados con las raices de los rayos del molde
CUT_R = 2.2; CUT_D = 12.6; ROUND = 0.5   # valles: circulos de radio CUT_R a CUT_D del centro; redondeo 0.5
FLANGE_T = 1.2; CONE_H = 1.6; TOP_T = 1.2
GROOVE_DEPTH_TO = 10.6; GROOVE_W = 2.4
BOLT_R = 8.0; SCREW_D = 3.4; CBORE_D = 6.4; CBORE_H = 0.5
POCKET_D = 9.3; POCKET_DEPTH = 8.3; STEP_D = 12.2; STEP_DEPTH = 1.1; POCKET_CHAMFER = 0.0
SEG = 120
R = OD / 2

def cyl(h, r, seg=SEG, r2=None):
    return Manifold.cylinder(h, r, r if r2 is None else r2, circular_segments=seg)

# Perfil lobulado: circulo R menos 12 valles circulares, con todas las esquinas redondeadas
prof = CrossSection.circle(R, SEG)
for i in range(N_LOBES):
    a = math.radians(LOBE_PHASE + 15 + 30 * i)
    prof = prof - CrossSection.circle(CUT_R, 48).translate((CUT_D * math.cos(a), CUT_D * math.sin(a)))
prof = prof.offset(-ROUND, JoinType.Round).offset(ROUND, JoinType.Round)   # redondea esquinas convexas
prof = prof.offset(ROUND, JoinType.Round).offset(-ROUND, JoinType.Round)   # y concavas
root_r = CUT_D - CUT_R
body = Manifold.extrude(prof, W)
body += cyl(FLANGE_T, R)                                                     # brida abajo
body += cyl(CONE_H, root_r, r2=R).translate((0, 0, W - TOP_T - CONE_H))      # techo en cono 45 grados
body += cyl(TOP_T, R).translate((0, 0, W - TOP_T))                           # brida arriba

cuts = []
# ranura en V a media altura de la zona lobulada
zc = (FLANGE_T + (W - TOP_T - CONE_H)) / 2
g = GROOVE_W / 2
vee = CrossSection([[(GROOVE_DEPTH_TO, zc), (R + 2, zc - g - 0.01), (R + 2, zc + g + 0.01)]])
cuts.append(Manifold.revolve(vee, SEG))
# hex con chaflan abajo
band = Manifold.cube((HEX_AF, HEX_AF * 4, W + 2)).translate((-HEX_AF / 2, -HEX_AF * 2, -1))
cuts.append(band ^ band.rotate((0, 0, 60)) ^ band.rotate((0, 0, 120)))
hc = HEX_AF / math.sqrt(3) + HEX_CHAMFER
cuts.append(cyl(hc + 0.01, hc + 0.01, r2=0.0).translate((0, 0, -0.01)))
# cavidad del hub (saliente + escalon) con chaflan arriba
cuts.append(cyl(POCKET_DEPTH + 1, POCKET_D / 2).translate((0, 0, W - POCKET_DEPTH)))
cuts.append(cyl(STEP_DEPTH + 1, STEP_D / 2).translate((0, 0, W - STEP_DEPTH)))
if POCKET_CHAMFER > 0:
    cuts.append(cyl(POCKET_CHAMFER + 0.01, STEP_D / 2, r2=STEP_D / 2 + POCKET_CHAMFER + 0.01).translate((0, 0, W - POCKET_CHAMFER)))
# tornillos M3 pasados + avellanado para rondana abajo
for s in (-1, 1):
    cuts.append(cyl(W + 2, SCREW_D / 2, 40).translate((0, s * BOLT_R, -1)))
    cuts.append(cyl(CBORE_H + 0.01, CBORE_D / 2, 48).translate((0, s * BOLT_R, -0.01)))
for c in cuts:
    body -= c

if __name__ == "__main__":
    mesh = body.to_mesh()
    v = np.asarray(mesh.vert_properties)[:, :3]
    f = np.asarray(mesh.tri_verts)
    out = __file__.replace(".py", ".stl")
    with open(out, "wb") as fh:
        fh.write(b"acople llanta intake v4 lobulado REV hub".ljust(80, b" "))
        fh.write(struct.pack("<I", len(f)))
        for tri in f:
            p = v[tri]
            n = np.cross(p[1] - p[0], p[2] - p[0]); l = np.linalg.norm(n)
            n = n / l if l else n
            fh.write(struct.pack("<12fH", *n, *p[0], *p[1], *p[2], 0))
    print(f"{out}: {len(f)} tri, volumen {body.volume():.0f} mm^3, genus {body.genus()}, comps {len(body.decompose())}")
    print("bbox", v.min(0).round(2), v.max(0).round(2), "raiz de valles r =", root_r)
