package org.firstinspires.ftc.teamcode.autonomo;

import static com.pedropathing.api.Paths.line;

import com.bylazar.configurables.annotations.Configurable;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.seattlesolvers.solverslib.command.Command;
import com.seattlesolvers.solverslib.command.ParallelCommandGroup;
import com.seattlesolvers.solverslib.command.SequentialCommandGroup;
import com.seattlesolvers.solverslib.command.WaitCommand;
import com.seattlesolvers.solverslib.pedroCommand.FollowPathCommand;

import org.firstinspires.ftc.teamcode.subsystems.Rutinas;

/**
 * Pasos que usan los autónomos.
 *
 *  1. FLOWER: llega DE GOLPE (a toda velocidad) hasta la flower, y luego RETROCEDE despacio con el intake
 *     prendido para recoger. Mientras tanto el spindexer hace un CASCABELEO y después gira normal.
 *  2. Límite de tiempo en cada tramo: si se atora o choca, lo corta y SIGUE con el autónomo.
 *  3. ESPERAR un poco antes de disparar, para que el robot y la torreta se estabilicen.
 *
 * Todo se ajusta en Panels (pestaña PasosAuto; el cascabeleo en la pestaña Rutinas).
 * Los valores se leen al dar INIT al autónomo.
 */
@Configurable
public final class PasosAuto {
    private PasosAuto() {}

    /** Cuánto MÁS se acerca a la flower que la pose de la ruta (in). Si no llega, súbelo; si choca, bájalo. */
    public static double ACERCAR_FLOWER_IN = 0;
    /** En qué parte de la ruta termina de girar (0 a 1). 1 = gira durante toda la ruta. */
    public static double FIN_GIRO = 1.0;
    /** Cuánto retrocede (in) después de llegar, para recoger. */
    public static double RETROCEDER_IN = 4;
    /** Potencia máxima (0 a 1) al retroceder recogiendo. Más bajo = más tiempo para que entren las piezas. */
    public static double VEL_RETROCESO = 0.35;
    /** Tiempo máximo de la llegada (ms). Si se pasa (se atoró), lo corta y sigue. */
    public static long TIMEOUT_FLOWER_MS = 2500;
    /** Tiempo máximo del retroceso (ms). */
    public static long TIMEOUT_RETROCESO_MS = 1500;
    /** Espera antes de disparar (ms), para que el robot se quede quieto. */
    public static long SETTLE_MS = 300;

    /** Sigue una ruta con límite de tiempo: si no termina en ms, la corta y sigue. */
    public static Command conLimite(Command seguir, long ms) {
        return seguir.raceWith(new WaitCommand(ms));
    }

    /** Espera antes de disparar. */
    public static Command asentar() {
        return new WaitCommand(SETTLE_MS);
    }

    /**
     * FLOWER: llega DE GOLPE desde "desde" hasta la flower (a toda velocidad), luego RETROCEDE RETROCEDER_IN
     * despacio con el intake prendido; el spindexer hace un cascabeleo y luego gira normal.
     * Al terminar el intake queda PRENDIDO (apágalo con rutinas.IntakeRutinaOff()).
     * headingRad: hacia dónde mira el robot (constante en todo el tramo).
     */
    public static Command llegarAFlower(Follower follower, Rutinas rutinas, Pose desde, Pose flower, double headingRad) {
        double dx = desde.x() - flower.x(), dy = desde.y() - flower.y();
        double d = Math.hypot(dx, dy);
        double ux = d > 1e-6 ? dx / d : 0, uy = d > 1e-6 ? dy / d : 0;   // dirección de la flower hacia "desde"

        Pose llegada = new Pose(flower.x() - ux * ACERCAR_FLOWER_IN, flower.y() - uy * ACERCAR_FLOWER_IN, headingRad);
        Pose atras = new Pose(llegada.x() + ux * RETROCEDER_IN, llegada.y() + uy * RETROCEDER_IN, headingRad);

        return new SequentialCommandGroup(
                // 1. De golpe hasta la flower
                conLimite(new FollowPathCommand(follower, line(desde, llegada).constant(headingRad), true),
                        TIMEOUT_FLOWER_MS),
                // 2. Retrocede despacio recogiendo + cascabeleo del spindexer y luego normal
                new ParallelCommandGroup(
                        conLimite(new FollowPathCommand(follower, line(llegada, atras).constant(headingRad),
                                true, VEL_RETROCESO), TIMEOUT_RETROCESO_MS),
                        rutinas.IntakeCascabeleo()
                )
        );
    }
}
