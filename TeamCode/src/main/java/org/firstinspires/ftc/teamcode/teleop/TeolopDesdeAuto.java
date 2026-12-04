package org.firstinspires.ftc.teamcode.teleop;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.utilidades.EstadoGuardado;

/**
 * El mismo Teolop, pero empieza con la POSE y el ÁNGULO DE LA TORRETA que dejó el autónomo,
 * leídos de un archivo del Control Hub (no se pierden aunque reinicies la app del robot).
 * Mientras corre, también va guardando su estado: si lo reinicias, sigue donde se quedó.
 *
 * Importante: no muevas el robot ni la torreta a mano entre el autónomo y este TeleOp.
 * Si no hay nada guardado (o tiene más de EstadoGuardado.MAX_EDAD_MIN minutos), usa la pose inicial del Teolop.
 */
@TeleOp(name = "Teolop (desde autónomo)")
public class TeolopDesdeAuto extends Teolop {

    private EstadoGuardado.Estado estado;

    @Override
    protected Pose poseDeArranque() {
        estado = EstadoGuardado.cargar();
        if (estado != null) return estado.pose;
        return super.poseDeArranque();
    }

    @Override
    protected void alCrearTorreta() {
        if (estado != null && estado.hayTorreta) t.restaurarTicks(estado.torretaTicks);
    }

    @Override
    protected void alTerminarCiclo() {
        EstadoGuardado.guardar(follower.pose(), t);
    }

    @Override
    protected void telemetriaInit() {
        if (estado == null) {
            telemetry.addLine("No hay estado guardado: usa la pose inicial del Teolop");
            return;
        }
        telemetry.addData("Estado guardado hace (s)", Math.round(estado.edadSeg));
        telemetry.addData("Pose guardada", "%.1f, %.1f, %.0f°",
                estado.pose.x(), estado.pose.y(), Math.toDegrees(estado.pose.heading()));
        telemetry.addData("Torreta restaurada", estado.hayTorreta ? "sí (" + Math.round(t.getAngleDeg()) + "°)" : "no");
    }
}
