package org.firstinspires.ftc.teamcode.autonomo;

import com.bylazar.telemetry.PanelsTelemetry;
import com.bylazar.telemetry.TelemetryManager;
import com.pedropathing.api.Paths;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.seattlesolvers.solverslib.command.CommandOpMode;
import com.seattlesolvers.solverslib.command.InstantCommand;
import com.seattlesolvers.solverslib.command.SequentialCommandGroup;
import com.seattlesolvers.solverslib.pedroCommand.FollowPathCommand;

import org.firstinspires.ftc.teamcode.pedroPathing.Constants;
import org.firstinspires.ftc.teamcode.utilidades.EstadoGuardado;

/**
 * Autónomo con la ruta del visualizador de Pedro (visualizer.pedropathing.com).
 * Coloca el robot en (56, 8) mirando a 90° antes de darle INIT.
 */
@Autonomous(name = "Auto Visualizer", group = "Pruebas")
public class AutoVisualizer extends CommandOpMode {
    private Follower follower;
    private final TelemetryManager panelsTelemetry = PanelsTelemetry.INSTANCE.getTelemetry();

    // ---- Ruta exportada del visualizador (pulgadas, heading en grados) ----
    private final PoseFactory poseFactory = PoseFactory.degrees();

    private final Pose start = poseFactory.of(56, 8, 90);
    private final Pose path1 = poseFactory.of(22.0644, 39.5843, 180);
    private final Pose point2 = poseFactory.of(22.5096, 117.8891, 180);

    public Path path1() {
        // Gira de 90° a 180° mientras avanza
        return Paths.line(start, path1).linear(start, path1);
    }

    public Path path2() {
        // Se mantiene mirando a 180°
        return Paths.line(path1, point2).constant(point2);
    }

    @Override
    public void initialize() {
        super.reset();

        follower = Constants.createFollower(hardwareMap);
        follower.setPose(start);

        schedule(new SequentialCommandGroup(
                // El Pinpoint se recalibra al iniciar y puede borrar la pose: se vuelve a poner al dar START
                new InstantCommand(() -> follower.setPose(start)),
                new FollowPathCommand(follower, path1()),
                new FollowPathCommand(follower, path2())
        ));
    }

    @Override
    public void run() {
        super.run();
        follower.update();

        // Guarda la pose (y la torreta) en un archivo para que el TeleOp empiece donde terminó el autónomo
        EstadoGuardado.guardar(follower.pose(), null);

        panelsTelemetry.debug("X", follower.pose().x());
        panelsTelemetry.debug("Y", follower.pose().y());
        panelsTelemetry.debug("Heading (deg)", Math.toDegrees(follower.pose().heading()));
        panelsTelemetry.debug("Siguiendo ruta", follower.following());
        panelsTelemetry.update(telemetry);
    }
}
