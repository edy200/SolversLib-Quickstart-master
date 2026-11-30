package org.firstinspires.ftc.teamcode.utilidades;

import com.pedropathing.math.Pose;

/**
 * Pasa la pose del autónomo al TeleOp.
 * Los autónomos la guardan en cada ciclo; el Teolop la usa al empezar y luego la borra,
 * para no reiniciar la odometría a la pose inicial después del autónomo.
 * (Vive en memoria: se pierde si se reinicia la app del robot entre el autónomo y el TeleOp.)
 */
public final class PoseCompartida {
    private PoseCompartida() {}

    private static Pose ultima = null;

    /** Llamar en cada ciclo del autónomo. */
    public static void guardar(Pose pose) {
        ultima = pose;
    }

    /** Pose guardada por el último autónomo, o null si no hay. */
    public static Pose obtener() {
        return ultima;
    }

    /** Borra la pose guardada (para que un segundo TeleOp no use una pose vieja). */
    public static void borrar() {
        ultima = null;
    }
}
