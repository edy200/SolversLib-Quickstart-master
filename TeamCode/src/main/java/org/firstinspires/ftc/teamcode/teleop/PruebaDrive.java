package org.firstinspires.ftc.teamcode.teleop;

import org.firstinspires.ftc.teamcode.pedroPathing.Constants;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

/**
 * Prueba del drivetrain SIN Pedro. Usa los mismos nombres y direcciones de Constants.drivetrainConfig.
 * Levanta el robot para que las ruedas no toquen el piso.
 *
 *   A = adelante-izquierda   B = adelante-derecha
 *   X = atrás-izquierda      Y = atrás-derecha
 *   DPAD arriba = las 4 hacia adelante (el robot debería AVANZAR)
 *   DPAD derecha = patrón para deslizarse a la DERECHA
 *
 * Cada rueda sola debe girar "hacia adelante" (como si el robot avanzara).
 */
@TeleOp(name = "Prueba Drive", group = "Pruebas")
public class PruebaDrive extends LinearOpMode {
    public static double POTENCIA = 0.3;

    @Override
    public void runOpMode() {
        String nFL = Constants.drivetrainConfig.frontLeftName.get();
        String nFR = Constants.drivetrainConfig.frontRightName.get();
        String nBL = Constants.drivetrainConfig.backLeftName.get();
        String nBR = Constants.drivetrainConfig.backRightName.get();

        DcMotorEx fl = motor(nFL, Constants.drivetrainConfig.frontLeftDirection.get());
        DcMotorEx fr = motor(nFR, Constants.drivetrainConfig.frontRightDirection.get());
        DcMotorEx bl = motor(nBL, Constants.drivetrainConfig.backLeftDirection.get());
        DcMotorEx br = motor(nBR, Constants.drivetrainConfig.backRightDirection.get());

        telemetry.addLine("Levanta el robot. Cada botón mueve UNA rueda hacia adelante.");
        telemetry.update();
        waitForStart();

        while (opModeIsActive()) {
            double pFL = 0, pFR = 0, pBL = 0, pBR = 0;
            String prueba = "Nada (presiona A/B/X/Y o DPAD)";

            if (gamepad1.a) { pFL = POTENCIA; prueba = "Solo adelante-izquierda (" + nFL + ")"; }
            else if (gamepad1.b) { pFR = POTENCIA; prueba = "Solo adelante-derecha (" + nFR + ")"; }
            else if (gamepad1.x) { pBL = POTENCIA; prueba = "Solo atrás-izquierda (" + nBL + ")"; }
            else if (gamepad1.y) { pBR = POTENCIA; prueba = "Solo atrás-derecha (" + nBR + ")"; }
            else if (gamepad1.dpad_up) { pFL = pFR = pBL = pBR = POTENCIA; prueba = "Las 4 adelante: debe AVANZAR"; }
            else if (gamepad1.dpad_right) {
                pFL = POTENCIA; pFR = -POTENCIA; pBL = -POTENCIA; pBR = POTENCIA;
                prueba = "Deslizar a la DERECHA";
            }

            fl.setPower(pFL); fr.setPower(pFR); bl.setPower(pBL); br.setPower(pBR);

            telemetry.addData("Prueba", prueba);
            telemetry.addLine("Revisa: ¿giró la rueda correcta? ¿giró hacia adelante?");
            telemetry.addData(nFL + " (adel-izq) dir", fl.getDirection());
            telemetry.addData(nFR + " (adel-der) dir", fr.getDirection());
            telemetry.addData(nBL + " (atrás-izq) dir", bl.getDirection());
            telemetry.addData(nBR + " (atrás-der) dir", br.getDirection());
            telemetry.update();
        }
    }

    private DcMotorEx motor(String nombre, DcMotorSimple.Direction dir) {
        DcMotorEx m = hardwareMap.get(DcMotorEx.class, nombre);
        m.setDirection(dir);
        return m;
    }
}
