package org.firstinspires.ftc.teamcode.utilidades;

import org.firstinspires.ftc.teamcode.calculos.PoseMath;
import org.firstinspires.ftc.teamcode.subsystems.HiveSubsystem;

import com.bylazar.field.FieldManager;
import com.bylazar.field.PanelsField;

/**
 * Dibuja en la pestaña Field de Panels (192.168.43.1:8001): hives, robot y torreta.
 * Usa el marco de Pedro Pathing (pulgadas, origen en la esquina, ángulos antihorarios).
 */
public final class DibujoPanels {
    private DibujoPanels() {}

    private static final FieldManager field = PanelsField.INSTANCE.getField();

    public static double ROBOT_TAMANO = 17.5; // in
    private static final String ROJO = "#E5483B", AZUL = "#3D7BE0", MIEL = "#F0B23A", BLANCO = "#FFFFFF";

    /** Llamar una vez en initialize(). */
    public static void init() {
        field.setOffsets(PanelsField.INSTANCE.getPresets().getPEDRO_PATHING());
        // Fondo con la cancha BIOBUZZ (disponible desde Panels 1.0.19)
        field.setBackground(PanelsField.INSTANCE.getImages().getBIOBUZZ().getDARK());
    }

    private static void linea(double x1, double y1, double x2, double y2, String color, double ancho) {
        field.setStyle(PanelsField.INSTANCE.getTRANSPARENT(), color, ancho);
        field.moveCursor(x1, y1);
        field.line(x2, y2);
    }

    private static void circulo(double x, double y, double r, String relleno, String borde, double ancho) {
        field.setStyle(relleno, borde, ancho);
        field.moveCursor(x, y);
        field.circle(r);
    }

    /** Los 4 hives; el de la alianza y el actual se resaltan. */
    public static void hives(HiveSubsystem.Alliance alianza, HiveSubsystem.Hive actual) {
        for (HiveSubsystem.Alliance a : HiveSubsystem.Alliance.values()) {
            String color = a == HiveSubsystem.Alliance.RED ? ROJO : AZUL;
            for (HiveSubsystem.Hive h : HiveSubsystem.getHives(a)) {
                boolean esActual = h == actual;
                circulo(h.x, h.y, esActual ? 9 : 8,
                        PanelsField.INSTANCE.getTRANSPARENT(),
                        esActual ? MIEL : color,
                        a == alianza ? 2.5 : 1);
            }
        }
    }

    /** Robot como cuadrado girado + flecha del frente. h en radianes. */
    public static void robot(double x, double y, double h) {
        double m = ROBOT_TAMANO / 2;
        double[][] esq = { {m, m}, {-m, m}, {-m, -m}, {m, -m} };
        for (int i = 0; i < 4; i++) {
            double[] a = PoseMath.rot(h, esq[i][0], esq[i][1]);
            double[] b = PoseMath.rot(h, esq[(i + 1) % 4][0], esq[(i + 1) % 4][1]);
            linea(x + a[0], y + a[1], x + b[0], y + b[1], BLANCO, 2);
        }
        double[] f = PoseMath.rot(h, m + 4, 0);
        linea(x, y, x + f[0], y + f[1], BLANCO, 2);
    }

    /** Torreta: eje en (px, py) y línea hacia donde apunta. anguloCampo en radianes (heading + ángulo de torreta). */
    public static void torreta(double px, double py, double anguloCampo) {
        circulo(px, py, 2.5, MIEL, MIEL, 1);
        linea(px, py, px + 14 * Math.cos(anguloCampo), py + 14 * Math.sin(anguloCampo), MIEL, 3);
    }

    /** Punto objetivo (por ejemplo, la meta virtual del tiro en movimiento). */
    public static void objetivo(double x, double y) {
        circulo(x, y, 2, PanelsField.INSTANCE.getTRANSPARENT(), MIEL, 2);
    }

    /** Dibuja todo de una vez (hives, robot y torreta) y lo envía. Para los autónomos. */
    public static void dibujarTodo(com.pedropathing.math.Pose r, double anguloTorreta,
                                   HiveSubsystem.Alliance alianza, HiveSubsystem.Hive actual) {
        hives(alianza, actual);
        robot(r.x(), r.y(), r.heading());
        double[] piv = PoseMath.rot(r.heading(),
                org.firstinspires.ftc.teamcode.utilidades.TurretConstants.PIVOT_FWD,
                org.firstinspires.ftc.teamcode.utilidades.TurretConstants.PIVOT_LEFT);
        torreta(r.x() + piv[0], r.y() + piv[1], r.heading() + anguloTorreta);
        enviar();
    }

    /** Envía el dibujo a Panels. Llamar una vez por ciclo, al final. */
    public static void enviar() {
        field.update();
    }
}
