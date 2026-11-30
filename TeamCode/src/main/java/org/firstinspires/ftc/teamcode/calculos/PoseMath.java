package org.firstinspires.ftc.teamcode.calculos;

/**
 * Matemática de pose para una cámara montada en una torreta.
 * Sin dependencias de Pedro, Limelight ni hardware.
 *
 * Convenciones:
 *  - Ángulos en radianes, antihorario positivo.
 *  - Vectores en (adelante, izquierda), en pulgadas.
 *  - Marco Pedro: origen en la esquina de la cancha, pulgadas.
 *  - Marco FTC (Limelight): origen en el centro de la cancha, metros.
 */
public final class PoseMath {
    private PoseMath() {}

    private static final double M_TO_IN = 39.3701;

    /** Rota el vector (adelante, izquierda) un ángulo th. Devuelve {x, y}. */
    public static double[] rot(double th, double fwd, double left) {
        return new double[] {
                fwd * Math.cos(th) - left * Math.sin(th),
                fwd * Math.sin(th) + left * Math.cos(th)
        };
    }

    /**
     * Marco FTC (centro, metros) -> marco Pedro (esquina, pulgadas).
     * VERIFICAR en la cancha: es una suposición de cómo se relacionan los ejes.
     * Si no coincide, ajusta aquí o usa el conversor de Pedro.
     */
    public static double[] ftcToPedro(double xMeters, double yMeters) {
        double xf = xMeters * M_TO_IN;
        double yf = yMeters * M_TO_IN;
        return new double[] { yf + 72, -xf + 72 };
    }

    /** Heading Pedro -> FTC (rad). Debe ser coherente con ftcToPedro. */
    public static double headingPedroToFtc(double h) {
        return h + Math.PI / 2;
    }

    /**
     * Posición de la cámara dada la pose del robot (útil para pruebas).
     * C = R + Rot(h)*P + Rot(h + a)*Q
     *
     * rx, ry : posición del origen de odometría del robot
     * h      : heading del robot
     * a      : ángulo de la torreta respecto al robot
     * pf, pl : eje de la torreta respecto al origen de odometría (adelante, izquierda)
     * cf, cl : cámara respecto al eje de la torreta (adelante, izquierda)
     */
    public static double[] cameraFromRobot(double rx, double ry, double h, double a,
                                           double pf, double pl, double cf, double cl) {
        double[] p = rot(h, pf, pl);
        double[] q = rot(h + a, cf, cl);
        return new double[] { rx + p[0] + q[0], ry + p[1] + q[1] };
    }

    /**
     * Posición del robot dada la de la cámara.
     * R = C - Rot(h + a)*Q - Rot(h)*P
     */
    public static double[] robotFromCamera(double cx, double cy, double h, double a,
                                           double pf, double pl, double cf, double cl) {
        double[] p = rot(h, pf, pl);
        double[] q = rot(h + a, cf, cl);
        return new double[] { cx - q[0] - p[0], cy - q[1] - p[1] };
    }

    /**
     * Ángulo que debe tener la torreta (respecto al robot) para mirar un punto de la cancha.
     * rx, ry, h : pose del robot (marco Pedro)
     * tx, ty    : punto objetivo (marco Pedro)
     * pf, pl    : eje de la torreta respecto al origen de odometría (adelante, izquierda)
     */
    public static double turretAngleToTarget(double rx, double ry, double h,
                                             double tx, double ty,
                                             double pf, double pl) {
        double[] p = rot(h, pf, pl);
        double px = rx + p[0], py = ry + p[1];
        double campo = Math.atan2(ty - py, tx - px); // ángulo en la cancha
        return campo - h;                            // Turrent.setTarget lo normaliza
    }
}
