package org.firstinspires.ftc.teamcode.subsystems;

import com.bylazar.configurables.annotations.Configurable;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.seattlesolvers.solverslib.command.Command;
import com.seattlesolvers.solverslib.command.Commands;
import com.seattlesolvers.solverslib.command.SubsystemBase;
import com.seattlesolvers.solverslib.hardware.motors.Motor;
import com.seattlesolvers.solverslib.hardware.motors.MotorEx;

/**
 * Intake con un motor ("intake").
 * OJO: Angulador lee su posición del encoder de este mismo puerto.
 */
@Configurable
public class Intake extends SubsystemBase {

    private final MotorEx m1;

    public static double VEL_INTAKE = -1.0;    // meter piezas
    public static double VEL_EXPULSAR = 0.6; // sacar piezas
    public static boolean INVERTIR = false;

    public Intake(HardwareMap hard) {
        m1 = new MotorEx(hard, "intake");
        m1.setInverted(INVERTIR);
        m1.setZeroPowerBehavior(Motor.ZeroPowerBehavior.FLOAT);
    }

    public void Meter() {
        m1.set(VEL_INTAKE);
    }

    public void Expulsar() {
        m1.set(VEL_EXPULSAR);
    }

    public void Stop() {
        m1.set(0);
    }

    public Command IntakeOn() {
        return Commands.runOnce(this::Meter, this);
    }

    public Command ExpulsarOn() {
        return Commands.runOnce(this::Expulsar, this);
    }

    public Command IntakeOff() {
        return Commands.runOnce(this::Stop, this);
    }
}
