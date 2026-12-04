package org.firstinspires.ftc.teamcode.teleop;

import com.bylazar.configurables.annotations.Configurable;
import com.bylazar.telemetry.PanelsTelemetry;
import com.bylazar.telemetry.TelemetryManager;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.subsystems.shooter;

import java.util.ArrayList;
import java.util.List;

/**
 * CARACTERIZACIÓN DEL SHOOTER (como SysId de WPILib).
 * Mide kS, kV y kA del shooter y calcula el PIDF del hub (F, P, I, D) para shooter.java.
 *
 *   voltios = kS + kV * velocidad + kA * aceleración
 *
 * Pruebas (automáticas al dar START, ~25 s; STOP las cancela):
 *   1. Cuasiestática: la potencia sube DESPACIO de 0 a POT_MAX (casi sin aceleración) -> kS y kV.
 *   2. Espera a que la rueda se detenga.
 *   3. Dinámica: escalón de potencia POT_ESCALON desde parado (mucha aceleración) -> kA.
 *   4. Muestra los resultados en la telemetría (Driver Station y Panels) hasta que le des STOP.
 *
 * ANTES: batería CARGADA, robot en el piso o con la rueda libre, SIN piezas en el shooter.
 */
@Configurable
@TeleOp(name = "Caracterizar Shooter", group = "Pruebas")
public class CaracterizarShooter extends LinearOpMode {

    /** Cuánto sube la potencia por segundo en la prueba cuasiestática. */
    public static double RAMPA_POR_SEG = 0.08;
    /** Potencia máxima de la prueba cuasiestática. */
    public static double POT_MAX = 1.0;
    /** Potencia del escalón de la prueba dinámica. */
    public static double POT_ESCALON = 0.8;
    /** Duración de la prueba dinámica (s). */
    public static double SEG_ESCALON = 2.5;
    /** RPM por debajo de las cuales se considera que la rueda ya está parada. */
    public static double RPM_PARADO = 50;

    private static final double TICKS_POR_VUELTA = 28;

    private DcMotorEx m1, m2;
    private VoltageSensor bateria;
    private final TelemetryManager panels = PanelsTelemetry.INSTANCE.getTelemetry();

    /** Una muestra: tiempo (s), voltios aplicados, velocidad (RPM). */
    private static final class Muestra {
        final double t, v, rpm;
        Muestra(double t, double v, double rpm) { this.t = t; this.v = v; this.rpm = rpm; }
    }

    @Override
    public void runOpMode() {
        m1 = hardwareMap.get(DcMotorEx.class, "s1");
        m2 = hardwareMap.get(DcMotorEx.class, "s2");
        for (DcMotorEx m : new DcMotorEx[] { m1, m2 }) {
            m.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            m.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        }
        m1.setDirection(shooter.INVERTIR_S1 ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
        m2.setDirection(shooter.INVERTIR_S2 ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
        bateria = hardwareMap.voltageSensor.iterator().next();

        mostrar("Listo. Batería cargada, rueda libre y SIN piezas. Dale START.");
        waitForStart();
        if (isStopRequested()) return;

        // ---- 1. Cuasiestática ----
        List<Muestra> cuasi = new ArrayList<>();
        ElapsedTime t = new ElapsedTime();
        while (opModeIsActive()) {
            double pot = Math.min(POT_MAX, RAMPA_POR_SEG * t.seconds());
            potencia(pot);
            cuasi.add(new Muestra(t.seconds(), pot * bateria.getVoltage(), rpm()));
            mostrar("1/3 Cuasiestática: potencia " + fmt(pot, 2) + ", RPM " + fmt(rpm(), 0));
            if (pot >= POT_MAX) break;
        }

        // ---- 2. Espera a que se detenga ----
        potencia(0);
        while (opModeIsActive() && rpm() > RPM_PARADO) mostrar("2/3 Esperando a que la rueda se detenga... RPM " + fmt(rpm(), 0));
        sleep(500);

        // ---- 3. Dinámica ----
        List<Muestra> dina = new ArrayList<>();
        t.reset();
        while (opModeIsActive() && t.seconds() < SEG_ESCALON) {
            potencia(POT_ESCALON);
            dina.add(new Muestra(t.seconds(), POT_ESCALON * bateria.getVoltage(), rpm()));
            mostrar("3/3 Dinámica: RPM " + fmt(rpm(), 0));
        }
        potencia(0);
        if (!opModeIsActive()) return;

        // ---- 4. Cálculo ----
        // kS y kV: recta voltios = kS + kV * RPM con las muestras cuasiestáticas en movimiento
        double[] sv = regresion(cuasi);
        double kS = sv[0], kV = sv[1], r2 = sv[2];

        // kA: lo que sobra del voltaje en la prueba dinámica, dividido entre la aceleración
        double num = 0, den = 0;
        int k = 3;
        for (int i = k; i < dina.size() - k; i++) {
            Muestra a = dina.get(i - k), b = dina.get(i + k), c = dina.get(i);
            double dt = b.t - a.t;
            if (dt <= 0) continue;
            double acel = (b.rpm - a.rpm) / dt;          // RPM/s
            if (acel < 50) continue;                      // solo mientras acelera de verdad
            double resto = c.v - kS - kV * c.rpm;
            num += acel * resto;
            den += acel * acel;
        }
        double kA = den > 0 ? num / den : 0;

        // PIDF del hub (shooter.java): F = potencia por tick/s * 32767, con 12 V nominales
        double tpsPorRpm = TICKS_POR_VUELTA / 60.0;
        double F = (kV / 12.0) / tpsPorRpm * 32767;
        double P = F / 10, I = P / 10;
        double rpmMax12 = (12 - kS) / kV;

        while (opModeIsActive()) {
            telemetry.addLine("=== RESULTADOS ===");
            telemetry.addData("kS (V)", fmt(kS, 3));
            telemetry.addData("kV (V por RPM)", fmt(kV, 6));
            telemetry.addData("kA (V por RPM/s)", fmt(kA, 6));
            telemetry.addData("Calidad del ajuste R² (1 = perfecto)", fmt(r2, 3));
            telemetry.addData("RPM máx a 12 V", fmt(rpmMax12, 0));
            telemetry.addLine("--- Ponlo en shooter.java ---");
            telemetry.addData("F", fmt(F, 2));
            telemetry.addData("P (inicial, afínalo)", fmt(P, 2));
            telemetry.addData("I (inicial)", fmt(I, 3));
            telemetry.addData("D", "0");
            telemetry.addData("Muestras", cuasi.size() + " + " + dina.size());
            telemetry.update();

            panels.debug("kS (V)", kS);
            panels.debug("kV (V por RPM)", kV);
            panels.debug("kA (V por RPM/s)", kA);
            panels.debug("R2", r2);
            panels.debug("RPM max a 12V", rpmMax12);
            panels.debug("F hub", F);
            panels.debug("P hub", P);
            panels.debug("I hub", I);
            panels.update();
            sleep(200);
        }
    }

    /** Recta voltios = a + b * RPM por mínimos cuadrados. Devuelve {a, b, R²}. Ignora la rueda parada. */
    private double[] regresion(List<Muestra> ms) {
        double n = 0, sx = 0, sy = 0, sxx = 0, sxy = 0;
        for (Muestra m : ms) {
            if (m.rpm < RPM_PARADO) continue;
            n++; sx += m.rpm; sy += m.v; sxx += m.rpm * m.rpm; sxy += m.rpm * m.v;
        }
        if (n < 3) return new double[] { 0, 0, 0 };
        double b = (n * sxy - sx * sy) / (n * sxx - sx * sx);
        double a = (sy - b * sx) / n;
        double media = sy / n, ssTot = 0, ssRes = 0;
        for (Muestra m : ms) {
            if (m.rpm < RPM_PARADO) continue;
            double pred = a + b * m.rpm;
            ssTot += (m.v - media) * (m.v - media);
            ssRes += (m.v - pred) * (m.v - pred);
        }
        return new double[] { a, b, ssTot > 0 ? 1 - ssRes / ssTot : 0 };
    }

    private void potencia(double p) {
        m1.setPower(p);
        m2.setPower(p);
    }

    /** RPM promedio de los dos motores. */
    private double rpm() {
        return (Math.abs(m1.getVelocity()) + Math.abs(m2.getVelocity())) / 2 / TICKS_POR_VUELTA * 60;
    }

    private void mostrar(String txt) {
        telemetry.addLine(txt);
        telemetry.addData("Batería (V)", fmt(bateria.getVoltage(), 2));
        telemetry.update();
        panels.debug("Estado", txt);
        panels.debug("RPM", rpm());
        panels.update();
    }

    private static String fmt(double v, int dec) {
        return String.format(java.util.Locale.US, "%." + dec + "f", v);
    }
}
