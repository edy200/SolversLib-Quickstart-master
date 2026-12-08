package org.firstinspires.ftc.teamcode.autonomo;

import static com.pedropathing.api.Paths.curve;
import static com.pedropathing.api.Paths.line;

import com.bylazar.configurables.annotations.Configurable;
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
 * Autónomo D-SoloHive (alianza roja), ruta del simulador BIOBUZZ.
 * Coloca el robot en (58.2, 7.5) mirando a 90° y la TORRETA MIRANDO AL FRENTE antes de darle INIT.
 */
@Configurable
@Autonomous(name = "Auto Solo Hive (Rojo)", group = "Autos")
public class AutoSoloHive extends CommandOpMode {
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

    // Rutas BIOBUZZ (D-SoloHive, alianza roja). Pulgadas; headings en grados.
    private final PoseFactory p = PoseFactory.degrees();
    private final Pose startPose = p.of(63.44, 7.56, 90);
    private final Pose ruta1End = p.of(34.3, 47.6, 180);
    private final Pose ruta3End = p.of(20, 47.5, 180);
    
    private final Pose ruta4End = p.of(30.1, 83.3, 90);
    private final Pose ruta5End = p.of(48.6, 125.7, 90);

    private Path ruta1, ruta3, ruta4, ruta5;

    public void buildPaths() {
        // 1. Ruta 1: curva, gira de 90° a 180°
        ruta1 = curve(startPose, p.of(47, 12.4, 0), ruta1End).linear(Math.toRadians(90), Math.toRadians(180), PasosAuto.FIN_GIRO);
        // 2. Ruta 3: recta mirando a 180°
        ruta3 = line(ruta1End, ruta3End).linear(Math.toRadians(180), Math.toRadians(180));
        // 3. Ruta 4: curva, gira de 180° a 90° (el giro se hace aquí, en la curva larga)
        ruta4 = curve(ruta3End, p.of(32, 72.2, 0), ruta4End).linear(Math.toRadians(180), Math.toRadians(90), PasosAuto.FIN_GIRO);
        // 4. Ruta 5: recta, ya llega mirando a 90°
        ruta5 = line(ruta4End, ruta5End).linear(Math.toRadians(90), Math.toRadians(90));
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
                new FollowPathCommand(follower, ruta1),
                // Flower: llega de golpe, retrocede recogiendo; spindexer cascabelea y luego normal (ver PasosAuto)
                PasosAuto.llegarAFlower(follower, rutinas, ruta1End, ruta3End, Math.toRadians(180)),
                new WaitCommand(500),
                rutinas.IntakeRutinaOff(),
                new FollowPathCommand(follower, ruta4),
                new FollowPathCommand(follower, ruta5, true),
                // Al llegar, sostiene EXPLÍCITAMENTE la pose final con heading 90° mientras dispara
                // (la ruta termina por posición aunque el robot no haya terminado de girar).
                new InstantCommand(() -> follower.hold(ruta5End)),
                PasosAuto.asentar(),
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
        // Para revisar la interpolación de tiro en el autónomo
        panelsTelemetry.debug("Tabla RPM", interp.getRpm(tiro.getDistancia()));
        panelsTelemetry.debug("Tabla angulador", interp.getAngulador(tiro.getDistancia()));
        panelsTelemetry.debug("RpmObjetivo", shot.getTargetRpm());
        panelsTelemetry.debug("velocity", shot.GetRpm());
        panelsTelemetry.debug("AnguladorServo (0-1)", angle.getAngle());
        panelsTelemetry.debug("TorretaAngle (deg)", torreta.getAngleDeg());
        panelsTelemetry.update(telemetry);

        // Robot, torreta y hives en la pestaña Field de Panels
        DibujoPanels.dibujarTodo(follower.pose(), torreta.getAngle(), HiveSubsystem.Alliance.RED, hive.getCurrent());
    }
}
