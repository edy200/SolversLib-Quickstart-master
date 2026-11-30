package org.firstinspires.ftc.teamcode.calculos;

import org.firstinspires.ftc.teamcode.utilidades.TurretConstants;

import com.bylazar.configurables.annotations.Configurable;
import com.pedropathing.math.Pose;
import com.pedropathing.math.Velocity;
import com.seattlesolvers.solverslib.command.SubsystemBase;

import java.util.function.Supplier;

/**
 * Disparo en movimiento: calcula una "meta virtual".
 *
 * Si el robot se mueve, la pieza sale con la velocidad del robot y se desvía.
 * Para compensarlo se apunta a: meta - velocidadTorreta * tiempoDeVuelo.
 * Como el tiempo de vuelo depende de la distancia (y la distancia de la meta virtual),
 * se repite el cálculo unas veces hasta que converge.
 *
 * Todo en el marco Pedro: pulgadas, radianes, in/s. vx, vy del Pinpoint son field-centric.
 */
@Configurable
public class TiroEnMovimiento extends SubsystemBase {

    public static boolean ACTIVO = true;    // false = apunta directo a la meta (sin compensar)
    public static double LATENCIA_S = 0.07; // retraso entre leer la pose y que la pieza salga
    public static int ITERACIONES = 3;

    private final Supplier<Pose> robotPose;
    private final Supplier<Velocity> robotVel;
    private final Supplier<Pose> meta;
    private final Interpolation interp;

    private Pose metaVirtual = new Pose(0, 0, 0);
    private Pose robotFuturo = new Pose(0, 0, 0);
    private double distancia = 0;
    private double tiempoVuelo = 0;

    public TiroEnMovimiento(Supplier<Pose> robotPose, Supplier<Velocity> robotVel,
                            Supplier<Pose> meta, Interpolation interp) {
        this.robotPose = robotPose;
        this.robotVel = robotVel;
        this.meta = meta;
        this.interp = interp;
    }

    @Override
    public void periodic() {
        Pose r = robotPose.get();
        Pose m = meta.get();
        Velocity v = ACTIVO ? robotVel.get() : Velocity.zero();

        // 1. Compensar latencia: dónde va a estar el robot en LATENCIA_S
        double x = r.x() + v.vx * LATENCIA_S;
        double y = r.y() + v.vy * LATENCIA_S;
        double h = r.heading() + v.omega * LATENCIA_S;
        robotFuturo = new Pose(x, y, h);

        // 2. Posición y velocidad del eje de la torreta (v = v_robot + ω × r)
        double[] off = PoseMath.rot(h, TurretConstants.PIVOT_FWD, TurretConstants.PIVOT_LEFT);
        double tx = x + off[0], ty = y + off[1];
        double tvx = v.vx - v.omega * off[1];
        double tvy = v.vy + v.omega * off[0];

        // 3. Meta virtual iterativa
        double mvx = m.x(), mvy = m.y(), tof = 0;
        for (int i = 0; i < ITERACIONES; i++) {
            tof = interp.getTiempoVuelo(Math.hypot(mvx - tx, mvy - ty));
            mvx = m.x() - tvx * tof;
            mvy = m.y() - tvy * tof;
        }

        metaVirtual = new Pose(mvx, mvy, 0);
        distancia = Math.hypot(mvx - tx, mvy - ty);
        tiempoVuelo = tof;
    }

    /** Punto al que debe apuntar la torreta. */
    public Pose getMetaVirtual() { return metaVirtual; }

    /** Pose del robot adelantada por la latencia (úsala para apuntar, junto con la meta virtual). */
    public Pose getRobotFuturo() { return robotFuturo; }

    /** Distancia de la torreta a la meta virtual: úsala en las tablas de RPM y angulador. */
    public double getDistancia() { return distancia; }

    public double getTiempoVuelo() { return tiempoVuelo; }
}
