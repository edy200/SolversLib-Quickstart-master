package org.firstinspires.ftc.teamcode.utilidades;

import com.bylazar.configurables.annotations.Configurable; // VERIFICAR el import en Panels 1.0.12 (si no compila, borra esta línea y la anotación)

@Configurable
public class TurretConstants {
    // PID de la torreta
    public static double kP = 1.2;
    public static double kD = 0.05;
    public static double kS = 0.05;

    // Encoder relativo
    public static double TICKS_PER_REV = 8192;
    public static double ENCODER_TO_TURRET = 4.0; // vueltas del encoder por 1 vuelta de torreta
    public static double MAX_DEG = 170;           // límite mecánico (grados)

    // Geometría en pulgadas: adelante (+) e izquierda (+)
    // Medido en el CAD (Onshape, MAMUTFTC > MAMUT): centro del rodamiento de la torreta (HIGHTIDE TORRETA)
    // respecto al centro del chasis (centro del bellypan), con el frente = intake.
    // El eje queda 2.08 in ATRÁS y 3.15 in a la IZQUIERDA del centro.  (Antes: 3.172 / 1.922)
    public static double PIVOT_FWD = -2.08;   // eje de la torreta respecto al origen de odometría
    public static double PIVOT_LEFT = 3.15;
    public static double CAM_FWD = 5;     // cámara respecto al eje de la torreta
    public static double CAM_LEFT = 2;

    // Visión para apuntar
    public static double VISION_ENGAGE_DEG = 15;
    public static double TX_DEADBAND_DEG = 0.5;
    public static double MAX_VISION_OFFSET_DEG = 10;
    public static double OFFSET_FILTER = 0.3;
    public static double TX_SIGN = -1;    // si la torreta se aleja del tag, cámbialo a 1

    // Corrección de pose
    public static double POSE_BLEND = 0.2;
    public static double MAX_POSE_JUMP_IN = 10;
    public static double MAX_TURRET_ERR_DEG = 3;
}