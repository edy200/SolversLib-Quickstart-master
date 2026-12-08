package org.firstinspires.ftc.teamcode.subsystems;

import com.bylazar.configurables.annotations.Configurable;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.seattlesolvers.solverslib.command.Command;
import com.seattlesolvers.solverslib.command.Commands;
import com.seattlesolvers.solverslib.command.SubsystemBase;

/**
 * Rampa con 2 servos de GIRO CONTINUO que funciona POR TIEMPO (no tiene sensor de posición):
 *   SubirCmd(): gira hacia arriba TIEMPO_SUBIR_MS y se detiene.
 *   BajarCmd(): gira hacia abajo TIEMPO_BAJAR_MS y se detiene.
 *
 * Los servos están enfrentados, así que uno va INVERTIDO (INVERTIR_R = true) para que los dos empujen
 * hacia el mismo lado. Nombres en la configuración del robot: "rampaL" y "rampaR" (tipo Continuous Rotation Servo).
 * Si no existen en la configuración, la rampa simplemente no hace nada (el OpMode no truena).
 */
@Configurable
public class Rampa extends SubsystemBase {

    /** Potencia de los servos (0 a 1). */
    public static double VEL = 1.0;
    /** Cuánto tiempo gira para SUBIR la rampa (ms). */
    public static long TIEMPO_SUBIR_MS = 800;
    /** Cuánto tiempo gira para BAJAR la rampa (ms). */
    public static long TIEMPO_BAJAR_MS = 800;

    /** Dirección de cada servo. Uno debe estar invertido respecto al otro. */
    public static boolean INVERTIR_L = false;
    public static boolean INVERTIR_R = true;
    /** Si al "subir" la rampa baja, cámbialo (invierte los dos a la vez). */
    public static boolean INVERTIR_SENTIDO = false;

    private final CRServo servoL, servoR;
    private double potencia = 0;

    public Rampa(HardwareMap hw) {
        servoL = hw.tryGet(CRServo.class, "rampaL");
        servoR = hw.tryGet(CRServo.class, "rampaR");
    }

    /** true si los dos servos existen en la configuración. */
    public boolean disponible() {
        return servoL != null && servoR != null;
    }

    public void subir() { potencia = VEL; }

    public void bajar() { potencia = -VEL; }

    public void detener() { potencia = 0; }

    public double getPotencia() { return potencia; }

    @Override
    public void periodic() {
        if (!disponible()) return;
        servoL.setDirection(INVERTIR_L ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
        servoR.setDirection(INVERTIR_R ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
        double p = INVERTIR_SENTIDO ? -potencia : potencia;
        servoL.setPower(p);
        servoR.setPower(p);
    }

    /** Sube la rampa durante TIEMPO_SUBIR_MS y se detiene (aunque se cancele). */
    public Command SubirCmd() {
        return Commands.defer(() -> Commands.startEnd(this::subir, this::detener, this)
                .raceWith(Commands.waitMillis(TIEMPO_SUBIR_MS)), java.util.Collections.<com.seattlesolvers.solverslib.command.Subsystem>singletonList(this));
    }

    /** Baja la rampa durante TIEMPO_BAJAR_MS y se detiene (aunque se cancele). */
    public Command BajarCmd() {
        return Commands.defer(() -> Commands.startEnd(this::bajar, this::detener, this)
                .raceWith(Commands.waitMillis(TIEMPO_BAJAR_MS)), java.util.Collections.<com.seattlesolvers.solverslib.command.Subsystem>singletonList(this));
    }
}
