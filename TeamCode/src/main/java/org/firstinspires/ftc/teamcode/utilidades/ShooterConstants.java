package org.firstinspires.ftc.teamcode.utilidades;

import com.bylazar.configurables.annotations.Configurable;

/**
 * Valores del tiro que puedes cambiar en vivo desde Panels (192.168.43.1:8001).
 * Los comandos los leen cada vez que se ejecutan, no hace falta reiniciar el OpMode.
 */
@Configurable
public class ShooterConstants {
    // Tiro fijo (botón X y botón A)
    public static double RPM_TIRO = 3000;
    public static double ANGULADOR_TIRO = 1300;   // ticks del angulador

    // Modo prueba (botón del stick izquierdo): para encontrar los valores de cada distancia
    public static double PRUEBA_RPM = 3400;
    public static double PRUEBA_ANGULADOR = 500; // ticks del angulador
}
