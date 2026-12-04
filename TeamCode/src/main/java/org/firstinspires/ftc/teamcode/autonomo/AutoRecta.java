package org.firstinspires.ftc.teamcode.autonomo;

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
import org.firstinspires.ftc.teamcode.pedroPathing.Constants;
import org.firstinspires.ftc.teamcode.utilidades.EstadoGuardado;

/**
 * Prueba sencilla: empieza en (0, 0) mirando a 0°, avanza (o se desliza, con LATERAL) DISTANCIA pulgadas en línea recta
 * sin girar, espera 1 s y regresa a (0, 0).
 * Al avanzar, X debe SUBIR hasta DISTANCIA y Y quedarse cerca de 0.
 */
@Configurable
@Autonomous(name = "Auto Recta", group = "Pruebas")
public class AutoRecta extends CommandOpMode {
    public static double DISTANCIA = 24; // pulgadas
    /** false = avanza hacia adelante (X). true = se desliza a su IZQUIERDA (Y), sin girar. */
    public static boolean LATERAL = false;
    /** Ángulo con el que empieza el robot (grados). Prueba 0, 90 y 180: debe funcionar igual en todos. */
    public static double HEADING = 0;

    private Follower follower;
    private ElapsedTime relojInit;
    /** Segundos de INIT en los que se mantiene la pose inicial (tiempo de calibración del Pinpoint). */
    private static final double SEGUNDOS_FIJAR_POSE = 1.5;
    private final TelemetryManager panelsTelemetry = PanelsTelemetry.INSTANCE.getTelemetry();

    private final PoseFactory p = PoseFactory.degrees();
    private Pose inicio, adelante;
    private Path ida, vuelta;

    @Override
    public void initialize() {
        super.reset();

        // Se mueve hacia el frente del robot (o hacia su izquierda con LATERAL), según el ángulo inicial
        double h = Math.toRadians(HEADING);
        double dir = LATERAL ? h + Math.PI / 2 : h;
        inicio = p.of(0, 0, HEADING);
        adelante = p.of(DISTANCIA * Math.cos(dir), DISTANCIA * Math.sin(dir), HEADING);

        follower = Constants.createFollower(hardwareMap);
        follower.setPose(inicio);

        // Heading constante en 0: el robot NO gira, solo avanza y regresa
        ida = line(inicio, adelante).constant(h);
        vuelta = line(adelante, inicio).constant(h);

        schedule(new SequentialCommandGroup(
                // El Pinpoint se recalibra al iniciar y puede borrar la pose: se vuelve a poner al dar START
                new InstantCommand(() -> follower.setPose(inicio)),
                new FollowPathCommand(follower, ida),
                new WaitCommand(1000),
                new FollowPathCommand(follower, vuelta)
        ));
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
        if (relojInit.seconds() < SEGUNDOS_FIJAR_POSE) follower.setPose(inicio);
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
        EstadoGuardado.guardar(follower.pose(), null);

        panelsTelemetry.debug("Destino X", adelante.x());
        panelsTelemetry.debug("Destino Y", adelante.y());
        panelsTelemetry.debug("X", follower.pose().x());
        panelsTelemetry.debug("Y", follower.pose().y());
        panelsTelemetry.debug("Heading (deg, debe quedar ~" + HEADING + ")", Math.toDegrees(AngleUnit.normalizeRadians(follower.pose().heading())));
        panelsTelemetry.debug("Siguiendo ruta", follower.following());
        panelsTelemetry.update(telemetry);
    }
}
