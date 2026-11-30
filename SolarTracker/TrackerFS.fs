FeatureScript 3132;
import(path : "onshape/std/common.fs", version : "3132.0");

// Solar tracker de 1 eje para 2 paneles. Eje de giro paralelo a X, a altura H sobre la base.
// Torre izquierda con rodamiento 608, torre derecha con servo MG995/MG996R.
// Sensores en pestana al borde +Y (no dan sombra a los paneles). Caja de electronica/pilas a un lado (-X).

function mkBox(context is Context, id is Id, x1, y1, z1, x2, y2, z2) returns Query
{
    fCuboid(context, id, { "corner1" : vector(min(x1, x2), min(y1, y2), min(z1, z2)) * millimeter, "corner2" : vector(max(x1, x2), max(y1, y2), max(z1, z2)) * millimeter });
    return qCreatedBy(id, EntityType.BODY);
}

function mkCylX(context is Context, id is Id, x1, x2, y, z, d) returns Query
{
    fCylinder(context, id, { "bottomCenter" : vector(x1, y, z) * millimeter, "topCenter" : vector(x2, y, z) * millimeter, "radius" : d / 2 * millimeter });
    return qCreatedBy(id, EntityType.BODY);
}

function mkCylY(context is Context, id is Id, x, y1, y2, z, d) returns Query
{
    fCylinder(context, id, { "bottomCenter" : vector(x, y1, z) * millimeter, "topCenter" : vector(x, y2, z) * millimeter, "radius" : d / 2 * millimeter });
    return qCreatedBy(id, EntityType.BODY);
}

function mkCylZ(context is Context, id is Id, x, y, z1, z2, d) returns Query
{
    fCylinder(context, id, { "bottomCenter" : vector(x, y, z1) * millimeter, "topCenter" : vector(x, y, z2) * millimeter, "radius" : d / 2 * millimeter });
    return qCreatedBy(id, EntityType.BODY);
}

annotation { "Feature Type Name" : "Solar Tracker 2 paneles" }
export const solarTracker = defineFeature(function(context is Context, id is Id, definition is map)
    precondition
    {
        annotation { "Name" : "Ancho de cada panel (X)" }
        isLength(definition.panelW, { (millimeter) : [10, 60, 500] } as LengthBoundSpec);
        annotation { "Name" : "Largo de cada panel (Y)" }
        isLength(definition.panelL, { (millimeter) : [10, 110, 500] } as LengthBoundSpec);
        annotation { "Name" : "Grosor del panel" }
        isLength(definition.panelT, { (millimeter) : [0.5, 2, 20] } as LengthBoundSpec);
        annotation { "Name" : "Separacion entre paneles" }
        isLength(definition.gap, { (millimeter) : [2, 4, 100] } as LengthBoundSpec);
        annotation { "Name" : "Altura del eje" }
        isLength(definition.axisH, { (millimeter) : [45, 90, 500] } as LengthBoundSpec);
        annotation { "Name" : "Distancia disco a brida del servo" }
        isLength(definition.servoOffset, { (millimeter) : [0, 16, 100] } as LengthBoundSpec);
        annotation { "Name" : "Angulo de vista previa" }
        isAngle(definition.tilt, { (degree) : [-70, 0, 70] } as AngleBoundSpec);
        annotation { "Name" : "Mostrar paneles de demostracion", "Default" : true }
        definition.showPanels is boolean;
    }
    {
        const W = definition.panelW / millimeter;
        const L = definition.panelL / millimeter;
        const T = definition.panelT / millimeter;
        const G = definition.gap / millimeter;
        const H = definition.axisH / millimeter;
        const SO = definition.servoOffset / millimeter;
        const wall = 3;
        const pt = T + 2;          // grosor de la placa del marco
        const hx = G / 2 + W + wall;
        const hy = L / 2 + wall;
        const zt = H + pt / 2;
        const zb = H - pt / 2;

        // ---------------- Marco de paneles (gira) ----------------
        var trayParts = [];
        trayParts = append(trayParts, mkBox(context, id + "plate", -hx, -hy, zb, hx, hy, zt));
        trayParts = append(trayParts, mkBox(context, id + "rib", -hx, -4, zb - 6, hx, 4, zb + 0.5));
        // Soporte de sensores en el borde +Y (fuera de los paneles): pestana + aleta baja
        trayParts = append(trayParts, mkBox(context, id + "sTab", -15, hy - 1, zt - 3, 15, hy + 24, zt));
        trayParts = append(trayParts, mkBox(context, id + "fin", -15, hy + 11, zt - 0.5, 15, hy + 13, zt + 15));
        trayParts = append(trayParts, mkCylX(context, id + "spacer", -hx + 1, -hx - 8, 0, H, 14));
        trayParts = append(trayParts, mkCylX(context, id + "pin", -hx - 7, -hx - 17, 0, H, 7.9));
        trayParts = append(trayParts, mkCylX(context, id + "disc", hx - 1, hx + 4, 0, H, 25));
        const tray = qUnion(trayParts);
        opBoolean(context, id + "trayU", { "tools" : tray, "operationType" : BooleanOperationType.UNION });

        var trayCut = [];
        for (var s in [-1, 1])
        {
            const cx = s * (G / 2 + W / 2);
            trayCut = append(trayCut, mkBox(context, id + ("pocket" ~ (s + 1)), cx - W / 2 - 0.2, -L / 2 - 0.2, zt - T, cx + W / 2 + 0.2, L / 2 + 0.2, zt + 1));
            trayCut = append(trayCut, mkCylZ(context, id + ("wire" ~ (s + 1)), cx, L / 4, zb - 10, zt + 1, 8));
            // Asiento para LDR GL5528 de 5 mm (cabeza Ø5.6 x 1.5 mm) + ranura pasante para las patitas
            trayCut = append(trayCut, mkCylZ(context, id + ("sensor" ~ (s + 1)), 0, hy + 12 + s * 7, zt - 1.5, zt + 1, 5.6));
            trayCut = append(trayCut, mkBox(context, id + ("legs" ~ (s + 1)), -2.25, hy + 12 + s * 7 - 0.7, zt - 5, 2.25, hy + 12 + s * 7 + 0.7, zt));
        }
        trayCut = append(trayCut, mkCylX(context, id + "hornC", hx - 2, hx + 5, 0, H, 7));
        for (var i = 0; i < 4; i += 1)
        {
            const a = i * 90 * degree;
            trayCut = append(trayCut, mkCylX(context, id + ("hornH" ~ i), hx - 2, hx + 5, 8 * cos(a), H + 8 * sin(a), 2.2));
        }
        opBoolean(context, id + "trayCut", { "tools" : qUnion(trayCut), "targets" : tray, "operationType" : BooleanOperationType.SUBTRACTION });

        // ---------------- Base con torres (fija) ----------------
        const xL = -hx - 10;          // cara interna de la torre del rodamiento
        const xF = hx + 4 + SO;       // cara interna de la placa del servo (donde apoya la brida)
        var baseParts = [];
        baseParts = append(baseParts, mkBox(context, id + "deck", xL - 12, -55, -4, xF + 15, 55, 0));
        baseParts = append(baseParts, mkBox(context, id + "towerL", xL - 9, -15, -0.5, xL, 15, H));
        baseParts = append(baseParts, mkCylX(context, id + "towerLtop", xL - 9, xL, 0, H, 30));
        baseParts = append(baseParts, mkBox(context, id + "servoPlate", xF, -22, -0.5, xF + 5, 22, H + 22));
        const base = qUnion(baseParts);
        opBoolean(context, id + "baseU", { "tools" : base, "operationType" : BooleanOperationType.UNION });

        var baseCut = [];
        baseCut = append(baseCut, mkCylX(context, id + "brg", xL + 0.1, xL - 7, 0, H, 22.2));
        baseCut = append(baseCut, mkCylX(context, id + "brgThru", xL + 0.1, xL - 10, 0, H, 10));
        baseCut = append(baseCut, mkBox(context, id + "servoBody", xF - 1, -10.3, H - 31, xF + 6, 10.3, H + 10.5));
        for (var s in [-1, 1])
        {
            for (var t in [-1, 1])
            {
                baseCut = append(baseCut, mkCylX(context, id + ("srvH" ~ (s + 1) ~ (t + 1)), xF - 1, xF + 6, s * 5, H - 10.15 + t * 24.75, 3.2));
                baseCut = append(baseCut, mkCylZ(context, id + ("mnt" ~ (s + 1) ~ (t + 1)), s * 65, t * 45, -5, 1, 3.4));
            }
        }
        baseCut = append(baseCut, mkCylZ(context, id + "cable", 0, 0, -5, 1, 14));
        const xD = xL - 12;           // borde de la base del lado del rodamiento
        for (var s in [-1, 1])
        {
            baseCut = append(baseCut, mkCylZ(context, id + ("tabH" ~ (s + 1)), xD + 8, s * 40, -5, 1, 3.4));
        }
        opBoolean(context, id + "baseCut", { "tools" : qUnion(baseCut), "targets" : base, "operationType" : BooleanOperationType.SUBTRACTION });

        // ---------------- Caja de electronica y pilas (a un lado, fija) ----------------
        const bx2 = xD - 2;
        const bx1 = bx2 - 100;
        const boxOut = mkBox(context, id + "boxOut", bx1, -55, -4, bx2, 55, 46);
        opBoolean(context, id + "boxHollow", { "tools" : mkBox(context, id + "boxIn", bx1 + 2.5, -52.5, -1.5, bx2 - 2.5, 52.5, 47), "targets" : boxOut, "operationType" : BooleanOperationType.SUBTRACTION });
        var boxParts = [boxOut];
        for (var s in [-1, 1])
        {
            boxParts = append(boxParts, mkBox(context, id + ("boxTab" ~ (s + 1)), bx2 - 2.5, s * 32, 0, xD + 16, s * 48, 3));
        }
        const cxp = bx1 + 2.5 + 28;
        for (var s in [-1, 1])
        {
            for (var t in [-1, 1])
            {
                boxParts = append(boxParts, mkCylZ(context, id + ("stand" ~ (s + 1) ~ (t + 1)), cxp + t * 23, s * 33, -2, 5, 6));
            }
        }
        const boxQ = qUnion(boxParts);
        opBoolean(context, id + "boxU", { "tools" : boxQ, "operationType" : BooleanOperationType.UNION });
        var boxCut = [];
        boxCut = append(boxCut, mkCylX(context, id + "boxCable", bx2 - 3, bx2 + 1, 0, 25, 12));
        boxCut = append(boxCut, mkBox(context, id + "usb", bx1 - 1, -6, 4, bx1 + 3, 6, 12));
        boxCut = append(boxCut, mkBox(context, id + "switch", bx1 - 1, 20, 18, bx1 + 3, 39, 31));
        for (var s in [-1, 1])
        {
            boxCut = append(boxCut, mkCylZ(context, id + ("boxTabH" ~ (s + 1)), xD + 8, s * 40, -1, 4, 3.4));
            for (var t in [-1, 1])
            {
                boxCut = append(boxCut, mkCylZ(context, id + ("standH" ~ (s + 1) ~ (t + 1)), cxp + t * 23, s * 33, 0, 6, 2.5));
            }
        }
        // Agujeros para el portapilas externo (pared +Y): 2 tornillos M3 + paso de cables
        const pcx = (bx1 + bx2) / 2;
        const pcz = 21;
        for (var t in [-1, 1])
        {
            boxCut = append(boxCut, mkCylY(context, id + ("pilaH" ~ (t + 1)), pcx + t * 25, 51, 58, pcz, 3.4));
        }
        boxCut = append(boxCut, mkCylY(context, id + "pilaCable", pcx + 35.5, 51, 58, pcz, 5));
        opBoolean(context, id + "boxCut", { "tools" : qUnion(boxCut), "targets" : boxQ, "operationType" : BooleanOperationType.SUBTRACTION });
        setProperty(context, { "entities" : boxQ, "propertyType" : PropertyType.NAME, "value" : "Caja electronica" });

        var lid = [];
        lid = append(lid, mkBox(context, id + "lidPlate", bx1, -55, 46, bx2, 55, 49));
        lid = append(lid, mkBox(context, id + "lidLip", bx1 + 2.8, -52.2, 42, bx2 - 2.8, 52.2, 46.5));
        const lidQ = qUnion(lid);
        opBoolean(context, id + "lidU", { "tools" : lidQ, "operationType" : BooleanOperationType.UNION });
        opBoolean(context, id + "lidCut", { "tools" : mkBox(context, id + "lidIn", bx1 + 4.3, -50.7, 41, bx2 - 4.3, 50.7, 46), "targets" : lidQ, "operationType" : BooleanOperationType.SUBTRACTION });
        setProperty(context, { "entities" : lidQ, "propertyType" : PropertyType.NAME, "value" : "Tapa caja" });

        // ---------------- Portapilas 2x18650 por fuera de la caja (referencia, 76.6 x 41 x 20.5) ----------------
        const holder = mkBox(context, id + "holder", pcx - 38.3, 55, pcz - 20.5, pcx + 38.3, 75.5, pcz + 20.5);
        var holdCut = [];
        for (var t in [-1, 1])
        {
            holdCut = append(holdCut, mkCylX(context, id + ("cellSlot" ~ (t + 1)), pcx - 33, pcx + 33, 66.5, pcz + t * 10, 18.8));
            holdCut = append(holdCut, mkCylY(context, id + ("holdH" ~ (t + 1)), pcx + t * 25, 54, 60, pcz, 3.4));
        }
        opBoolean(context, id + "holdCut", { "tools" : qUnion(holdCut), "targets" : holder, "operationType" : BooleanOperationType.SUBTRACTION });
        setProperty(context, { "entities" : holder, "propertyType" : PropertyType.NAME, "value" : "Portapilas 2x18650" });
        setProperty(context, { "entities" : holder, "propertyType" : PropertyType.APPEARANCE, "value" : color(0.1, 0.1, 0.1) });
        for (var t in [-1, 1])
        {
            const pila = mkCylX(context, id + ("pila" ~ (t + 1)), pcx - 32.5, pcx + 32.5, 66.5, pcz + t * 10, 18);
            setProperty(context, { "entities" : pila, "propertyType" : PropertyType.NAME, "value" : (t < 0 ? "Pila 18650 1" : "Pila 18650 2") });
            setProperty(context, { "entities" : pila, "propertyType" : PropertyType.APPEARANCE, "value" : color(0.15, 0.45, 0.85) });
        }

        setProperty(context, { "entities" : tray, "propertyType" : PropertyType.NAME, "value" : "Marco 2 paneles" });
        setProperty(context, { "entities" : base, "propertyType" : PropertyType.NAME, "value" : "Base con torres" });
        setAttribute(context, { "entities" : tray, "attribute" : "trackerMarco" });
        setAttribute(context, { "entities" : base, "attribute" : "trackerBase" });

        // Paneles de referencia (van dentro de los huecos del marco)
        var panels = [];
        for (var s in (definition.showPanels ? [-1, 1] : []))
        {
            const cx = s * (G / 2 + W / 2);
            const p = mkBox(context, id + ("panel" ~ (s + 1)), cx - W / 2, -L / 2, zt - T, cx + W / 2, L / 2, zt);
            // Cuadricula de celdas (2 x 5) para que se vea como panel real
            var grooves = [];
            grooves = append(grooves, mkBox(context, id + ("gx" ~ (s + 1)), cx - 0.3, -L / 2 + 2, zt - 0.4, cx + 0.3, L / 2 - 2, zt + 1));
            for (var k = 1; k < 5; k += 1)
            {
                grooves = append(grooves, mkBox(context, id + ("gy" ~ (s + 1) ~ k), cx - W / 2 + 2, -L / 2 + k * L / 5 - 0.3, zt - 0.4, cx + W / 2 - 2, -L / 2 + k * L / 5 + 0.3, zt + 1));
            }
            opBoolean(context, id + ("pg" ~ (s + 1)), { "tools" : qUnion(grooves), "targets" : p, "operationType" : BooleanOperationType.SUBTRACTION });
            setProperty(context, { "entities" : p, "propertyType" : PropertyType.NAME, "value" : (s < 0 ? "Panel 1" : "Panel 2") });
            panels = append(panels, p);
        }

        // Servo MG995 de referencia (flecha hacia -X sobre el eje)
        var servo = [];
        servo = append(servo, mkBox(context, id + "srvBody", xF - 10, -9.85, H - 30.5, xF + 26.8, 9.85, H + 10.2));
        servo = append(servo, mkBox(context, id + "srvFlange", xF - 2.5, -9.85, H - 10.15 - 27.25, xF, 9.85, H - 10.15 + 27.25));
        servo = append(servo, mkCylX(context, id + "srvShaft", xF - 9, xF - 14, 0, H, 6));
        servo = append(servo, mkCylX(context, id + "srvHorn", xF - 13, xF - 16, 0, H, 20));
        const servoQ = qUnion(servo);
        opBoolean(context, id + "srvU", { "tools" : servoQ, "operationType" : BooleanOperationType.UNION });
        setProperty(context, { "entities" : servoQ, "propertyType" : PropertyType.NAME, "value" : "Servo MG995 (referencia)" });
        setProperty(context, { "entities" : servoQ, "propertyType" : PropertyType.APPEARANCE, "value" : color(0.15, 0.15, 0.15) });

        const moving = qUnion([tray, qUnion(panels)]);
        if (abs(definition.tilt) > 1e-6 * degree)
        {
            opTransform(context, id + "tilt", { "bodies" : moving, "transform" : rotationAround(line(vector(0, 0, H) * millimeter, vector(1, 0, 0)), definition.tilt) });
        }
        opCreateCompositePart(context, id + "comp", { "bodies" : moving, "closed" : false });
        setProperty(context, { "entities" : qCreatedBy(id + "comp", EntityType.BODY), "propertyType" : PropertyType.NAME, "value" : "Marco + paneles" });
        if (definition.showPanels)
        {
            setProperty(context, { "entities" : qUnion(panels), "propertyType" : PropertyType.APPEARANCE, "value" : color(0.05, 0.1, 0.4) });
        }
    });
