package org.firstinspires.ftc.teamcode.subsystems;

import com.bylazar.configurables.annotations.Configurable;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;
import com.seattlesolvers.solverslib.command.Command;
import com.seattlesolvers.solverslib.command.Commands;
import com.seattlesolvers.solverslib.command.SubsystemBase;

import java.util.function.DoubleSupplier;

/**
 * Angulador con un servo REV de posición ("servo1"), igual que el servo del spindexer:
 * todas las posiciones son de 0 a 1 (0 = un extremo, 1 = el otro, 0.5 = la mitad).
 *
 * Calibración: Y del gamepad 2 manda el servo a POS_CERO; con el servo ahí, monta el brazo del angulador.
 * La posición SIEMPRE queda entre LIMITE_MIN y LIMITE_MAX (0 a 1).
 * Este servo no tiene encoder: atTarget() estima cuándo llegó con la velocidad del servo.
 */
@Configurable
public class Angulador extends SubsystemBase {
    private final Servo s1;

    /** Posición de "cero" del angulador (botón Y del gamepad 2). */
    public static double POS_CERO = 0.05;
    /** Posición a la que va con X del gamepad 2. Cámbiala en Panels y presiona X. */
    public static double POS_BOTON = 0.11;
    /** Dirección del servo. */
    public static boolean INVERTIR_SERVO = false;

    /** Límites de la posición del servo (0 a 1). Nunca se manda nada fuera de este rango. */
    public static double LIMITE_MIN = 0.0;
    public static double LIMITE_MAX = 1.0;

    /** Tiempo que tarda el servo en ir de 0 a 1 (ms), para estimar cuándo llegó. REV ~ 270° a 0.2 s/60° = 900 ms. */
    public static double MS_RECORRIDO_COMPLETO = 950;
    /** Tiempo extra tras un movimiento (ms), por si el servo va cargado. */
    public static double MARGEN_MS = 40;
    /** Cambios menores a esto no reinician la espera (la compensación de RPM mueve poquito cada ciclo). */
    public static double TOL = 0.004;

    // Posiciones de los botones (0 a 1). Se cambian en vivo desde Panels.
    public static double POS_HOME = 0.05;   // al soltar DPAD_UP / DPAD_DOWN (gamepad 1)
    public static double POS_B = 0.02;
    public static double POS_UP = 0.07;    // DPAD_UP (gamepad 1)
    public static double POS_DOWN = 0.15;  // DPAD_DOWN (gamepad 1)

    // MODO PRUEBA: con MODO_PRUEBA = true, cada vez que CAMBIAS TARGET_PRUEBA (0 a 1) el angulador va ahí.
    public static boolean MODO_PRUEBA = false;
    public static double TARGET_PRUEBA = 0;
    private double ultimoTargetPrueba = Double.NaN;

    private double target = 0;
    private long llegaEnMs = 0;

    public Angulador(HardwareMap hard) {
        s1 = hard.get(Servo.class, "servo1");
    }

    /** Limita una posición entre LIMITE_MIN y LIMITE_MAX (y siempre dentro de 0 a 1). */
    public static double limitar(double pos) {
        double min = Math.max(0, Math.min(LIMITE_MIN, LIMITE_MAX));
        double max = Math.min(1, Math.max(LIMITE_MIN, LIMITE_MAX));
        return Math.max(min, Math.min(max, pos));
    }

    /** Manda el angulador a una posición (0 a 1). */
    public void setTarget(double pos) {
        pos = limitar(pos);
        double cambio = Math.abs(pos - target);
        if (cambio > TOL || System.currentTimeMillis() >= llegaEnMs) {
            long espera = (long) (cambio * MS_RECORRIDO_COMPLETO + (cambio > TOL ? MARGEN_MS : 0));
            llegaEnMs = Math.max(llegaEnMs, System.currentTimeMillis() + espera);
        }
        target = pos;
    }

    /** Va a POS_CERO (calibración). */
    public void irACero() { setTarget(POS_CERO); }

    public double getTarget() { return target; }

    /** Sin encoder: la posición "actual" es la última que se mandó (0 a 1). */
    public double getAngle() { return target; }

    /** true cuando ya pasó el tiempo estimado para que el servo llegue. */
    public boolean atTarget() {
        return System.currentTimeMillis() >= llegaEnMs;
    }

    @Override
    public void periodic() {
        s1.setDirection(INVERTIR_SERVO ? Servo.Direction.REVERSE : Servo.Direction.FORWARD);
        if (MODO_PRUEBA && TARGET_PRUEBA != ultimoTargetPrueba) {
            setTarget(TARGET_PRUEBA);
            ultimoTargetPrueba = TARGET_PRUEBA;
        } else if (!MODO_PRUEBA) {
            ultimoTargetPrueba = Double.NaN;
        }
        s1.setPosition(target);
    }

    public Command MoveToServo(double pos) {
        return Commands.runOnce(() -> setTarget(pos));
    }

    /** Lee la posición AL EJECUTARSE: úsalo con variables que cambias en Panels. */
    public Command MoveToServo(DoubleSupplier pos) {
        return Commands.runOnce(() -> setTarget(pos.getAsDouble()));
    }

    /** Comando: va a POS_CERO (botón de calibración). */
    public Command IrACero() {
        return Commands.runOnce(this::irACero);
    }
}
