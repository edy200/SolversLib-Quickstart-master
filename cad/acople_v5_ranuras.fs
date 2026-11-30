
// v5 RANURAS PROFUNDAS: 6 ranuras radiales de 5.2 mm (lados radiales) donde la silicona queda como 6 llaves
// gruesas que trabajan a compresion pura y no pueden "brincar" el plastico; 4 muescas chicas en los lobulos anchos.
// Misma idea que la "89mm compliant wheel" publica (mismo tipo de molde). Ranuras a 0, 180 y +-slotSpread de ellas
// para dejar lugar junto a los tornillos M3 (90 y 270). Brida abajo con chaflan + brida arriba encierran las llaves;
// techo de ranuras en cono a 30 grados (el aire sale hacia afuera, cada capa se imprime como puente corto).
// Ranura en V a 45. Sin huecos internos. Hex 5 mm abajo con chaflan, cavidad del REV hub volteado arriba,
// 2 M3 pasados con hueco HEXAGONAL abajo (5.5 entre caras) para tuerca M3 o cabeza hexagonal M3 al ras.
annotation { "Feature Type Name" : "Acople llanta intake v5 ranuras (REV hub)" }
export const acopleRanuras = defineFeature(function(context is Context, id is Id, definition is map)
    precondition
    {
        annotation { "Name" : "Diametro exterior" }
        isLength(definition.od, { (millimeter) : [15, 24, 300] } as LengthBoundSpec);
        annotation { "Name" : "Ancho" }
        isLength(definition.width, { (millimeter) : [6, 12.7, 300] } as LengthBoundSpec);
        annotation { "Name" : "Separacion de ranuras laterales (grados)" }
        isReal(definition.slotSpread, { (unitless) : [10, 45, 80] } as RealBoundSpec);
        annotation { "Name" : "Ancho angular de ranura (grados)" }
        isReal(definition.slotAng, { (unitless) : [2, 18, 60] } as RealBoundSpec);
        annotation { "Name" : "Radio del fondo de ranura" }
        isLength(definition.slotRoot, { (millimeter) : [1, 6.8, 300] } as LengthBoundSpec);
        annotation { "Name" : "Muescas: grados desde los tornillos" }
        isReal(definition.notchOff, { (unitless) : [0, 20, 80] } as RealBoundSpec);
        annotation { "Name" : "Radio de muescas chicas" }
        isLength(definition.notchR, { (millimeter) : [0, 1.2, 20] } as LengthBoundSpec);
        annotation { "Name" : "Distancia al centro de muescas" }
        isLength(definition.notchD, { (millimeter) : [1, 12, 300] } as LengthBoundSpec);
        annotation { "Name" : "Redondeo de aristas verticales" }
        isLength(definition.roundR, { (millimeter) : [0, 0.5, 10] } as LengthBoundSpec);
        annotation { "Name" : "Grosor brida abajo" }
        isLength(definition.flangeT, { (millimeter) : [0.4, 1.2, 50] } as LengthBoundSpec);
        annotation { "Name" : "Chaflan de brida abajo" }
        isLength(definition.flangeCh, { (millimeter) : [0, 0.4, 10] } as LengthBoundSpec);
        annotation { "Name" : "Grosor brida arriba" }
        isLength(definition.topT, { (millimeter) : [0.4, 1.2, 50] } as LengthBoundSpec);
        annotation { "Name" : "Angulo del techo de ranuras (grados)" }
        isReal(definition.ceilAng, { (unitless) : [5, 30, 80] } as RealBoundSpec);
        annotation { "Name" : "Fondo de ranura en V 45 (radio)" }
        isLength(definition.grooveTo, { (millimeter) : [1, 10.8, 300] } as LengthBoundSpec);
        annotation { "Name" : "Hex del eje entre caras" }
        isLength(definition.hexAF, { (millimeter) : [1, 5, 50] } as LengthBoundSpec);
        annotation { "Name" : "Chaflan del hex" }
        isLength(definition.hexChamfer, { (millimeter) : [0, 0.4, 5] } as LengthBoundSpec);
        annotation { "Name" : "Radio circulo de tornillos" }
        isLength(definition.boltR, { (millimeter) : [1, 8, 100] } as LengthBoundSpec);
        annotation { "Name" : "Diametro paso M3" }
        isLength(definition.screwD, { (millimeter) : [0.5, 3.4, 20] } as LengthBoundSpec);
        annotation { "Name" : "Hueco hex abajo entre caras (tuerca o cabeza M3)" }
        isLength(definition.nutAF, { (millimeter) : [0, 5.5, 30] } as LengthBoundSpec);
        annotation { "Name" : "Profundidad hueco hex abajo" }
        isLength(definition.nutDepth, { (millimeter) : [0, 2.5, 10] } as LengthBoundSpec);
        annotation { "Name" : "Diametro cavidad saliente del hub" }
        isLength(definition.pocketD, { (millimeter) : [0, 9.3, 100] } as LengthBoundSpec);
        annotation { "Name" : "Profundidad cavidad saliente" }
        isLength(definition.pocketDepth, { (millimeter) : [0, 8.3, 100] } as LengthBoundSpec);
        annotation { "Name" : "Diametro cavidad escalon" }
        isLength(definition.stepD, { (millimeter) : [0, 12.2, 100] } as LengthBoundSpec);
        annotation { "Name" : "Profundidad cavidad escalon" }
        isLength(definition.stepDepth, { (millimeter) : [0, 1.1, 100] } as LengthBoundSpec);
    }
    {
        const mm = millimeter;
        const W = definition.width;
        const R = definition.od / 2;
        const zAxis = line(vector(0, 0, 0) * mm, vector(0, 0, 1));
        const base = id + "base";
        const cut = id + "cut";
        const zOut = W - definition.topT;
        const t = tan(definition.ceilAng * degree);
        const big = R + 5 * mm;
        const sp = definition.slotSpread;
        const slotAngles = [0, sp, 180 - sp, 180, 180 + sp, 360 - sp];
        const no = definition.notchOff;
        const notchAngles = [90 - no, 90 + no, 270 - no, 270 + no];

        // Prisma: cilindro menos ranuras profundas (cunas de lados radiales) y muescas chicas, de lado a lado
        fCylinder(context, base + "prism", { "bottomCenter" : vector(0, 0, 0) * mm, "topCenter" : vector(0, 0, 1) * W, "radius" : R });
        const h = definition.slotAng / 2 * degree;
        for (var i = 0; i < size(slotAngles); i += 1)
        {
            const w = base + "sl" + ("w" ~ i);
            const phi = slotAngles[i] * degree;
            fCuboid(context, w + "b0", { "corner1" : vector(definition.slotRoot, -R - 3 * mm, -1 * mm), "corner2" : vector(R + 3 * mm, R + 3 * mm, W + 1 * mm) });
            fCuboid(context, w + "b1", { "corner1" : vector(-big, -big, -1 * mm), "corner2" : vector(big, 0 * mm, W + 1 * mm) });
            opTransform(context, w + "r1", { "bodies" : qCreatedBy(w + "b1", EntityType.BODY), "transform" : rotationAround(zAxis, h) });
            fCuboid(context, w + "b2", { "corner1" : vector(-big, 0 * mm, -1 * mm), "corner2" : vector(big, big, W + 1 * mm) });
            opTransform(context, w + "r2", { "bodies" : qCreatedBy(w + "b2", EntityType.BODY), "transform" : rotationAround(zAxis, -h) });
            opBoolean(context, w + "x", { "tools" : qCreatedBy(w, EntityType.BODY), "operationType" : BooleanOperationType.INTERSECTION });
            opTransform(context, w + "rot", { "bodies" : qCreatedBy(w, EntityType.BODY), "transform" : rotationAround(zAxis, phi) });
        }
        if (definition.notchR > 0.01 * mm)
        {
            for (var i = 0; i < size(notchAngles); i += 1)
            {
                const a = notchAngles[i] * degree;
                fCylinder(context, base + "nt" + ("c" ~ i), { "bottomCenter" : vector(definition.notchD * cos(a), definition.notchD * sin(a), -1 * mm), "topCenter" : vector(definition.notchD * cos(a), definition.notchD * sin(a), W + 1 * mm), "radius" : definition.notchR });
            }
        }
        opBoolean(context, base + "valleys", {
                    "tools" : qUnion([qCreatedBy(base + "sl", EntityType.BODY), qCreatedBy(base + "nt", EntityType.BODY)]),
                    "targets" : qCreatedBy(base + "prism", EntityType.BODY),
                    "operationType" : BooleanOperationType.SUBTRACTION });
        if (definition.roundR > 0.01 * mm)
            opFillet(context, base + "round", { "entities" : qParallelEdges(qOwnedByBody(qCreatedBy(base + "prism", EntityType.BODY), EntityType.EDGE), vector(0, 0, 1)), "radius" : definition.roundR });

        // Brida abajo (con chaflan arriba), techo en cono a ceilAng, brida arriba
        const fc = definition.flangeCh;
        fCylinder(context, base + "fl1", { "bottomCenter" : vector(0, 0, 0) * mm, "topCenter" : vector(0, 0, 1) * (definition.flangeT - fc), "radius" : R });
        if (fc > 0.01 * mm)
            fCone(context, base + "flc", { "bottomCenter" : vector(0, 0, 1) * (definition.flangeT - fc), "topCenter" : vector(0, 0, 1) * definition.flangeT, "bottomRadius" : R, "topRadius" : R - fc });
        const r0 = definition.slotRoot - 0.8 * mm;
        fCone(context, base + "cone", { "bottomCenter" : vector(0, 0, 1) * (zOut - (R - r0) * t), "topCenter" : vector(0, 0, 1) * zOut, "bottomRadius" : r0, "topRadius" : R });
        fCylinder(context, base + "fl2", { "bottomCenter" : vector(0, 0, 1) * zOut, "topCenter" : vector(0, 0, 1) * W, "radius" : R });
        opBoolean(context, base + "union", { "tools" : qCreatedBy(base, EntityType.BODY), "operationType" : BooleanOperationType.UNION });

        // Ranura en V a 45 grados a media altura (entre brida abajo y techo exterior)
        if (definition.grooveTo < R - 0.01 * mm)
        {
            const zc = (definition.flangeT + zOut) / 2;
            const g = R + 2 * mm - definition.grooveTo;
            const gp = cut + "grv";
            fCylinder(context, gp + "ring", { "bottomCenter" : vector(0, 0, 1) * (zc - g), "topCenter" : vector(0, 0, 1) * (zc + g), "radius" : R + 2 * mm });
            fCone(context, gp + "ca", { "bottomCenter" : vector(0, 0, 1) * (zc - g - 0.01 * mm), "topCenter" : vector(0, 0, 1) * zc, "bottomRadius" : R + 2.01 * mm, "topRadius" : definition.grooveTo });
            fCone(context, gp + "cb", { "bottomCenter" : vector(0, 0, 1) * zc, "topCenter" : vector(0, 0, 1) * (zc + g + 0.01 * mm), "bottomRadius" : definition.grooveTo, "topRadius" : R + 2.01 * mm });
            opBoolean(context, gp + "sub", { "tools" : qUnion([qCreatedBy(gp + "ca", EntityType.BODY), qCreatedBy(gp + "cb", EntityType.BODY)]), "targets" : qCreatedBy(gp + "ring", EntityType.BODY), "operationType" : BooleanOperationType.SUBTRACTION });
        }

        // Hex del eje (caras normales a X, igual que el hub REV y el poste del molde) + chaflan abajo
        const hx = definition.hexAF;
        for (var j = 0; j < 3; j += 1)
        {
            const hb = cut + "hex" + ("b" ~ j);
            fCuboid(context, hb, { "corner1" : vector(-hx / 2, -hx * 2, -1 * mm), "corner2" : vector(hx / 2, hx * 2, W + 1 * mm) });
            if (j > 0)
                opTransform(context, cut + "hex" + ("r" ~ j), { "bodies" : qCreatedBy(hb, EntityType.BODY), "transform" : rotationAround(zAxis, j * 60 * degree) });
        }
        opBoolean(context, cut + "hex" + "i", { "tools" : qCreatedBy(cut + "hex", EntityType.BODY), "operationType" : BooleanOperationType.INTERSECTION });
        if (definition.hexChamfer > 0.01 * mm)
        {
            const hc = hx / sqrt(3) + definition.hexChamfer;
            fCone(context, cut + "hexc", { "bottomCenter" : vector(0, 0, -0.01) * mm, "topCenter" : vector(0, 0, 1) * hc, "bottomRadius" : hc + 0.01 * mm, "topRadius" : 0.01 * mm });
        }

        // Cavidad del REV hub volteado
        if (definition.pocketDepth > 0.01 * mm)
            fCylinder(context, cut + "pocket", { "bottomCenter" : vector(0, 0, 1) * (W - definition.pocketDepth), "topCenter" : vector(0, 0, 1) * (W + 1 * mm), "radius" : definition.pocketD / 2 });
        if (definition.stepDepth > 0.01 * mm)
            fCylinder(context, cut + "step", { "bottomCenter" : vector(0, 0, 1) * (W - definition.stepDepth), "topCenter" : vector(0, 0, 1) * (W + 1 * mm), "radius" : definition.stepD / 2 });

        // Tornillos M3 pasados (90 y 270 grados) + hueco hexagonal abajo (una cara mira al borde exterior)
        const br = definition.boltR;
        const na = definition.nutAF;
        for (var s = 0; s < 2; s += 1)
        {
            const y = (s == 0) ? br : -br;
            fCylinder(context, cut + ("scr" ~ s), { "bottomCenter" : vector(0 * mm, y, -1 * mm), "topCenter" : vector(0 * mm, y, W + 1 * mm), "radius" : definition.screwD / 2 });
            if (na > 0.01 * mm && definition.nutDepth > 0.01 * mm)
            {
                const nt = cut + ("nut" ~ s);
                const nAxis = line(vector(0 * mm, y, 0 * mm), vector(0, 0, 1));
                for (var k = 0; k < 3; k += 1)
                {
                    fCuboid(context, nt + ("b" ~ k), { "corner1" : vector(-na * 2, y - na / 2, -1 * mm), "corner2" : vector(na * 2, y + na / 2, definition.nutDepth) });
                    if (k > 0)
                        opTransform(context, nt + ("r" ~ k), { "bodies" : qCreatedBy(nt + ("b" ~ k), EntityType.BODY), "transform" : rotationAround(nAxis, k * 60 * degree) });
                }
                opBoolean(context, nt + "i", { "tools" : qCreatedBy(nt, EntityType.BODY), "operationType" : BooleanOperationType.INTERSECTION });
            }
        }

        opBoolean(context, id + "sub", {
                    "tools" : qCreatedBy(cut, EntityType.BODY),
                    "targets" : qCreatedBy(base, EntityType.BODY),
                    "operationType" : BooleanOperationType.SUBTRACTION });
    });
