package org.firstinspires.ftc.teamcode.autonomo;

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
import com.seattlesolvers.solverslib.pedroCommand.FollowPathCommand;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.pedroPathing.Constants;
import org.firstinspires.ftc.teamcode.utilidades.EstadoGuardado;

/**
 * Autónomo de prueba: ruta generada con el simulador BIOBUZZ.
 * Coloca el robot en la pose inicial (57.5, 8.8) mirando a 180° antes de darle INIT.
 */
@Autonomous(name = "Auto Prueba", group = "Pruebas")
public class AutoPrueba extends CommandOpMode {
    private Follower follower;
    private ElapsedTime relojInit;
    /** Segundos de INIT en los que se mantiene la pose inicial (tiempo de calibración del Pinpoint). */
    private static final double SEGUNDOS_FIJAR_POSE = 1.5;
    private final TelemetryManager panelsTelemetry = PanelsTelemetry.INSTANCE.getTelemetry();

    // Poses (pulgadas, heading en grados)
    private final PoseFactory p = PoseFactory.degrees();
    private final Pose startPose = p.of(57.5, 8.8, 180);
    private final Pose ruta1End = p.of(17.3, 28.5, 0);
    private final Pose ruta2End = p.of(22, 125.5, 180);

    private Path ruta1, ruta2;

    public void buildPaths() {
        // 1. Ruta 1
        // Mismo ángulo que la pose inicial (180, no -180) para que no intente dar una vuelta completa
        ruta1 = line(startPose, ruta1End).linear(Math.toRadians(180), Math.toRadians(0));
        // 2. Ruta 2
        ruta2 = line(ruta1End, ruta2End).linear(Math.toRadians(0), Math.toRadians(180));
    }

    @Override
    public void initialize() {
        super.reset();

        follower = Constants.createFollower(hardwareMap);
        follower.setPose(startPose);
        buildPaths();

        SequentialCommandGroup auto = new SequentialCommandGroup(
                // El Pinpoint se recalibra al iniciar y puede borrar la pose: se vuelve a poner al dar START
                new InstantCommand(() -> follower.setPose(startPose)),
                new FollowPathCommand(follower, ruta1),
                new FollowPathCommand(follower, ruta2)
        );
        schedule(auto);
    }

    /**
     * Durante INIT: el Pinpoint recalibra su IMU unos instantes después de crearse y borra la pose.
     * Por eso se vuelve a escribir la pose inicial durante los primeros SEGUNDOS_FIJAR_POSE de INIT.
     * NO muevas el robot en ese tiempo. Después ya puedes girarlo a mano para revisar que el heading cambie.
     */
    @Override
    public void initialize_loop() {
        // Solo mientras el Pinpoint calibra (primeros segundos); después deja que el sensor marque normal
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

        // El follower se actualiza en cada ciclo
        follower.update();

        // Guarda la pose (y la torreta) en un archivo para que el TeleOp empiece donde terminó el autónomo
        EstadoGuardado.guardar(follower.pose(), null);

        panelsTelemetry.debug("X", follower.pose().x());
        panelsTelemetry.debug("Y", follower.pose().y());
        panelsTelemetry.debug("Heading (deg)", Math.toDegrees(AngleUnit.normalizeRadians(follower.pose().heading())));
        panelsTelemetry.debug("Siguiendo ruta", follower.following());
        panelsTelemetry.update(telemetry);
    }
}
