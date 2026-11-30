
// v4 LOBULADO: 12 lobulos redondeados alineados con los 12 rayos del molde. Al girar, la silicona trabaja a
// compresion contra los lobulos (lo mejor para un elastomero) y el empuje va directo a cada rayo de la llanta.
// Sin esquinas filosas (no inicia desgarres), sin huecos internos (no fugas ni burbujas).
// Brida abajo + techo en cono 45 grados arriba (saca el aire, imprime sin soportes) + ranura en V a media altura.
// Hex 5 mm abajo con chaflan, cavidad para REV hub volteado arriba, 2 M3 pasados con avellanado para rondana.
annotation { "Feature Type Name" : "Acople llanta intake v4 lobulado (REV hub)" }
export const acopleLobulado = defineFeature(function(context is Context, id is Id, definition is map)
    precondition
    {
        annotation { "Name" : "Diametro exterior" }
        isLength(definition.od, { (millimeter) : [15, 24, 300] } as LengthBoundSpec);
        annotation { "Name" : "Ancho" }
        isLength(definition.width, { (millimeter) : [6, 12.7, 300] } as LengthBoundSpec);
        annotation { "Name" : "Numero de lobulos" }
        isInteger(definition.nLobes, { (unitless) : [3, 12, 48] } as IntegerBoundSpec);
        annotation { "Name" : "Fase de lobulos (grados)" }
        isReal(definition.lobePhase, { (unitless) : [-180, 1.75, 180] } as RealBoundSpec);
        annotation { "Name" : "Radio de los valles" }
        isLength(definition.cutR, { (millimeter) : [0.5, 2.2, 50] } as LengthBoundSpec);
        annotation { "Name" : "Distancia al centro de los valles" }
        isLength(definition.cutD, { (millimeter) : [1, 12.6, 300] } as LengthBoundSpec);
        annotation { "Name" : "Redondeo de aristas de lobulos" }
        isLength(definition.roundR, { (millimeter) : [0, 0.5, 10] } as LengthBoundSpec);
        annotation { "Name" : "Grosor brida abajo" }
        isLength(definition.flangeT, { (millimeter) : [0.4, 1.2, 50] } as LengthBoundSpec);
        annotation { "Name" : "Altura del techo en cono" }
        isLength(definition.coneH, { (millimeter) : [0, 1.6, 50] } as LengthBoundSpec);
        annotation { "Name" : "Grosor brida arriba" }
        isLength(definition.topT, { (millimeter) : [0.4, 1.2, 50] } as LengthBoundSpec);
        annotation { "Name" : "Fondo de ranura en V (radio)" }
        isLength(definition.grooveTo, { (millimeter) : [1, 10.6, 300] } as LengthBoundSpec);
        annotation { "Name" : "Ancho de ranura en V" }
        isLength(definition.grooveW, { (millimeter) : [0, 2.4, 50] } as LengthBoundSpec);
        annotation { "Name" : "Hex del eje entre caras" }
        isLength(definition.hexAF, { (millimeter) : [1, 5, 50] } as LengthBoundSpec);
        annotation { "Name" : "Chaflan del hex" }
        isLength(definition.hexChamfer, { (millimeter) : [0, 0.4, 5] } as LengthBoundSpec);
        annotation { "Name" : "Radio circulo de tornillos" }
        isLength(definition.boltR, { (millimeter) : [1, 8, 100] } as LengthBoundSpec);
        annotation { "Name" : "Diametro paso M3" }
        isLength(definition.screwD, { (millimeter) : [0.5, 3.4, 20] } as LengthBoundSpec);
        annotation { "Name" : "Diametro avellanado rondana" }
        isLength(definition.cboreD, { (millimeter) : [0, 6.4, 30] } as LengthBoundSpec);
        annotation { "Name" : "Profundidad avellanado rondana" }
        isLength(definition.cboreH, { (millimeter) : [0, 0.5, 10] } as LengthBoundSpec);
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
        const rootR = definition.cutD - definition.cutR;

        // Prisma lobulado: cilindro menos 12 valles circulares, aristas verticales redondeadas
        fCylinder(context, base + "prism", { "bottomCenter" : vector(0, 0, 0) * mm, "topCenter" : vector(0, 0, 1) * W, "radius" : R });
        for (var i = 0; i < definition.nLobes; i += 1)
        {
            const a = (definition.lobePhase * degree) + (180 * degree / definition.nLobes) + i * (360 * degree / definition.nLobes);
            fCylinder(context, base + "vc" + ("c" ~ i), { "bottomCenter" : vector(definition.cutD * cos(a), definition.cutD * sin(a), -1 * mm), "topCenter" : vector(definition.cutD * cos(a), definition.cutD * sin(a), W + 1 * mm), "radius" : definition.cutR });
        }
        opBoolean(context, base + "valleys", { "tools" : qCreatedBy(base + "vc", EntityType.BODY), "targets" : qCreatedBy(base + "prism", EntityType.BODY), "operationType" : BooleanOperationType.SUBTRACTION });
        if (definition.roundR > 0.01 * mm)
            opFillet(context, base + "round", { "entities" : qParallelEdges(qOwnedByBody(qCreatedBy(base + "prism", EntityType.BODY), EntityType.EDGE), vector(0, 0, 1)), "radius" : definition.roundR });

        // Brida abajo, techo en cono, brida arriba
        fCylinder(context, base + "fl1", { "bottomCenter" : vector(0, 0, 0) * mm, "topCenter" : vector(0, 0, 1) * definition.flangeT, "radius" : R });
        if (definition.coneH > 0.01 * mm)
            fCone(context, base + "cone", { "bottomCenter" : vector(0, 0, 1) * (W - definition.topT - definition.coneH), "topCenter" : vector(0, 0, 1) * (W - definition.topT), "bottomRadius" : rootR, "topRadius" : R });
        fCylinder(context, base + "fl2", { "bottomCenter" : vector(0, 0, 1) * (W - definition.topT), "topCenter" : vector(0, 0, 1) * W, "radius" : R });
        opBoolean(context, base + "union", { "tools" : qCreatedBy(base, EntityType.BODY), "operationType" : BooleanOperationType.UNION });

        // Ranura en V a media altura de la zona lobulada
        if (definition.grooveW > 0.01 * mm)
        {
            const zc = (definition.flangeT + (W - definition.topT - definition.coneH)) / 2;
            const g = definition.grooveW / 2;
            const gp = cut + "grv";
            fCylinder(context, gp + "ring", { "bottomCenter" : vector(0, 0, 1) * (zc - g), "topCenter" : vector(0, 0, 1) * (zc + g), "radius" : R + 2 * mm });
            fCone(context, gp + "ca", { "bottomCenter" : vector(0, 0, 1) * (zc - g - 0.01 * mm), "topCenter" : vector(0, 0, 1) * zc, "bottomRadius" : R + 2.01 * mm, "topRadius" : definition.grooveTo });
            fCone(context, gp + "cb", { "bottomCenter" : vector(0, 0, 1) * zc, "topCenter" : vector(0, 0, 1) * (zc + g + 0.01 * mm), "bottomRadius" : definition.grooveTo, "topRadius" : R + 2.01 * mm });
            opBoolean(context, gp + "sub", { "tools" : qUnion([qCreatedBy(gp + "ca", EntityType.BODY), qCreatedBy(gp + "cb", EntityType.BODY)]), "targets" : qCreatedBy(gp + "ring", EntityType.BODY), "operationType" : BooleanOperationType.SUBTRACTION });
        }

        // Hex del eje (caras normales a X, igual que el hub REV y el poste del molde) + chaflan abajo
        const h = definition.hexAF;
        for (var j = 0; j < 3; j += 1)
        {
            const hb = cut + "hex" + ("b" ~ j);
            fCuboid(context, hb, { "corner1" : vector(-h / 2, -h * 2, -1 * mm), "corner2" : vector(h / 2, h * 2, W + 1 * mm) });
            if (j > 0)
                opTransform(context, cut + "hex" + ("r" ~ j), { "bodies" : qCreatedBy(hb, EntityType.BODY), "transform" : rotationAround(zAxis, j * 60 * degree) });
        }
        opBoolean(context, cut + "hex" + "i", { "tools" : qCreatedBy(cut + "hex", EntityType.BODY), "operationType" : BooleanOperationType.INTERSECTION });
        if (definition.hexChamfer > 0.01 * mm)
        {
            const hc = h / sqrt(3) + definition.hexChamfer;
            fCone(context, cut + "hexc", { "bottomCenter" : vector(0, 0, -0.01) * mm, "topCenter" : vector(0, 0, 1) * hc, "bottomRadius" : hc + 0.01 * mm, "topRadius" : 0.01 * mm });
        }

        // Cavidad del REV hub volteado
        if (definition.pocketDepth > 0.01 * mm)
            fCylinder(context, cut + "pocket", { "bottomCenter" : vector(0, 0, 1) * (W - definition.pocketDepth), "topCenter" : vector(0, 0, 1) * (W + 1 * mm), "radius" : definition.pocketD / 2 });
        if (definition.stepDepth > 0.01 * mm)
            fCylinder(context, cut + "step", { "bottomCenter" : vector(0, 0, 1) * (W - definition.stepDepth), "topCenter" : vector(0, 0, 1) * (W + 1 * mm), "radius" : definition.stepD / 2 });

        // Tornillos M3 pasados (90 y 270 grados) + avellanado para rondana abajo
        const br = definition.boltR;
        for (var s = 0; s < 2; s += 1)
        {
            const y = (s == 0) ? br : -br;
            fCylinder(context, cut + ("scr" ~ s), { "bottomCenter" : vector(0 * mm, y, -1 * mm), "topCenter" : vector(0 * mm, y, W + 1 * mm), "radius" : definition.screwD / 2 });
            if (definition.cboreH > 0.01 * mm)
                fCylinder(context, cut + ("cb" ~ s), { "bottomCenter" : vector(0 * mm, y, -0.01 * mm), "topCenter" : vector(0 * mm, y, definition.cboreH), "radius" : definition.cboreD / 2 });
        }

        opBoolean(context, id + "sub", {
                    "tools" : qCreatedBy(cut, EntityType.BODY),
                    "targets" : qCreatedBy(base, EntityType.BODY),
                    "operationType" : BooleanOperationType.SUBTRACTION });
    });
