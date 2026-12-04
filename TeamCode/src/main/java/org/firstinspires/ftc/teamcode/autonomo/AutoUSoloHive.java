package org.firstinspires.ftc.teamcode.autonomo;

import static com.pedropathing.api.Paths.curve;
import static com.pedropathing.api.Paths.line;

import com.bylazar.telemetry.PanelsTelemetry;
import com.bylazar.telemetry.TelemetryManager;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.seattlesolvers.solverslib.command.CommandOpMode;
import com.seattlesolvers.solverslib.command.InstantCommand;
import com.seattlesolvers.solverslib.command.SequentialCommandGroup;
import com.seattlesolvers.solverslib.command.WaitCommand;
import com.seattlesolvers.solverslib.pedroCommand.FollowPathCommand;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.calculos.Interpolation;
import org.firstinspires.ftc.teamcode.calculos.TiroEnMovimiento;
import org.firstinspires.ftc.teamcode.pedroPathing.Constants;
import org.firstinspires.ftc.teamcode.subsystems.Angulador;
import org.firstinspires.ftc.teamcode.subsystems.HiveSubsystem;
import org.firstinspires.ftc.teamcode.subsystems.Intake;
import org.firstinspires.ftc.teamcode.subsystems.Rutinas;
import org.firstinspires.ftc.teamcode.subsystems.Spindexer;
import org.firstinspires.ftc.teamcode.subsystems.Turrent;
import org.firstinspires.ftc.teamcode.subsystems.shooter;
import org.firstinspires.ftc.teamcode.utilidades.DibujoPanels;
import org.firstinspires.ftc.teamcode.utilidades.EstadoGuardado;

/**
 * Autónomo U-SoloHive (alianza roja), ruta del simulador BIOBUZZ.
 * Coloca el robot en (60, 12) mirando a 180° y la TORRETA MIRANDO AL FRENTE antes de darle INIT.
 */
@Autonomous(name = "Auto U Solo Hive (Rojo)", group = "Autos")
public class AutoUSoloHive extends CommandOpMode {
    private Follower follower;
    private ElapsedTime relojInit;
    /** Segundos de INIT en los que se mantiene la pose inicial (tiempo de calibración del Pinpoint). */
    private static final double SEGUNDOS_FIJAR_POSE = 1.5;
    private final TelemetryManager panelsTelemetry = PanelsTelemetry.INSTANCE.getTelemetry();

    private HiveSubsystem hive;
    private shooter shot;
    private Angulador angle;
    private Turrent torreta;
    private Spindexer spin;
    private Intake intake;
    private Interpolation interp;
    private Rutinas rutinas;
    private TiroEnMovimiento tiro;

    // Rutas BIOBUZZ (U-Solo HIVE, alianza roja). Pulgadas; headings en grados.
    private final PoseFactory p = PoseFactory.degrees();
    private final Pose startPose = p.of(60, 12, 180);
    private final Pose ruta1End = p.of(21.5, 47.5, 180);
    private final Pose ruta2End = p.of(17.2, 47.2, 180);
    private final Pose ruta3End = p.of(29.8, 126.2, 90);
    private final Pose ruta4End = p.of(48, 129, 90);

    private Path ruta1, ruta2, ruta3, ruta4;

    private static double r(double deg) { return Math.toRadians(deg); }

    public void buildPaths() {
        // 1. Ruta 1: curva mirando a 180° (antes decía 180 -> -180, que es el mismo ángulo)
        ruta1 = curve(startPose, p.of(35, 20.6, 180), ruta1End).constant(r(180));
        // 2. Ruta 2: recta mirando a 180°
        ruta2 = line(ruta1End, ruta2End).constant(r(180));
        // 3. Ruta 3: curva, gira de 180° a 90°
        ruta3 = curve(ruta2End, p.of(31.9, 54.8, 180), ruta3End).linear(r(180), r(90));
        // 4. Ruta 4: curva mirando a 90°
        ruta4 = curve(ruta3End, p.of(46, 98.4, 90), ruta4End).constant(r(90));
    }

    @Override
    public void initialize() {
        super.reset();

        follower = Constants.createFollower(hardwareMap);
        follower.setPose(startPose);
        buildPaths();

        hive = new HiveSubsystem(follower::pose);
        hive.setAlliance(HiveSubsystem.Alliance.RED);

        shot = new shooter(hardwareMap);
        angle = new Angulador(hardwareMap);
        torreta = new Turrent(hardwareMap); // la torreta debe estar mirando al frente aquí
        spin = new Spindexer(hardwareMap);
        intake = new Intake(hardwareMap);
        interp = new Interpolation(angle, shot);
        rutinas = new Rutinas(shot, spin, angle, interp, intake);

        // Se crea DESPUÉS de hive para que su periodic corra después del de hive
        tiro = new TiroEnMovimiento(follower::pose, follower::velocity, hive::getPose, interp);

        // La torreta apunta siempre al hive durante todo el autónomo
        torreta.setDefaultCommand(torreta.ApuntarCommand(tiro::getRobotFuturo, tiro::getMetaVirtual));

        register(shot, angle, intake);
        DibujoPanels.init(); // cancha BIOBUZZ en la pestaña Field de Panels

        SequentialCommandGroup auto = new SequentialCommandGroup(
                // El Pinpoint se recalibra al iniciar y puede borrar la pose: se vuelve a poner al dar START
                new InstantCommand(() -> follower.setPose(startPose)),
                rutinas.AutoShotMovimiento(tiro, torreta) /* 4 pieza(s) */,
                new FollowPathCommand(follower, ruta1).alongWith(
                        new SequentialCommandGroup(new WaitCommand(1613), intake.IntakeOn())),
                new FollowPathCommand(follower, ruta2),
                new WaitCommand(500),
                intake.IntakeOff(),
                // holdEnd + hold: termina de girar a 90° y se queda quieto mientras dispara
                new FollowPathCommand(follower, ruta3, true),
                new InstantCommand(() -> follower.hold(ruta3End)),
                rutinas.AutoShotMovimiento(tiro, torreta) /* 4 pieza(s) */,
                new WaitCommand(500),
                new FollowPathCommand(follower, ruta4, true).alongWith(
                        new SequentialCommandGroup(new WaitCommand(980), intake.IntakeOn())),
                new InstantCommand(() -> follower.hold(ruta4End)),
                new WaitCommand(500),
                intake.IntakeOff(),
                rutinas.AutoShotMovimiento(tiro, torreta) /* 4 pieza(s) */
        );
        schedule(auto);
    }

    /** Durante INIT: vuelve a escribir la pose mientras el Pinpoint calibra. NO muevas el robot en ese tiempo. */
    @Override
    public void initialize_loop() {
        if (relojInit == null) relojInit = new ElapsedTime();
        if (relojInit.seconds() < SEGUNDOS_FIJAR_POSE) follower.setPose(startPose);
        follower.localizer.update();
        panelsTelemetry.debug("INIT - X", follower.localizer.pose().x());
        panelsTelemetry.debug("INIT - Y", follower.localizer.pose().y());
        panelsTelemetry.debug("INIT - Heading (deg)", Math.toDegrees(AngleUnit.normalizeRadians(follower.localizer.pose().heading())));
        panelsTelemetry.update(telemetry);
    }

    @Override
    public void run() {
        super.run();
        follower.update();

        // Guarda la pose (y la torreta) en un archivo para que el TeleOp empiece donde terminó el autónomo
        EstadoGuardado.guardar(follower.pose(), torreta);

        panelsTelemetry.debug("X", follower.pose().x());
        panelsTelemetry.debug("Y", follower.pose().y());
        panelsTelemetry.debug("Heading (deg)", Math.toDegrees(AngleUnit.normalizeRadians(follower.pose().heading())));
        panelsTelemetry.debug("Siguiendo ruta", follower.following());
        panelsTelemetry.debug("DistHive", tiro.getDistancia());
        panelsTelemetry.debug("TorretaAngle (deg)", torreta.getAngleDeg());
        panelsTelemetry.update(telemetry);

        // Robot, torreta y hives en la pestaña Field de Panels
        DibujoPanels.dibujarTodo(follower.pose(), torreta.getAngle(), HiveSubsystem.Alliance.RED, hive.getCurrent());
    }
}
