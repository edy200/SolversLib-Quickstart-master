package org.firstinspires.ftc.teamcode.subsystems;

import org.firstinspires.ftc.teamcode.calculos.Interpolation;
import org.firstinspires.ftc.teamcode.calculos.TiroEnMovimiento;

import com.bylazar.configurables.annotations.Configurable;
import com.seattlesolvers.solverslib.command.Command;
import com.seattlesolvers.solverslib.command.Commands;
import com.qualcomm.robotcore.util.ElapsedTime;

import java.util.Collections;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;

/**
 * Rutinas que combinan varios subsistemas.
 * Usa los MISMOS objetos que creó el OpMode (no crea hardware nuevo).
 */
@Configurable
public class Rutinas {

    // ---- Rutina de intake (RB del gamepad 2) ----
    // El intake mete piezas a la misma velocidad que al disparar (Intake.VEL_INTAKE) y el spindexer
    // va alternando cada SPIN_INTAKE_PULSO_MS entre VEL_A y VEL_B para que las piezas no se traben.
    /** Velocidad del spindexer con el intake normal (RB): un solo sentido. */
    public static double SPIN_INTAKE_VEL = 0.20;
    // Anti-trabe (LB): alterna entre VEL_A y VEL_B cada SPIN_INTAKE_PULSO_MS para destrabar piezas.
    public static double SPIN_INTAKE_VEL_A = 0.20;
    public static double SPIN_INTAKE_VEL_B = -0.20;
    public static long SPIN_INTAKE_PULSO_MS = 900;

    // Todos los tiempos se leen AL EJECUTAR la rutina: si los cambias en Panels se usan en el siguiente tiro.

    /** Cuánto tiempo gira el spindexer para disparar (ms), contando desde que arranca el motor. */
    public static long TIEMPO_DISPARO_MS = 2000;

    // ---- Pre-giro del spindexer ANTES de disparar ----
    // Antes de subir la rampa, el spindexer gira a un lado y luego al otro (PREGIRO_VECES veces)
    // para acomodar las piezas. Después dispara normal.
    public static boolean PREGIRO_ACTIVO = true;
    /** Potencia del pre-giro (se usa + y luego -). */
    public static double PREGIRO_VEL = 0.25;
    /** Cuánto gira hacia cada lado (ms). */
    public static long PREGIRO_MS = 150;
    /** Cuántas veces va a un lado y al otro. */
    public static int PREGIRO_VECES = 1;

    /** Cuánto gira el motor del spindexer ANTES de levantar el servo (ms). */
    public static long TIEMPO_MOTOR_ANTES_SERVO_MS = 100;

    /**
     * Tiempo máximo esperando a que shooter/angulador estén listos (ms).
     * Si se cumple, dispara de todos modos aunque no haya llegado a las RPM.
     */
    public static long TIEMPO_MAX_ESPERA_MS = 2500 ;

    /**
     * true = NUNCA dispara si el angulador no está en su ángulo (y en movimiento, la torreta apuntando).
     * El TIEMPO_MAX_ESPERA_MS solo deja disparar sin las RPM exactas, pero el ángulo se espera siempre.
     */
    public static boolean ESPERAR_ANGULO = true;
    /** Seguridad: si el ángulo no llega en este tiempo (ms), dispara de todos modos para no trabar el autónomo. 0 = espera siempre. */
    public static long TIEMPO_LIMITE_ANGULO_MS = 2500;

    /** Tolerancia de la torreta para disparar en movimiento (grados). */
    public static double TOL_TORRETA_DEG = 2.0;

    private final shooter shooter;
    private final Spindexer spinde;
    private final Angulador angle;
    private final Interpolation interpol;
    private final Intake intake;

    public Rutinas(shooter shot, Spindexer spin, Angulador anglu, Interpolation inter, Intake intake) {
        this.intake = intake;
        this.shooter = shot;
        this.spinde = spin;
        this.angle = anglu;
        this.interpol = inter;
    }

    public boolean listoParaDisparar(double rpm) {
        return shooter.atSpeed(rpm) && angle.atTarget();
    }

    /**
     * 1. Pone las RPM del shooter y manda el angulador a su posición.
     * 2. Espera a que los dos estén listos (máximo TIEMPO_MAX_ESPERA_MS).
     * 3. Arranca el motor del spindexer, espera TIEMPO_MOTOR_ANTES_SERVO_MS y sube el servo.
     * 4. El motor sigue girando hasta completar TIEMPO_DISPARO_MS y se detiene.
     * 5. Regresa el servo a home y deja el shooter en IDLE_RPM.
     */
    public Command AutoShot(double rpm, double posAngulador) {
        return AutoShot(() -> rpm, () -> posAngulador);
    }

    /** Igual, pero lee los valores AL EJECUTARSE: úsalo con variables que cambias en Panels. */
    public Command AutoShot(DoubleSupplier rpm, DoubleSupplier posAngulador) {
        return Commands.sequence(
                Commands.runOnce(() -> {
                    shooter.SetSpeed(rpm.getAsDouble());
                    angle.setTarget(posAngulador.getAsDouble());
                }),
                Commands.deadline(
                        Commands.sequence(
                                esperarListo(() -> listoParaDisparar(rpm.getAsDouble()), angle::atTarget),
                                alimentar()),
                        // Compensación de RPM: si la rueda baja de velocidad al disparar, sube el angulador
                        Commands.run(() -> angle.setTarget(
                                posAngulador.getAsDouble() + interpol.compensacion(rpm.getAsDouble())))
                ),
                Commands.runOnce(() -> {
                    spinde.HomeServo();
                    shooter.Idle();
                })
        );
    }

    /** Gira el spindexer, sube el servo, y al terminar baja el servo. No toca el shooter. */
    public Command Alimentar() {
        return Commands.sequence(alimentar(), Commands.runOnce(spinde::HomeServo));
    }

    /**
     * Motor primero, servo después:
     *   t = 0                            -> arranca el motor del spindexer
     *   t = TIEMPO_MOTOR_ANTES_SERVO_MS  -> sube el servo
     *   t = TIEMPO_DISPARO_MS            -> detiene el motor
     * El intake gira todo ese tiempo (igual que DPAD_LEFT) para empujar las piezas.
     */
    /** Spindexer a un lado y al otro antes de disparar. Si se cancela, el spindexer se detiene. */
    private Command preGiro() {
        ElapsedTime reloj = new ElapsedTime();
        return Commands.sequence(
                Commands.runOnce(reloj::reset),
                Commands.runEnd(
                        () -> {
                            if (!PREGIRO_ACTIVO) return;
                            long ms = Math.max(1, PREGIRO_MS);
                            boolean adelante = ((long) reloj.milliseconds() / ms) % 2 == 0;
                            spinde.setVelocidad(adelante ? PREGIRO_VEL : -PREGIRO_VEL);
                        },
                        spinde::Stop
                ).raceWith(Commands.waitUntil(() -> !PREGIRO_ACTIVO
                        || reloj.milliseconds() >= 2.0 * Math.max(1, PREGIRO_MS) * Math.max(0, PREGIRO_VECES)))
        );
    }

    private Command alimentar() {
        return Commands.sequence(preGiro(), alimentarSinPreGiro());
    }

    private Command alimentarSinPreGiro() {
        return Commands.deadline(
                Commands.sequence(
                        esperar(() -> TIEMPO_MOTOR_ANTES_SERVO_MS),
                        Commands.runOnce(spinde::Up),
                        esperar(() -> Math.max(0, TIEMPO_DISPARO_MS - TIEMPO_MOTOR_ANTES_SERVO_MS))
                ),
                // startEnd: si se cancela la rutina, el spindexer y el intake también se detienen
                Commands.startEnd(spinde::ShootSpeed, spinde::Stop),
                Commands.startEnd(intake::Meter, intake::Stop)
        );
    }

    /**
     * Espera a que todo esté listo. Si pasa TIEMPO_MAX_ESPERA_MS, ya no exige las RPM exactas,
     * pero (con ESPERAR_ANGULO) sigue esperando el ángulo. Límite total: TIEMPO_LIMITE_ANGULO_MS.
     */
    private Command esperarListo(BooleanSupplier todoListo, BooleanSupplier anguloListo) {
        Command sinRpm = Commands.sequence(
                esperar(() -> TIEMPO_MAX_ESPERA_MS),
                Commands.waitUntil(() -> !ESPERAR_ANGULO || anguloListo.getAsBoolean()));
        Command limite = Commands.defer(() -> TIEMPO_LIMITE_ANGULO_MS > 0
                ? Commands.waitMillis(TIEMPO_LIMITE_ANGULO_MS)
                : Commands.waitUntil(() -> false), Collections.emptyList());
        return Commands.race(Commands.waitUntil(todoListo), sinRpm, limite);
    }

    /** Espera que lee el tiempo al ejecutarse (para que los cambios en Panels se apliquen). */
    private static Command esperar(LongSupplier ms) {
        return Commands.defer(() -> Commands.waitMillis(ms.getAsLong()), Collections.emptyList());
    }

    /**
     * Disparo en movimiento: RPM y angulador siguen la distancia a la meta virtual EN CADA CICLO.
     * Dispara cuando shooter, angulador y torreta están listos. Al final regresa a idle.
     */
    public Command AutoShotMovimiento(TiroEnMovimiento tiro, Turrent torreta) {
        return Commands.sequence(
                Commands.deadline(
                        Commands.sequence(
                                esperarListo(
                                        () -> shooter.atSpeed(interpol.getRpm(tiro.getDistancia()))
                                                && angle.atTarget()
                                                && torreta.atTarget(TOL_TORRETA_DEG),
                                        () -> angle.atTarget() && torreta.atTarget(TOL_TORRETA_DEG)),
                                alimentar()
                        ),
                        // mientras tanto, RPM y angulador siguen la distancia
                        Commands.run(() -> interpol.aplicar(tiro.getDistancia()))
                ),
                Commands.runOnce(() -> {
                    spinde.HomeServo();
                    shooter.Idle();
                })
        );
    }

    /**
     * Reversa: mientras corre, el intake y el spindexer giran al revés (para sacar o destrabar piezas).
     * Al terminar o cancelarse, los dos se detienen.
     */
    public Command Reversa() {
        return Commands.startEnd(
                () -> {
                    intake.Expulsar();
                    spinde.Reversa();
                },
                () -> {
                    intake.Stop();
                    spinde.Stop();
                });
    }

    /**
     * Intake normal: mientras corre, el intake mete piezas y el spindexer gira en UN SOLO sentido
     * (SPIN_INTAKE_VEL). Al terminar o cancelarse, los dos se detienen.
     */
    public Command IntakeNormal() {
        return Commands.runEnd(
                () -> {
                    intake.Meter();
                    spinde.setVelocidad(SPIN_INTAKE_VEL);
                },
                () -> {
                    intake.Stop();
                    spinde.Stop();
                });
    }

    /**
     * Para los AUTÓNOMOS: prende el intake igual que RB (intake + spindexer en un solo sentido) y se queda prendido
     * hasta IntakeRutinaOff(). Es instantáneo, así se puede poner dentro de las secuencias del autónomo.
     */
    public Command IntakeRutinaOn() {
        return Commands.runOnce(() -> {
            intake.Meter();
            spinde.setVelocidad(SPIN_INTAKE_VEL);
        });
    }

    // ---- Cascabeleo (autónomo, en la flower) ----
    /** Cuánto dura el cascabeleo del spindexer (ms) antes de girar normal. */
    public static long CASCABEL_MS = 600;
    /** Duración de cada golpecito del cascabeleo (ms). Más chico = vibra más rápido. */
    public static long CASCABEL_PULSO_MS = 80;
    /** Potencia de cada golpecito (alterna + y -). */
    public static double CASCABEL_VEL = 0.35;

    /**
     * Para los AUTÓNOMOS: prende el intake y el spindexer hace un CASCABELEO (golpecitos rápidos + / -)
     * durante CASCABEL_MS para acomodar las piezas, y luego se queda girando NORMAL (como RB).
     * Termina solo; el intake queda prendido hasta IntakeRutinaOff().
     */
    public Command IntakeCascabeleo() {
        ElapsedTime reloj = new ElapsedTime();
        return Commands.sequence(
                Commands.runOnce(reloj::reset),
                Commands.run(() -> {
                    intake.Meter();
                    long pulso = Math.max(1, CASCABEL_PULSO_MS);
                    boolean mas = ((long) reloj.milliseconds() / pulso) % 2 == 0;
                    spinde.setVelocidad(mas ? CASCABEL_VEL : -CASCABEL_VEL);
                }).raceWith(Commands.waitUntil(() -> reloj.milliseconds() >= CASCABEL_MS)),
                IntakeRutinaOn()
        );
    }

    /** Para los AUTÓNOMOS: apaga el intake y el spindexer. */
    public Command IntakeRutinaOff() {
        return Commands.runOnce(() -> {
            intake.Stop();
            spinde.Stop();
        });
    }

    /**
     * Intake con anti-trabe: mientras corre, el intake mete piezas y el spindexer alterna
     * cada SPIN_INTAKE_PULSO_MS entre SPIN_INTAKE_VEL_A y SPIN_INTAKE_VEL_B.
     * Al terminar o cancelarse, los dos se detienen.
     */
    public Command IntakeAntiTrabe() {
        ElapsedTime reloj = new ElapsedTime();
        return Commands.sequence(
                Commands.runOnce(reloj::reset),
                Commands.runEnd(
                        () -> {
                            intake.Meter();
                            long pulso = Math.max(1, SPIN_INTAKE_PULSO_MS);
                            boolean faseA = ((long) reloj.milliseconds() / pulso) % 2 == 0;
                            spinde.setVelocidad(faseA ? SPIN_INTAKE_VEL_A : SPIN_INTAKE_VEL_B);
                        },
                        () -> {
                            intake.Stop();
                            spinde.Stop();
                        })
        );
    }

    /** Apaga shooter y spindexer. */
    public Command StopShot() {
        return Commands.runOnce(() -> {
            shooter.Stop();
            spinde.Stop();
            intake.Stop();
        });
    }
}
