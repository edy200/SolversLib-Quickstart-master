
// POLEA GT2 (paso 2 mm) con eje hex REV de 5 mm. Replica cad/polea_gt2_50t.py.
// Dos bridas iguales (chaflan 45 grados hacia la banda + borde plano): se imprime sin soportes con cualquier cara en la cama.
// Hex dibujado a medida nominal (OrcaSlicer suma 0.1 mm).
annotation { "Feature Type Name" : "Polea GT2 (eje hex REV)" }
export const poleaGT2 = defineFeature(function(context is Context, id is Id, definition is map)
    precondition
    {
        annotation { "Name" : "Numero de dientes" }
        isInteger(definition.teeth, { (unitless) : [10, 50, 200] } as IntegerBoundSpec);
        annotation { "Name" : "Paso" }
        isLength(definition.pitch, { (millimeter) : [1, 2, 20] } as LengthBoundSpec);
        annotation { "Name" : "Ancho de banda" }
        isLength(definition.beltW, { (millimeter) : [1, 6, 100] } as LengthBoundSpec);
        annotation { "Name" : "Holgura de banda (total)" }
        isLength(definition.beltClear, { (millimeter) : [0, 1, 10] } as LengthBoundSpec);
        annotation { "Name" : "Borde plano de brida" }
        isLength(definition.flangeT, { (millimeter) : [0.2, 0.8, 10] } as LengthBoundSpec);
        annotation { "Name" : "Brida sobre los dientes" }
        isLength(definition.flangeOver, { (millimeter) : [0.2, 1, 10] } as LengthBoundSpec);
        annotation { "Name" : "Hex del eje entre caras" }
        isLength(definition.hexAF, { (millimeter) : [1, 5, 50] } as LengthBoundSpec);
        annotation { "Name" : "Chaflan del hex" }
        isLength(definition.hexChamfer, { (millimeter) : [0, 0.4, 5] } as LengthBoundSpec);
        annotation { "Name" : "Linea de paso a punta (PLD)" }
        isLength(definition.pld, { (millimeter) : [0, 0.254, 2] } as LengthBoundSpec);
        annotation { "Name" : "Hondo del diente" }
        isLength(definition.toothDepth, { (millimeter) : [0.1, 0.764, 5] } as LengthBoundSpec);
        annotation { "Name" : "Ancho del hueco en el OD" }
        isLength(definition.toothW, { (millimeter) : [0.1, 1.494, 10] } as LengthBoundSpec);
        annotation { "Name" : "Radio del fondo del hueco" }
        isLength(definition.toothR, { (millimeter) : [0.1, 0.555, 5] } as LengthBoundSpec);
        annotation { "Name" : "Redondeo de puntas" }
        isLength(definition.tipRound, { (millimeter) : [0, 0.15, 2] } as LengthBoundSpec);
        annotation { "Name" : "Ventanas de aligerado (0 = maciza)" }
        isInteger(definition.windows, { (unitless) : [0, 0, 24] } as IntegerBoundSpec);
        annotation { "Name" : "Diametro de la maza" }
        isLength(definition.hubD, { (millimeter) : [6, 14, 200] } as LengthBoundSpec);
        annotation { "Name" : "Aro bajo los dientes" }
        isLength(definition.rimT, { (millimeter) : [0.8, 2.5, 50] } as LengthBoundSpec);
        annotation { "Name" : "Ancho de rayos" }
        isLength(definition.spokeW, { (millimeter) : [1, 4, 50] } as LengthBoundSpec);
        annotation { "Name" : "Redondeo de ventanas" }
        isLength(definition.winRound, { (millimeter) : [0, 1.5, 20] } as LengthBoundSpec);
        annotation { "Name" : "Grabar numero de dientes", "Default" : true }
        definition.showLabel is boolean;
        annotation { "Name" : "Hondo del grabado" }
        isLength(definition.labelDepth, { (millimeter) : [0.1, 0.4, 3] } as LengthBoundSpec);
        annotation { "Name" : "Cavidad para REV hub (hex hub volteado + 2 M3)", "Default" : false }
        definition.revHub is boolean;
        if (definition.revHub)
        {
            annotation { "Name" : "Diametro saliente del hub" }
            isLength(definition.pocketD, { (millimeter) : [1, 9.3, 100] } as LengthBoundSpec);
            annotation { "Name" : "Profundidad saliente del hub" }
            isLength(definition.pocketDepth, { (millimeter) : [0.5, 8.3, 100] } as LengthBoundSpec);
            annotation { "Name" : "Diametro escalon del hub" }
            isLength(definition.stepD, { (millimeter) : [0, 12.2, 100] } as LengthBoundSpec);
            annotation { "Name" : "Profundidad escalon del hub" }
            isLength(definition.stepDepth, { (millimeter) : [0, 1.1, 20] } as LengthBoundSpec);
            annotation { "Name" : "Radio de tornillos del hub" }
            isLength(definition.boltR, { (millimeter) : [1, 8, 100] } as LengthBoundSpec);
            annotation { "Name" : "Diametro paso M3" }
            isLength(definition.screwD, { (millimeter) : [0.5, 3.4, 20] } as LengthBoundSpec);
        }
    }
    {
        const mm = millimeter;
        const n = definition.teeth;
        const PD = n * definition.pitch / PI;
        const R = PD / 2 - definition.pld;
        const RF = R + definition.flangeOver;
        const hCone = definition.flangeOver;
        const z1 = definition.flangeT + hCone;
        const hT = definition.beltW + definition.beltClear;
        const z2 = z1 + hT;
        const H = z2 + hCone + definition.flangeT;
        const zAxis = line(vector(0, 0, 0) * mm, vector(0, 0, 1));
        const base = id + "base";
        const cut = id + "cut";

        // Zona dentada: cilindro menos los huecos de los dientes
        fCylinder(context, id + "teeth", { "bottomCenter" : vector(0, 0, 1) * (z1 - 0.01 * mm), "topCenter" : vector(0, 0, 1) * (z2 + 0.01 * mm), "radius" : R });

        // Hueco (coordenadas locales en mm: x tangencial, y radial con 0 en el OD)
        const r = definition.toothR / mm;
        const cy = -definition.toothDepth / mm + r;
        const qx = definition.toothW / mm / 2 + 0.6;
        const qy = 0.8;
        const d = sqrt(qx * qx + (qy - cy) * (qy - cy));
        const ang = atan2(qy - cy, qx) - acos(r / d);
        const tx = r * cos(ang);
        const ty = cy + r * sin(ang);
        const t = (0.15 - ty) / (qy - ty);
        const px = tx + t * (qx - tx);
        const py = 0.15;
        const Rm = R / mm;

        const sk = newSketchOnPlane(context, id + "sk", { "sketchPlane" : plane(vector(0, 0, 1) * (z1 - 0.01 * mm), vector(0, 0, 1), vector(1, 0, 0)) });
        for (var i = 0; i < n; i += 1)
        {
            const a = i * 360 / n * degree;
            const c = cos(a);
            const s = sin(a);
            const pts = [[-px, py], [px, py], [tx, ty], [0, cy - r], [-tx, ty]];
            var g = [];
            for (var p in pts)
                g = append(g, vector((Rm + p[1]) * c - p[0] * s, (Rm + p[1]) * s + p[0] * c) * mm);
            skLineSegment(sk, "top" ~ i, { "start" : g[0], "end" : g[1] });
            skLineSegment(sk, "fr" ~ i, { "start" : g[1], "end" : g[2] });
            skArc(sk, "arc" ~ i, { "start" : g[2], "mid" : g[3], "end" : g[4] });
            skLineSegment(sk, "fl" ~ i, { "start" : g[4], "end" : g[0] });
        }
        skSolve(sk);
        opExtrude(context, id + "gx", { "entities" : qSketchRegion(id + "sk", false), "direction" : vector(0, 0, 1), "endBound" : BoundingType.BLIND, "endDepth" : hT + 0.02 * mm });
        opBoolean(context, id + "grooves", { "tools" : qCreatedBy(id + "gx", EntityType.BODY), "targets" : qCreatedBy(id + "teeth", EntityType.BODY), "operationType" : BooleanOperationType.SUBTRACTION });
        opDeleteBodies(context, id + "delsk", { "entities" : qCreatedBy(id + "sk", EntityType.BODY) });
        if (definition.tipRound > 0.01 * mm)
        {
            // solo las aristas de las puntas (en el OD); las del fondo del hueco son tangentes
            var tips = [];
            for (var e in evaluateQuery(context, qParallelEdges(qOwnedByBody(qCreatedBy(id + "teeth", EntityType.BODY), EntityType.EDGE), vector(0, 0, 1))))
            {
                const ln = evLine(context, { "edge" : e });
                if (sqrt(ln.origin[0] * ln.origin[0] + ln.origin[1] * ln.origin[1]) > R - 0.05 * mm)
                    tips = append(tips, e);
            }
            opFillet(context, id + "tips", { "entities" : qUnion(tips), "radius" : definition.tipRound });
        }

        // Bridas iguales: borde plano + chaflan 45 hacia la banda
        fCylinder(context, base + "f1", { "bottomCenter" : vector(0, 0, 0) * mm, "topCenter" : vector(0, 0, 1) * definition.flangeT, "radius" : RF });
        fCone(context, base + "c1", { "bottomCenter" : vector(0, 0, 1) * definition.flangeT, "topCenter" : vector(0, 0, 1) * z1, "bottomRadius" : RF, "topRadius" : R });
        fCone(context, base + "c2", { "bottomCenter" : vector(0, 0, 1) * z2, "topCenter" : vector(0, 0, 1) * (z2 + hCone), "bottomRadius" : R, "topRadius" : RF });
        fCylinder(context, base + "f2", { "bottomCenter" : vector(0, 0, 1) * (z2 + hCone), "topCenter" : vector(0, 0, 1) * H, "radius" : RF });
        opBoolean(context, id + "union", { "tools" : qUnion([qCreatedBy(base, EntityType.BODY), qCreatedBy(id + "teeth", EntityType.BODY)]), "operationType" : BooleanOperationType.UNION });

        // Hex del eje con chaflan en las dos bocas
        const h = definition.hexAF;
        for (var j = 0; j < 3; j += 1)
        {
            const hb = cut + "hex" + ("b" ~ j);
            fCuboid(context, hb, { "corner1" : vector(-h / 2, -h * 2, -1 * mm), "corner2" : vector(h / 2, h * 2, H + 1 * mm) });
            if (j > 0)
                opTransform(context, cut + "hex" + ("r" ~ j), { "bodies" : qCreatedBy(hb, EntityType.BODY), "transform" : rotationAround(zAxis, j * 60 * degree) });
        }
        opBoolean(context, cut + "hex" + "i", { "tools" : qCreatedBy(cut + "hex", EntityType.BODY), "operationType" : BooleanOperationType.INTERSECTION });
        if (definition.hexChamfer > 0.01 * mm)
        {
            const hc = h / sqrt(3) + definition.hexChamfer;
            fCone(context, cut + "ch1", { "bottomCenter" : vector(0, 0, -0.01) * mm, "topCenter" : vector(0, 0, 1) * hc, "bottomRadius" : hc + 0.01 * mm, "topRadius" : 0.01 * mm });
            fCone(context, cut + "ch2", { "bottomCenter" : vector(0, 0, 1) * (H - hc), "topCenter" : vector(0, 0, 1) * (H + 0.01 * mm), "bottomRadius" : 0.01 * mm, "topRadius" : hc + 0.01 * mm });
        }
        // Ventanas de aligerado pasadas (verticales: se imprimen sin soportes)
        const rWin = R - definition.toothDepth - definition.rimT;
        if (definition.windows > 0 && rWin - definition.hubD / 2 > 2 * definition.winRound + 0.5 * mm)
        {
            const wb = cut + "win";
            fCylinder(context, wb + "ring", { "bottomCenter" : vector(0, 0, -1) * mm, "topCenter" : vector(0, 0, 1) * (H + 1 * mm), "radius" : rWin });
            fCylinder(context, wb + "hub", { "bottomCenter" : vector(0, 0, -2) * mm, "topCenter" : vector(0, 0, 1) * (H + 2 * mm), "radius" : definition.hubD / 2 });
            const sw = definition.spokeW;
            for (var k = 0; k < definition.windows; k += 1)
            {
                const sb = wb + "sp" + ("s" ~ k);
                fCuboid(context, sb, { "corner1" : vector(0 * mm, -sw / 2, -2 * mm), "corner2" : vector(rWin + 2 * mm, sw / 2, H + 2 * mm) });
                if (k > 0)
                    opTransform(context, wb + "sp" + ("r" ~ k), { "bodies" : qCreatedBy(sb, EntityType.BODY), "transform" : rotationAround(zAxis, k * 360 / definition.windows * degree) });
            }
            opBoolean(context, wb + "cutsp", { "tools" : qUnion([qCreatedBy(wb + "hub", EntityType.BODY), qCreatedBy(wb + "sp", EntityType.BODY)]), "targets" : qCreatedBy(wb + "ring", EntityType.BODY), "operationType" : BooleanOperationType.SUBTRACTION });
            if (definition.winRound > 0.01 * mm)
                opFillet(context, wb + "rnd", { "entities" : qParallelEdges(qOwnedByBody(qCreatedBy(wb, EntityType.BODY), EntityType.EDGE), vector(0, 0, 1)), "radius" : definition.winRound });
        }
        // Cavidad para REV High Strength Hex Hub volteado (saliente adentro, brida sobre la cara de arriba) + 2 M3 pasados
        if (definition.revHub)
        {
            fCylinder(context, cut + "hubp", { "bottomCenter" : vector(0, 0, 1) * (H - definition.pocketDepth), "topCenter" : vector(0, 0, 1) * (H + 1 * mm), "radius" : definition.pocketD / 2 });
            if (definition.stepDepth > 0.01 * mm)
                fCylinder(context, cut + "hubs", { "bottomCenter" : vector(0, 0, 1) * (H - definition.stepDepth), "topCenter" : vector(0, 0, 1) * (H + 1 * mm), "radius" : definition.stepD / 2 });
            for (var s = 0; s < 2; s += 1)
            {
                const yb = (s == 0) ? definition.boltR : -definition.boltR;
                fCylinder(context, cut + ("scr" ~ s), { "bottomCenter" : vector(0 * mm, yb, -1 * mm), "topCenter" : vector(0 * mm, yb, H + 1 * mm), "radius" : definition.screwD / 2 });
            }
        }
        // Numero de dientes grabado en la cara de arriba (sobre el aro si hay ventanas, si no entre el hex y la orilla)
        if (definition.showLabel)
        {
            const hcx = definition.hexAF / sqrt(3) + definition.hexChamfer;
            const hasWin = definition.windows > 0 && rWin - definition.hubD / 2 > 2 * definition.winRound + 0.5 * mm;
            const rIn = hasWin ? rWin : hcx;
            const th = min(3 * mm, (hasWin ? 0.6 : 0.5) * (RF - rIn));
            const rc = (rIn + RF) / 2;
            const zt = H - definition.labelDepth;
            const tpl = definition.revHub ? plane(vector(0, 0, -0.01) * mm, vector(0, 0, -1), vector(0, 1, 0)) : plane(vector(0, 0, 1) * zt, vector(0, 0, 1), vector(1, 0, 0));
            const lbl = definition.teeth ~ "T";
            // 1) texto de prueba para medirlo
            const s1 = newSketchOnPlane(context, cut + "ts1", { "sketchPlane" : tpl });
            skText(s1, "t", { "text" : lbl, "fontName" : "OpenSans-Bold.ttf", "firstCorner" : vector(0, 0) * mm, "secondCorner" : vector(30, 10) * mm });
            skSolve(s1);
            const b1 = evBox3d(context, { "topology" : qSketchRegion(cut + "ts1", true), "tight" : true });
            opDeleteBodies(context, cut + "dts1", { "entities" : qCreatedBy(cut + "ts1", EntityType.BODY) });
            // coordenadas del boceto: arriba u = x, v = y; abajo u = y, v = x del mundo
            const iu = definition.revHub ? 1 : 0;
            const iv = definition.revHub ? 0 : 1;
            const sc = th / (b1.maxCorner[iv] - b1.minCorner[iv]);
            const cx = (b1.minCorner[iu] + b1.maxCorner[iu]) / 2;
            const cy = (b1.minCorner[iv] + b1.maxCorner[iv]) / 2;
            // 2) texto escalado y centrado en (0, rc)
            const p0 = vector(-sc * cx, rc - sc * cy);
            const s2 = newSketchOnPlane(context, cut + "ts2", { "sketchPlane" : tpl });
            skText(s2, "t", { "text" : lbl, "fontName" : "OpenSans-Bold.ttf", "firstCorner" : p0, "secondCorner" : p0 + vector(30, 10) * mm * sc });
            skSolve(s2);
            opExtrude(context, cut + "txt", { "entities" : qSketchRegion(cut + "ts2", true), "direction" : vector(0, 0, 1), "endBound" : BoundingType.BLIND, "endDepth" : definition.labelDepth + (definition.revHub ? 0.01 * mm : 0.5 * mm) });
            opDeleteBodies(context, cut + "dts2", { "entities" : qCreatedBy(cut + "ts2", EntityType.BODY) });
        }
        opBoolean(context, id + "sub", { "tools" : qCreatedBy(cut, EntityType.BODY), "targets" : qSubtraction(qCreatedBy(id, EntityType.BODY), qCreatedBy(cut, EntityType.BODY)), "operationType" : BooleanOperationType.SUBTRACTION });
    });
