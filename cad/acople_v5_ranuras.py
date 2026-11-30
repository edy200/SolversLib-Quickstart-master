"""Acople v5 RANURAS PROFUNDAS para llanta de intake FTC 3.5" (silicona 30A colada en el molde de 12.7 mm).
Replica la operacion de Onshape "Acople llanta intake v5 ranuras (REV hub)".

Idea mecanica (basada en la "89mm compliant wheel" publica, mismo tipo de molde):
- 6 ranuras radiales PROFUNDAS (5.2 mm, hasta r = 6.8) con lados radiales: la silicona queda como 6 llaves
  gruesas que trabajan a compresion pura (fuerza tangencial, sin componente que la haga "trepar").
  Una llave profunda no puede brincar por encima del plastico aunque la silicona 30A sea blanda.
- Ranuras a 0, 45, 135, 180, 225 y 315 grados: las 4 de junto a los tornillos (90 y 270) se abren 45 grados
  para dejar lugar al hueco hexagonal de abajo sin que la silicona se meta en el.
- 4 muescas chicas en los lobulos anchos de los tornillos (70, 110, 250, 290) para mas agarre.
- Brida abajo (con chaflan para no hacer esquina viva en la silicona) + brida arriba:
  las llaves quedan encerradas, la llanta no se sale de lado, el REV hub asienta sobre plastico.
- Techo de ranuras y muescas en cono a 30 grados subiendo hacia afuera: el aire sale solo al colar y
  cada capa se imprime como puente corto entre las paredes de la ranura (sin soportes).
- Ranura en V a 45 grados a media altura (imprime limpio sin soportes).
- Sin huecos internos: la silicona no tiene camino al hex ni a la cavidad del hub.
- Hex 5 mm abajo con chaflan, cavidad del REV hub volteado arriba, 2 M3 pasados.
- Abajo, en cada tornillo, hueco HEXAGONAL de 5.5 mm entre caras x 2.5 de hondo: ahi queda al ras y sin girar
  una tuerca M3 (2.4 mm) o una cabeza hexagonal M3 (2 mm).
  Como los barrenos del REV hub tienen rosca: tornillo cabeza hexagonal M3 x 16 desde ARRIBA (sobre la brida del
  hub, se aprieta con llave de 5.5) y tuerca M3 encajada abajo.
Imprimir SIN soportes con la cavidad del hub hacia arriba.
    python3 acople_v5_ranuras.py   (requiere: pip install manifold3d numpy)
"""
import math, struct
import numpy as np
from manifold3d import Manifold, CrossSection, JoinType

OD = 24.0; W = 12.7; HEX_AF = 5.0; HEX_CHAMFER = 0.4
SLOT_SPREAD = 45.0                       # ranuras a 0, 180 y +-45 de ellas (lejos de los tornillos a 90 y 270)
SLOT_ANG = 18.0; SLOT_ROOT = 6.8         # ancho angular de la ranura (lados radiales) y radio del fondo
NOTCH_OFF = 20.0                         # muescas chicas a 90 +- 20 y 270 +- 20 grados
NOTCH_R = 1.2; NOTCH_D = 12.0            # muescas chicas: circulo radio 1.2 centrado en r = 12 (fondo r = 10.8)
ROUND = 0.5                              # redondeo de todas las aristas verticales
FLANGE_T = 1.2; FLANGE_CH = 0.4          # brida abajo y chaflan de su borde de arriba
TOP_T = 1.2; CEIL_ANG = 30.0             # brida arriba; techo de ranuras a 30 grados subiendo hacia afuera
GROOVE_TO = 10.8                         # ranura en V 45 grados: fondo en r = 10.8
BOLT_R = 8.0; SCREW_D = 3.4; NUT_AF = 5.5; NUT_DEPTH = 2.5   # hueco hex abajo (dibujado nominal; Orca suma 0.1)
POCKET_D = 9.3; POCKET_DEPTH = 8.3; STEP_D = 12.2; STEP_DEPTH = 1.1
SEG = 144
R = OD / 2
Z_OUT = W - TOP_T                        # techo de las ranuras en el diametro exterior
T = math.tan(math.radians(CEIL_ANG))

def cyl(h, r, seg=SEG, r2=None):
    return Manifold.cylinder(h, r, r if r2 is None else r2, circular_segments=seg)

def slot_poly(phi):
    """cuna de lados radiales de SLOT_ROOT a R+3, centrada en el angulo phi (grados)"""
    h = math.radians(SLOT_ANG / 2); p = math.radians(phi)
    ro = (R + 3) / math.cos(h)
    pts = [(SLOT_ROOT, -SLOT_ROOT * math.tan(h)), (ro * math.cos(h), -ro * math.sin(h)),
           (ro * math.cos(h), ro * math.sin(h)), (SLOT_ROOT, SLOT_ROOT * math.tan(h))]
    c, s = math.cos(p), math.sin(p)
    return CrossSection([[(x * c - y * s, x * s + y * c) for x, y in pts]])

# Perfil: circulo R menos 6 ranuras profundas y 6 muescas chicas, todas las esquinas redondeadas
SLOT_ANGLES = [0, SLOT_SPREAD, 180 - SLOT_SPREAD, 180, 180 + SLOT_SPREAD, 360 - SLOT_SPREAD]
NOTCH_ANGLES = [90 - NOTCH_OFF, 90 + NOTCH_OFF, 270 - NOTCH_OFF, 270 + NOTCH_OFF]
prof = CrossSection.circle(R, SEG)
for phi in SLOT_ANGLES:
    prof = prof - slot_poly(phi)
for d in NOTCH_ANGLES:
    a = math.radians(d)
    prof = prof - CrossSection.circle(NOTCH_R, 48).translate((NOTCH_D * math.cos(a), NOTCH_D * math.sin(a)))
prof = prof.offset(-ROUND, JoinType.Round).offset(ROUND, JoinType.Round)   # redondea esquinas convexas
prof = prof.offset(ROUND, JoinType.Round).offset(-ROUND, JoinType.Round)   # y concavas

body = Manifold.extrude(prof, W)
body += cyl(FLANGE_T - FLANGE_CH, R)                                           # brida abajo
body += cyl(FLANGE_CH, R, r2=R - FLANGE_CH).translate((0, 0, FLANGE_T - FLANGE_CH))   # chaflan de la brida
r0 = SLOT_ROOT - 0.8
body += cyl((R - r0) * T, r0, r2=R).translate((0, 0, Z_OUT - (R - r0) * T))    # techo en cono a 30 grados
body += cyl(TOP_T, R).translate((0, 0, Z_OUT))                                 # brida arriba

cuts = []
# ranura en V a 45 grados, a media altura entre la brida de abajo y el techo exterior
zc = (FLANGE_T + Z_OUT) / 2
e = R + 2 - GROOVE_TO
vee = CrossSection([[(GROOVE_TO, zc), (R + 2, zc - e), (R + 2, zc + e)]])
cuts.append(Manifold.revolve(vee, SEG))
# hex con chaflan abajo
band = Manifold.cube((HEX_AF, HEX_AF * 4, W + 2)).translate((-HEX_AF / 2, -HEX_AF * 2, -1))
cuts.append(band ^ band.rotate((0, 0, 60)) ^ band.rotate((0, 0, 120)))
hc = HEX_AF / math.sqrt(3) + HEX_CHAMFER
cuts.append(cyl(hc + 0.01, hc + 0.01, r2=0.0).translate((0, 0, -0.01)))
# cavidad del REV hub volteado (saliente + escalon)
cuts.append(cyl(POCKET_DEPTH + 1, POCKET_D / 2).translate((0, 0, W - POCKET_DEPTH)))
cuts.append(cyl(STEP_DEPTH + 1, STEP_D / 2).translate((0, 0, W - STEP_DEPTH)))
# tornillos M3 pasados + hueco hexagonal abajo (caras normales a Y: una cara mira al borde exterior)
nb = Manifold.cube((NUT_AF * 4, NUT_AF, NUT_DEPTH + 1)).translate((-NUT_AF * 2, -NUT_AF / 2, -1))
nut = nb ^ nb.rotate((0, 0, 60)) ^ nb.rotate((0, 0, 120))
for s in (-1, 1):
    cuts.append(cyl(W + 2, SCREW_D / 2, 40).translate((0, s * BOLT_R, -1)))
    cuts.append(nut.translate((0, s * BOLT_R, 0)))
for c in cuts:
    body -= c

if __name__ == "__main__":
    mesh = body.to_mesh()
    v = np.asarray(mesh.vert_properties)[:, :3]
    f = np.asarray(mesh.tri_verts)
    out = __file__.replace(".py", ".stl")
    with open(out, "wb") as fh:
        fh.write(b"acople llanta intake v5 ranuras REV hub".ljust(80, b" "))
        fh.write(struct.pack("<I", len(f)))
        for tri in f:
            p = v[tri]
            n = np.cross(p[1] - p[0], p[2] - p[0]); l = np.linalg.norm(n)
            n = n / l if l else n
            fh.write(struct.pack("<12fH", *n, *p[0], *p[1], *p[2], 0))
    print(f"{out}: {len(f)} tri, volumen {body.volume():.0f} mm^3, genus {body.genus()}, comps {len(body.decompose())}")
    print("bbox", v.min(0).round(2), v.max(0).round(2))
    print(f"techo de ranura: z = {Z_OUT - (R - SLOT_ROOT) * T:.2f} en el fondo (r {SLOT_ROOT}), z = {Z_OUT} en r {R}")
