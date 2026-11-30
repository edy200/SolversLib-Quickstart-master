FeatureScript 3132;
import(path : "onshape/std/geometry.fs", version : "3132.0");

// Acople (hub) para llanta de intake FTC (3.5") con silicona 30A colada encima.
// Montaje REV High Strength Hex Hub (REV-41-1147) VOLTEADO: su saliente (Ø9 x 7 + escalon Ø12 x 1) entra en una
// cavidad de la cara superior y 2 tornillos M3 pasados (circulo de 16 mm) atraviesan acople + brida con tuerca.
// Agarre de silicona v2:
//  - 4 lobulos (llevan los barrenos del hub) y 4 dientes, todos con cabeza en T (cola de milano):
//    la silicona queda atrapada debajo de las cabezas -> no gira ni se despega.
//  - 2 ranuras circunferenciales: anillos de silicona que impiden que se salga de lado.
//  - Tunel transversal en cada diente: puente de silicona entre bolsillos vecinos.
//  - Ventilas en las bridas para que escape el aire al colar.
//  - Muescas en el borde de las bridas.

annotation { "Feature Type Name" : "Acople llanta intake v2 (REV hub)" }
export const acopleLlantaV2 = defineFeature(function(context is Context, id is Id, definition is map)
    precondition
    {
        annotation { "Name" : "Diametro exterior del acople" }
        isLength(definition.od, { (millimeter) : [15, 25, 300] } as LengthBoundSpec);
        annotation { "Name" : "Ancho (a lo largo del eje)" }
        isLength(definition.width, { (millimeter) : [8, 12.7, 300] } as LengthBoundSpec);
        annotation { "Name" : "Agujero central (paso del eje)" }
        isLength(definition.boreD, { (millimeter) : [1, 5.9, 50] } as LengthBoundSpec);
        annotation { "Name" : "Hex del eje entre caras (0 = sin hex)" }
        isLength(definition.hexAF, { (millimeter) : [0, 5, 50] } as LengthBoundSpec);
        annotation { "Name" : "Diametro del nucleo" }
        isLength(definition.coreD, { (millimeter) : [2, 15, 300] } as LengthBoundSpec);
        annotation { "Name" : "Grosor de bridas" }
        isLength(definition.flangeT, { (millimeter) : [0.5, 2, 50] } as LengthBoundSpec);
        annotation { "Name" : "Ancho tallo lobulo" }
        isLength(definition.lobeW, { (millimeter) : [1, 6.2, 50] } as LengthBoundSpec);
        annotation { "Name" : "Ancho cabeza lobulo" }
        isLength(definition.lobeHeadW, { (millimeter) : [1, 8.4, 50] } as LengthBoundSpec);
        annotation { "Name" : "Radio inicio cabeza lobulo" }
        isLength(definition.lobeHeadR, { (millimeter) : [1, 10.5, 100] } as LengthBoundSpec);
        annotation { "Name" : "Ancho tallo diente" }
        isLength(definition.toothW, { (millimeter) : [0.5, 2.4, 50] } as LengthBoundSpec);
        annotation { "Name" : "Ancho cabeza diente" }
        isLength(definition.toothHeadW, { (millimeter) : [0.5, 5, 50] } as LengthBoundSpec);
        annotation { "Name" : "Radio inicio cabeza diente" }
        isLength(definition.toothHeadR, { (millimeter) : [1, 10.2, 100] } as LengthBoundSpec);
        annotation { "Name" : "Diametro tunel en dientes" }
        isLength(definition.tunnelD, { (millimeter) : [0.5, 2, 20] } as LengthBoundSpec);
        annotation { "Name" : "Profundidad ranuras en V" }
        isLength(definition.grooveDepth, { (millimeter) : [0, 1, 20] } as LengthBoundSpec);
        annotation { "Name" : "Ancho ranuras en V" }
        isLength(definition.grooveW, { (millimeter) : [0.2, 2, 20] } as LengthBoundSpec);
        annotation { "Name" : "Diametro ventilas en bridas" }
        isLength(definition.ventD, { (millimeter) : [0, 1.6, 20] } as LengthBoundSpec);
        annotation { "Name" : "Radio de muescas del borde" }
        isLength(definition.notchR, { (millimeter) : [0.1, 0.7, 20] } as LengthBoundSpec);
        annotation { "Name" : "Radio del circulo de barrenos del hub" }
        isLength(definition.boltR, { (millimeter) : [1, 8, 100] } as LengthBoundSpec);
        annotation { "Name" : "Diametro barreno de pines" }
        isLength(definition.pinD, { (millimeter) : [0.5, 3, 20] } as LengthBoundSpec);
        annotation { "Name" : "Profundidad barreno de pines" }
        isLength(definition.pinDepth, { (millimeter) : [0, 0, 100] } as LengthBoundSpec);
        annotation { "Name" : "Diametro cavidad saliente del hub" }
        isLength(definition.pocketD, { (millimeter) : [0, 9.3, 100] } as LengthBoundSpec);
        annotation { "Name" : "Profundidad cavidad saliente" }
        isLength(definition.pocketDepth, { (millimeter) : [0, 8.3, 100] } as LengthBoundSpec);
        annotation { "Name" : "Diametro cavidad escalon del hub" }
        isLength(definition.stepD, { (millimeter) : [0, 12.3, 100] } as LengthBoundSpec);
        annotation { "Name" : "Profundidad cavidad escalon" }
        isLength(definition.stepDepth, { (millimeter) : [0, 1.1, 100] } as LengthBoundSpec);
        annotation { "Name" : "Diametro paso de tornillo M3" }
        isLength(definition.screwD, { (millimeter) : [0.5, 3.4, 20] } as LengthBoundSpec);
    }
    {
        const mm = millimeter;
        const W = definition.width;
        const R = definition.od / 2;
        const rc = definition.coreD / 2;
        const zAxis = line(vector(0, 0, 0) * mm, vector(0, 0, 1));
        const base = id + "base";
        const cut = id + "cut";

        // Nucleo + bridas
        fCylinder(context, base + "core", { "bottomCenter" : vector(0, 0, 0) * mm, "topCenter" : vector(0, 0, 1) * W, "radius" : rc });
        fCylinder(context, base + "fl1", { "bottomCenter" : vector(0, 0, 0) * mm, "topCenter" : vector(0, 0, 1) * definition.flangeT, "radius" : R });
        fCylinder(context, base + "fl2", { "bottomCenter" : vector(0, 0, 1) * (W - definition.flangeT), "topCenter" : vector(0, 0, 1) * W, "radius" : R });

        // 8 radios en T: pares = lobulos (0/90/180/270), impares = dientes (45/135/...)
        for (var i = 0; i < 8; i += 1)
        {
            const isLobe = i % 2 == 0;
            const sw = isLobe ? definition.lobeW : definition.toothW;
            const hw = isLobe ? definition.lobeHeadW : definition.toothHeadW;
            const hr = isLobe ? definition.lobeHeadR : definition.toothHeadR;
            const xOut = sqrt(R * R - (hw / 2) * (hw / 2));
            const sid = base + ("s" ~ i);
            const hid = base + ("h" ~ i);
            fCuboid(context, sid, { "corner1" : vector(rc - 1 * mm, -sw / 2, 0 * mm), "corner2" : vector(hr + 0.01 * mm, sw / 2, W) });
            fCuboid(context, hid, { "corner1" : vector(hr, -hw / 2, 0 * mm), "corner2" : vector(xOut, hw / 2, W) });
            if (i > 0)
                opTransform(context, base + ("r" ~ i), { "bodies" : qUnion([qCreatedBy(sid, EntityType.BODY), qCreatedBy(hid, EntityType.BODY)]), "transform" : rotationAround(zAxis, i * 45 * degree) });
        }
        opBoolean(context, id + "union", { "tools" : qCreatedBy(base, EntityType.BODY), "operationType" : BooleanOperationType.UNION });

        // Agujero central: hex del eje (caras planas normales a X, igual que el hub REV y el poste del molde) o redondo
        if (definition.hexAF > 0.01 * mm)
        {
            const h = definition.hexAF;
            for (var j = 0; j < 3; j += 1)
            {
                const hb = cut + "hex" + ("b" ~ j);
                fCuboid(context, hb, { "corner1" : vector(-h / 2, -h * 2, -1 * mm), "corner2" : vector(h / 2, h * 2, W + 1 * mm) });
                if (j > 0)
                    opTransform(context, cut + "hex" + ("r" ~ j), { "bodies" : qCreatedBy(hb, EntityType.BODY), "transform" : rotationAround(zAxis, j * 60 * degree) });
            }
            opBoolean(context, cut + "hex" + "i", { "tools" : qCreatedBy(cut + "hex", EntityType.BODY), "operationType" : BooleanOperationType.INTERSECTION });
        }
        else
            fCylinder(context, cut + "bore", { "bottomCenter" : vector(0, 0, -1) * mm, "topCenter" : vector(0, 0, 1) * (W + 1 * mm), "radius" : definition.boreD / 2 });

        // Barrenos del hub REV
        const br = definition.boltR;
        if (definition.pinDepth > 0.01 * mm)
        {
            fCylinder(context, cut + "pinA", { "bottomCenter" : vector(br, 0 * mm, W - definition.pinDepth), "topCenter" : vector(br, 0 * mm, W + 1 * mm), "radius" : definition.pinD / 2 });
            fCylinder(context, cut + "pinB", { "bottomCenter" : vector(-br, 0 * mm, W - definition.pinDepth), "topCenter" : vector(-br, 0 * mm, W + 1 * mm), "radius" : definition.pinD / 2 });
        }
        // Cavidad para el saliente del hub volteado
        if (definition.pocketDepth > 0.01 * mm)
            fCylinder(context, cut + "pocket", { "bottomCenter" : vector(0 * mm, 0 * mm, W - definition.pocketDepth), "topCenter" : vector(0 * mm, 0 * mm, W + 1 * mm), "radius" : definition.pocketD / 2 });
        if (definition.stepDepth > 0.01 * mm)
            fCylinder(context, cut + "step", { "bottomCenter" : vector(0 * mm, 0 * mm, W - definition.stepDepth), "topCenter" : vector(0 * mm, 0 * mm, W + 1 * mm), "radius" : definition.stepD / 2 });
        fCylinder(context, cut + "scrA", { "bottomCenter" : vector(0 * mm, br, -1 * mm), "topCenter" : vector(0 * mm, br, W + 1 * mm), "radius" : definition.screwD / 2 });
        fCylinder(context, cut + "scrB", { "bottomCenter" : vector(0 * mm, -br, -1 * mm), "topCenter" : vector(0 * mm, -br, W + 1 * mm), "radius" : definition.screwD / 2 });

        // Tunel transversal en los tallos de los dientes (a mitad del ancho)
        const rt = (rc + definition.toothHeadR) / 2;
        for (var i = 0; i < 4; i += 1)
        {
            const a = 45 * degree + i * 90 * degree;
            const p = vector(rt * cos(a), rt * sin(a), W / 2);
            const d = vector(-sin(a), cos(a), 0);
            const L = definition.toothW / 2 + 1 * mm;
            fCylinder(context, cut + ("tun" ~ i), { "bottomCenter" : p - d * L, "topCenter" : p + d * L, "radius" : definition.tunnelD / 2 });
        }

        // Ranuras circunferenciales (a 1/3 y 2/3 del ancho)
        if (definition.grooveDepth > 0.01 * mm)
        {
            const g = definition.grooveW / 2;
            for (var k = 1; k <= 2; k += 1)
            {
                const zc = W * k / 3;
                const gid = cut + ("grv" ~ k) + "ring";
                const gp = cut + ("grv" ~ k);
                fCylinder(context, gid, { "bottomCenter" : vector(0 * mm, 0 * mm, zc - g), "topCenter" : vector(0 * mm, 0 * mm, zc + g), "radius" : R + 2 * mm });
                fCylinder(context, gp + "ca", { "bottomCenter" : vector(0 * mm, 0 * mm, zc - g - 0.1 * mm), "topCenter" : vector(0 * mm, 0 * mm, zc + g + 0.1 * mm), "radius" : R - definition.grooveDepth });
                fCylinder(context, gp + "cb", { "bottomCenter" : vector(0 * mm, 0 * mm, zc - 0.01 * mm), "topCenter" : vector(0 * mm, 0 * mm, zc + 0.01 * mm), "radius" : R - definition.grooveDepth });
                opBoolean(context, gp + "sub", {
                            "tools" : qUnion([qCreatedBy(gp + "ca", EntityType.BODY), qCreatedBy(gp + "cb", EntityType.BODY)]),
                            "targets" : qCreatedBy(gid, EntityType.BODY),
                            "operationType" : BooleanOperationType.SUBTRACTION });
            }
        }

        // Ventilas en las bridas (en cada bolsillo) y muescas en el borde
        for (var i = 0; i < 8; i += 1)
        {
            const c = 22.5 * degree + i * 45 * degree;
            if (definition.ventD > 0.01 * mm)
            {
                const rv = (definition.lobeHeadR + definition.toothHeadR) / 2 - 0.5 * mm;
                fCylinder(context, cut + ("v" ~ i), { "bottomCenter" : vector(rv * cos(c), rv * sin(c), -1 * mm), "topCenter" : vector(rv * cos(c), rv * sin(c), W + 1 * mm), "radius" : definition.ventD / 2 });
            }
            fCylinder(context, cut + ("n" ~ i), { "bottomCenter" : vector(R * cos(c), R * sin(c), -1 * mm), "topCenter" : vector(R * cos(c), R * sin(c), W + 1 * mm), "radius" : definition.notchR });
        }

        opBoolean(context, id + "sub", {
                    "tools" : qCreatedBy(cut, EntityType.BODY),
                    "targets" : qCreatedBy(base, EntityType.BODY),
                    "operationType" : BooleanOperationType.SUBTRACTION });
    });

// Llanta de silicona de referencia (solo para el ensamble, no se imprime)
annotation { "Feature Type Name" : "Llanta silicona (referencia)" }
export const llantaReferencia = defineFeature(function(context is Context, id is Id, definition is map)
    precondition
    {
        annotation { "Name" : "Diametro exterior llanta" }
        isLength(definition.od, { (millimeter) : [10, 88.9, 500] } as LengthBoundSpec);
        annotation { "Name" : "Diametro interior (acople)" }
        isLength(definition.innerD, { (millimeter) : [1, 22, 500] } as LengthBoundSpec);
        annotation { "Name" : "Ancho" }
        isLength(definition.width, { (millimeter) : [1, 12.7, 300] } as LengthBoundSpec);
    }
    {
        fCylinder(context, id + "o", { "bottomCenter" : vector(0, 0, 0) * millimeter, "topCenter" : vector(0, 0, 1) * definition.width, "radius" : definition.od / 2 });
        fCylinder(context, id + "i", { "bottomCenter" : vector(0, 0, -1) * millimeter, "topCenter" : vector(0, 0, 1) * (definition.width + 1 * millimeter), "radius" : definition.innerD / 2 });
        opBoolean(context, id + "sub", { "tools" : qCreatedBy(id + "i", EntityType.BODY), "targets" : qCreatedBy(id + "o", EntityType.BODY), "operationType" : BooleanOperationType.SUBTRACTION });
    });

// v3 JAULA: anillo exterior con ventanas en rombo; la silicona entra, llena el hueco interior y queda
// remachada a traves de las ventanas (no puede girar, salirse de lado ni despegarse).
// Hex 5 mm abajo, cavidad arriba para el REV hub volteado, 2 tornillos M3 pasados. Imprimible sin soportes.
annotation { "Feature Type Name" : "Acople llanta intake v3 jaula (REV hub)" }
export const acopleJaula = defineFeature(function(context is Context, id is Id, definition is map)
    precondition
    {
        annotation { "Name" : "Diametro exterior" }
        isLength(definition.od, { (millimeter) : [15, 24, 300] } as LengthBoundSpec);
        annotation { "Name" : "Ancho" }
        isLength(definition.width, { (millimeter) : [6, 12.7, 300] } as LengthBoundSpec);
        annotation { "Name" : "Hex del eje entre caras" }
        isLength(definition.hexAF, { (millimeter) : [1, 5, 50] } as LengthBoundSpec);
        annotation { "Name" : "Diametro del nucleo" }
        isLength(definition.coreD, { (millimeter) : [2, 15, 300] } as LengthBoundSpec);
        annotation { "Name" : "Grosor de bridas" }
        isLength(definition.flangeT, { (millimeter) : [0.4, 1.6, 50] } as LengthBoundSpec);
        annotation { "Name" : "Grosor del anillo jaula" }
        isLength(definition.cageT, { (millimeter) : [0.4, 1.8, 50] } as LengthBoundSpec);
        annotation { "Name" : "Diametro de costillas (tornillos)" }
        isLength(definition.ribD, { (millimeter) : [1, 6.4, 50] } as LengthBoundSpec);
        annotation { "Name" : "Diagonal de ventanas en rombo" }
        isLength(definition.winDiag, { (millimeter) : [0.5, 2.6, 50] } as LengthBoundSpec);
        annotation { "Name" : "Radio de estrias exteriores" }
        isLength(definition.fluteR, { (millimeter) : [0, 0.6, 10] } as LengthBoundSpec);
        annotation { "Name" : "Diametro de ventilas" }
        isLength(definition.ventD, { (millimeter) : [0, 0, 20] } as LengthBoundSpec);
        annotation { "Name" : "Radio circulo de tornillos" }
        isLength(definition.boltR, { (millimeter) : [1, 8, 100] } as LengthBoundSpec);
        annotation { "Name" : "Diametro paso M3" }
        isLength(definition.screwD, { (millimeter) : [0.5, 3.4, 20] } as LengthBoundSpec);
        annotation { "Name" : "Diametro cavidad saliente del hub" }
        isLength(definition.pocketD, { (millimeter) : [0, 9.3, 100] } as LengthBoundSpec);
        annotation { "Name" : "Profundidad cavidad saliente" }
        isLength(definition.pocketDepth, { (millimeter) : [0, 8.3, 100] } as LengthBoundSpec);
        annotation { "Name" : "Diametro cavidad escalon" }
        isLength(definition.stepD, { (millimeter) : [0, 12.3, 100] } as LengthBoundSpec);
        annotation { "Name" : "Profundidad cavidad escalon" }
        isLength(definition.stepDepth, { (millimeter) : [0, 1.1, 100] } as LengthBoundSpec);
    }
    {
        const mm = millimeter;
        const W = definition.width;
        const R = definition.od / 2;
        const rc = definition.coreD / 2;
        const ft = definition.flangeT;
        const br = definition.boltR;
        const zAxis = line(vector(0, 0, 0) * mm, vector(0, 0, 1));
        const xAxis = line(vector(0, 0, 0) * mm, vector(1, 0, 0));
        const base = id + "base";
        const cut = id + "cut";

        // Nucleo, bridas, anillo jaula y 4 costillas (2 llevan los tornillos)
        fCylinder(context, base + "core", { "bottomCenter" : vector(0, 0, 0) * mm, "topCenter" : vector(0, 0, 1) * W, "radius" : rc });
        fCylinder(context, base + "fl1", { "bottomCenter" : vector(0, 0, 0) * mm, "topCenter" : vector(0, 0, 1) * ft, "radius" : R });
        fCylinder(context, base + "fl2", { "bottomCenter" : vector(0, 0, 1) * (W - ft), "topCenter" : vector(0, 0, 1) * W, "radius" : R });
        fCylinder(context, base + "ringO", { "bottomCenter" : vector(0, 0, 0) * mm, "topCenter" : vector(0, 0, 1) * W, "radius" : R });
        fCylinder(context, base + "ringI", { "bottomCenter" : vector(0, 0, -1) * mm, "topCenter" : vector(0, 0, 1) * (W + 1 * mm), "radius" : R - definition.cageT });
        opBoolean(context, base + "ringS", { "tools" : qCreatedBy(base + "ringI", EntityType.BODY), "targets" : qCreatedBy(base + "ringO", EntityType.BODY), "operationType" : BooleanOperationType.SUBTRACTION });
        for (var i = 0; i < 4; i += 1)
        {
            const a = i * 90 * degree;
            fCylinder(context, base + ("rib" ~ i), { "bottomCenter" : vector(br * cos(a), br * sin(a), 0 * mm), "topCenter" : vector(br * cos(a), br * sin(a), W), "radius" : definition.ribD / 2 });
        }
        opBoolean(context, id + "union", { "tools" : qCreatedBy(base, EntityType.BODY), "operationType" : BooleanOperationType.UNION });

        // Hex del eje (caras normales a X, igual que el hub REV y el poste del molde)
        const h = definition.hexAF;
        for (var j = 0; j < 3; j += 1)
        {
            const hb = cut + "hex" + ("b" ~ j);
            fCuboid(context, hb, { "corner1" : vector(-h / 2, -h * 2, -1 * mm), "corner2" : vector(h / 2, h * 2, W + 1 * mm) });
            if (j > 0)
                opTransform(context, cut + "hex" + ("r" ~ j), { "bodies" : qCreatedBy(hb, EntityType.BODY), "transform" : rotationAround(zAxis, j * 60 * degree) });
        }
        opBoolean(context, cut + "hex" + "i", { "tools" : qCreatedBy(cut + "hex", EntityType.BODY), "operationType" : BooleanOperationType.INTERSECTION });

        // Cavidad del hub volteado + tornillos pasados
        if (definition.pocketDepth > 0.01 * mm)
            fCylinder(context, cut + "pocket", { "bottomCenter" : vector(0 * mm, 0 * mm, W - definition.pocketDepth), "topCenter" : vector(0 * mm, 0 * mm, W + 1 * mm), "radius" : definition.pocketD / 2 });
        if (definition.stepDepth > 0.01 * mm)
            fCylinder(context, cut + "step", { "bottomCenter" : vector(0 * mm, 0 * mm, W - definition.stepDepth), "topCenter" : vector(0 * mm, 0 * mm, W + 1 * mm), "radius" : definition.stepD / 2 });
        fCylinder(context, cut + "scrA", { "bottomCenter" : vector(0 * mm, br, -1 * mm), "topCenter" : vector(0 * mm, br, W + 1 * mm), "radius" : definition.screwD / 2 });
        fCylinder(context, cut + "scrB", { "bottomCenter" : vector(0 * mm, -br, -1 * mm), "topCenter" : vector(0 * mm, -br, W + 1 * mm), "radius" : definition.screwD / 2 });

        // Ventanas en rombo (autosoportadas), 3 filas por cuadrante:
        //  - baja (27/45/63): su punta toca el piso de la camara -> se llena desde abajo
        //  - media (36/54)
        //  - alta (27/45/63): su punta entra al techo -> el aire sale por ahi, no quedan burbujas
        // (sin ventilas abajo: asi la silicona no puede llegar al piso del molde por dentro ni meterse bajo el acople)
        const s = definition.winDiag / sqrt(2);
        const zIn0 = ft;
        const zIn1 = W - ft;
        const zLow = zIn0 + definition.winDiag / 2 - 0.3 * mm;
        const zMid = (zIn0 + zIn1) / 2;
        const zHigh = zIn1 - definition.winDiag / 2 + 0.3 * mm;
        var n = 0;
        for (var q = 0; q < 4; q += 1)
        {
            for (var k = 0; k < 8; k += 1)
            {
                const ang = q * 90 * degree + [27, 45, 63, 36, 54, 27, 45, 63][k] * degree;
                const zc = k < 3 ? zLow : (k < 5 ? zMid : zHigh);
                const wid = cut + ("w" ~ n);
                fCuboid(context, wid, { "corner1" : vector(R - definition.cageT - 1 * mm, -s / 2, -s / 2), "corner2" : vector(R + 1 * mm, s / 2, s / 2) });
                opTransform(context, cut + ("wt" ~ n), { "bodies" : qCreatedBy(wid, EntityType.BODY), "transform" : rotationAround(zAxis, ang) * transform(vector(0 * mm, 0 * mm, zc)) * rotationAround(xAxis, 45 * degree) });
                n += 1;
            }
        }

        // Estrias verticales exteriores (anti-giro) y ventilas axiales para sacar el aire
        if (definition.fluteR > 0.01 * mm)
        {
            for (var i = 0; i < 24; i += 1)
            {
                const c = 7.5 * degree + i * 15 * degree;
                fCylinder(context, cut + ("f" ~ i), { "bottomCenter" : vector(R * cos(c), R * sin(c), -1 * mm), "topCenter" : vector(R * cos(c), R * sin(c), W + 1 * mm), "radius" : definition.fluteR });
            }
        }
        if (definition.ventD > 0.01 * mm)
        {
            // ventilas opcionales: solo por la brida de ARRIBA (nunca abajo)
            const rv = (rc + R - definition.cageT) / 2;
            for (var i = 0; i < 4; i += 1)
            {
                const c = 45 * degree + i * 90 * degree;
                fCylinder(context, cut + ("v" ~ i), { "bottomCenter" : vector(rv * cos(c), rv * sin(c), W - ft - 0.5 * mm), "topCenter" : vector(rv * cos(c), rv * sin(c), W + 1 * mm), "radius" : definition.ventD / 2 });
            }
        }

        opBoolean(context, id + "sub", {
                    "tools" : qCreatedBy(cut, EntityType.BODY),
                    "targets" : qCreatedBy(base, EntityType.BODY),
                    "operationType" : BooleanOperationType.SUBTRACTION });
    });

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
