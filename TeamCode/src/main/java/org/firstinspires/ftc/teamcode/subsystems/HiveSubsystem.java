package org.firstinspires.ftc.teamcode.subsystems;

import com.bylazar.configurables.annotations.Configurable;
import com.pedropathing.math.Pose;
import org.firstinspires.ftc.teamcode.utilidades.TurretConstants;
import org.firstinspires.ftc.teamcode.calculos.PoseMath;
import com.seattlesolvers.solverslib.command.SubsystemBase;

import java.util.function.Supplier;

/**
 * Guarda los hives (x, y y los IDs de sus tags) y elige el más cercano
 * a la odometría, con histéresis para que no oscile entre dos.
 *
 * x, y en pulgadas, en el MISMO marco que usa Pedro (origen en la esquina de la cancha).
 * Cada hive puede tener cualquier cantidad de tags (aquí 4).
 */
@Configurable
public class HiveSubsystem extends SubsystemBase {





    public enum Alliance { RED, BLUE }

    public static class Hive {
        public final double x, y;
        public final int[] tags;
        public Hive(double x, double y, int... tags) {
            this.x = x; this.y = y; this.tags = tags;
        }
    }

    // El ROJO DE ABAJO se deja en (58, 51), que es el que está bien en la cancha real.
    // Los demás guardan la MISMA separación entre hives que se midió en el dibujo de Panels
    // (medidos: rojo (59, 61) y (59, 88), azul (85.5, 56) y (85.5, 83)), movidos -1 in en X y -10 in en Y.
    // Siguen siendo simétricos por rotación 180°, ahora alrededor de (71.25, 62).
    private static final Hive[] RED_HIVES = {
            new Hive(58, 51, 34, 35, 36, 37),     // rojo abajo (el bueno)
            new Hive(58, 88, 30, 31, 32, 33)      // rojo arriba
    };
    private static final Hive[] BLUE_HIVES = {
            new Hive(84.5, 46, 38, 39, 40, 41),   // azul abajo
            new Hive(84.5, 73, 42, 43, 44, 45)    // azul arriba
    };

    /** Margen en pulgadas: solo cambia de hive si el nuevo es claramente más cercano. */
    public static double HYSTERESIS_IN = 6.0;

    private final Supplier<Pose> robotPose;
    private Alliance alliance = Alliance.RED;
    private Hive current;
    private boolean changed = false;

    public HiveSubsystem(Supplier<Pose> robotPose) {
        this.robotPose = robotPose;
        current = RED_HIVES[0];
    }

    public void setAlliance(Alliance a) {
        alliance = a;
        current = null; // fuerza a elegir de nuevo
        changed = true;
    }

    public Alliance getAlliance() { return alliance; }

    /** Hives de una alianza (para dibujarlos). */
    public static Hive[] getHives(Alliance a) {
        return a == Alliance.RED ? RED_HIVES : BLUE_HIVES;
    }

    private Hive[] mine() {
        return alliance == Alliance.RED ? RED_HIVES : BLUE_HIVES;
    }

    /** Posición del eje de la TORRETA en la cancha (robot + PIVOT rotado por el heading). */
    private double[] torreta() {
        Pose r = robotPose.get();
        double[] off = PoseMath.rot(r.heading(), TurretConstants.PIVOT_FWD, TurretConstants.PIVOT_LEFT);
        return new double[] { r.x() + off[0], r.y() + off[1] };
    }

    @Override
    public void periodic() {
        double[] t = torreta();
        Hive[] hives = mine();

        Hive best = hives[0];
        double bestDist = Double.MAX_VALUE;
        for (Hive h : hives) {
            double d = Math.hypot(h.x - t[0], h.y - t[1]);
            if (d < bestDist) { bestDist = d; best = h; }
        }

        if (current != null) {
            double dc = Math.hypot(current.x - t[0], current.y - t[1]);
            if (dc - bestDist < HYSTERESIS_IN) best = current;
        }

        if (best != current) { current = best; changed = true; }
    }

    public Hive getCurrent() { return current; }

    /** IDs de los tags del hive actual. */
    public int[] getTags() { return current.tags; }

    /** Punto objetivo como Pose (el heading no importa, va en 0). */
    public Pose getPose() { return new Pose(current.x, current.y, 0); }

    /** Distancia del eje de la TORRETA al hive (pulgadas). */
    public double getDistance() {
        double[] t = torreta();
        return Math.hypot(current.x - t[0], current.y - t[1]);
    }

    /** true una sola vez cuando cambió el hive o la alianza. Úsalo para resetear la corrección de visión. */
    public boolean consumeChanged() {
        boolean c = changed;
        changed = false;
        return c;
    }
}