package org.firstinspires.ftc.teamcode.calculos;

import org.firstinspires.ftc.teamcode.subsystems.Angulador;
import org.firstinspires.ftc.teamcode.subsystems.shooter;

import com.bylazar.configurables.annotations.Configurable;
import com.seattlesolvers.solverslib.command.SubsystemBase;
import com.seattlesolvers.solverslib.util.InterpLUT;

/**
 * Tablas de tiro: distancia (pulgadas) -> RPM, posición del angulador (ticks) y tiempo de vuelo (s).
 * ¡Los valores son EJEMPLOS! Mide los tuyos disparando con el robot quieto a cada distancia.
 */
@Configurable
public class Interpolation extends SubsystemBase {

    // ---- Compensación de RPM con el angulador ----
    // Cada pieza le quita RPM a la rueda y las siguientes caen cortas. Mientras la rueda va lenta,
    // se SUBE el angulador para que la pieza llegue igual:
    //   angulador = tabla(distancia) + K_ANG * (RPM objetivo - RPM reales)
    /** true = compensa la caída de RPM con el angulador. */
    public static boolean COMPENSAR_RPM = true;
    /** Ticks de angulador por cada RPM que falta. Ej.: faltan 300 RPM * 0.5 = +150 ticks. */
    public static double K_ANG = 0.5;
    /** Máximo de ticks que puede sumar la compensación. */
    public static double COMP_MAX_TICKS = 300;
    /** Si faltan más RPM que esto, el shooter apenas está acelerando: no se compensa (no hay pieza en el aire). */
    public static double RPM_MAX_COMPENSAR = 800;
    /** true = también BAJA el angulador si la rueda va más rápido de lo pedido. */
    public static boolean COMPENSAR_SI_SOBRA = false;

    private final Angulador angle;
    private final shooter shot;

    private final InterpLUT rpmLUT = new InterpLUT();
    private final InterpLUT angleLUT = new InterpLUT();
    private final InterpLUT tiempoVueloLUT = new InterpLUT();

    public static final double DIST_MIN = 2, DIST_MAX = 120;

    public Interpolation(Angulador Angulator, shooter Shot) {
        this.angle = Angulator;
        this.shot = Shot;

        // distancia (in), RPM del shooter
        rpmLUT.add(24, 2800);
        rpmLUT.add(48, 3200);
        rpmLUT.add(72, 3600);
        rpmLUT.add(96, 4000);
        rpmLUT.add(120, 4400);

        // distancia (in), posición del angulador (ticks)
        angleLUT.add(24, 200);
        angleLUT.add(48, 500);
        angleLUT.add(72, 865);
        angleLUT.add(96, 1200);
        angleLUT.add(120, 1500);

        // distancia (in), tiempo de vuelo de la pieza (s)
        tiempoVueloLUT.add(24, 0.30);
        tiempoVueloLUT.add(48, 0.40);
        tiempoVueloLUT.add(72, 0.50);
        tiempoVueloLUT.add(96, 0.60);
        tiempoVueloLUT.add(120, 0.70);

        rpmLUT.createLUT();
        angleLUT.createLUT();
        tiempoVueloLUT.createLUT();
    }

    private static double clamp(double d) {
        return Math.max(DIST_MIN, Math.min(DIST_MAX, d));
    }

    public double getRpm(double dist) { return rpmLUT.get(clamp(dist)); }

    public double getAngulador(double dist) { return angleLUT.get(clamp(dist)); }

    public double getTiempoVuelo(double dist) { return tiempoVueloLUT.get(clamp(dist)); }

    private double ultimaCompensacion = 0;

    /**
     * Ticks que se suman al angulador por la falta de RPM.
     * Supone que MÁS ticks = tiro MÁS lejos (como en angleLUT). Si en tu robot es al revés, pon K_ANG negativo.
     */
    public double compensacion(double rpmObjetivo) {
        if (!COMPENSAR_RPM) return 0;
        double falta = rpmObjetivo - shot.GetRpm();
        if (falta > RPM_MAX_COMPENSAR) return 0;          // todavía está acelerando
        if (falta < 0 && !COMPENSAR_SI_SOBRA) return 0;
        double comp = K_ANG * falta;
        return Math.max(-COMP_MAX_TICKS, Math.min(COMP_MAX_TICKS, comp));
    }

    /** Ticks que sumó la compensación la última vez (para verlo en Panels). */
    public double getUltimaCompensacion() { return ultimaCompensacion; }

    /** Pone RPM y angulador según la distancia, compensando la caída de RPM con el angulador. */
    public void aplicar(double dist) {
        double rpm = getRpm(dist);
        shot.SetSpeed(rpm);
        ultimaCompensacion = compensacion(rpm);
        angle.setTarget(getAngulador(dist) + ultimaCompensacion);
    }
}
