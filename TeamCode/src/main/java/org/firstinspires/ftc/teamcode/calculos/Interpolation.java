package org.firstinspires.ftc.teamcode.calculos;

import org.firstinspires.ftc.teamcode.subsystems.Angulador;
import org.firstinspires.ftc.teamcode.subsystems.shooter;

import com.bylazar.configurables.annotations.Configurable;
import com.seattlesolvers.solverslib.command.SubsystemBase;
import com.seattlesolvers.solverslib.util.InterpLUT;

/**
 * Tablas de tiro: distancia (pulgadas) -> RPM, posición del angulador (servo 0 a 1) y tiempo de vuelo (s).
 * ¡Los valores son EJEMPLOS! Mide los tuyos disparando con el robot quieto a cada distancia.
 */
@Configurable
public class Interpolation extends SubsystemBase {

    // ---- AJUSTE para probar la tabla ----
    // Dispara con la tabla (B o gatillo derecho). Si no entra, suma/resta aquí en Panels y vuelve a disparar.
    // Cuando entre, anota DistVirtual, "Tabla RPM" y "Tabla angulador" de la telemetría y pon esos valores en la tabla.
    // Regrésalos a 0 al terminar.
    public static double AJUSTE_RPM = 0;
    public static double AJUSTE_ANGULADOR = 0;

    // ---- Compensación de RPM con el angulador ----
    // Cada pieza le quita RPM a la rueda y las siguientes caen cortas. Mientras la rueda va lenta,
    // se SUBE el angulador para que la pieza llegue igual:
    //   angulador = tabla(distancia) + K_ANG * (RPM objetivo - RPM reales)
    /** true = compensa la caída de RPM con el angulador. */
    public static boolean COMPENSAR_RPM = true;
    /** Posición del servo del angulador por cada RPM que falta. Ej.: faltan 300 RPM * 0.00004 = +0.012. */
    public static double K_ANG = 0.00004;   // posición del servo (0-1) por RPM que falta (faltan 300 RPM -> +0.012)
    /** Máximo que puede sumar la compensación (posición del servo, 0-1). */
    public static double COMP_MAX_TICKS = 0.04;   // (el nombre se quedó por compatibilidad)
    /** Si faltan más RPM que esto, el shooter apenas está acelerando: no se compensa (no hay pieza en el aire). */
    public static double RPM_MAX_COMPENSAR = 300;   // medido: al disparar la rueda pierde ~200 RPM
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
        // MEDIDO (2 Dic) en 39.1 y 52.7. Los demás son ESTIMADOS con una recta: pruébalos y corrígelos.
        // Fuera de este rango la tabla se queda en el valor del extremo.

        // 1950 RPM FIJAS: solo cambia el angulador según la distancia

        rpmLUT.add(30, 1950);
        rpmLUT.add(41.76, 1950);
        rpmLUT.add(52.09, 1950);
        rpmLUT.add(70, 1950);

        // distancia (in), posición del servo del angulador (0 a 1) con 1950 RPM.
        // MEDIDOS: 41.76 y 52.09. Los demás son EST
        // IMADOS con una recta: pruébalos y corrígelos.
        // (Se quitó el 0.12 a 39.1 in: era de antes de fijar las 1950 RPM.)
        angleLUT.add(27, 0.22);
        angleLUT.add(30, 0.234);     // estimado
        angleLUT.add(35, 0.240);     // estimado
        angleLUT.add(39, 0.26);     // estimado
        angleLUT.add(41.76, 0.27);   // medido
        angleLUT.add(47, 0.241);     // estimado
        angleLUT.add(52.09, 0.23);   // medido
        angleLUT.add(60, 0.19);     // estimado
        angleLUT.add(70, 0.178);     // estimado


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

    public double getRpm(double dist) { return rpmLUT.get(clamp(dist)) + AJUSTE_RPM; }

    public double getAngulador(double dist) {
        return Math.max(0, Math.min(1, angleLUT.get(clamp(dist)) + AJUSTE_ANGULADOR));
    }

    public double getTiempoVuelo(double dist) { return tiempoVueloLUT.get(clamp(dist)); }

    private double ultimaCompensacion = 0;

    /**
     * Ticks que se suman al angulador por la falta de RPM.
     * Supone que MÁS posición = tiro MÁS lejos (como en angleLUT). Si en tu robot es al revés, pon K_ANG negativo.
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
