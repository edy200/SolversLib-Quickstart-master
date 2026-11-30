package org.firstinspires.ftc.teamcode.subsystems;

import static java.lang.Boolean.FALSE;

import com.bylazar.configurables.annotations.Configurable;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.seattlesolvers.solverslib.command.Command;
import com.seattlesolvers.solverslib.command.Commands;
import com.seattlesolvers.solverslib.command.SubsystemBase;
import com.seattlesolvers.solverslib.hardware.motors.MotorEx;
import com.seattlesolvers.solverslib.hardware.servos.ServoEx;

import java.util.function.DoubleSupplier;

@Configurable
public class Angulador extends SubsystemBase {
    private final ServoEx s1;
    private final MotorEx in1;

    public static double TOL = 15;     // ticks
    public static double kP = 0.002;  // sube hasta que llegue rápido sin pasarse

    /** Dirección del servo. Si el angulador se aleja del target en vez de acercarse, cámbialo. */
    public static boolean INVERTIR_SERVO = false;

    /** Invierte la lectura del encoder (no cambia la dirección del motor del intake). */
    public static boolean INVERTIR_ENCODER = false;

    // Posiciones de los botones (ticks). Se cambian en vivo desde Panels.
    public static double POS_HOME = 0;      // al soltar DPAD_UP / DPAD_DOWN
    public static double POS_B = 100;       // botón B
    public static double POS_UP = 865;      // DPAD_UP
    public static double POS_DOWN = 1500;   // DPAD_DOWN

    // MODO PRUEBA: con MODO_PRUEBA = true, cada vez que CAMBIAS TARGET_PRUEBA el angulador va ahí.
    // Solo actúa cuando cambia el valor, así que no bloquea los botones ni las rutinas.
    public static boolean MODO_PRUEBA = false;
    public static double TARGET_PRUEBA = 0;
    private double ultimoTargetPrueba = Double.NaN;

    private double target = 0;
    private boolean active = false;

    public Angulador(HardwareMap hard) {
        in1 = new MotorEx(hard, "spin");
        s1 = new ServoEx(hard, "servo1");
    }

    public double getPosition() {          // ticks reales
        double ticks = in1.getCurrentPosition();
        return INVERTIR_ENCODER ? -ticks : ticks;
    }

    public double getTarget() {
        return target;
    }

    public double getAngle() {             // para telemetría: lo mismo, pero ahora sí es posición real
        return getPosition();
    }

    public void setTarget(double ticks) {
        target = ticks;
        active = true;
    }

    public boolean atTarget() {
        return Math.abs(target - getPosition()) <= TOL;
    }

    public void stop() {
        active = false;
        s1.set(0.5);
    }

    @Override
    public void periodic() {
        s1.setInverted(INVERTIR_SERVO);
        if (MODO_PRUEBA && TARGET_PRUEBA != ultimoTargetPrueba) {
            setTarget(TARGET_PRUEBA);
            ultimoTargetPrueba = TARGET_PRUEBA;
        } else if (!MODO_PRUEBA) {
            ultimoTargetPrueba = Double.NaN;
        }
        if (!active) return;

        double error = target - getPosition();
        if (Math.abs(error) <= TOL) {
            s1.set(0.5);                   // parado
            return;
        }

        double out = Math.max(-1, Math.min(1, kP * error));

        s1.set(0.5 + out * 0.5);           // 0.5 = parado, 1 = máximo sentido +, 0 = máximo sentido -
    }

    public Command MoveToServo(double pose) {
        return Commands.runOnce(() -> setTarget(pose));
    }

    /** Lee la posición AL EJECUTARSE: úsalo con variables que cambias en Panels. */
    public Command MoveToServo(DoubleSupplier pose) {
        return Commands.runOnce(() -> setTarget(pose.getAsDouble()));
    }
}