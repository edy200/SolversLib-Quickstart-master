package org.firstinspires.ftc.teamcode.subsystems;

import com.bylazar.configurables.annotations.Configurable;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.Range;
import com.seattlesolvers.solverslib.command.Command;
import com.seattlesolvers.solverslib.command.Commands;
import com.seattlesolvers.solverslib.command.SubsystemBase;
import com.seattlesolvers.solverslib.controller.PIDController;
import com.seattlesolvers.solverslib.hardware.servos.ServoEx;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.calculos.PoseMath;
import org.firstinspires.ftc.teamcode.utilidades.TurretConstants;

import java.util.function.Supplier;

/**
 * Torreta con 2 servos (ServoEx de SolversLib) y un encoder relativo.
 *
 * Servos: 0.5 = parado, 1 = gira a la derecha, 0 = gira a la izquierda.
 * Convención del ángulo: radianes respecto al robot, 0 = frente, antihorario positivo (igual que Pedro).
 */
@Configurable
public class Turrent extends SubsystemBase {

    // ---- Ajustes ----
    public static double kP = 1.2, kD = 0.05, kS = 0.05;
    public static double TICKS_PER_REV = 8192;               // VERIFICAR el tuyo
    public static double ENCODER_TO_TURRET = 2.38095238095;  // vueltas del encoder por 1 vuelta de torreta

    /** Corrección fija (grados) que se suma al apuntar al hive. + = más a la izquierda, - = más a la derecha. */
    public static double OFFSET_APUNTADO_DEG = 0;

    /**
     * true = invierte el ángulo con el que apunta al hive (espejo: izquierda <-> derecha),
     * SIN cambiar el control de la torreta (no hace que gire sin parar).
     * Para que apunte al lado CONTRARIO (180°), usa OFFSET_APUNTADO_DEG = 180.
     */
    public static boolean INVERTIR_APUNTADO = false;

    public static double MIN_DEG = -170;  // límite negativo
    public static double MAX_DEG = 170;   // límite positivo

    // INVERT_ENCODER y POWER_POSITIVE_IS_RIGHT se cambian SIEMPRE JUNTOS:
    //  - si solo cambias uno, la torreta da vueltas sin parar;
    //  - si cambias los dos, la torreta sigue frenando bien pero apunta al lado contrario (espejo).
    // Prueba: con LB (120°) la torreta debe girar a la IZQUIERDA del robot (antihorario visto desde arriba).
    public static boolean INVERT_ENCODER = false; // true si al girar antihorario el ángulo baja
    public static boolean INVERT_SERVO_L = false; // invierte el servo izquierdo
    public static boolean INVERT_SERVO_R = false; // true si los servos están enfrentados
    public static boolean POWER_POSITIVE_IS_RIGHT = false; // true: potencia + -> servo hacia 1 (derecha)

    /** Seguridad: si la torreta pasa de este ángulo (grados) se detienen los servos para no enredar cables. */
    public static double LIMITE_SEGURIDAD_DEG = 200;

    private final ServoEx servoL, servoR;
    private boolean bloqueada = false;
    private final DcMotorEx enc;
    private final PIDController pid = new PIDController(kP, 0, kD);

    private int zeroTicks;
    private double targetRad = 0;

    public Turrent(HardwareMap hw) {
        servoL = new ServoEx(hw, "turretL");
        servoR = new ServoEx(hw, "turretR");
        servoL.setInverted(INVERT_SERVO_L);
        servoR.setInverted(INVERT_SERVO_R);

        enc = hw.get(DcMotorEx.class, "intake");
        calibrateZero(); // la torreta debe iniciar mirando al frente
    }

    /** Declara la posición actual como 0° (mirando al frente). */
    public void calibrateZero() {
        zeroTicks = enc.getCurrentPosition();
    }

    /** Ángulo actual de la torreta en radianes. */
    public double getAngle() {
        double revs = (enc.getCurrentPosition() - zeroTicks) / TICKS_PER_REV;
        double rad = (revs / ENCODER_TO_TURRET) * 2 * Math.PI;
        return INVERT_ENCODER ? -rad : rad;
    }

    /**
     * Restaura el ángulo guardado: hace que la posición ACTUAL de la torreta valga "ticks" desde su cero.
     * Se usa al empezar el TeleOp después del autónomo (la torreta no debe moverse a mano entre los dos).
     */
    public void restaurarTicks(int ticks) {
        zeroTicks = enc.getCurrentPosition() - ticks;
    }

    /** Ticks crudos del encoder desde el cero (para diagnosticar). */
    public int getTicks() {
        return enc.getCurrentPosition() - zeroTicks;
    }

    /** true si se detuvo por pasar LIMITE_SEGURIDAD_DEG. */
    public boolean isBloqueada() {
        return bloqueada;
    }

    public double getAngleDeg() {
        return Math.toDegrees(getAngle());
    }

    public void setTarget(double rad) {
        double min = Math.toRadians(MIN_DEG);
        double max = Math.toRadians(MAX_DEG);

        rad = AngleUnit.normalizeRadians(rad); // equivalente entre -180° y 180°

        if (rad >= min && rad <= max) {
            targetRad = rad;
            return;
        }

        // Fuera del rango: va al límite más cercano medido POR EL CÍRCULO.
        // Ej.: 185° equivale a -175°, así que el límite más cercano es -170°, no +170°.
        double dMax = Math.abs(AngleUnit.normalizeRadians(rad - max));
        double dMin = Math.abs(AngleUnit.normalizeRadians(rad - min));
        targetRad = (dMax <= dMin) ? max : min;
    }

    public void setTargetDeg(double deg) {
        setTarget(Math.toRadians(deg));
    }

    public double getTargetDeg() {
        return Math.toDegrees(targetRad);
    }

    public double getErrorDeg() {
        return Math.toDegrees(Math.abs(targetRad - getAngle()));
    }

    public boolean atTarget(double tolDeg) {
        return getErrorDeg() < tolDeg;
    }

    /** Convierte potencia (-1..1) a posición de servo: 0.5 parado, 1 derecha, 0 izquierda. */
    private double powerToServo(double power) {
        power = Range.clip(power, -1, 1);
        double dir = POWER_POSITIVE_IS_RIGHT ? 1 : -1;
        return 0.5 + dir * power * 0.5;
    }

    private void setServos(double power) {
        double pos = powerToServo(power);
        servoL.set(pos);
        servoR.set(pos);
    }

    /** Detiene los servos sin cambiar el objetivo. */
    public void stop() {
        servoL.set(0.5);
        servoR.set(0.5);
    }

    @Override
    public void periodic() {
        pid.setPID(kP, 0, kD);

        // Si se pasó del límite, algo está invertido: se detiene en vez de seguir girando
        if (Math.abs(getAngleDeg()) > LIMITE_SEGURIDAD_DEG) bloqueada = true;
        if (bloqueada) {
            stop();
            return;
        }

        double power = pid.calculate(getAngle(), targetRad);

        // kS: vence la zona muerta de los servos alrededor de 0.5
        if (getErrorDeg() > 0.5) {
            power += Math.signum(power) * kS;
        }

        setServos(power);
    }

    /** Apunta la torreta a un punto de la cancha usando la pose del robot (odometría). */
    public void apuntarA(Pose robot, Pose objetivo) {
        double angulo = PoseMath.turretAngleToTarget(
                robot.x(), robot.y(), robot.heading(),
                objetivo.x(), objetivo.y(),
                TurretConstants.PIVOT_FWD, TurretConstants.PIVOT_LEFT);
        if (INVERTIR_APUNTADO) angulo = -angulo;
        setTarget(angulo + Math.toRadians(OFFSET_APUNTADO_DEG));
    }

    /** Comando que corre siempre: apunta al objetivo cada ciclo. Úsalo como default command. */
    public Command ApuntarCommand(Supplier<Pose> robot, Supplier<Pose> objetivo) {
        return Commands.run(() -> apuntarA(robot.get(), objetivo.get()), this);
    }
}
