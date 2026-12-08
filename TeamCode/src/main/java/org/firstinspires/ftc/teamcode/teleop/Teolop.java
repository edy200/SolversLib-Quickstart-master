package org.firstinspires.ftc.teamcode.teleop;

import org.firstinspires.ftc.teamcode.calculos.Interpolation;
import org.firstinspires.ftc.teamcode.calculos.TiroEnMovimiento;
import org.firstinspires.ftc.teamcode.pedroPathing.Constants;
import org.firstinspires.ftc.teamcode.subsystems.Angulador;
import org.firstinspires.ftc.teamcode.subsystems.Intake;
import org.firstinspires.ftc.teamcode.subsystems.Rampa;
import org.firstinspires.ftc.teamcode.subsystems.Rutinas;
import org.firstinspires.ftc.teamcode.subsystems.Spindexer;
import org.firstinspires.ftc.teamcode.subsystems.Turrent;
import org.firstinspires.ftc.teamcode.subsystems.shooter;
import org.firstinspires.ftc.teamcode.utilidades.ShooterConstants;
import org.firstinspires.ftc.teamcode.utilidades.PoseCompartida;
import org.firstinspires.ftc.teamcode.utilidades.DibujoPanels;
import org.firstinspires.ftc.teamcode.utilidades.TurretConstants;
import org.firstinspires.ftc.teamcode.calculos.PoseMath;
import org.firstinspires.ftc.teamcode.subsystems.HiveSubsystem;

import com.bylazar.configurables.annotations.Configurable;
import com.bylazar.telemetry.PanelsTelemetry;
import com.pedropathing.follower.Follower;
import com.pedropathing.follower.ManualDrive;
import com.pedropathing.drivetrain.DrivePowers;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import com.pedropathing.controllers.Controller;
import com.pedropathing.math.Pose;
import com.bylazar.telemetry.TelemetryManager;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.seattlesolvers.solverslib.command.Command;
import com.seattlesolvers.solverslib.command.CommandOpMode;
import com.seattlesolvers.solverslib.command.Commands;
import com.seattlesolvers.solverslib.command.button.Trigger;
import com.seattlesolvers.solverslib.gamepad.GamepadEx;
import com.seattlesolvers.solverslib.gamepad.GamepadKeys;

@Configurable
@TeleOp
public class Teolop extends CommandOpMode {
    // Pose inicial del robot (marco Pedro, pulgadas y radianes). PONLA donde realmente arranca.
    // Pose inicial de la ALIANZA ROJA: esquina 0,0 de la cancha mirando a 0° (marco Pedro, pulgadas).
    // En azul se usa la misma pose rotada 180° (la cancha BIOBUZZ es simétrica por rotación).
    // Misma pose inicial que el autónomo "Auto~/Library/Android/sdk/platform-tools/adb disconnect 192.168.43.1:5555 U Solo Hive (Rojo)": (60, 12) mirando a 180°.
    public static double START_X = 62.2, START_Y = 8.75, START_HEADING_DEG = 90 ;
    public static boolean ALIANZA_ROJA = true;

    /** Dibujar robot, torreta y hives en la pestaña Field de Panels (cancha BIOBUZZ de fondo). */
    public static boolean DIBUJAR_CAMPO = true;

    /** true = field-centric (adelante = adelante en la cancha). false = robot-centric (adelante = frente del robot). */
    public static boolean FIELD_CENTRIC = true;

    /**
     * "Adelante" del field-centric según la alianza (grados, marco Pedro):
     * ROJA = 0° (adelante del stick = +X de la cancha), AZUL = 180° (adelante = -X).
     * OFFSET_PILOTO_DEG se suma encima por si hace falta corregir (normalmente 0).
     * Si al empujar adelante el robot se va de lado, súmale o réstale 90.
     */
    public static double OFFSET_PILOTO_DEG = 0;

    /** Ángulo de "adelante" del piloto: 0° en roja, 180° en azul, más el offset. */
    private static double adelantePilotoDeg() {
        return (ALIANZA_ROJA ? 0 : 180) + OFFSET_PILOTO_DEG;
    }

    /** Mantiene el heading cuando no giras con el stick derecho (evita que se vaya curveando). */
    public static boolean BLOQUEO_HEADING = true;
    /** Fuerza del bloqueo de heading. Si tiembla, bájalo; si todavía se curvea, súbelo. */
    public static double KP_HEADING = 1.0;
    private double headingObjetivo = 0;
    private boolean girando = true;
    // Centro de la cancha para rotar a la alianza azul (sale de las coordenadas de los hives)
    public static double CENTRO_X = 71.25, CENTRO_Y = 62; // centro de rotación de los hives (antes 70.87, 71.03)

    /** true = si se corrió un autónomo antes, el Teolop empieza en la pose donde terminó ese autónomo. */
    public static boolean USAR_POSE_AUTONOMO = true;
    /** Pose con la que arranca el Teolop (la del autónomo o la pose inicial). Se decide en INIT. */
    private Pose poseArranque;

    // ---- Ganchos para TeleOps hijos (ej. TeolopDesdeAuto). En este TeleOp no hacen nada extra. ----
    /** Pose con la que arranca. */
    protected Pose poseDeArranque() { return elegirPoseArranque(); }
    /** Se llama justo después de crear la torreta (para restaurar su ángulo). */
    protected void alCrearTorreta() {}
    /** Se llama al final de cada ciclo (para guardar el estado). */
    protected void alTerminarCiclo() {}
    /** Telemetría extra durante INIT. */
    protected void telemetriaInit() {}

    /** Pose del autónomo si hay una guardada; si no, la pose inicial según la alianza. */
    protected Pose elegirPoseArranque() {
        Pose delAuto = PoseCompartida.obtener();
        if (USAR_POSE_AUTONOMO && delAuto != null) return delAuto;
        double[] ini = poseInicial();
        return new Pose(ini[0], ini[1], ini[2]);
    }

    /** Pose inicial según la alianza: {x, y, heading en radianes}. */
    public static double[] poseInicial() {
        if (ALIANZA_ROJA) {
            return new double[] { START_X, START_Y, Math.toRadians(START_HEADING_DEG) };
        }
        return new double[] { 2 * CENTRO_X - START_X, 2 * CENTRO_Y - START_Y, Math.toRadians(START_HEADING_DEG + 180) };
    }


    /** Multiplicador de velocidad del drive mientras dispara (1 = normal, 0.5 = mitad). */
    public static double VEL_DRIVE_DISPARANDO = 0.5;

    Follower follower;
    private ElapsedTime relojInit;
    /** Segundos de INIT en los que se mantiene la pose inicial (el Pinpoint calibra y la puede borrar). */
    private static final double SEGUNDOS_FIJAR_POSE = 1.5;
    HiveSubsystem hive;

    shooter shot;
    Angulador angle;
    GamepadEx g1, g2;
    TelemetryManager panelsTelemetry = PanelsTelemetry.INSTANCE.getTelemetry();

    Turrent t;
    Spindexer spin;
    Intake intake;
    Rampa rampa;
    Rutinas rutinas;
    Interpolation interp;
    TiroEnMovimiento tiro;
    boolean modoPrueba = true;
    Command tiroFijo, tiroMovimiento, modoPruebaCmd, tiroPrueba;

    @Override
    public void initialize() {
        super.reset();
        // --- Pedro Pathing ---
        {
            follower = Constants.createFollower(hardwareMap);
            poseArranque = poseDeArranque();
            follower.setPose(poseArranque);

            hive = new HiveSubsystem(follower::pose);
            hive.setAlliance(ALIANZA_ROJA ? HiveSubsystem.Alliance.RED : HiveSubsystem.Alliance.BLUE);
        }

        DibujoPanels.init(); // siempre: así puedes prender DIBUJAR_CAMPO desde Panels a medio partido

        shot = new shooter(hardwareMap);
        angle = new Angulador(hardwareMap);
        g1 = new GamepadEx(gamepad1);
        g2 = new GamepadEx(gamepad2);
        t = new Turrent(hardwareMap);
        alCrearTorreta();
        spin = new Spindexer(hardwareMap);
        intake = new Intake(hardwareMap);
        rampa = new Rampa(hardwareMap);
        interp = new Interpolation(angle, shot);

        rutinas = new Rutinas(shot, spin, angle, interp, intake);

        // --- Pedro Pathing ---
        {
            // Se crea DESPUÉS de hive para que su periodic corra después del de hive
            tiro = new TiroEnMovimiento(follower::pose, follower::velocity, hive::getPose, interp);

            // La torreta apunta SIEMPRE a la meta virtual del hive (compensa el movimiento),
            // salvo cuando otro comando la usa
            t.setDefaultCommand(t.ApuntarCommand(tiro::getRobotFuturo, tiro::getMetaVirtual));

            // Gatillo derecho: disparo en movimiento (RPM y angulador según la distancia)
            tiroMovimiento = rutinas.AutoShotMovimiento(tiro, t);
            new Trigger(() -> g1.getTrigger(GamepadKeys.Trigger.RIGHT_TRIGGER) > 0.5)
                    .whenActive(tiroMovimiento);

            // BACK: resetea la odometría a la pose inicial (pon el robot en esa posición)
            g1.getGamepadButton(GamepadKeys.Button.BACK).whenActive(
                    Commands.runOnce(() -> { double[] ini = poseInicial(); follower.setPose(new Pose(ini[0], ini[1], ini[2])); }));
        }

        register(shot, angle, intake);

        // El shooter empieza girando a IDLE_RPM (corre cuando le das Start)
        // Lo PRIMERO al dar START: poner la pose de arranque (por si el Pinpoint la borró al calibrarse).
        // Después se borra la pose del autónomo para que otro TeleOp no la reuse.
        schedule(Commands.runOnce(() -> {
            follower.setPose(poseArranque);
            PoseCompartida.borrar();
        }));

        schedule(shot.IdleShooter());


        // MODO PRUEBA: shooter y angulador siguen PRUEBA_RPM y PRUEBA_ANGULADOR en vivo desde Panels.
        modoPruebaCmd = Commands.runEnd(() -> {
            shot.SetSpeed(ShooterConstants.PRUEBA_RPM);
            angle.setTarget(ShooterConstants.PRUEBA_ANGULADOR);
            modoPrueba = true;
        }, () -> {
            shot.Idle();
            modoPrueba = false;
        });

        // Los botones se registran UNA sola vez, aquí
        // A y X apagan primero el modo prueba (si no, les sobreescribe las RPM y el angulador cada ciclo)
        // GAMEPAD 1 - A: tiro de PRUEBA (PRUEBA_RPM y PRUEBA_ANGULADOR de Panels). Se asigna abajo, junto a tiroPrueba.

        // X: rutina de disparo con RPM_TIRO y ANGULADOR_TIRO (se cambian en Panels). Y: apaga todo.
        tiroFijo = rutinas.AutoShot(
                () -> ShooterConstants.RPM_TIRO,
                () -> ShooterConstants.ANGULADOR_TIRO);
        g1.getGamepadButton(GamepadKeys.Button.X).whenActive(() -> {
            modoPruebaCmd.cancel();
            tiroFijo.schedule();
        });
        g1.getGamepadButton(GamepadKeys.Button.Y)
                .whenActive(rutinas.StopShot());

        // MODO PRUEBA (stick izquierdo, presiona para prender/apagar). Revisa "ModoPrueba" en Panels.
        // Stick derecho: alimenta una pieza sin cambiar el shooter. Así llenas las tablas de Interpolation.
        g1.getGamepadButton(GamepadKeys.Button.LEFT_STICK_BUTTON).toggleWhenActive(modoPruebaCmd);
        g1.getGamepadButton(GamepadKeys.Button.RIGHT_STICK_BUTTON)
                .whenActive(rutinas.Alimentar());

        // Prueba de motores del shooter (normal -> solo s1 -> solo s2 -> normal): GAMEPAD 2 - BACK.
        // Antes estaba en START del gamepad 1, pero START + A es como se conecta el control en la Driver Station,
        // así que se activaba sola: el shooter se quedaba en "Solo s1" a POTENCIA_PRUEBA (~2000 RPM) e ignoraba las RPM pedidas.
        g2.getGamepadButton(GamepadKeys.Button.BACK)
                .whenActive(Commands.runOnce(shot::siguienteMotorPrueba));

        // GAMEPAD 2: calibrar el servo del spindexer (lee el valor en "SpinServo" de Panels)
        g2.getGamepadButton(GamepadKeys.Button.DPAD_UP).whenActive(Commands.runOnce(() -> spin.moverServo(0.01)));
        g2.getGamepadButton(GamepadKeys.Button.DPAD_DOWN).whenActive(Commands.runOnce(() -> spin.moverServo(-0.01)));
        g2.getGamepadButton(GamepadKeys.Button.DPAD_RIGHT).whenActive(Commands.runOnce(() -> spin.moverServo(0.05)));
        g2.getGamepadButton(GamepadKeys.Button.DPAD_LEFT).whenActive(Commands.runOnce(() -> spin.moverServo(-0.05)));

        // GAMEPAD 2 - A: tiro de prueba con PRUEBA_RPM y PRUEBA_ANGULADOR (se cambian en Panels)
        tiroPrueba = rutinas.AutoShot(
                () -> ShooterConstants.PRUEBA_RPM,
                () -> ShooterConstants.PRUEBA_ANGULADOR);
        g2.getGamepadButton(GamepadKeys.Button.A).whenActive(() -> {
            modoPruebaCmd.cancel();
            tiroPrueba.schedule();
        });
        g1.getGamepadButton(GamepadKeys.Button.A).whenActive(() -> {
            modoPruebaCmd.cancel();
            tiroPrueba.schedule();
        });

        // Gatillo izquierdo: mueve SOLO el spindexer mientras lo mantengas (velocidad VEL_MANUAL en Spindexer)
        new Trigger(() -> g1.getTrigger(GamepadKeys.Trigger.LEFT_TRIGGER) > 0.5)
                .whileActiveOnce(Commands.startEnd(spin::ManualSpeed, spin::Stop));

        // GAMEPAD 2 - B: Reversa (intake y spindexer al revés mientras lo mantengas)
        g2.getGamepadButton(GamepadKeys.Button.B).whenHeld(rutinas.Reversa());

        // GAMEPAD 2 - Y: CALIBRAR angulador -> manda el servo a POS_CERO para montar el brazo
        g2.getGamepadButton(GamepadKeys.Button.Y).whenActive(angle.IrACero());

        // GAMEPAD 2 - RB: sube la rampa (por tiempo) / LB: baja la rampa (por tiempo)
        g2.getGamepadButton(GamepadKeys.Button.RIGHT_BUMPER).whenActive(rampa.SubirCmd());
        g2.getGamepadButton(GamepadKeys.Button.LEFT_BUMPER).whenActive(rampa.BajarCmd());

        // GAMEPAD 2 - X: manda el angulador a POS_BOTON (0 a 1, se cambia en Panels -> Angulador)
        g2.getGamepadButton(GamepadKeys.Button.X).whenActive(angle.MoveToServo(() -> Angulador.POS_BOTON));

        // GAMEPAD 1 - RB: intake normal mientras lo mantengas (intake + spindexer en UN solo sentido)
        g1.getGamepadButton(GamepadKeys.Button.RIGHT_BUMPER).whenHeld(rutinas.IntakeNormal());
        // GAMEPAD 1 - LB: DESATORAR mientras lo mantengas (intake + spindexer alternando +0.20 / -0.20 cada 250 ms)
        g1.getGamepadButton(GamepadKeys.Button.LEFT_BUMPER).whenHeld(rutinas.IntakeAntiTrabe());

        // GAMEPAD 1 - B: disparo con TABLA (RPM y angulador según la distancia al hive)
        if (tiroMovimiento != null) {
            g1.getGamepadButton(GamepadKeys.Button.B).whenActive(() -> {
                modoPruebaCmd.cancel();
                tiroMovimiento.schedule();
            });
        }

        // Intake: DPAD_LEFT mete, DPAD_RIGHT expulsa (mientras lo mantengas)
        g1.getGamepadButton(GamepadKeys.Button.DPAD_LEFT)
                .whenActive(intake.IntakeOn())
                .whenInactive(intake.IntakeOff());
        g1.getGamepadButton(GamepadKeys.Button.DPAD_RIGHT)
                .whenActive(intake.ExpulsarOn())
                .whenInactive(intake.IntakeOff());

        // Angulador: posiciones en Angulador (POS_B, POS_UP, POS_DOWN, POS_HOME), se cambian en Panels
        // (B del gamepad 1 ahora es el disparo con tabla; POS_B ya no tiene botón)

        // GAMEPAD 1 - DPAD arriba: sube la rampa / DPAD abajo: baja la rampa (por tiempo).
        // (Antes movían el angulador a POS_UP / POS_DOWN; ahora el angulador lo pone la tabla al disparar.)
        g1.getGamepadButton(GamepadKeys.Button.DPAD_UP).whenActive(rampa.SubirCmd());
        g1.getGamepadButton(GamepadKeys.Button.DPAD_DOWN).whenActive(rampa.BajarCmd());

        // Bumpers: control manual mientras los mantengas; al soltar vuelve a apuntar al hive (con Pedro)
        // (LB del gamepad 1 ahora es desatorar; la torreta a +120° ya no tiene botón)
        // (RB del gamepad 1 ahora es el intake anti-trabe; la torreta a -120 ya no tiene botón)
    }

    /**
     * Durante INIT: el Pinpoint recalibra su IMU y puede borrar la pose. Se reescribe los primeros
     * SEGUNDOS_FIJAR_POSE. NO muevas el robot en ese tiempo.
     */
    @Override
    public void initialize_loop() {
        if (relojInit == null) relojInit = new ElapsedTime();
        if (relojInit.seconds() < SEGUNDOS_FIJAR_POSE) {
            follower.setPose(poseArranque);
        }
        follower.localizer.update();
        panelsTelemetry.debug("INIT - Pose del autónomo", PoseCompartida.obtener() != null && USAR_POSE_AUTONOMO);
        telemetriaInit();
        panelsTelemetry.debug("INIT - X", follower.localizer.pose().x());
        panelsTelemetry.debug("INIT - Y", follower.localizer.pose().y());
        panelsTelemetry.debug("INIT - Heading (deg)", Math.toDegrees(follower.localizer.pose().heading()));
        panelsTelemetry.update(telemetry);
    }

    @Override
    public void run() {
        // Mientras una rutina de disparo está corriendo, el drive va más lento
        boolean disparando = tiroFijo.isScheduled() || tiroPrueba.isScheduled()
                || (tiroMovimiento != null && tiroMovimiento.isScheduled());
        double k = disparando ? VEL_DRIVE_DISPARANDO : 1.0;

        // --- Pedro Pathing ---
        {
            // Drive. Se actualiza ANTES de super.run() para que la torreta use la pose de este ciclo
            double adelante = -gamepad1.left_stick_y * k;
            double lado = -gamepad1.left_stick_x * k;
            double giro = -gamepad1.right_stick_x * k;
            DrivePowers potencias;
            if (FIELD_CENTRIC) {
                double headingPiloto = follower.pose().heading() - Math.toRadians(adelantePilotoDeg());
                potencias = ManualDrive.fieldCentric(adelante, lado, giro, headingPiloto);
            } else {
                potencias = new DrivePowers(adelante, lado, giro);
            }

            // Bloqueo de heading: al soltar el stick derecho guarda el heading y lo mantiene al avanzar/deslizarse
            double headingActual = follower.pose().heading();
            boolean moviendose = Math.abs(adelante) > 0.05 || Math.abs(lado) > 0.05;
            if (Math.abs(giro) > 0.05) {
                girando = true;
            } else if (girando || Math.abs(AngleUnit.normalizeRadians(headingActual - headingObjetivo)) > Math.toRadians(45)) {
                // acaba de soltar el stick, o la pose se reseteó (BACK): toma el heading actual como objetivo
                headingObjetivo = headingActual;
                girando = false;
            }
            if (BLOQUEO_HEADING && !girando && moviendose) {
                potencias = ManualDrive.headingLock(follower, Controller.proportional(KP_HEADING), potencias, headingObjetivo);
            }

            follower.manual(potencias);
            follower.update();
        }

        super.run();

        // --- Pedro Pathing ---
        {
            panelsTelemetry.debug("X", follower.pose().x());
            panelsTelemetry.debug("Y", follower.pose().y());
            panelsTelemetry.debug("Heading (deg)", Math.toDegrees(AngleUnit.normalizeRadians(follower.pose().heading())));
            panelsTelemetry.debug("Hive", hive.getPose().x() + ", " + hive.getPose().y());
            panelsTelemetry.debug("DistHive", hive.getDistance());
            panelsTelemetry.debug("DistVirtual", tiro.getDistancia());
            panelsTelemetry.debug("TiempoVuelo", tiro.getTiempoVuelo());
            panelsTelemetry.debug("Tabla RPM", interp.getRpm(tiro.getDistancia()));
            panelsTelemetry.debug("Tabla angulador", interp.getAngulador(tiro.getDistancia()));
            panelsTelemetry.debug("CompAngulador (ticks)", interp.getUltimaCompensacion());
        }
        panelsTelemetry.debug("TorretaTargetDeg", t.getTargetDeg());

        panelsTelemetry.debug("Disparando", disparando);
        panelsTelemetry.debug("ModoPrueba", modoPrueba);
        panelsTelemetry.debug("RpmObjetivo", shot.getTargetRpm());
        panelsTelemetry.debug("AnguladorListo", angle.atTarget());
        // Diagnóstico: valores que el código está usando AHORA (deben cambiar al editarlos en Panels)
        panelsTelemetry.debug("Cfg PRUEBA_RPM", ShooterConstants.PRUEBA_RPM);
        panelsTelemetry.debug("Cfg PRUEBA_ANGULADOR", ShooterConstants.PRUEBA_ANGULADOR);
        panelsTelemetry.debug("ErrorRpm", shot.getErrorRpm());
        panelsTelemetry.debug("SpinServo", spin.getServoPos());
        panelsTelemetry.debug("SpinPotencia", spin.getPotencia());
        panelsTelemetry.debug("PotenciaShooter", shot.getPotencia());
        panelsTelemetry.debug("PruebaMotor", shot.getMotorPrueba());
        panelsTelemetry.debug("RpmS1", shot.getRpmS1());
        panelsTelemetry.debug("RpmS2", shot.getRpmS2());
        panelsTelemetry.debug("velocity", shot.GetRpm());
        panelsTelemetry.debug("AnguladorServo (0-1)", angle.getAngle());
        panelsTelemetry.debug("AnguladorTarget", angle.getTarget());
        panelsTelemetry.addData("Velocity", shot.GetRpm());
        panelsTelemetry.debug("TorretaAngle (deg)", t.getAngleDeg());
        panelsTelemetry.debug("TorretaTicks", t.getTicks());
        panelsTelemetry.debug("TorretaBloqueada", t.isBloqueada());
        panelsTelemetry.debug("ListoDisparo", rutinas.listoParaDisparar(ShooterConstants.RPM_TIRO));

        if (DIBUJAR_CAMPO) {
            // ---- Dibujo en la pestaña Field de Panels ----
            double rx = follower.pose().x(), ry = follower.pose().y(), rh = follower.pose().heading();
            HiveSubsystem.Alliance alianza = ALIANZA_ROJA ? HiveSubsystem.Alliance.RED : HiveSubsystem.Alliance.BLUE;
            DibujoPanels.hives(alianza, hive.getCurrent());
            DibujoPanels.objetivo(tiro.getMetaVirtual().x(), tiro.getMetaVirtual().y());
            DibujoPanels.robot(rx, ry, rh);
            double[] piv = PoseMath.rot(rh, TurretConstants.PIVOT_FWD, TurretConstants.PIVOT_LEFT);
            DibujoPanels.torreta(rx + piv[0], ry + piv[1], rh + t.getAngle());
            DibujoPanels.enviar();
        }

        panelsTelemetry.update(telemetry);
        alTerminarCiclo();
    }
}