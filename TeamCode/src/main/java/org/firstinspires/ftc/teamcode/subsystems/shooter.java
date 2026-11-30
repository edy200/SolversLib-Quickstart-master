package org.firstinspires.ftc.teamcode.subsystems;

import com.bylazar.configurables.annotations.Configurable;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.seattlesolvers.solverslib.command.Command;
import com.seattlesolvers.solverslib.command.Commands;
import com.seattlesolvers.solverslib.command.SubsystemBase;

/**
 * Shooter con 2 motores usando el CONTROL DE VELOCIDAD DEL HUB (setVelocity + PIDF interno del Control Hub).
 * Cada motor usa su propio encoder y el hub corre el PIDF por dentro (más rápido que el loop del OpMode).
 *
 * PIDF en unidades del hub. Guía de REV:
 *   F = 32767 / ticks por segundo máximos  (6000 RPM * 28 / 60 = 2800 -> 11.7)
 *   P = F / 10,  I = P / 10,  D = 0
 * Todos se cambian en vivo desde Panels.
 */
@Configurable
public class shooter extends SubsystemBase {

    // ---- PIDF del hub ----
    /** Potencia base según la velocidad pedida (el "kV" del hub). */
    public static double F = 11.7;
    /** Corrige el error de velocidad. Si tarda en recuperarse entre tiros, súbelo; si oscila, bájalo. */
    public static double P = 1.2;
    /** Quita el error que queda al final (si se queda unas RPM abajo). Poquito: mucho hace que se pase. */
    public static double I = 0.12;
    /** Frena las oscilaciones. Normalmente 0. */
    public static double D = 0;

    /** Tolerancia para atSpeed (RPM). */
    public static double TOLERANCIA_RPM = 50;

    /** Velocidad baja para que siempre gire (0 = apagado entre tiros). */
    public static double IDLE_RPM = 0;

    /** Dirección de cada motor. Si un motor pelea contra el otro, cambia solo uno. */
    public static boolean INVERTIR_S1 = true;
    public static boolean INVERTIR_S2 = true;

    /** Potencia fija para probar cada motor por separado (gamepad 2 - BACK). */
    public static double POTENCIA_PRUEBA = 0.3;

    private static final double TICKS_POR_VUELTA = 28;

    private final DcMotorEx m1, m2;
    private double targetRpm = 0;
    private int motorPrueba = 0; // 0 = normal, 1 = solo s1, 2 = solo s2
    private boolean modoVelocidad = true; // se fuerza a potencia en el constructor
    private double pEnviado = Double.NaN, iEnviado, dEnviado, fEnviado;

    public shooter(HardwareMap hard) {
        m1 = hard.get(DcMotorEx.class, "s1");
        m2 = hard.get(DcMotorEx.class, "s2");

        m1.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        m2.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        modoPotencia();
    }

    // ---------------- Lecturas ----------------

    /** RPM con signo de cada motor. */
    public double getRpmS1() { return m1.getVelocity() / TICKS_POR_VUELTA * 60; }
    public double getRpmS2() { return m2.getVelocity() / TICKS_POR_VUELTA * 60; }

    /** RPM del shooter: promedio de los dos motores. */
    public double GetRpm() {
        return (Math.abs(getRpmS1()) + Math.abs(getRpmS2())) / 2;
    }

    /** Objetivo - real (para afinar el PIDF en Panels). */
    public double getErrorRpm() {
        return targetRpm - GetRpm();
    }

    /** Potencia que está mandando el hub al motor 1 (0 a 1). Si llega a 1, el motor ya va a tope. */
    public double getPotencia() { return Math.abs(m1.getPower()); }

    public double getTargetRpm() { return targetRpm; }

    public String getMotorPrueba() {
        return motorPrueba == 1 ? "Solo s1" : motorPrueba == 2 ? "Solo s2" : "Normal";
    }

    public boolean atSpeed(double speed) {
        return Math.abs(GetRpm() - speed) <= TOLERANCIA_RPM;
    }

    // ---------------- Órdenes ----------------

    public void SetSpeed(double speed) { targetRpm = speed; }

    public void Stop() { targetRpm = 0; }

    /** Deja el shooter girando a IDLE_RPM. */
    public void Idle() { SetSpeed(IDLE_RPM); }

    /** Cambia la prueba: normal -> solo s1 -> solo s2 -> normal. */
    public void siguienteMotorPrueba() {
        motorPrueba = (motorPrueba + 1) % 3;
    }

    @Override
    public void periodic() {
        m1.setDirection(INVERTIR_S1 ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
        m2.setDirection(INVERTIR_S2 ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);

        // Prueba de motores: uno solo a POTENCIA_PRUEBA, el otro apagado
        if (motorPrueba != 0) {
            modoPotencia();
            m1.setPower(motorPrueba == 1 ? POTENCIA_PRUEBA : 0);
            m2.setPower(motorPrueba == 2 ? POTENCIA_PRUEBA : 0);
            return;
        }

        // Apagado: potencia 0 en FLOAT, la rueda se detiene sola sin frenar de golpe
        if (targetRpm <= 0) {
            modoPotencia();
            m1.setPower(0);
            m2.setPower(0);
            return;
        }

        modoVelocidad();
        double ticksPorSeg = targetRpm * TICKS_POR_VUELTA / 60;
        m1.setVelocity(ticksPorSeg);
        m2.setVelocity(ticksPorSeg);
    }

    /** Modo potencia directa (apagado y prueba de motores). */
    private void modoPotencia() {
        if (!modoVelocidad) return;
        m1.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        m2.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        modoVelocidad = false;
    }

    /** Modo velocidad del hub. El PIDF se manda solo cuando cambia en Panels (escribir al hub es lento). */
    private void modoVelocidad() {
        if (!modoVelocidad) {
            m1.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            m2.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            modoVelocidad = true;
        }
        if (P != pEnviado || I != iEnviado || D != dEnviado || F != fEnviado) {
            m1.setVelocityPIDFCoefficients(P, I, D, F);
            m2.setVelocityPIDFCoefficients(P, I, D, F);
            pEnviado = P; iEnviado = I; dEnviado = D; fEnviado = F;
        }
    }

    // ---------------- Comandos ----------------

    public Command GoShooter(double Speed) {
        return Commands.runOnce(() -> SetSpeed(Speed));
    }

    public Command IdleShooter() {
        return Commands.runOnce(this::Idle);
    }

    public Command NoGoShooter() {
        return Commands.runOnce(this::Stop);
    }
}
