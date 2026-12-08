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
import org.firstinspires.ftc.teamcode.subsystems.Rampa;
import org.firstinspires.ftc.teamcode.subsystems.Rutinas;
import org.firstinspires.ftc.teamcode.subsystems.Spindexer;
import org.firstinspires.ftc.teamcode.subsystems.Turrent;
import org.firstinspires.ftc.teamcode.subsystems.shooter;
import org.firstinspires.ftc.teamcode.utilidades.DibujoPanels;
import org.firstinspires.ftc.teamcode.utilidades.EstadoGuardado;

/**
 * Autónomo "test" (alianza roja), ruta del simulador BIOBUZZ.
 * Coloca el robot en (63.4, 8.56) mirando a 180° (lado izquierdo pegado a la pared de abajo)
 * y la TORRETA MIRANDO AL FRENTE antes de darle INIT.
 */
@Configurable
@Autonomous(name = "Auto Test (Rojo)", group = "Autos")
public class AutoTest extends CommandOpMode {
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
    private Rampa rampa;
    private Interpolation interp;
    private Rutinas rutinas;
    private TiroEnMovimiento tiro;

    // Rutas BIOBUZZ (test, alianza roja). Pulgadas; headings en grados.
    private final PoseFactory p = PoseFactory.degrees();
    // Mirando a 180°, el lado que toca la pared de abajo es el IZQUIERDO de MAMUT (8.56 in): con y = 7.6
    // quedaría ~1 in dentro de la pared. Se usa 8.56 (pegado a la pared).
    private final Pose startPose = p.of(63.4, 8.56, 180);   // ruta: (63.4, 7.6, 180)
    private final Pose ruta1End = p.of(34.6, 37.4, 180);
    private final Pose ruta2End = p.of(20.8, 47.6, 180);
    private final Pose ruta3End = p.of(14.5, 47.8, 180);
    private final Pose ruta4End = p.of(14.3, 48.1, 180);
    private final Pose ruta5End = p.of(31.7, 45.3, 90);
    private final Pose ruta6End = p.of(30.9, 126, 90);
    private final Pose ruta7End = p.of(47, 115.9, 90);
    private final Pose ruta8End = p.of(48, 130.8, 90);
    private final Pose ruta9End = p.of(47.2, 121.1, 90);
    private final Pose ruta10End = p.of(48, 132.3, 90);
    private final Pose ruta11End = p.of(9.5, 108.3, 90);

    private Path ruta1, ruta2, ruta3, ruta4, ruta5, ruta6, ruta7, ruta8, ruta9, ruta10, ruta11;

    private static double r(double deg) { return Math.toRadians(deg); }

    public void buildPaths() {
        ruta1 = curve(startPose, p.of(38.1, 20.3, 0), ruta1End).constant(r(180));
        ruta2 = line(ruta1End, ruta2End).constant(r(180));
        ruta3 = line(ruta2End, ruta3End).constant(r(180));
        ruta4 = line(ruta3End, ruta4End).constant(r(180));
        ruta5 = line(ruta4End, ruta5End).linear(r(180), r(90));   // gira de 180° a 90°
        ruta6 = line(ruta5End, ruta6End).constant(r(90));
        ruta7 = line(ruta6End, ruta7End).constant(r(90));
        ruta8 = line(ruta7End, ruta8End).constant(r(90));
        ruta9 = line(ruta8End, ruta9End).constant(r(90));
        ruta10 = line(ruta9End, ruta10End).constant(r(90));
        ruta11 = line(ruta10End, ruta11End).constant(r(90));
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
        rampa = new Rampa(hardwareMap);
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
                rampa.BajarCmd(),
                rutinas.IntakeRutinaOn(),
                new FollowPathCommand(follower, ruta2),
                // Rutas pegadas a la flower / pared: con límite de tiempo para que no se atore empujando
                PasosAuto.conLimite(new FollowPathCommand(follower, ruta3), PasosAuto.TIMEOUT_FLOWER_MS),
                PasosAuto.conLimite(new FollowPathCommand(follower, ruta4), PasosAuto.TIMEOUT_FLOWER_MS),
                new WaitCommand(1500),
                new FollowPathCommand(follower, ruta5),
                rutinas.IntakeRutinaOff(),
                // holdEnd + hold: se queda quieto en la pose final mientras dispara
                new FollowPathCommand(follower, ruta6, true),
                new InstantCommand(() -> follower.hold(ruta6End)),
                PasosAuto.asentar(),
                rutinas.AutoShotMovimiento(tiro, torreta) /* 4 pieza(s) */,
                new FollowPathCommand(follower, ruta7),
                rutinas.IntakeRutinaOn(),
                PasosAuto.conLimite(new FollowPathCommand(follower, ruta8), PasosAuto.TIMEOUT_FLOWER_MS),
                new FollowPathCommand(follower, ruta9),
                PasosAuto.conLimite(new FollowPathCommand(follower, ruta10, true), PasosAuto.TIMEOUT_FLOWER_MS),
                new InstantCommand(() -> follower.hold(ruta10End)),
                new WaitCommand(500),
                rutinas.AutoShotMovimiento(tiro, torreta) /* 3 pieza(s) */,
                new FollowPathCommand(follower, ruta11),
                rutinas.IntakeRutinaOff()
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
