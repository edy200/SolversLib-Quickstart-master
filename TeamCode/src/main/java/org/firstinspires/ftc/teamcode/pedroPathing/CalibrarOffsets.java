package org.firstinspires.ftc.teamcode.pedroPathing;

import com.bylazar.configurables.annotations.Configurable;
import com.bylazar.telemetry.PanelsTelemetry;
import com.bylazar.telemetry.TelemetryManager;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.UnnormalizedAngleUnit;

import java.util.Locale;

/**
 * CALIBRAR OFFSETS DEL PINPOINT (automático).
 *
 * Idea: si el robot SOLO gira en su lugar, cada pod recorre un arco = offset × ángulo girado (radianes).
 *   - El pod de ADELANTE (X), si está a L in a la izquierda del centro, marca -L × ángulo  ->  xOffset = -ΔX / Δθ
 *   - El pod de LADO (Y), si está a F in adelante del centro, marca  +F × ángulo         ->  yOffset = +ΔY / Δθ
 * Gira VUELTAS vueltas a la izquierda y luego a la derecha (a velocidad media, con arranque y frenado suaves)
 * y promedia las dos, así se cancela el patinaje. Al final muestra los offsets para Constants.java.
 *
 * ANTES: en INIT empuja el robot a mano: ADELANTE "Pod adelante" debe SUBIR y a la IZQUIERDA "Pod lado" debe SUBIR.
 *        Si alguno baja, cambia SIGNO_X o SIGNO_Y en Panels (pestaña CalibrarOffsets).
 * Espacio libre alrededor del robot y batería cargada.
 */
@Configurable
@TeleOp(name = "Calibrar Offsets Pinpoint", group = "Pruebas")
public class CalibrarOffsets extends LinearOpMode {

    /** Potencia de giro (media: ni muy rápido para que no patine, ni muy lento para que sí gire con 17.7 kg). */
    public static double POTENCIA_GIRO = 0.45;
    /** Vueltas hacia cada lado. Más vueltas = más preciso. */
    public static double VUELTAS = 5;
    /** Segundos para llegar a la potencia de giro (arranque suave, para que no patine). */
    public static double RAMPA_S = 1.0;
    /** Signo de cada pod: +1 o -1. Ajústalo con la prueba de INIT. */
    public static double SIGNO_X = 1;
    public static double SIGNO_Y = 1;

    /** goBILDA 4-bar pod: 19.89436789 ticks por mm. */
    private static final double TICKS_POR_IN = 19.89436789 * 25.4;

    private GoBildaPinpointDriver pp;
    private DcMotor lf, rf, lr, rr;
    private final TelemetryManager panels = PanelsTelemetry.INSTANCE.getTelemetry();

    @Override
    public void runOpMode() throws InterruptedException {
        pp = hardwareMap.get(GoBildaPinpointDriver.class, "pinpoint");
        pp.setOffsets(0, 0, DistanceUnit.INCH);
        pp.setEncoderResolution(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
        pp.setEncoderDirections(GoBildaPinpointDriver.EncoderDirection.FORWARD, GoBildaPinpointDriver.EncoderDirection.REVERSED);
        pp.resetPosAndIMU();

        lf = motor("lf", DcMotorSimple.Direction.FORWARD);
        rf = motor("rf", DcMotorSimple.Direction.REVERSE);
        lr = motor("lr", DcMotorSimple.Direction.FORWARD);
        rr = motor("rr", DcMotorSimple.Direction.REVERSE);

        sleep(500);
        pp.update();
        double x0 = podX(), y0 = podY();
        while (opModeInInit()) {
            pp.update();
            mostrar("INIT: empuja a mano. ADELANTE -> 'Pod adelante' sube. IZQUIERDA -> 'Pod lado' sube.",
                    "Pod adelante (in)", podX() - x0, "Pod lado (in)", podY() - y0);
        }
        if (isStopRequested()) return;

        double[] izq = girar(+1);   // antihorario
        quieto(1.0);
        double[] der = girar(-1);   // horario
        quieto(0.5);

        // offsets de cada vuelta y promedio
        double xOffIzq = -izq[0] / izq[2], yOffIzq = izq[1] / izq[2];
        double xOffDer = -der[0] / der[2], yOffDer = der[1] / der[2];
        double xOff = (xOffIzq + xOffDer) / 2, yOff = (yOffIzq + yOffDer) / 2;

        while (opModeIsActive()) {
            telemetry.addLine("=== RESULTADO: ponlo en Constants.java ===");
            telemetry.addData("xPodOffset", f(xOff));
            telemetry.addData("yPodOffset", f(yOff));
            telemetry.addLine("--- detalle ---");
            telemetry.addData("Girando a la izquierda", "x %s  y %s  (%s vueltas)", f(xOffIzq), f(yOffIzq), f(izq[2] / (2 * Math.PI)));
            telemetry.addData("Girando a la derecha", "x %s  y %s  (%s vueltas)", f(xOffDer), f(yOffDer), f(der[2] / (2 * Math.PI)));
            telemetry.addData("Diferencia izq/der", "x %s  y %s  (si es > 0.5 in, repite: patinó)",
                    f(Math.abs(xOffIzq - xOffDer)), f(Math.abs(yOffIzq - yOffDer)));
            telemetry.update();
            panels.debug("xPodOffset", xOff);
            panels.debug("yPodOffset", yOff);
            panels.debug("x izq / der", f(xOffIzq) + " / " + f(xOffDer));
            panels.debug("y izq / der", f(yOffIzq) + " / " + f(yOffDer));
            panels.update();
            sleep(200);
        }
    }

    /** Gira VUELTAS vueltas (dir +1 izquierda, -1 derecha). Devuelve {ΔX pod in, ΔY pod in, Δθ rad}. */
    private double[] girar(int dir) {
        pp.update();
        double x0 = podX(), y0 = podY(), h0 = pp.getHeading(UnnormalizedAngleUnit.RADIANS);
        double meta = VUELTAS * 2 * Math.PI;
        ElapsedTime t = new ElapsedTime();
        while (opModeIsActive()) {
            pp.update();
            double girado = Math.abs(pp.getHeading(UnnormalizedAngleUnit.RADIANS) - h0);
            double falta = meta - girado;
            if (falta <= 0) break;
            // arranque suave y frenado suave en la última media vuelta
            double k = Math.min(1, t.seconds() / Math.max(0.01, RAMPA_S));
            k = Math.min(k, Math.max(0.35, falta / Math.PI));
            potencia(dir * POTENCIA_GIRO * k);
            mostrar(dir > 0 ? "Girando a la IZQUIERDA..." : "Girando a la DERECHA...",
                    "Vueltas", girado / (2 * Math.PI), "Pod adelante (in)", podX() - x0);
        }
        potencia(0);
        quieto(0.7);
        pp.update();
        double dTheta = pp.getHeading(UnnormalizedAngleUnit.RADIANS) - h0;
        return new double[] { podX() - x0, podY() - y0, dTheta };
    }

    private double podX() { return SIGNO_X * pp.getEncoderX() / TICKS_POR_IN; }
    private double podY() { return SIGNO_Y * pp.getEncoderY() / TICKS_POR_IN; }

    private void potencia(double giro) {
        // giro + = antihorario: llantas izquierdas hacia atrás, derechas hacia adelante
        lf.setPower(-giro); lr.setPower(-giro);
        rf.setPower(giro); rr.setPower(giro);
    }

    private void quieto(double s) {
        ElapsedTime t = new ElapsedTime();
        while (opModeIsActive() && t.seconds() < s) { pp.update(); idle(); }
    }

    private DcMotor motor(String nombre, DcMotorSimple.Direction dir) {
        DcMotor m = hardwareMap.get(DcMotor.class, nombre);
        m.setDirection(dir);
        m.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        m.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        return m;
    }

    private void mostrar(String txt, String k1, double v1, String k2, double v2) {
        telemetry.addLine(txt);
        telemetry.addData(k1, f(v1));
        telemetry.addData(k2, f(v2));
        telemetry.update();
        panels.debug("Estado", txt);
        panels.debug(k1, v1);
        panels.debug(k2, v2);
        panels.update();
    }

    private static String f(double v) { return String.format(Locale.US, "%.3f", v); }
}
