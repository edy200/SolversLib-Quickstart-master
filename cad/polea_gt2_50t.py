"""Polea GT2 (paso 2 mm) de 50 dientes para banda de 6 mm, eje hex REV de 5 mm.
Las dos bridas son iguales (simetrica): chaflan a 45 grados hacia la banda + borde plano.
Se imprime SIN soportes con cualquier brida sobre la cama (el chaflan de la brida de arriba se imprime solo).
Agujeros dibujados a medida nominal (OrcaSlicer suma 0.1 mm de compensacion).
    python3 polea_gt2_50t.py   (requiere: pip install manifold3d numpy)
"""
import math, struct, sys
import numpy as np
from manifold3d import Manifold, CrossSection, JoinType

TEETH = int(sys.argv[1]) if len(sys.argv) > 1 else 50; PITCH = 2.0   # python3 polea_gt2_50t.py 20  -> polea de 20 dientes
PLD = 0.254                       # distancia de la linea de paso a la punta de los dientes (GT2)
TOOTH_DEPTH = 0.764               # hondo del diente de la polea
TOOTH_W = 1.494                   # ancho del hueco en el diametro exterior
TOOTH_R = 0.555                   # radio del fondo del hueco
TIP_ROUND = 0.15 if TEETH >= 30 else 0.1                  # redondeo de las puntas
BELT_W = 6.0; BELT_CLEAR = 1.0    # zona dentada = banda + holgura
FLANGE_T = 0.8; FLANGE_OVER = 1.0 # brida: borde plano y cuanto sobresale del diametro exterior
HEX_AF = float(sys.argv[4]) if len(sys.argv) > 4 else 5.0; HEX_CHAMFER = 0.4   # 4o argumento: hex entre caras (ej. 5.15)
WINDOWS = int(sys.argv[2]) if len(sys.argv) > 2 else 0   # ventanas de aligerado (0 = maciza): python3 polea_gt2_50t.py 77 6
HUB_D = float(sys.argv[3]) if len(sys.argv) > 3 else 14.0; RIM_T = 2.5; SPOKE_W = 4.0; WIN_ROUND = 1.5
import os
REVHUB = os.environ.get("POLEA_REVHUB") == "1"   # POLEA_REVHUB=1: cavidad para REV High Strength Hex Hub (REV-41-1147) volteado + 2 M3
POCKET_D = 9.3; POCKET_DEPTH = 8.3; STEP_D = 12.2; STEP_DEPTH = 1.1; BOLT_R = 8.0; SCREW_D = 3.4
LABEL = True; LABEL_H = 3.0; LABEL_DEPTH = 0.4   # numero de dientes grabado en la cara de arriba  # maza central, aro bajo los dientes, rayos, redondeo de ventanas
SEG = 200

PD = TEETH * PITCH / math.pi      # diametro de paso
OD = PD - 2 * PLD                 # diametro exterior de los dientes
R = OD / 2
RF = R + FLANGE_OVER              # radio de las bridas
R_ROOT = R - TOOTH_DEPTH
H_TEETH = BELT_W + BELT_CLEAR
H_CONE = RF - R                   # chaflan a 45 grados de cada brida
Z1 = FLANGE_T + H_CONE                     # empieza la zona dentada
Z2 = Z1 + H_TEETH                 # termina la zona dentada
H = Z2 + H_CONE + FLANGE_T        # alto total


def cyl(h, r, r2=None, seg=SEG):
    return Manifold.cylinder(h, r, r if r2 is None else r2, circular_segments=seg)


def groove(phi):
    """hueco de un diente: circulo de fondo + flancos rectos tangentes hasta el ancho TOOTH_W en el OD"""
    cy = -TOOTH_DEPTH + TOOTH_R
    pts = [(TOOTH_R * math.cos(t), cy + TOOTH_R * math.sin(t)) for t in np.linspace(math.pi, 2 * math.pi, 24)]
    pts += [(TOOTH_W / 2 + 0.6, 0.8), (-TOOTH_W / 2 - 0.6, 0.8)]
    hw = TOOTH_W / 2
    pts += [(hw, 0.0), (-hw, 0.0)]
    cs = CrossSection.hull_points(pts)
    # local: x tangencial, y radial (0 = OD). Lo paso a global en el angulo phi
    c, s = math.cos(phi), math.sin(phi)
    poly = cs.to_polygons()[0][::-1]   # el cambio de ejes refleja: invierto el orden para que quede antihorario
    return CrossSection([[((R + y) * c - x * s, (R + y) * s + x * c) for x, y in poly]])


prof = CrossSection.circle(R, SEG)
for i in range(TEETH):
    prof = prof - groove(2 * math.pi * i / TEETH)
prof = prof.offset(-TIP_ROUND, JoinType.Round).offset(TIP_ROUND, JoinType.Round)

body = Manifold.extrude(prof, H_TEETH + 0.02).translate((0, 0, Z1 - 0.01))
body += cyl(FLANGE_T, RF)                                              # brida abajo: borde plano
body += cyl(H_CONE, RF, r2=R).translate((0, 0, FLANGE_T))              #   y chaflan 45 hacia la banda
body += cyl(H_CONE, R, r2=RF).translate((0, 0, Z2))                    # brida arriba: chaflan 45
body += cyl(FLANGE_T, RF).translate((0, 0, Z2 + H_CONE))               #   y borde plano
# ventanas de aligerado pasadas (verticales: se imprimen sin soportes)
R_WIN = R_ROOT - RIM_T
if WINDOWS > 0 and R_WIN - HUB_D / 2 > 2 * WIN_ROUND + 0.5:
    win = CrossSection.circle(R_WIN, SEG) - CrossSection.circle(HUB_D / 2, SEG)
    for k in range(WINDOWS):
        a = 360.0 * k / WINDOWS
        win = win - CrossSection.square((R_WIN + 2, SPOKE_W)).translate((0, -SPOKE_W / 2)).rotate(a)
    win = win.offset(-WIN_ROUND, JoinType.Round).offset(WIN_ROUND, JoinType.Round)
    body -= Manifold.extrude(win, H + 2).translate((0, 0, -1))
# numero de dientes grabado en la cara de arriba (sobre el aro si hay ventanas, si no entre el hex y la orilla)
if LABEL:
    from matplotlib.textpath import TextPath
    from matplotlib.font_manager import FontProperties
    from manifold3d import FillRule
    hcx = HEX_AF / math.sqrt(3) + HEX_CHAMFER
    r_in = R_WIN if (WINDOWS > 0 and R_WIN - HUB_D / 2 > 2 * WIN_ROUND + 0.5) else hcx
    th = min(LABEL_H, (0.6 if r_in > hcx else 0.5) * (RF - r_in))
    tp = TextPath((0, 0), f"{TEETH}T", size=10, prop=FontProperties(family="DejaVu Sans", weight="bold"))
    polys = [np.asarray(q) for q in tp.to_polygons()]
    allp = np.vstack(polys); x0, y0 = allp.min(0); x1, y1 = allp.max(0)
    k = th / (y1 - y0); rc = (r_in + RF) / 2
    if not REVHUB:
        polys = [[((x - (x0 + x1) / 2) * k, (y - (y0 + y1) / 2) * k + rc) for x, y in q] for q in polys]
        txt = CrossSection(polys, FillRule.EvenOdd)
        body -= Manifold.extrude(txt, LABEL_DEPTH + 0.5).translate((0, 0, H - LABEL_DEPTH))
    else:
        # con REV hub la cara de arriba la tapa el hub: el numero va ABAJO, de lado (lejos de los tornillos)
        # y en espejo para que se lea viendo la polea por abajo
        polys = [[((x - (x0 + x1) / 2) * k, (y - (y0 + y1) / 2) * k) for x, y in q] for q in polys]
        polys = [[(rc + yy, xx) for xx, yy in q] for q in polys]          # gira 90 grados y lo pone en (rc, 0)
        polys = [[(x, -y) for x, y in q][::-1] for q in polys]            # espejo (y orden antihorario)
        txt = CrossSection(polys, FillRule.EvenOdd)
        body -= Manifold.extrude(txt, LABEL_DEPTH + 0.5).translate((0, 0, -0.5))
if REVHUB:
    body -= cyl(POCKET_DEPTH + 1, POCKET_D / 2).translate((0, 0, H - POCKET_DEPTH))
    body -= cyl(STEP_DEPTH + 1, STEP_D / 2).translate((0, 0, H - STEP_DEPTH))
    for sy in (-1, 1):
        body -= cyl(H + 2, SCREW_D / 2, seg=40).translate((0, sy * BOLT_R, -1))
# hex del eje con chaflan en las dos bocas
band = Manifold.cube((HEX_AF, HEX_AF * 4, H + 2)).translate((-HEX_AF / 2, -HEX_AF * 2, -1))
body -= band ^ band.rotate((0, 0, 60)) ^ band.rotate((0, 0, 120))
hc = HEX_AF / math.sqrt(3) + HEX_CHAMFER
body -= cyl(hc + 0.01, hc + 0.01, r2=0.0).translate((0, 0, -0.01))
body -= cyl(hc + 0.01, 0.0, r2=hc + 0.01).translate((0, 0, H - hc))

if __name__ == "__main__":
    mesh = body.to_mesh()
    v = np.asarray(mesh.vert_properties)[:, :3]
    f = np.asarray(mesh.tri_verts)
    out = __file__.replace("polea_gt2_50t.py", f"polea_gt2_{TEETH}t{'_revhub' if REVHUB else ''}.stl")
    with open(out, "wb") as fh:
        fh.write(f"polea GT2 {TEETH}T banda 6mm hex 5mm".encode().ljust(80, b" "))
        fh.write(struct.pack("<I", len(f)))
        for tri in f:
            p = v[tri]
            n = np.cross(p[1] - p[0], p[2] - p[0]); l = np.linalg.norm(n)
            n = n / l if l else n
            fh.write(struct.pack("<12fH", *n, *p[0], *p[1], *p[2], 0))
    print(f"{out}: {len(f)} tri, volumen {body.volume():.0f} mm^3, genus {body.genus()}, comps {len(body.decompose())}")
    print(f"paso {PD:.3f}  OD dientes {OD:.3f}  raiz {2*R_ROOT:.3f}  bridas {2*RF:.2f}  alto {H:.2f}  zona dentada {H_TEETH}")
    print("bbox", v.min(0).round(2), v.max(0).round(2))
