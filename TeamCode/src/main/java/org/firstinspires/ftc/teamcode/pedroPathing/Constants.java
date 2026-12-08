package org.firstinspires.ftc.teamcode.pedroPathing;

import com.bylazar.configurables.annotations.Configurable;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.controllers.Controller;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Matrix;
import com.pedropathing.math.Vector2D;
import com.pedropathing.revhub.drivetrains.Mecanum;
import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.pedropathing.revhub.localizers.PinpointConfig;
import com.pedropathing.revhub.localizers.PinpointLocalizer;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

/**
 * Pedro Pathing 3.0 constants. The values below are placeholders: run the AutoTune procedures in
 * {@link Tuning} (see https://pedropathing.com/docs/pathing/tuning) and paste the generated configs here.
 * If you use a different drivetrain or localizer, swap the config classes and {@link #createFollower} to match.
 */
@Configurable
public class Constants {
    // ===== AJUSTE EN VIVO DESDE PANELS (pestaña Constants) — no hace falta volver a subir el código =====
    // kP traslacional (lo calcula el tuner; el lateral va a mano porque el tuner lateral falla).
    public static double KP_ADELANTE_CERCA = 0.50445974189814237; // error < 2.5 in
    public static double KP_ADELANTE_LEJOS = 0.5533816739615693;  // error >= 2.5 in
    public static double KP_LADO_CERCA = 0.13180325307123772;
    public static double KP_LADO_LEJOS = 0.3567328420793853;
    // kS: empujón contra la fricción (se ajusta a mano). Si OSCILA al llegar, bájalo; si se queda corto, súbelo.
    public static double KS_ADELANTE = 0.0;
    public static double KS_LADO = 0.015;
    // kP del heading (giro). El tuner dio 15.9, pero antes funcionaba con 5.18 en los autónomos.
    // Si en el autónomo el robot se tambalea/oscila GIRANDO, bájalo (10 -> 8 -> 6).
    public static double KP_HEADING = 11.74; // el que funcionaba. Último tuner: 11.74 (súbelo de a poco en Panels si gira lento)

    public static MecanumConfig drivetrainConfig = new MecanumConfig(c -> {
        c.frontLeftName.set("lf");
        c.frontRightName.set("rf");
        c.backLeftName.set("lr");
        c.backRightName.set("rr");

        c.frontLeftDirection.set(DcMotorSimple.Direction.FORWARD);
        c.frontRightDirection.set(DcMotorSimple.Direction.REVERSE);
        c.backLeftDirection.set(DcMotorSimple.Direction.FORWARD);
        c.backRightDirection.set(DcMotorSimple.Direction.REVERSE);
    });

    public static PinpointConfig localizerConfig = new PinpointConfig(c -> {
        c.name.set("pinpoint");
        c.podType.set(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
        // Medidas del DISEÑO (Onshape, MAMUTFTC > MAMUTSITO), respecto al centro del chasis (centro del bellypan):
        //  - pod que mide ADELANTE (X): rueda 1.62 in a la DERECHA del centro -> xPodOffset = -1.62 (izquierda = +)
        //  - pod que mide LADO (Y): rueda 6.44 in ATRÁS del centro            -> yPodOffset = -6.44 (adelante = +)
        // El Pinpoint tuner da valores distintos cada vez (2.24/-6.47, 5.07/-9.44, 9.97/4.92, 1.22/2.29) porque
        // solo funciona si el robot gira EXACTAMENTE 180° sobre su centro. Verifica con la prueba de 3 vueltas.
        c.xPodOffset.set(-1.62);
        c.yPodOffset.set(-6.44);
        c.xPodDirection.set(GoBildaPinpointDriver.EncoderDirection.FORWARD);
        c.yPodDirection.set(GoBildaPinpointDriver.EncoderDirection.REVERSED);
        c.globalDistanceUnit.set(DistanceUnit.INCH);
        c.offsetUnits.set(DistanceUnit.INCH);
    });
    // PESO DEL ROBOT: 17.7 kg (MAMUT).
    // Pedro Pathing 3.0 (Foresight) NO tiene un campo para la masa: en vez de usar el peso, los tests de AutoTune
    // MIDEN directamente cuánto tarda el robot en frenar (naturalForwardDeceleration / naturalStrafeDeceleration y
    // los coeficientes de frenado de abajo). Esos números ya incluyen el efecto de los 17.7 kg.
    // (La "mass" de FollowerConstants era de Pedro 1.x/2.x; aquí no existe.)
    public static ForesightConfig foresightConfig = new ForesightConfig(
            c -> {
                // AutoTune 6 Dic 2026 (robot pesado), SIN el lateral ni el heading kP (ver arriba). Los kP y kS se leen de los campos de arriba EN CADA CICLO,
                // así que se pueden cambiar en vivo desde Panels (pestaña Constants).
                // ⚠ LATERAL a mano: el Translational Tuner lateral falla (el robot casi no se mueve de lado con
                // poca potencia: 17.7 kg + fricción de los rodillos) y calcula valores absurdos (dio 7003 y 2587).
                c.forwardTranslational.set(Controller.piecewise(
                        Controller.sum(Controller.proportional(() -> KP_ADELANTE_CERCA), Controller.staticFeedforward(() -> KS_ADELANTE)))
                        .put(2.5, Controller.sum(Controller.proportional(() -> KP_ADELANTE_LEJOS), Controller.staticFeedforward(() -> KS_ADELANTE))));
                c.strafeTranslational.set(Controller.piecewise(
                        Controller.sum(Controller.proportional(() -> KP_LADO_CERCA), Controller.staticFeedforward(() -> KS_LADO)))
                        .put(2.5, Controller.sum(Controller.proportional(() -> KP_LADO_LEJOS), Controller.staticFeedforward(() -> KS_LADO))));

                c.coast.set(Controller.proportionalFeedforward(0.02139091249277904));
                c.brake.set(Controller.proportionalFeedforward(0.018182275618862185));

                c.headingFeedback.set(Controller.proportional(() -> KP_HEADING)); // tuner: 15.895194324339492
                c.headingBrakeCoefficients.set(Vector2D.cartesian(0.030576846985574325, 0.0122706541995818));

                c.linearBrakeCoefficients.set(Matrix.diag(0.042076252137913016, 0.03883)); // lateral: el tuner dio 0.0038 (10x menos, mal); se deja el anterior
                c.quadraticBrakeCoefficients.set(Matrix.diag(0.002030956554066389, 0.002678042245642921));

                c.maxAchievableForwardVelocity.set(58.891872779541984);
                c.maxAchievableStrafeVelocity.set(32.6757245600858);
                c.naturalForwardDeceleration.set(78.94231854170161);
                c.naturalStrafeDeceleration.set(126.19028859614646);
            }
    );
    public static Follower createFollower(HardwareMap hardwareMap) {
        return new Follower(
                new PinpointLocalizer(hardwareMap, localizerConfig),
                new Mecanum(hardwareMap, drivetrainConfig),
                new Foresight(foresightConfig)
        );
    }
}
