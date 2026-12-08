package org.firstinspires.ftc.teamcode.subsystems;

import com.bylazar.configurables.annotations.Configurable;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.ElapsedTime;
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

    // ---- MODO 16093: UN encoder y la MISMA potencia a los 2 motores (no se pelean) ----
    // El PIDF se calcula aquí en el código (no en el hub), con la velocidad de UN solo motor,
    // y la potencia resultante se manda IGUAL a s1 y s2. Así los dos motores nunca se pelean.
    /** true = modo 16093 (recomendado). false = PIDF del hub en cada motor (F, P, I, D de abajo). */
    public static boolean UN_ENCODER = true;
    /** De qué motor se lee la velocidad (1 = s1, 2 = s2). Usa el que tenga el encoder bien conectado. */
    public static int ENCODER_DE = 2;
    /** Potencia base por tick/s pedido (el "F"). 12.7 del hub / 32767 = 0.000388. */
    public static double KF = 0.000390;
    /** Potencia por tick/s de error (el "P"). 16093 usa 0.0065. Si oscila, bájalo; si tarda en recuperarse, súbelo. */
    public static double KP = 0.006;
    /** Integral. 16093 usa 0. Déjalo en 0 salvo que se quede unas RPM abajo siempre. */
    public static double KI = 0;
    /** Derivada. 16093 usa 0. */
    public static double KD = 0;
    /** Si el objetivo cambia más que esto (RPM), se reinicia la integral (como 16093). */
    public static double REINICIO_RPM = 200;

    // ---- PIDF del hub (solo si UN_ENCODER = false) ----
    /** Potencia base según la velocidad pedida (el "kV" del hub). */
    public static double F = 12.7;
    /** Corrige el error de velocidad. Si tarda en recuperarse entre tiros, súbelo; si oscila, bájalo. */
    public static double P = 6;
    /** Quita el error que queda al final (si se queda unas RPM abajo). Poquito: mucho hace que se pase. */
    public static double I = 0.2;
    /** Frena las oscilaciones. Normalmente 0. */
    public static double D = 0.0 ;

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
    // estado del PID por código
    private final ElapsedTime relojPid = new ElapsedTime();
    private double integral = 0, errorPrevio = 0, objetivoPrevio = 0, salida = 0;
    private boolean hayErrorPrevio = false;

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
        if (UN_ENCODER) return Math.abs(ENCODER_DE == 2 ? getRpmS2() : getRpmS1()); // el mismo encoder del PID
        return (Math.abs(getRpmS1()) + Math.abs(getRpmS2())) / 2;
    }

    /** Objetivo - real (para afinar el PIDF en Panels). */
    public double getErrorRpm() {
        return targetRpm - GetRpm();
    }

    /** Potencia que está mandando el hub al motor 1 (0 a 1). Si llega a 1, el motor ya va a tope. */
    public double getPotencia() { return UN_ENCODER ? salida : Math.abs(m1.getPower()); }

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
            reiniciarPid();
            salida = 0;
            modoPotencia();
            m1.setPower(0);
            m2.setPower(0);
            return;
        }

        double ticksPorSeg = targetRpm * TICKS_POR_VUELTA / 60;

        if (UN_ENCODER) {
            // --- Modo 16093: PIDF aquí, un encoder, misma potencia a los dos ---
            modoPotencia();
            double medido = Math.abs((ENCODER_DE == 2 ? m2 : m1).getVelocity()); // ticks/s
            if (!hayErrorPrevio || Math.abs(targetRpm - objetivoPrevio) > REINICIO_RPM) reiniciarPid();
            objetivoPrevio = targetRpm;

            double dt = Math.max(relojPid.seconds(), 0.001);
            relojPid.reset();
            double error = ticksPorSeg - medido;
            double derivada = hayErrorPrevio ? (error - errorPrevio) / dt : 0;
            double base = KF * ticksPorSeg + KP * error + KD * derivada;
            double nuevaIntegral = integral + error * dt;
            double prueba = base + KI * nuevaIntegral;
            // anti-windup: solo acumula si no está saturado (o si ayuda a salir de la saturación)
            if ((prueba >= 0 && prueba <= 1) || (prueba > 1 && error < 0) || (prueba < 0 && error > 0)) {
                integral = nuevaIntegral;
            }
            if (KI == 0) integral = 0;
            salida = Math.max(0, Math.min(1, base + KI * integral));
            errorPrevio = error;
            hayErrorPrevio = true;

            m1.setPower(salida);
            m2.setPower(salida);
            return;
        }

        // --- PIDF del hub en cada motor ---
        modoVelocidad();
        m1.setVelocity(ticksPorSeg);
        m2.setVelocity(ticksPorSeg);
    }

    private void reiniciarPid() {
        integral = 0;
        errorPrevio = 0;
        hayErrorPrevio = false;
        relojPid.reset();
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
