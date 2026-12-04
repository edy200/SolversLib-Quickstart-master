package org.firstinspires.ftc.teamcode.utilidades;

import com.bylazar.configurables.annotations.Configurable;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.util.ReadWriteFile;

import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.subsystems.Turrent;

import java.io.File;
import java.util.Locale;

/**
 * Guarda en un ARCHIVO del Control Hub la última pose del robot y el ángulo de la torreta,
 * para que el TeleOp "Teolop (desde autónomo)" empiece donde se quedó y no en 0, 0.
 *
 * Al ser un archivo, sobrevive a reiniciar la app del robot, a cambiar de OpMode y a Sloth.
 * Archivo: /sdcard/FIRST/settings/estado_robot.txt
 *
 * La torreta se guarda en TICKS desde su cero. Al cargar se asume que la torreta NO se movió
 * a mano entre el autónomo y el TeleOp (aunque el hub se haya apagado).
 */
@Configurable
public final class EstadoGuardado {
    private EstadoGuardado() {}

    /** Cada cuánto se escribe el archivo (ms). Escribir en cada ciclo haría lento el loop. */
    public static long PERIODO_GUARDADO_MS = 200;
    /** Si lo guardado tiene más de estos minutos, se ignora (es de otra partida). */
    public static double MAX_EDAD_MIN = 10;

    private static final File ARCHIVO = AppUtil.getInstance().getSettingsFile("estado_robot.txt");
    private static long ultimoGuardadoMs = 0;

    /** Lo que se leyó del archivo. */
    public static final class Estado {
        public final Pose pose;
        public final int torretaTicks;
        public final boolean hayTorreta;
        public final double edadSeg;

        Estado(Pose pose, int torretaTicks, boolean hayTorreta, double edadSeg) {
            this.pose = pose;
            this.torretaTicks = torretaTicks;
            this.hayTorreta = hayTorreta;
            this.edadSeg = edadSeg;
        }
    }

    /** Llamar en cada ciclo (autónomo y TeleOp). torreta puede ser null si el OpMode no la usa. */
    public static void guardar(Pose pose, Turrent torreta) {
        guardar(pose, torreta, false);
    }

    /** forzar = true escribe aunque no haya pasado PERIODO_GUARDADO_MS. */
    public static void guardar(Pose pose, Turrent torreta, boolean forzar) {
        PoseCompartida.guardar(pose); // también en memoria (cada ciclo), para el Teolop normal
        long ahora = System.currentTimeMillis();
        if (!forzar && ahora - ultimoGuardadoMs < PERIODO_GUARDADO_MS) return;
        ultimoGuardadoMs = ahora;
        String linea = String.format(Locale.US, "%.4f,%.4f,%.6f,%d,%d,%d",
                pose.x(), pose.y(), pose.heading(),
                torreta != null ? torreta.getTicks() : 0,
                torreta != null ? 1 : 0,
                ahora);
        try {
            ReadWriteFile.writeFile(ARCHIVO, linea);
        } catch (Exception ignorado) {
            // si falla la escritura no se detiene el robot
        }
    }

    /** Lee lo guardado. Devuelve null si no hay archivo, está dañado o es muy viejo. */
    public static Estado cargar() {
        try {
            if (!ARCHIVO.exists()) return null;
            String[] p = ReadWriteFile.readFile(ARCHIVO).trim().split(",");
            if (p.length < 6) return null;
            double edadSeg = (System.currentTimeMillis() - Long.parseLong(p[5])) / 1000.0;
            if (edadSeg < 0 || edadSeg > MAX_EDAD_MIN * 60) return null;
            Pose pose = new Pose(Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]));
            return new Estado(pose, Integer.parseInt(p[3]), "1".equals(p[4]), edadSeg);
        } catch (Exception e) {
            return null;
        }
    }

    /** Borra lo guardado (para no reusar una pose vieja). */
    public static void borrar() {
        try {
            if (ARCHIVO.exists()) ARCHIVO.delete();
        } catch (Exception ignorado) {
        }
    }
}
